package game.entities;

import java.awt.Color;


public class Enemy extends Entity {
    private static final long serialVersionUID = 1L;

    public enum EnemyType {
        GHOST,          
        DEMON_WALKER,   
        SKULL_THROWER,  
        SHADOW_BEAST    
    }

    public final int id;
    public final EnemyType type;
    public final float damage;          
    public final float baseSpeed;

    
    public enum AIState { PATROL, CHASE, DEAD }
    public AIState aiState = AIState.PATROL;

    
    public float patrolMinX, patrolMaxX;
    private float speed;                
    private int   direction = 1;        
    private float chaseRange = 200f;    
    private float attackRange = 32f;    
    private float attackCooldown = 0f;
    private float attackInterval = 0.8f;
    public float detectionRange = Float.MAX_VALUE;

    public boolean flashWhite = false;
    public boolean isLunging = false;
    public float lungeCooldown = 0f;
    public float lungeWindup = 0f;
    public float lungeDuration = 0f;
    public boolean explosionCharging = false;
    public boolean explosionReady = false;
    public float explosionChargeTimer = 0f;
    
    public int targetPlayerId = -1;
    public boolean ghostHasAttacked = false;

    private static final float SHADOW_LUNGE_RANGE = 120f;
    private static final float SHADOW_LUNGE_WINDUP = 0.35f;
    private static final float SHADOW_LUNGE_SPEED = 1000f;
    private static final float SHADOW_LUNGE_DURATION = 0.5f;
    private static final float SHADOW_LUNGE_COOLDOWN_MIN = 2f;
    private static final float SHADOW_LUNGE_COOLDOWN_MAX = 5f;
    private static final float DEMON_EXPLOSION_TRIGGER = 160f;
    private static final float DEMON_EXPLOSION_CHARGE = 1.5f;
    private static final float DEMON_EXPLOSION_RADIUS = 240f;

    private static int nextId = 0;

    public Enemy(float x, float y, EnemyType type, float speedMult) {
        super(x, y, 28, 32);
        this.id        = nextId++;
        this.type      = type;
        this.damage    = baseDamage(type);
        this.baseSpeed = baseSpeed(type);
        this.speed     = baseSpeed * speedMult;
        this.attackInterval = attackInterval(type);
        this.detectionRange = detectionRange(type);
        this.chaseRange = type == EnemyType.GHOST ? Float.MAX_VALUE : 200f;
        this.lungeCooldown = type == EnemyType.SHADOW_BEAST
            ? SHADOW_LUNGE_COOLDOWN_MIN + (float) Math.random() * (SHADOW_LUNGE_COOLDOWN_MAX - SHADOW_LUNGE_COOLDOWN_MIN)
            : 0f;

        
        if (type == EnemyType.GHOST) {
            this.velY = -0.5f; 
        }
    }

    private static float baseDamage(EnemyType t) {
        return switch (t) {
            case GHOST        -> 15f;
            case DEMON_WALKER -> 20f;
            case SKULL_THROWER -> 25f;
            case SHADOW_BEAST -> 30f;
        };
    }

    private static float baseSpeed(EnemyType t) {
        return switch (t) {
            case GHOST        -> 260f;
            case DEMON_WALKER -> 80f;
            case SKULL_THROWER -> 0f;
            case SHADOW_BEAST -> 140f;
        };
    }

    private static float attackInterval(EnemyType t) {
        return t == EnemyType.SKULL_THROWER ? 1.5f : 0.8f;
    }

    private static float detectionRange(EnemyType t) {
        return t == EnemyType.SKULL_THROWER ? 450f : Float.MAX_VALUE;
    }

    
    public void update(float dt, float nearestPlayerX, float nearestPlayerY, float distToPlayer, boolean hardcore) {
        if (aiState == AIState.DEAD) return;

        attackCooldown -= dt;
        if (lungeCooldown > 0f) lungeCooldown -= dt;

        boolean playerNearby = (nearestPlayerX >= 0 && distToPlayer < chaseRange);

        if (playerNearby && type != EnemyType.DEMON_WALKER) {
            aiState = AIState.CHASE;
        } else {
            aiState = AIState.PATROL;
        }

        if (type == EnemyType.SHADOW_BEAST) {
            updateShadowBeast(dt, nearestPlayerX, nearestPlayerY, distToPlayer, hardcore);
        } else if (type == EnemyType.DEMON_WALKER) {
            updateDemonWalker(dt, nearestPlayerX, nearestPlayerY, distToPlayer);
        } else if (type == EnemyType.GHOST) {
            updateGhost(dt, nearestPlayerX, nearestPlayerY, distToPlayer);
        } else if (aiState == AIState.CHASE) {
            float dx = nearestPlayerX - getCenterX();
            direction = dx > 0 ? 1 : -1;
            velX      = direction * speed;
        } else {
            velX = direction * speed * 0.6f;
            if (x <= patrolMinX) { direction = 1;  x = patrolMinX; }
            if (x + width >= patrolMaxX) { direction = -1; }
        }

        x += velX * dt;
        if (type == EnemyType.GHOST) {
            y += velY * dt;
        }

        if (type == EnemyType.GHOST) {
            if (y < 50)           y = 50;
            if (y > 500)          y = 500;
        }
    }

    
    public boolean canAttack() {
        if (attackCooldown <= 0f) {
            attackCooldown = attackInterval;
            return true;
        }
        return false;
    }

