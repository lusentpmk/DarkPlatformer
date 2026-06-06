package game.entities;

import java.awt.Color;


public class Collectible extends Entity {
    private static final long serialVersionUID = 1L;

    public enum CollectibleType {
        CURSED_COIN(50),
        DARK_CRYSTAL(150),
        SOUL_ORB(300),
        BLOOD_RUNE(500),
        POINT_ORB(100);

        public final int baseScore;
        CollectibleType(int score) { this.baseScore = score; }
    }

    public final int id;              
    public final CollectibleType type;
    public boolean collected = false;

    
    private float originY;
    private float bobTimer;

    private static int nextId = 0;

    public Collectible(float x, float y, CollectibleType type) {
        super(x, y, 18, 18);
        this.id      = nextId++;
        this.type    = type;
        this.originY = y;
    }

    
    public void update(float dt) {
        bobTimer += dt * 2.5f;
        y = originY + (float)(Math.sin(bobTimer) * 5);
    }

    public int getScore() { return type.baseScore; }

    public Color getColor() {
        return switch (type) {
            case CURSED_COIN    -> new Color(200, 180, 30);
            case DARK_CRYSTAL   -> new Color(100, 30, 200);
            case SOUL_ORB       -> new Color(30, 200, 180);
            case BLOOD_RUNE     -> new Color(200, 10, 10);
            case POINT_ORB      -> new Color(140, 220, 255);
        };
    }
}

