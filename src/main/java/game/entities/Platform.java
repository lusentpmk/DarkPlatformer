package game.entities;

import java.awt.Color;


public class Platform extends Entity {
    private static final long serialVersionUID = 1L;

    public enum PlatformType { NORMAL, DARK_STONE, RUINED, DEADLY_SPIKES }

    public final PlatformType type;
    public final boolean deadly; 

    public Platform(float x, float y, int width, int height, PlatformType type) {
        super(x, y, width, height);
        this.type   = type;
        this.deadly = (type == PlatformType.DEADLY_SPIKES);
    }

    
    public static Platform normal(float x, float y, int width) {
        return new Platform(x, y, width, 20, PlatformType.DARK_STONE);
    }

    
    public static Platform spikes(float x, float y, int width) {
        return new Platform(x, y, width, 16, PlatformType.DEADLY_SPIKES);
    }

    
    public Color getColor() {
        return switch (type) {
            case DARK_STONE    -> new Color(55, 55, 75);
            case RUINED        -> new Color(70, 50, 50);
            case DEADLY_SPIKES -> new Color(180, 20, 20);
            default            -> new Color(60, 60, 80);
        };
    }
}