    public float getExplosionRadius() {
        return DEMON_EXPLOSION_RADIUS;
    }

    public boolean shouldExplode() {
        return explosionReady;
    }

    private void updateShadowBeast(float dt, float nearestPlayerX, float nearestPlayerY, float distToPlayer, boolean hardcore) {
        flashWhite = lungeWindup > 0f;

        if (isLunging) {
            lungeDuration -= dt;
            if (lungeDuration <= 0f) {
                isLunging = false;
                velX = 0;
                flashWhite = false;
            }
            return;
        }

        if (lungeWindup > 0f) {
            lungeWindup -= dt;
            velX = 0;
            if (lungeWindup <= 0f && nearestPlayerX >= 0) {
                float dx = nearestPlayerX - getCenterX();
                float angle = (float) Math.atan2(nearestPlayerY - getCenterY(), dx);
                if (hardcore) {
                    angle += ((float) Math.random() * 0.7f) - 0.35f;
                }
                velX = (float) Math.cos(angle) * SHADOW_LUNGE_SPEED;
                velY = (float) Math.sin(angle) * SHADOW_LUNGE_SPEED;
                isLunging = true;
                lungeDuration = SHADOW_LUNGE_DURATION;
                flashWhite = false;
                lungeCooldown = SHADOW_LUNGE_COOLDOWN_MIN + (float) Math.random() * (SHADOW_LUNGE_COOLDOWN_MAX - SHADOW_LUNGE_COOLDOWN_MIN);
            }
            return;
        }

        if (lungeCooldown <= 0f && nearestPlayerX >= 0) {
            lungeWindup = SHADOW_LUNGE_WINDUP;
            velX = 0;
            return;
        }

        if (nearestPlayerX >= 0) {
            float dx = nearestPlayerX - getCenterX();
            direction = dx > 0 ? 1 : -1;
            velX = direction * speed;
        } else {
            velX = direction * speed * 0.6f;
            if (x <= patrolMinX) { direction = 1;  x = patrolMinX; }
            if (x + width >= patrolMaxX) { direction = -1; }
        }
    }

    private void updateDemonWalker(float dt, float nearestPlayerX, float nearestPlayerY, float distToPlayer) {
        if (explosionReady) {
            velX = 0;
            flashWhite = false;
            return;
        }

        if (explosionCharging) {
            explosionChargeTimer -= dt;
            flashWhite = ((int) (explosionChargeTimer * 10)) % 2 == 0;
            velX = 0;
            if (explosionChargeTimer <= 0f) {
                explosionReady = true;
                explosionCharging = false;
                flashWhite = false;
            }
            return;
        }

        if (distToPlayer <= DEMON_EXPLOSION_TRIGGER) {
            explosionCharging = true;
            explosionChargeTimer = DEMON_EXPLOSION_CHARGE;
            velX = 0;
            return;
        }

        if (nearestPlayerX >= 0) {
            float dx = nearestPlayerX - getCenterX();
            direction = dx > 0 ? 1 : -1;
            velX = direction * speed;
        } else {
            velX = direction * speed * 0.6f;
            if (x <= patrolMinX) { direction = 1;  x = patrolMinX; }
            if (x + width >= patrolMaxX) { direction = -1; }
        }
    }

    private void updateGhost(float dt, float nearestPlayerX, float nearestPlayerY, float distToPlayer) {
        if (ghostHasAttacked) {
            aiState = AIState.DEAD;
            return;
        }
        
        if (nearestPlayerX >= 0) {
            float dx = nearestPlayerX - getCenterX();
            float dy = nearestPlayerY - getCenterY();
            
            direction = dx > 0 ? 1 : -1;
            velX = direction * speed;
            velY = dy > 0 ? speed * 0.5f : -speed * 0.5f;
        } else {
            velX = direction * speed * 0.6f;
            velY = 0;
        }
    }

    public void kill() {
        aiState = AIState.DEAD;
        active  = false;
    }

    public Color getColor() {
        if (flashWhite) {
            return Color.WHITE;
        }
        return switch (type) {
            case GHOST        -> new Color(180, 180, 255, 180);
            case DEMON_WALKER -> new Color(160, 30, 30);
            case SKULL_THROWER -> new Color(220, 220, 200);
            case SHADOW_BEAST -> new Color(40, 0, 60);
        };
    }
}

