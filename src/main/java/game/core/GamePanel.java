package game.core;

import game.entities.*;
import game.input.InputHandler;
import game.network.GameClient;
import game.world.LevelGenerator;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.*;


public class GamePanel extends JPanel {

    
    public static final int WIDTH  = 1200;
    public static final int HEIGHT = 720;

    
    private final GameClient    client;
    private final InputHandler  inputHandler;

    
    private volatile GameState  currentState;
    private volatile boolean    gameOver = false;

    
    private float cameraX = 0;

    
    private Timer renderTimer;

    
    private final float[] fogX = new float[30];
    private final float[] fogY = new float[30];
    private final float[] fogAlpha = new float[30];
    private float fogTimer = 0;

    public GamePanel(GameClient client, InputHandler inputHandler) {
        this.client       = client;
        this.inputHandler = inputHandler;

        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(inputHandler);
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        
        java.util.Random r = new java.util.Random();
        for (int i = 0; i < fogX.length; i++) {
            fogX[i]    = r.nextFloat() * WIDTH;
            fogY[i]    = r.nextFloat() * HEIGHT;
            fogAlpha[i] = 0.03f + r.nextFloat() * 0.06f;
        }

        
        client.setOnStateUpdate(state -> {
            currentState = state;
            repaint();
        });
        client.setOnGameOver(state -> {
            currentState = state;
            gameOver     = true;
            repaint();
        });

        
        
        renderTimer = new Timer(6, e -> repaint()); 
        renderTimer.start();
    }

    

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (currentState == null) {
            drawWaiting(g2);
            return;
        }

        if (gameOver || currentState.status == GameState.MatchStatus.GAME_OVER) {
            drawScoreboard(g2, currentState);
            return;
        }

        
        updateCamera(currentState);

        
        drawBackground(g2);
        drawFog(g2);

        
        g2.translate(-cameraX, 0);

