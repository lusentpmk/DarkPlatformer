package game.network;

import game.core.Difficulty;
import game.core.GameState;
import game.core.GameState.MatchStatus;
import game.entities.*;
import game.world.LevelGenerator;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

public class GameServer {
    private static final Logger LOG = Logger.getLogger(GameServer.class.getName());

    
    public static final int    DEFAULT_PORT    = 55000;
    private static final int   MAX_PLAYERS     = 4;
    private static final long  PHYSICS_TICK_MS = 16;   
    private static final long  BROADCAST_MS    = 33;   
    private static final float DT              = PHYSICS_TICK_MS / 1000f;

    
    private final int             port;
    private final Difficulty      difficulty;
    private final GameState       state       = new GameState();
    private final List<ClientConnection> clients = new CopyOnWriteArrayList<>();
    private volatile boolean      running     = false;
    private ServerSocket          serverSocket;

    
    private ScheduledExecutorService scheduler;

    private static final long GHOST_SPAWN_INTERVAL_EASY_MS = 11000;
    private static final long GHOST_SPAWN_INTERVAL_HARDCORE_MS = 8000;

    
    private final LevelGenerator levelGen;

    
    private long    matchStartTime = 0;
    private long    lastEnemySpawn = 0;
    private long    lastGhostSpawn = 0;
    private long    lastCollectibleSpawn = 0;
    private float   difficultyScale = 1.0f;   
    private int     nextFinishRank = 1;
    private static final float[] FINISH_MULTIPLIERS = {2.0f, 1.5f, 1.0f, 0.8f};
    private final Random rng = new Random();

    
    
    private final Map<String, Float> hazardCooldowns = new ConcurrentHashMap<>();

    public GameServer(int port, Difficulty difficulty) {
        this.port       = port;
        this.difficulty = difficulty;
        this.levelGen   = new LevelGenerator(difficulty);

        state.difficulty = difficulty.toString();
        state.status     = MatchStatus.WAITING;
    }

    
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running      = true;

        LOG.info("Server started on port " + port + " | Difficulty: " + difficulty);

