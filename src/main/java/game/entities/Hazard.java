package game.entities;

import java.awt.Color;


public class Hazard extends Entity {
    private static final long serialVersionUID = 1L;

    public enum HazardType { SAW_BLADE, FIRE_TRAP, PENDULUM, DARK_CRYSTAL_SPIKE }

    public final HazardType type;
    public final float damage;      
    public final boolean lethal;    

    
    private float originX, originY;
    private float oscillateRange;   
    private float oscillateSpeed;   
    private float oscillateTimer;
    private boolean oscillatesX;    

    
    public Hazard(float x, float y, int size, HazardType type, float damage, boolean lethal) {
        super(x, y, size, size);
        this.type    = type;
        this.damage  = damage;
        this.lethal  = lethal;
        this.originX = x;
        this.originY = y;
    }

    
    public void setOscillation(float range, float speed, boolean horizontal) {
        this.oscillateRange = range;
        this.oscillateSpeed = speed;
        this.oscillatesX    = horizontal;
    }

    
    public void update(float dt) {
        if (oscillateRange <= 0) return;

        oscillateTimer += dt * oscillateSpeed * (float)(Math.PI * 2);
        float offset    = (float) Math.sin(oscillateTimer) * oscillateRange;

        if (oscillatesX) {
            x = originX + offset;
        } else {
            y = originY + offset;
        }
    }

    public Color getColor() {
        return switch (type) {
            case SAW_BLADE          -> new Color(200, 200, 210);
            case FIRE_TRAP          -> new Color(230, 80, 10);
            case PENDULUM           -> new Color(160, 30, 160);
            case DARK_CRYSTAL_SPIKE -> new Color(80, 0, 140);
        };
    }
}