        drawPlatforms(g2, currentState.platforms);
        drawHazards(g2, currentState.hazards);
        drawCollectibles(g2, currentState.collectibles);
        drawEnemies(g2, currentState.enemies);
        drawProjectiles(g2, currentState.projectiles);
        drawPlayers(g2, currentState.players);

        
        g2.translate(cameraX, 0);

        
        drawHUD(g2, currentState);
        
        
        drawBlindOverlay(g2, currentState);
    }

    

    private void updateCamera(GameState state) {
        Player local = state.getPlayerById(client.getAssignedPlayerId());
        if (local == null || !local.alive) return;

        float targetX = local.x - WIDTH / 2f;
        targetX       = Math.max(0, Math.min(targetX, LevelGenerator.LEVEL_WIDTH - WIDTH));
        
        cameraX += (targetX - cameraX) * 0.12f;
    }

    

    private void drawBackground(Graphics2D g2) {
        
        GradientPaint sky = new GradientPaint(
            0, 0,   new Color(8, 4, 18),
            0, HEIGHT, new Color(20, 10, 30)
        );
        g2.setPaint(sky);
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        
        g2.setColor(new Color(180, 30, 20, 180));
        g2.fillOval(WIDTH - 160, 40, 100, 100);
        g2.setColor(new Color(120, 10, 10, 100));
        g2.fillOval(WIDTH - 175, 30, 130, 130); 

        
        drawCastle(g2);

        
        g2.setColor(new Color(255, 255, 255, 80));
        long seed = 999;
        for (int i = 0; i < 60; i++) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L) & Long.MAX_VALUE;
            int sx = (int)(seed % WIDTH);
            seed = (seed * 6364136223846793005L + 1442695040888963407L) & Long.MAX_VALUE;
            int sy = (int)(seed % (HEIGHT / 2));
            g2.fillRect(sx, sy, 2, 2);
        }
    }

    private void drawCastle(Graphics2D g2) {
        g2.setColor(new Color(15, 8, 25));
        
        int cx = (int)(WIDTH / 2 - cameraX * 0.2f) % WIDTH;
        
        g2.fillRect(cx - 80, 320, 160, 200);
        
        g2.fillRect(cx - 110, 280, 40, 240);
        g2.fillRect(cx + 70,  280, 40, 240);
        
        for (int b = 0; b < 4; b++) {
            g2.fillRect(cx - 100 + b * 12, 268, 8, 18);
        }
        for (int b = 0; b < 4; b++) {
            g2.fillRect(cx + 72 + b * 12, 268, 8, 18);
        }
    }

    

    private void drawFog(Graphics2D g2) {
        fogTimer += 0.005f;
        for (int i = 0; i < fogX.length; i++) {
            fogX[i] = (fogX[i] + 0.3f) % WIDTH;
            int alpha = (int)(fogAlpha[i] * 255);
            g2.setColor(new Color(60, 20, 80, alpha));
            int size = 80 + (i * 30) % 120;
            g2.fillOval((int) fogX[i], (int) fogY[i], size, size / 2);
        }
    }

    

    private void drawPlatforms(Graphics2D g2, List<Platform> platforms) {
        for (Platform p : platforms) {
            if (!inView(p.x, p.width)) continue;

            g2.setColor(p.getColor());
            g2.fillRect((int) p.x, (int) p.y, p.width, p.height);

            
            g2.setColor(p.getColor().brighter());
            g2.drawLine((int) p.x, (int) p.y, (int) p.x + p.width, (int) p.y);

            
            if (p.type == Platform.PlatformType.DEADLY_SPIKES) {
                drawSpikes(g2, p);
            }
        }
    }

    private void drawSpikes(Graphics2D g2, Platform p) {
        g2.setColor(new Color(220, 30, 30));
        int spikeCount = p.width / 10;
        for (int i = 0; i < spikeCount; i++) {
            int sx = (int) p.x + i * 10;
            int sy = (int) p.y;
            g2.fillPolygon(
                new int[]{sx, sx + 5, sx + 10},
                new int[]{sy, sy - 14, sy},
                3
            );
        }
    }

    

    private void drawHazards(Graphics2D g2, List<Hazard> hazards) {
        for (Hazard h : hazards) {
            if (!inView(h.x, h.width)) continue;

            Color base = h.getColor();
            g2.setColor(base);

            switch (h.type) {
                case SAW_BLADE -> drawSawBlade(g2, h);
                case FIRE_TRAP -> drawFireTrap(g2, h);
                default -> {
                    g2.fillOval((int) h.x, (int) h.y, h.width, h.height);
                    g2.setColor(base.brighter());
                    g2.drawOval((int) h.x, (int) h.y, h.width, h.height);
                }
            }
        }
    }

    private void drawSawBlade(Graphics2D g2, Hazard h) {
        int cx = (int) h.getCenterX();
        int cy = (int) h.getCenterY();
        int r  = h.width / 2;
        g2.setColor(h.getColor());
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        
        g2.setColor(Color.WHITE);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int tx = (int)(cx + Math.cos(angle) * (r + 5));
            int ty = (int)(cy + Math.sin(angle) * (r + 5));
            g2.drawLine(cx, cy, tx, ty);
        }
    }

    private void drawFireTrap(Graphics2D g2, Hazard h) {
        
        g2.setColor(new Color(80, 40, 10));
        g2.fillRect((int) h.x, (int) h.y + h.height / 2, h.width, h.height / 2);
        
        g2.setColor(new Color(230, 80, 10, 200));
        g2.fillOval((int) h.x - 4, (int) h.y - 4, h.width + 8, h.height);
        g2.setColor(new Color(255, 200, 10, 150));
        g2.fillOval((int) h.x + 4, (int) h.y + 4, h.width - 8, h.height - 10);
    }

    

    private void drawCollectibles(Graphics2D g2, List<Collectible> collectibles) {
        for (Collectible c : collectibles) {
            if (c.collected || !inView(c.x, c.width)) continue;

            
            g2.setColor(new Color(c.getColor().getRed(), c.getColor().getGreen(),
                                  c.getColor().getBlue(), 60));
            g2.fillOval((int) c.x - 6, (int) c.y - 6, c.width + 12, c.height + 12);

            
            g2.setColor(c.getColor());
            g2.fillOval((int) c.x, (int) c.y, c.width, c.height);

            g2.setColor(Color.WHITE.darker());
            g2.drawOval((int) c.x, (int) c.y, c.width, c.height);
        }
    }

    

    private void drawEnemies(Graphics2D g2, List<Enemy> enemies) {
        for (Enemy e : enemies) {
            if (!e.active || !inView(e.x, e.width)) continue;

            Color col = e.getColor();
            g2.setColor(col);
            g2.fillRect((int) e.x, (int) e.y, e.width, e.height);

            
            g2.setColor(new Color(255, 30, 30));
            int eyeY = (int) e.y + 8;
            g2.fillOval((int) e.x + 4,            eyeY, 7, 7);
            g2.fillOval((int) e.x + e.width - 11, eyeY, 7, 7);

            
            if (e.type == Enemy.EnemyType.GHOST) {
                g2.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 80));
                g2.fillOval((int) e.x - 4, (int) e.y - 4, e.width + 8, e.height + 8);
            }

            
            if (e.type == Enemy.EnemyType.DEMON_WALKER && (e.explosionCharging || e.explosionReady)) {
                int radius = (int) e.getExplosionRadius();
                int cx = (int) e.getCenterX();
                int cy = (int) e.getCenterY();
                g2.setColor(new Color(255, 120, 0, 80));
                g2.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
                g2.setColor(new Color(255, 180, 0, 180));
                g2.setStroke(new java.awt.BasicStroke(2));
                g2.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
                g2.setStroke(new java.awt.BasicStroke(1));
            }

            
            g2.setFont(new Font("Monospaced", Font.PLAIN, 9));
            g2.setColor(new Color(255, 100, 100));
            g2.drawString(e.type.name(), (int) e.x, (int) e.y - 3);
        }
    }

    private void drawProjectiles(Graphics2D g2, List<Projectile> projectiles) {
        for (Projectile proj : projectiles) {
            if (!proj.active || !inView(proj.x, proj.width)) continue;

            g2.setColor(proj.getColor());
            g2.fillOval((int) proj.x, (int) proj.y, proj.width, proj.height);
            g2.setColor(new Color(200, 200, 180));
            g2.drawLine((int) proj.x + 2, (int) proj.y + proj.height / 2,
                        (int) proj.x + proj.width - 2, (int) proj.y + proj.height / 2);
        }
    }

    

    private void drawPlayers(Graphics2D g2, List<Player> players) {
        for (Player p : players) {
            if (!p.alive) continue;
            if (!inView(p.x, p.width)) continue;

            Color col = p.getColor();

            
            if (p.isInvincible() && (System.currentTimeMillis() / 100) % 2 == 0) {
                g2.setColor(col.brighter());
            } else {
                g2.setColor(col);
            }

            
            g2.fillRect((int) p.x, (int) p.y, p.width, p.height);

            
            g2.setColor(new Color(0, 0, 0, 180));
            g2.fillRect((int) p.x + 4, (int) p.y + 6, p.width - 8, 10);

            
            g2.setColor(col.brighter().brighter());
            g2.fillRect((int) p.x + 5, (int) p.y + 8, 5, 4);
            g2.fillRect((int) p.x + p.width - 10, (int) p.y + 8, 5, 4);

            
            g2.setFont(new Font("Monospaced", Font.BOLD, 10));
            g2.setColor(Color.WHITE);
            int nameX = (int) p.x + p.width / 2 - g2.getFontMetrics().stringWidth(p.username) / 2;
            g2.drawString(p.username, nameX, (int) p.y - 5);

            
            drawHealthBar(g2, p);
        }
    }

    private void drawHealthBar(Graphics2D g2, Player p) {
        int barW   = p.width + 4;
        int barH   = 4;
        int bx     = (int) p.x - 2;
        int by     = (int) p.y - 12;
        float pct  = (float) p.health / p.maxHealth;

        g2.setColor(new Color(60, 0, 0));
        g2.fillRect(bx, by, barW, barH);

        Color hpCol = pct > 0.5f ? new Color(30, 200, 30)
                    : pct > 0.25f ? new Color(230, 160, 0)
                    : new Color(220, 30, 30);
        g2.setColor(hpCol);
        g2.fillRect(bx, by, (int)(barW * pct), barH);
    }

    

    private void drawHUD(Graphics2D g2, GameState state) {
        Player local = state.getPlayerById(client.getAssignedPlayerId());

        
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(0, 0, WIDTH, 48);

        g2.setFont(new Font("Monospaced", Font.BOLD, 14));

        
        if (local != null) {
            g2.setColor(local.getColor());
            g2.drawString("▶ " + local.username, 10, 20);
            g2.setColor(Color.WHITE);
            g2.drawString("Score: " + local.score, 10, 38);
            g2.drawString(String.format("HP: %.1f/%.0f  Lives: %d", local.health, local.maxHealth, local.lives), 200, 38);
        }

        
        int px = WIDTH - 260;
        g2.setFont(new Font("Monospaced", Font.PLAIN, 11));
        for (Player p : state.players) {
            Color col = p.alive ? p.getColor() : new Color(100, 100, 100);
            g2.setColor(col);
            String entry = (p.alive ? "●" : "✕") + " " + p.username + ": " + p.score;
            g2.drawString(entry, px, 18 + state.players.indexOf(p) * 14);
        }

        
        long secs = state.matchTimeMs / 1000;
        g2.setColor(new Color(200, 150, 255));
        g2.setFont(new Font("Monospaced", Font.BOLD, 13));
        String time = String.format("%d:%02d", secs / 60, secs % 60);
        g2.drawString(time, WIDTH / 2 - 20, 22);

        g2.setColor(new Color(150, 100, 200));
        g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g2.drawString(state.difficulty.toUpperCase(), WIDTH / 2 - 22, 36);

        
        if (local != null && !local.alive) {
            g2.setColor(new Color(200, 200, 200, 180));
            g2.setFont(new Font("Monospaced", Font.BOLD, 18));
            g2.drawString("[ YOU ARE DEAD — SPECTATING ]", WIDTH / 2 - 155, HEIGHT / 2 - 20);
        }
    }

    

    private void drawWaiting(Graphics2D g2) {
        g2.setColor(new Color(8, 4, 18));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        g2.setColor(new Color(180, 30, 30));
        g2.setFont(new Font("Monospaced", Font.BOLD, 28));
        g2.drawString("DARK REALM", WIDTH / 2 - 90, HEIGHT / 2 - 30);

        g2.setColor(new Color(180, 150, 210));
        g2.setFont(new Font("Monospaced", Font.PLAIN, 16));
        g2.drawString("Connecting to server...", WIDTH / 2 - 100, HEIGHT / 2 + 10);
    }

    

    private void drawScoreboard(Graphics2D g2, GameState state) {
        
        g2.setColor(new Color(5, 2, 14));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        
        g2.setColor(new Color(180, 30, 30));
        g2.setFont(new Font("Monospaced", Font.BOLD, 36));
        g2.drawString("FINAL RANKING", WIDTH / 2 - 145, 100);

        
        g2.setColor(new Color(100, 30, 30));
        g2.drawLine(100, 120, WIDTH - 100, 120);

        
        List<Player> ranking = state.finalRanking.isEmpty() ? state.players : state.finalRanking;
        int y = 170;
        for (int i = 0; i < ranking.size(); i++) {
            Player p = ranking.get(i);

            
            if (i == 0) {
                g2.setColor(new Color(60, 30, 0, 120));
                g2.fillRoundRect(80, y - 28, WIDTH - 160, 40, 8, 8);
            }

            
            Color rankCol = switch(i) {
                case 0 -> new Color(255, 200, 50);
                case 1 -> new Color(180, 180, 200);
                case 2 -> new Color(160, 100, 50);
                default -> new Color(140, 140, 140);
            };

            g2.setFont(new Font("Monospaced", Font.BOLD, 22));
            g2.setColor(rankCol);
            g2.drawString("#" + (i + 1), 100, y);

            g2.setColor(p.getColor());
            g2.drawString(p.username, 160, y);

            g2.setColor(Color.WHITE);
            int displayScore = state.status == GameState.MatchStatus.GAME_OVER ? p.finalScore : p.score;
            g2.drawString(displayScore + " pts", 420, y);

            g2.setFont(new Font("Monospaced", Font.PLAIN, 14));
            g2.setColor(new Color(160, 140, 200));
            g2.drawString("Survived: " + p.getSurvivalTime(), 580, y);

            if (p.finished) {
                g2.setColor(new Color(80, 200, 100));
                g2.drawString("✓ " + p.causeOfDeath, 720, y);
            } else if (!p.causeOfDeath.isEmpty()) {
                g2.setColor(new Color(200, 80, 80));
                g2.drawString("☠ " + p.causeOfDeath, 720, y);
            }

            y += 55;
        }

        
        g2.setColor(new Color(100, 80, 140));
        g2.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g2.drawString("Close this window to exit.", WIDTH / 2 - 80, HEIGHT - 40);
    }

    private void drawBlindOverlay(Graphics2D g2, GameState state) {
        Player local = state.getPlayerById(client.getAssignedPlayerId());
        if (local == null || !local.isBlinded()) return;

        g2.setColor(new Color(0, 0, 0, 250));
        g2.fillRect(0, 0, WIDTH, HEIGHT);
    }

    

    
    private boolean inView(float entityX, int entityWidth) {
        return entityX + entityWidth > cameraX && entityX < cameraX + WIDTH;
    }

    public void stopRenderTimer() {
        if (renderTimer != null) renderTimer.stop();
    }
}