        while (running && clients.size() < MAX_PLAYERS) {
            try {
                Socket socket = serverSocket.accept();

                if (clients.size() >= MAX_PLAYERS) {
                    
                    ObjectOutputStream tmp = new ObjectOutputStream(socket.getOutputStream());
                    tmp.writeObject(new NetworkMessage(NetworkMessage.JOIN_REJECT, "Server is full."));
                    tmp.flush();
                    socket.close();
                    continue;
                }

                int idx = clients.size();
                ClientConnection conn = new ClientConnection(socket, idx, this::handleClientMessage);
                clients.add(conn);
                conn.startReading();

                LOG.info("Client " + idx + " connected from " + socket.getInetAddress());
            } catch (IOException e) {
                if (running) LOG.warning("Accept error: " + e.getMessage());
            }
        }
    }

    public void startGame() {
        try {
            if (state.status == MatchStatus.RUNNING) return;

            LOG.info("Starting game with " + clients.size() + " player(s).");

            
            levelGen.generate(state);

            
            List<float[]> spawns = LevelGenerator.spawnPositions();
            for (int i = 0; i < clients.size(); i++) {
                ClientConnection conn = clients.get(i);
                float[] sp  = spawns.get(i);
                Player  p   = new Player(i, conn.getUsername(), sp[0], sp[1],
                                         difficulty.startingHealth, difficulty.startingLives);
                p.moveSpeed = difficulty.playerMoveSpeed * 60;
                p.jumpForce = difficulty.playerJumpForce * 60;
                p.maxAirJumps = difficulty.mode == Difficulty.Mode.HARDCORE ? 2 : 1;
                p.extraJumpsAvailable = p.maxAirJumps;
                state.players.add(p);
                conn.setAssignedPlayerId(i);
            }

            state.status      = MatchStatus.RUNNING;
            state.connectedPlayers = clients.size();
            matchStartTime    = System.currentTimeMillis();
            lastEnemySpawn    = matchStartTime;
            lastCollectibleSpawn = matchStartTime;

            broadcast(new NetworkMessage(NetworkMessage.GAME_START, difficulty.toString()));


            scheduler = Executors.newScheduledThreadPool(2);
            scheduler.scheduleAtFixedRate(this::physicsTick,   0, PHYSICS_TICK_MS, TimeUnit.MILLISECONDS);
            scheduler.scheduleAtFixedRate(this::broadcastState, 0, BROADCAST_MS,    TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            LOG.warning("Start game failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void stop() {
        running = false;
        if (scheduler != null) scheduler.shutdownNow();
        clients.forEach(ClientConnection::close);
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
        LOG.info("Server stopped.");
    }

    
    private void handleClientMessage(int clientIdx, NetworkMessage msg) {
        ClientConnection conn = getClient(clientIdx);
        if (conn == null) return;

        switch (msg.getType()) {
            case NetworkMessage.JOIN_REQUEST -> {
                String username = (String) msg.getPayload();
                conn.setUsername(username);

                int pid = conn.getAssignedPlayerId();
                conn.setAssignedPlayerId(clientIdx); 
                conn.send(new NetworkMessage(NetworkMessage.JOIN_ACCEPT, clientIdx));

                LOG.info("Player joined: " + username + " (slot " + clientIdx + ")");

                broadcast(new NetworkMessage(NetworkMessage.PLAYER_JOINED, username));
                broadcast(new NetworkMessage(NetworkMessage.WAITING_LOBBY, clients.size()));
            }

            case NetworkMessage.INPUT -> {
                if (msg.getPayload() instanceof InputState input) {
                    applyInput(input);
                }
            }

            case NetworkMessage.READY -> {
            }
        }
    }

    private void applyInput(InputState input) {
        synchronized (state) {
            Player p = state.getPlayerById(input.playerId);
            if (p != null && p.alive) {
                if (input.jump && !p.inputJump) {
                    p.jumpRequestTime = System.currentTimeMillis();
                }
                p.inputLeft  = input.left;
                p.inputRight = input.right;
                p.inputJump  = input.jump;
            }
        }
    }

    

    private void physicsTick() {
        if (state.status != MatchStatus.RUNNING) return;

        synchronized (state) {
            try {
                long now = System.currentTimeMillis();
                long elapsed = now - matchStartTime;

                LOG.info("Physics tick at elapsed: " + elapsed);

                difficultyScale = 1.0f + (elapsed / 1000f) * difficulty.difficultyScaleRate;

                for (Player p : state.players) {
                    if (!p.alive) continue;

                    p.tickPassiveRegen(DT);
                    p.tickBlind(DT);
                    p.survivalMs = elapsed;
                    p.applyInput();
                    p.applyPhysics(DT);

                    if (elapsed > 0 && elapsed % 5000 < PHYSICS_TICK_MS) {
                        p.addScore(10 * difficulty.scoreMultiplier);
                    }

                    if (!p.finished && p.x + p.width >= LevelGenerator.LEVEL_WIDTH) {
                        markPlayerFinished(p, now);
                        continue;
                    }

                    resolvePlatformCollisions(p, now);

                    checkHazardContact(p, now);

                    checkCollectibles(p);

                    checkEnemyContact(p);

                    if (p.y > LevelGenerator.DEATH_PIT_Y) {
                        if (difficulty.instantFallDeath) {
                            p.instantKill("Fell into the abyss");
                        } else {
                            p.takeDamage(difficulty.fallDamage, "Fall damage");
                            p.y   = 100;
                            p.velY = 0;
                        }
                    }
                }

                for (Enemy e : state.enemies) {
                    if (!e.active) continue;
                    Player target = state.nearestLivingPlayerWithinRange(
                        e.getCenterX(), e.getCenterY(), e.detectionRange
                    );
                    if (target != null) {
                        float dist = (float) Math.hypot(
                            target.getCenterX() - e.getCenterX(),
                            target.getCenterY() - e.getCenterY()
                        );
                        e.update(DT, target.getCenterX(), target.getCenterY(), dist,
                                 difficulty.mode == Difficulty.Mode.HARDCORE);
                    } else {
                        e.update(DT, -1, -1, Float.MAX_VALUE,
                                 difficulty.mode == Difficulty.Mode.HARDCORE);
                    }

                    if (e.type == Enemy.EnemyType.SKULL_THROWER && target != null && e.canAttack()) {
                        spawnProjectile(e, target);
                    }

                    if (e.type == Enemy.EnemyType.DEMON_WALKER && e.shouldExplode()) {
                        handleDemonWalkerExplosion(e);
                        continue;
                    }

                    if (e.type != Enemy.EnemyType.GHOST) {
                        applyEnemyGravity(e);
                    }
                }

                for (Projectile proj : state.projectiles) {
                    if (!proj.active) continue;
                    proj.update(DT);

                    if (proj.x < 0 || proj.x > LevelGenerator.LEVEL_WIDTH ||
                        proj.y < 0 || proj.y > LevelGenerator.LEVEL_HEIGHT) {
                        proj.active = false;
                        continue;
                    }

                    for (Platform plat : state.platforms) {
                        if (proj.type == Projectile.ProjectileType.BONE) continue;
                        if (proj.collidesWith(plat)) {
                            proj.active = false;
                            break;
                        }
                    }
                    if (!proj.active) continue;

                    for (Player p : state.players) {
                        if (!p.alive || p.finished) continue;
                        if (proj.collidesWith(p)) {
                            proj.active = false;
                            p.takeDamage(proj.damage, "Hit by bone");
                            break;
                        }
                    }
                }

                state.projectiles.removeIf(proj -> !proj.active);

                for (Hazard h : state.hazards) {
                    h.update(DT);
                }

                for (Collectible c : state.collectibles) {
                    if (!c.collected) c.update(DT);
                }

                int livingCount = (int) state.players.stream().filter(p -> p.alive).count();
                int playerFactor = Math.max(1, livingCount * (difficulty.mode == Difficulty.Mode.HARDCORE ? 3 : 1));
                long spawnInterval = (long)(difficulty.enemySpawnIntervalMs / difficultyScale / playerFactor);
                if (now - lastEnemySpawn > spawnInterval) {
                    trySpawnEnemy();
                    lastEnemySpawn = now;
                }

                long ghostInterval = difficulty.mode == Difficulty.Mode.HARDCORE
                    ? GHOST_SPAWN_INTERVAL_HARDCORE_MS
                    : GHOST_SPAWN_INTERVAL_EASY_MS;
                if (now - lastGhostSpawn > ghostInterval) {
                    trySpawnGhosts();
                    lastGhostSpawn = now;
                }

                long collectInterval = difficulty.collectibleSpawnRate;
                if (now - lastCollectibleSpawn > collectInterval) {
                    trySpawnCollectible();
                    lastCollectibleSpawn = now;
                }

                state.enemies.removeIf(e -> !e.active);
                state.collectibles.removeIf(c -> c.collected);

                if (state.allPlayersDead() || state.allPlayersFinished()) {
                    endGame();
                }

                state.matchTimeMs = elapsed;
            } catch (Throwable t) {
                LOG.warning("Physics tick failed: " + t.getMessage());
                t.printStackTrace();
            }
        }
        LOG.info("Physics tick end");
    }

    

    private void resolvePlatformCollisions(Player p, long now) {
        p.onGround = false;

        for (Platform plat : state.platforms) {
            if (!p.collidesWith(plat)) continue;

            if (plat.deadly) {
                p.instantKill("Impaled on spikes");
                return;
            }

            
            float pBottom = p.y + p.height;
            float prevBottom = pBottom - p.velY * DT;

            if (prevBottom <= plat.y + 4 && p.velY >= 0) {
                
                p.y             = plat.y - p.height;
                p.velY          = 0;
                p.onGround      = true;
                p.lastGroundedTime = now;
                p.extraJumpsAvailable = p.maxAirJumps;
            }
        }
    }

    private void applyEnemyGravity(Enemy e) {
        e.velY += Player.GRAVITY * DT;
        if (e.velY > Player.MAX_FALL) e.velY = Player.MAX_FALL;
        e.y += e.velY * DT;

        for (Platform plat : state.platforms) {
            if (!e.collidesWith(plat) || plat.deadly) continue;
            if (e.type == Enemy.EnemyType.SHADOW_BEAST && e.isLunging) continue;
            float eBottom   = e.y + e.height;
            float prevBottom = eBottom - e.velY * DT;
            if (prevBottom <= plat.y + 4 && e.velY >= 0) {
                e.y    = plat.y - e.height;
                e.velY = 0;
            }
        }

        
        if (e.y + e.height > LevelGenerator.FLOOR_Y + 20) {
            e.y    = LevelGenerator.FLOOR_Y + 20 - e.height;
            e.velY = 0;
        }

        
        if (e.y > LevelGenerator.DEATH_PIT_Y) {
            e.active = false;
        }
    }

    

    private void checkHazardContact(Player p, long now) {
        for (int i = 0; i < state.hazards.size(); i++) {
            Hazard h = state.hazards.get(i);
            if (!p.collidesWith(h)) continue;

            String key = p.id + "_" + i;
            float  cd  = hazardCooldowns.getOrDefault(key, 0f);
            if (cd > 0) { hazardCooldowns.put(key, cd - DT); continue; }

            if (h.lethal) {
                p.instantKill("Consumed by " + h.type.name().toLowerCase());
            } else {
                p.takeDamage(h.damage, h.type.name().toLowerCase() + " trap");
            }
            hazardCooldowns.put(key, 0.5f); 
        }
    }

    

    private void checkEnemyContact(Player p) {
        for (Enemy e : state.enemies) {
            if (!e.active || e.aiState == Enemy.AIState.DEAD) continue;
            if (!p.collidesWith(e)) continue;

            
            if (p.velY > 0 && p.y + p.height < e.getCenterY()) {
                e.kill();
                p.velY = -8 * 60; 
                p.addScore(100 * difficulty.scoreMultiplier);
                if (difficulty.mode == Difficulty.Mode.HARDCORE) {
                    p.heal(45f);
                } else {
                    p.heal(7.5f);
                }
                p.refreshDoubleJump();
            } else if (e.type == Enemy.EnemyType.GHOST) {
                if (!e.ghostHasAttacked) {
                    e.ghostHasAttacked = true;
                    p.applyBlind();
                    e.kill();
                }
            } else if (e.type == Enemy.EnemyType.SHADOW_BEAST && e.isLunging) {
                p.takeDamage(20f, "Lunged by " + e.type.name().toLowerCase());
            } else if (e.canAttack()) {
                p.takeDamage(e.damage, "Killed by " + e.type.name().toLowerCase());
            }
        }
    }

    private void handleDemonWalkerExplosion(Enemy e) {
        float explosionX = e.getCenterX();
        float explosionY = e.getCenterY();
        for (Player p : state.players) {
            if (!p.alive) continue;
            float dist = (float) Math.hypot(p.getCenterX() - explosionX, p.getCenterY() - explosionY);
            if (dist <= e.getExplosionRadius()) {
                if (difficulty.mode == Difficulty.Mode.HARDCORE) {
                    p.instantKill("Exploded by " + e.type.name().toLowerCase());
                } else {
                    p.takeDamage(50f, "Exploded by " + e.type.name().toLowerCase());
                }
            }
        }
        
        
        for (Enemy other : state.enemies) {
            if (other == e || !other.active || other.aiState == Enemy.AIState.DEAD) continue;
            float dist = (float) Math.hypot(other.getCenterX() - explosionX, other.getCenterY() - explosionY);
            if (dist <= e.getExplosionRadius()) {
                other.kill();
            }
        }
        
        e.kill();
    }

    

    private void checkCollectibles(Player p) {
        for (Collectible c : state.collectibles) {
            if (c.collected || !p.collidesWith(c)) continue;
            c.collected = true;
            if (c.type == Collectible.CollectibleType.POINT_ORB) {
                p.heal(15f);
            }
            p.addScore(c.getScore() * difficulty.scoreMultiplier);
        }
    }

    

    private void trySpawnEnemy() {
        long activeEnemies = state.enemies.stream().filter(e -> e.active).count();
        long maxEnemies    = (long)(difficulty.maxEnemiesOnScreen * difficultyScale);
        if (activeEnemies >= maxEnemies) return;

        
        Player target = null;
        List<Player> living = state.players.stream().filter(p -> p.alive).toList();
        if (!living.isEmpty()) target = living.get(rng.nextInt(living.size()));
        if (target == null) return;

        float spawnX = target.x + (rng.nextBoolean() ? 400 : -400);
        spawnX = Math.max(0, Math.min(spawnX, LevelGenerator.LEVEL_WIDTH - 40));

        Enemy.EnemyType type;
        if (difficulty.mode == Difficulty.Mode.EASY) {
            int roll = rng.nextInt(8);
            if (roll <= 1) {
                type = Enemy.EnemyType.SKULL_THROWER;
            } else if (roll <= 4) {
                type = Enemy.EnemyType.SHADOW_BEAST;
            } else {
                type = Enemy.EnemyType.DEMON_WALKER;
            }
        } else {
            int roll = rng.nextInt(5);
            if (roll == 0) {
                type = Enemy.EnemyType.SKULL_THROWER;
            } else if (roll <= 2) {
                type = Enemy.EnemyType.SHADOW_BEAST;
            } else {
                type = Enemy.EnemyType.DEMON_WALKER;
            }
        }

        float typeSpeed = difficulty.enemySpeedMultiplier * difficultyScale;
        if (difficulty.mode == Difficulty.Mode.EASY) {
            if (type == Enemy.EnemyType.SHADOW_BEAST) {
                typeSpeed *= 1.8f;
            } else if (type == Enemy.EnemyType.DEMON_WALKER) {
                typeSpeed *= 1.15f;
            }
        }

        Enemy e = new Enemy(spawnX, 100, type, typeSpeed);
        e.patrolMinX = Math.max(0,   spawnX - 200);
        e.patrolMaxX = Math.min(LevelGenerator.LEVEL_WIDTH, spawnX + 200);

        state.enemies.add(e);
    }

    private void trySpawnGhosts() {
        List<Player> living = state.players.stream().filter(p -> p.alive).toList();
        if (living.isEmpty()) return;

        long activeEnemies = state.enemies.stream().filter(e -> e.active).count();
        long maxEnemies    = (long)(difficulty.maxEnemiesOnScreen * difficultyScale);
        int availableSlots = (int) Math.max(0, maxEnemies - activeEnemies);
        if (availableSlots <= 0) return;

        int ghostsToSpawn = Math.min(availableSlots, living.size());
        for (int i = 0; i < ghostsToSpawn; i++) {
            Player target = living.get(i);
            float spawnX = target.x + (rng.nextBoolean() ? 400 : -400);
            spawnX = Math.max(0, Math.min(spawnX, LevelGenerator.LEVEL_WIDTH - 40));
            Enemy ghost = new Enemy(spawnX, 100, Enemy.EnemyType.GHOST, difficulty.enemySpeedMultiplier * difficultyScale);
            state.enemies.add(ghost);
        }
    }

    private void spawnProjectile(Enemy source, Player target) {
        if (source == null || target == null || source.aiState == Enemy.AIState.DEAD) return;

        float dx = target.getCenterX() - source.getCenterX();
        float dy = target.getCenterY() - source.getCenterY();
        float dist = (float) Math.hypot(dx, dy);
        if (dist < 1f) return;

        float speed = 520f; 
        float damage = 24f; 

        float baseAngle = (float) Math.atan2(dy, dx);
        if (difficulty.mode == Difficulty.Mode.HARDCORE) {
            float[] arcOffsets = { -0.35f, 0f, 0.35f };
            for (float offset : arcOffsets) {
                float angle = baseAngle + offset;
                float vx = (float) Math.cos(angle) * speed;
                float vy = (float) Math.sin(angle) * speed;
                Projectile bone = new Projectile(
                    source.getCenterX() - 5,
                    source.getCenterY() - 5,
                    vx,
                    vy,
                    Projectile.ProjectileType.BONE,
                    damage,
                    source.id
                );
                state.projectiles.add(bone);
            }
        } else {
            float vx = dx / dist * speed;
            float vy = dy / dist * speed;
            Projectile bone = new Projectile(
                source.getCenterX() - 5,
                source.getCenterY() - 5,
                vx,
                vy,
                Projectile.ProjectileType.BONE,
                damage,
                source.id
            );
            state.projectiles.add(bone);
        }
    }

    

    private void trySpawnCollectible() {
        long active = state.collectibles.stream().filter(c -> !c.collected).count();
        if (active >= difficulty.maxCollectibles) return;

        int availableSlots = (int) (difficulty.maxCollectibles - active);
        boolean linePattern = rng.nextFloat() < 0.75f && availableSlots > 2;

        if (linePattern) {
            boolean horizontal = rng.nextBoolean();
            int length = Math.min(availableSlots, difficulty.mode == Difficulty.Mode.HARDCORE ? 6 + rng.nextInt(3) : 4 + rng.nextInt(3));
            float spacing = 32f;

            if (horizontal) {
                float startX = rng.nextInt(Math.max(1, LevelGenerator.LEVEL_WIDTH - (int)(length * spacing) - 40));
                float y = 120 + rng.nextInt(LevelGenerator.FLOOR_Y - 220);
                for (int i = 0; i < length; i++) {
                    float cx = startX + i * spacing;
                    state.collectibles.add(new Collectible(cx, y, Collectible.CollectibleType.POINT_ORB));
                }
            } else {
                float x = 60 + rng.nextInt(Math.max(1, LevelGenerator.LEVEL_WIDTH - 120));
                float startY = 120 + rng.nextInt(Math.max(1, LevelGenerator.FLOOR_Y - (int)(length * spacing) - 140));
                for (int i = 0; i < length; i++) {
                    float cy = startY + i * spacing;
                    state.collectibles.add(new Collectible(x, cy, Collectible.CollectibleType.POINT_ORB));
                }
            }
            return;
        }

        
        if (state.platforms.isEmpty()) return;
        Platform plat = state.platforms.get(rng.nextInt(state.platforms.size()));
        if (plat.deadly) return;

        float cx = plat.x + rng.nextInt(Math.max(1, plat.width - 20));
        float cy = plat.y - 20;

        Collectible.CollectibleType[] types = new Collectible.CollectibleType[] {
            Collectible.CollectibleType.CURSED_COIN,
            Collectible.CollectibleType.DARK_CRYSTAL,
            Collectible.CollectibleType.SOUL_ORB,
            Collectible.CollectibleType.BLOOD_RUNE
        };
        Collectible c = new Collectible(cx, cy, types[rng.nextInt(types.length)]);
        state.collectibles.add(c);
    }

    private void markPlayerFinished(Player p, long now) {
        if (p.finished) return;

        p.finished    = true;
        p.alive       = false;
        p.finishOrder = nextFinishRank++;
        p.finalScore  = p.score; 
        p.velX        = 0;
        p.velY        = 0;
        p.causeOfDeath = "Reached the finish";

        LOG.info("Player finished: " + p.username + " (place " + p.finishOrder + ") at " + now + " ms");
    }

    

    private void endGame() {
        state.status = MatchStatus.GAME_OVER;

        
        for (Player p : state.players) {
            if (p.finished && p.finishOrder > 0) {
                float multiplier = FINISH_MULTIPLIERS[Math.min(p.finishOrder - 1, FINISH_MULTIPLIERS.length - 1)];
                p.finalScore = Math.round(p.score * multiplier);
            } else if (!p.finished && !p.alive) {
                
                p.finalScore = Math.round(p.score * 0.5f);
            } else {
                p.finalScore = p.score;
            }
        }

        
        List<Player> ranked = new ArrayList<>(state.players);
        ranked.sort(Comparator.comparingInt((Player p) -> p.finalScore).reversed()
            .thenComparingInt(p -> p.finishOrder == 0 ? Integer.MAX_VALUE : p.finishOrder));
        for (int i = 0; i < ranked.size(); i++) {
            ranked.get(i).rank = i + 1;
        }
        state.finalRanking = ranked;

        broadcast(new NetworkMessage(NetworkMessage.GAME_OVER, state));

        LOG.info("Game over. Final rankings:");
        for (Player p : ranked) {
            LOG.info("  #" + p.rank + " " + p.username + " – " + p.score + " pts");
        }

        
        if (scheduler != null) scheduler.shutdown();
    }

    

    private void broadcastState() {
        if (state.status == MatchStatus.WAITING) return;
        try {
            synchronized (state) {
                LOG.info("Broadcasting state with matchTime: " + state.matchTimeMs);
                broadcast(new NetworkMessage(NetworkMessage.GAME_STATE, state));
            }
        } catch (Throwable t) {
            LOG.warning("Broadcast failed: " + t.getMessage());
            t.printStackTrace();
        }
    }

    private void broadcast(NetworkMessage msg) {
        for (ClientConnection conn : clients) {
            if (conn.isConnected()) conn.send(msg);
        }
    }

    

    private ClientConnection getClient(int idx) {
        return clients.stream()
            .filter(c -> c.getClientIndex() == idx)
            .findFirst().orElse(null);
    }

    public int getConnectedCount() { return clients.size(); }
    public GameState getState()    { return state; }
    public boolean isRunning()     { return running; }
}

