package game.entities;

import java.awt.Color;


public class Player extends Entity {
    private static final long serialVersionUID = 1L;

    
    public final int    id;
    public final String username;

    
    public float health;
    public float maxHealth;
    public int   lives;
    public boolean alive     = true;
    public boolean onGround  = false;
    public boolean canJump   = true;        
    public int     maxAirJumps = 1;
    public int     extraJumpsAvailable = 1;
    public boolean finished  = false;       
    public int     finishOrder = 0;         
    public int     finalScore  = 0;         

    
    public int  score        = 0;
    public long survivalMs   = 0;           
    public int  rank         = 0;           
    public String causeOfDeath = "";

    
    public boolean inputLeft  = false;
    public boolean inputRight = false;
    public boolean inputJump  = false;
    public long    jumpRequestTime = 0;
    public long    lastGroundedTime = 0;

    
    public static final float GRAVITY     = 900f;   
    public static final float MAX_FALL    = 700f;   
    private static final long JUMP_BUFFER_MS = 120;
    private static final long COYOTE_TIME_MS = 100;

    
    public float moveSpeed = 4.0f * 60;  
    public float jumpForce = 14.0f * 60; 

    private float healAccumulator = 0f;

    
    private float iFrameTimer = 0f;
    private static final float IFRAME_DURATION = 1.2f;
    
    
    public float blindTimer = 0f;
    private static final float BLIND_DURATION = 1.95f;

    
    private static final Color[] PLAYER_COLORS = {
        new Color(60, 180, 255),    
        new Color(255, 80, 80),     
        new Color(80, 230, 80),     
        new Color(255, 180, 0)      
    };

    
    private boolean wasJumpPressed = false; 

    public Player(int id, String username, float startX, float startY,
                  float maxHealth, int lives) {
        super(startX, startY, 24, 36);
        this.id        = id;
        this.username  = username;
        this.maxHealth = maxHealth;
        this.health    = maxHealth;
        this.lives     = lives;
    }

    

    
    public void applyInput() {
        if (!alive || finished) return;

        
        if (inputLeft  && !inputRight) velX = -moveSpeed;
        else if (inputRight && !inputLeft) velX =  moveSpeed;
        else velX = 0;

        
        long now = System.currentTimeMillis();
        boolean withinJumpBuffer = jumpRequestTime > 0 && now - jumpRequestTime <= JUMP_BUFFER_MS;
        boolean withinCoyoteTime = onGround || (now - lastGroundedTime <= COYOTE_TIME_MS);

        if (withinJumpBuffer) {
            if (withinCoyoteTime) {
                
                velY = -jumpForce * 0.60f;
                onGround = false;
                extraJumpsAvailable = maxAirJumps;
                jumpRequestTime = 0;
            } else if (extraJumpsAvailable > 0) {
                
                velY = -jumpForce * 0.80f;
                extraJumpsAvailable -= 1;
                jumpRequestTime = 0;
            }
        }
    }

    
    public void applyPhysics(float dt) {
        if (!alive) return;

        
        velY += GRAVITY * dt;
        if (velY > MAX_FALL) velY = MAX_FALL;

        
        x += velX * dt;
        y += velY * dt;

        
        if (iFrameTimer > 0) iFrameTimer -= dt;
    }

    

    
    public boolean takeDamage(float amount, String cause) {
        if (!alive || iFrameTimer > 0) return false;

        health -= amount;
        iFrameTimer = IFRAME_DURATION;

        if (health <= 0) {
            health = 0;
            loseLife(cause);
            return true;
        }
        return false;
    }

    public void heal(float amount) {
        if (!alive || finished || health <= 0) return;
        health = Math.min(maxHealth, health + amount);
    }

    public void refreshDoubleJump() {
        if (!alive || finished) return;
        extraJumpsAvailable = maxAirJumps;
    }

    public void applyBlind() {
        if (!alive || finished) return;
        blindTimer = BLIND_DURATION;
    }

    public boolean isBlinded() {
        return blindTimer > 0;
    }

    public void tickBlind(float dt) {
        if (blindTimer > 0) {
            blindTimer -= dt;
        }
    }

    public void tickPassiveRegen(float dt) {
        if (!alive || finished || health <= 0) return;
        healAccumulator += dt;
        if (healAccumulator >= 1f) {
            int ticks = (int) healAccumulator;
            healAccumulator -= ticks;
            heal(ticks * 1f);
        }
    }

    
    public void instantKill(String cause) {
        health = 0;
        loseLife(cause);
    }

    private void loseLife(String cause) {
        lives--;
        if (lives <= 0) {
            alive        = false;
            causeOfDeath = cause;
        } else {
            
            health      = maxHealth;
            y           = 100;
            velX        = 0;
            velY        = 0;
            extraJumpsAvailable = maxAirJumps;
            iFrameTimer = 2.0f; 
        }
    }

    

    public void addScore(int points) {
        score += points;
        if (score < 0) score = 0;
    }

    

    public boolean isInvincible()  { return iFrameTimer > 0; }

    public Color getColor() {
        return PLAYER_COLORS[id % PLAYER_COLORS.length];
    }

    
    public String getSurvivalTime() {
        long s = survivalMs / 1000;
        long m = s / 60;
        s %= 60;
        return String.format("%d:%02d", m, s);
    }

    @Override
    public String toString() {
        return "Player{id=" + id + ", name='" + username + "', hp=" + health
               + ", lives=" + lives + ", score=" + score + ", alive=" + alive + "}";
    }
}

