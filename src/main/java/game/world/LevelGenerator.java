package game.world;

import game.core.Difficulty;
import game.core.GameState;
import game.entities.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class LevelGenerator {

    
    public static final int LEVEL_WIDTH  = 8000;
    public static final int LEVEL_HEIGHT = 720;
    public static final int FLOOR_Y      = 660;   
    public static final int DEATH_PIT_Y  = 720;   

    private final Difficulty diff;
    private final Random rng;

    public LevelGenerator(Difficulty diff) {
        this.diff = diff;
        this.rng  = new Random(42); 
    }

    
    public void generate(GameState state) {
        state.platforms.clear();
        state.hazards.clear();
        state.collectibles.clear();

        List<Platform> platforms = state.platforms;
        List<Hazard>   hazards   = state.hazards;
        List<Collectible> collectibles = state.collectibles;

        
        
        buildGround(platforms, hazards);

        
        buildElevatedPlatforms(platforms, hazards);

        
        
        platforms.add(new Platform(0, FLOOR_Y, 600, 20, Platform.PlatformType.DARK_STONE));

        
        placePointOrbLines(collectibles, platforms);
    }

    

    private void buildGround(List<Platform> platforms, List<Hazard> hazards) {
        int x     = 600; 
        int segW;

        while (x < LEVEL_WIDTH - 200) {
            segW = 150 + rng.nextInt(250);

            
            boolean createPit = diff.mode == Difficulty.Mode.HARDCORE && rng.nextFloat() < 0.30f;

            if (createPit) {
                int pitWidth = 80 + rng.nextInt(120);
                x += pitWidth; 
            } else {
                boolean makeFullSpikePlatform = rng.nextFloat() < (diff.mode == Difficulty.Mode.HARDCORE ? 0.30f : 0.18f);
                if (makeFullSpikePlatform && segW > 80) {
                    platforms.add(Platform.spikes(x, FLOOR_Y - 16, segW));
                } else {
                    platforms.add(new Platform(x, FLOOR_Y, segW, 20, Platform.PlatformType.DARK_STONE));

                    
                    boolean addSpikes = rng.nextFloat() < (diff.mode == Difficulty.Mode.HARDCORE ? 0.90f : 0.60f);
                    if (addSpikes && segW > 60) {
                        int spikeX = x + rng.nextInt(segW - 30);
                        platforms.add(Platform.spikes(spikeX, FLOOR_Y - 16, 30 + rng.nextInt(40)));
                        if (segW > 90 && rng.nextFloat() < 0.65f) {
                            int spikeX2 = x + rng.nextInt(segW - 60);
                            platforms.add(Platform.spikes(spikeX2, FLOOR_Y - 16, 30 + rng.nextInt(40)));
                        }
                        if (segW > 140 && rng.nextFloat() < 0.35f) {
                            int spikeX3 = x + rng.nextInt(segW - 70);
                            platforms.add(Platform.spikes(spikeX3, FLOOR_Y - 16, 30 + rng.nextInt(50)));
                        }
                    }
                }

                x += segW;
            }

            x += 10 + rng.nextInt(30); 
        }

        
        platforms.add(new Platform(LEVEL_WIDTH - 400, FLOOR_Y, 400, 20, Platform.PlatformType.DARK_STONE));
    }

    

    private void buildElevatedPlatforms(List<Platform> platforms, List<Hazard> hazards) {
        int platformCount = diff.mode == Difficulty.Mode.EASY ? 80 : 50;
        int x = 400;

        for (int i = 0; i < platformCount && x < LEVEL_WIDTH - 300; i++) {
            
            int y = 200 + rng.nextInt(FLOOR_Y - 280);
            int w = 80 + rng.nextInt(diff.mode == Difficulty.Mode.EASY ? 200 : 100);

            boolean fullSpikePlatform = rng.nextFloat() < (diff.mode == Difficulty.Mode.HARDCORE ? 0.40f : 0.22f);
            if (fullSpikePlatform && w > 90) {
                platforms.add(Platform.spikes(x, y, w));
            } else {
                Platform.PlatformType type = rng.nextFloat() < 0.2f
                    ? Platform.PlatformType.RUINED
                    : Platform.PlatformType.DARK_STONE;
                platforms.add(new Platform(x, y, w, 20, type));

                
                float hazardChance = diff.mode == Difficulty.Mode.HARDCORE ? 0.95f : 0.85f;
                if (rng.nextFloat() < hazardChance) {
                    placeHazardOnPlatform(hazards, x, y, w);
                    if (rng.nextFloat() < 0.55f) {
                        placeHazardOnPlatform(hazards, x + rng.nextInt(Math.max(1, w - 24)), y, w);
                    }
                    if (rng.nextFloat() < 0.30f && w > 120) {
                        placeHazardOnPlatform(hazards, x + rng.nextInt(Math.max(1, w - 24)), y, w);
                    }
                }
            }

            
            x += w + 60 + rng.nextInt(diff.mode == Difficulty.Mode.HARDCORE ? 160 : 80);
        }
    }

    private void placeHazardOnPlatform(List<Hazard> hazards, int platX, int platY, int platW) {
        Hazard.HazardType[] types = Hazard.HazardType.values();
        Hazard.HazardType   type  = types[rng.nextInt(types.length)];

        float hx  = platX + rng.nextInt(Math.max(1, platW - 24));
        float hy  = platY - 24;
        float dmg = diff.hazardDamage;
        boolean lethal = diff.mode == Difficulty.Mode.HARDCORE && rng.nextFloat() < 0.3f;

        Hazard h = new Hazard(hx, hy, 24, type, dmg, lethal);

        
        if (type == Hazard.HazardType.PENDULUM || type == Hazard.HazardType.SAW_BLADE) {
            h.setOscillation(50 + rng.nextInt(60), 0.5f + rng.nextFloat(), rng.nextBoolean());
        }

        hazards.add(h);
    }

    private void placePointOrbLines(List<Collectible> collectibles, List<Platform> platforms) {
        List<Platform> safePlatforms = platforms.stream()
            .filter(p -> !p.deadly)
            .toList();
        if (safePlatforms.isEmpty()) return;

        int lineCount = diff.mode == Difficulty.Mode.HARDCORE ? 8 + rng.nextInt(5) : 5 + rng.nextInt(4);
        float spacing = 32f;

        for (int i = 0; i < lineCount; i++) {
            Platform plat = safePlatforms.get(rng.nextInt(safePlatforms.size()));
            if (plat.width < 80) continue;

            int maxLength = Math.max(3, (int) ((plat.width - 20) / spacing));
            int length = Math.min(maxLength, diff.mode == Difficulty.Mode.HARDCORE ? 6 + rng.nextInt(4) : 4 + rng.nextInt(3));
            length = Math.max(3, Math.min(length, maxLength));

            float startX = plat.x + 10 + rng.nextInt(Math.max(1, (int)(plat.width - 20 - length * spacing)) + 1);
            float y = plat.y - 24;
            for (int j = 0; j < length; j++) {
                float cx = startX + j * spacing;
                collectibles.add(new Collectible(cx, y, Collectible.CollectibleType.POINT_ORB));
            }
        }
    }

    

    
    public static List<float[]> spawnPositions() {
        List<float[]> spawns = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            spawns.add(new float[]{ 60 + i * 80f, FLOOR_Y - 40 });
        }
        return spawns;
    }
}

