package game.entities;

import java.io.Serializable;
import java.awt.Rectangle;


public abstract class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    
    public float x, y;

    
    public int width, height;

    
    public float velX, velY;

    
    public boolean active = true;

    public Entity(float x, float y, int width, int height) {
        this.x      = x;
        this.y      = y;
        this.width  = width;
        this.height = height;
    }

    
    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }

    
    public boolean collidesWith(Entity other) {
        return getBounds().intersects(other.getBounds());
    }

    
    public float getCenterX() { return x + width / 2f; }

    
    public float getCenterY() { return y + height / 2f; }
}

