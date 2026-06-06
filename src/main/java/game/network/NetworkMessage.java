package game.network;

import java.io.Serializable;


public class NetworkMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    
    
    public static final String JOIN_REQUEST    = "JOIN_REQUEST";    
    public static final String INPUT           = "INPUT";           
    public static final String READY           = "READY";           

    
    public static final String JOIN_ACCEPT     = "JOIN_ACCEPT";     
    public static final String JOIN_REJECT     = "JOIN_REJECT";     
    public static final String GAME_STATE      = "GAME_STATE";      
    public static final String GAME_START      = "GAME_START";      
    public static final String GAME_OVER       = "GAME_OVER";       
    public static final String PLAYER_JOINED   = "PLAYER_JOINED";   
    public static final String WAITING_LOBBY   = "WAITING_LOBBY";   
    public static final String PING            = "PING";            

    
    private final String type;
    private final Object payload;
    private final long timestamp;

    public NetworkMessage(String type, Object payload) {
        this.type      = type;
        this.payload   = payload;
        this.timestamp = System.currentTimeMillis();
    }

    public String getType()    { return type; }
    public Object getPayload() { return payload; }
    public long getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "NetworkMessage{type='" + type + "', payload=" + payload + "}";
    }
}

