package game.network;

import java.io.Serializable;


public class InputState implements Serializable {
    private static final long serialVersionUID = 1L;

    public boolean left;
    public boolean right;
    public boolean jump;
    public int     playerId; 

    public InputState() {}

    public InputState(int playerId, boolean left, boolean right, boolean jump) {
        this.playerId = playerId;
        this.left     = left;
        this.right    = right;
        this.jump     = jump;
    }

    @Override
    public String toString() {
        return "Input{pid=" + playerId + " L=" + left + " R=" + right + " J=" + jump + "}";
    }
}

