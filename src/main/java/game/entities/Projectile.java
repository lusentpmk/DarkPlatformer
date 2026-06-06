package game.entities;

import java.awt.Color;


public class Projectile extends Entity {
    private static final long serialVersionUID = 1L;

    public enum ProjectileType { BONE }

    public final ProjectileType type;
    public final float damage;
    public final int ownerEnemyId;
    private final float maxDistance;
    private float travelled = 0f;

    public Projectile(float x, float y, float velX, float velY,
                      ProjectileType type, float damage, int ownerEnemyId) {
        super(x, y, 10, 10);
        this.velX = velX;
        this.velY = velY;
        this.type = type;
        this.damage = damage;
        this.ownerEnemyId = ownerEnemyId;
        this.maxDistance = 1200f;
    }

    public void update(float dt) {
        if (!active) return;
        float dx = velX * dt;
        float dy = velY * dt;
        x += dx;
        y += dy;
        travelled += (float) Math.hypot(dx, dy);
        if (travelled >= maxDistance) {
            active = false;
        }
    }

    public Color getColor() {
        return switch (type) {
            case BONE -> new Color(240, 240, 220);
        };
    }
}

