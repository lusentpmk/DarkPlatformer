package game.core;


public class Difficulty {

    public enum Mode { EASY, HARDCORE }

    
    public final Mode   mode;
    public final int    startingLives;
    public final int    startingHealth;       
    public final float  enemySpeedMultiplier;
    public final int    enemySpawnIntervalMs; 
    public final int    maxEnemiesOnScreen;
    public final float  hazardDamage;         
    public final float  fallDamage;           
    public final boolean instantFallDeath;    
    public final int    collectibleSpawnRate; 
    public final int    maxCollectibles;
    public final int    scoreMultiplier;      
    public final float  difficultyScaleRate;  
    public final float  playerMoveSpeed;
    public final float  playerJumpForce;

    

    public static Difficulty easy() {
        return new Difficulty(
            Mode.EASY,
            3,      
            100,    
            0.6f,   
            6000,   
            4,      
            10f,    
            20f,    
            false,  
            2500,   
            8,      
            1,      
            0.05f,  
            4.0f,   
            14.0f   
        );
    }

    public static Difficulty hardcore() {
        return new Difficulty(
            Mode.HARDCORE,
            1,      
            60,     
            1.6f,   
            1760,   
            8,      
            25f,    
            60f,    
            true,   
            5000,   
            3,      
            3,      
            0.25f,  
            4.0f,
            14.0f
        );
    }

    
    private Difficulty(Mode mode, int lives, int health, float enemySpeed,
                       int enemySpawnInterval, int maxEnemies, float hazardDmg,
                       float fallDmg, boolean instantFall, int collectRate,
                       int maxCollect, int scoreMult, float scaleRate,
                       float moveSpeed, float jumpForce) {
        this.mode                  = mode;
        this.startingLives         = lives;
        this.startingHealth        = health;
        this.enemySpeedMultiplier  = enemySpeed;
        this.enemySpawnIntervalMs  = enemySpawnInterval;
        this.maxEnemiesOnScreen    = maxEnemies;
        this.hazardDamage          = hazardDmg;
        this.fallDamage            = fallDmg;
        this.instantFallDeath      = instantFall;
        this.collectibleSpawnRate  = collectRate;
        this.maxCollectibles       = maxCollect;
        this.scoreMultiplier       = scoreMult;
        this.difficultyScaleRate   = scaleRate;
        this.playerMoveSpeed       = moveSpeed;
        this.playerJumpForce       = jumpForce;
    }

    @Override
    public String toString() {
        return mode == Mode.EASY ? "Easy" : "Hardcore";
    }
}

