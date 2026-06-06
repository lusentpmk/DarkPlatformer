package game.network;

import game.core.GameState;
import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;
import java.util.logging.Logger;

public class GameClient {
    private static final Logger LOG = Logger.getLogger(GameClient.class.getName());

    private final String host;
    private final int    port;
    private final String username;

    private Socket            socket;
    private ObjectOutputStream out;
    private ObjectInputStream  in;

    private volatile boolean connected = false;
    private int assignedPlayerId = -1;

    private Consumer<GameState>  onStateUpdate;   
    private Consumer<String>     onGameStart;    
    private Consumer<GameState>  onGameOver;      
    private Consumer<String>     onStatusMessage; 
    private Runnable             onDisconnect;    

    public GameClient(String host, int port, String username) {
        this.host     = host;
        this.port     = port;
        this.username = username;
    }

    

    public void connect() throws IOException {
        socket = new Socket(host, port);

        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in  = new ObjectInputStream(socket.getInputStream());

        connected = true;
        LOG.info("Connected to " + host + ":" + port + " as " + username);

        send(new NetworkMessage(NetworkMessage.JOIN_REQUEST, username));

        startReaderThread();
    }

    public void disconnect() {
        connected = false;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }

    

    public synchronized void sendInput(InputState input) {
        if (!connected) return;
        input.playerId = assignedPlayerId;
        send(new NetworkMessage(NetworkMessage.INPUT, input));
    }

    private synchronized void send(NetworkMessage msg) {
        if (!connected) return;
        try {
            out.writeObject(msg);
            out.flush();
            out.reset();
        } catch (IOException e) {
            LOG.warning("Send failed: " + e.getMessage());
            handleDisconnect();
        }
    }

    

    private void startReaderThread() {
        Thread reader = new Thread(() -> {
            try {
                while (connected) {
                    Object obj = in.readObject();
                    if (obj instanceof NetworkMessage msg) {
                        handleMessage(msg);
                    }
                }
            } catch (EOFException | java.net.SocketException e) {
                LOG.info("Disconnected from server.");
            } catch (Exception e) {
                if (connected) LOG.warning("Reader error: " + e.getMessage());
            } finally {
                handleDisconnect();
            }
        }, "ClientReader-" + username);
        reader.setDaemon(true);
        reader.start();
    }

    

    private void handleMessage(NetworkMessage msg) {
        switch (msg.getType()) {

            case NetworkMessage.JOIN_ACCEPT -> {
                assignedPlayerId = (Integer) msg.getPayload();
                LOG.info("Joined as player ID " + assignedPlayerId);
                if (onStatusMessage != null)
                    onStatusMessage.accept("Joined as " + username + " (ID " + assignedPlayerId + ")");
            }

            case NetworkMessage.JOIN_REJECT -> {
                String reason = (String) msg.getPayload();
                LOG.warning("Join rejected: " + reason);
                if (onStatusMessage != null) onStatusMessage.accept("Rejected: " + reason);
                disconnect();
            }

            case NetworkMessage.WAITING_LOBBY -> {
                int count = (Integer) msg.getPayload();
                if (onStatusMessage != null)
                    onStatusMessage.accept("Waiting for host to start... (" + count + " player(s) connected)");
            }

            case NetworkMessage.PLAYER_JOINED -> {
                String name = (String) msg.getPayload();
                if (onStatusMessage != null) onStatusMessage.accept(name + " joined the lobby.");
            }

            case NetworkMessage.GAME_START -> {
                String diff = (String) msg.getPayload();
                LOG.info("Game starting! Difficulty: " + diff);
                if (onGameStart != null) onGameStart.accept(diff);
            }

            case NetworkMessage.GAME_STATE -> {
                if (msg.getPayload() instanceof GameState gs) {
                    LOG.info("Received GAME_STATE, matchTime: " + gs.matchTimeMs);
                    if (onStateUpdate != null) onStateUpdate.accept(gs);
                } else {
                    LOG.warning("Received GAME_STATE but payload is not GameState: " + msg.getPayload());
                }
            }

            case NetworkMessage.GAME_OVER -> {
                if (msg.getPayload() instanceof GameState gs) {
                    if (onGameOver != null) onGameOver.accept(gs);
                }
            }

            case NetworkMessage.PING -> {
                send(new NetworkMessage(NetworkMessage.PING, null));
            }
        }
    }

    private void handleDisconnect() {
        connected = false;
        if (onDisconnect != null) onDisconnect.run();
    }

    

    public void setOnStateUpdate(Consumer<GameState> cb)   { this.onStateUpdate   = cb; }
    public void setOnGameStart(Consumer<String> cb)        { this.onGameStart     = cb; }
    public void setOnGameOver(Consumer<GameState> cb)      { this.onGameOver      = cb; }
    public void setOnStatusMessage(Consumer<String> cb)    { this.onStatusMessage = cb; }
    public void setOnDisconnect(Runnable cb)               { this.onDisconnect    = cb; }

    
    public int     getAssignedPlayerId() { return assignedPlayerId; }
    public boolean isConnected()         { return connected; }
    public String  getUsername()         { return username; }
}

