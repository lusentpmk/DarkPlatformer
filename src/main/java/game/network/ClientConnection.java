package game.network;

import java.io.*;
import java.net.Socket;
import java.util.function.BiConsumer;
import java.util.logging.Logger;


public class ClientConnection {
    private static final Logger LOG = Logger.getLogger(ClientConnection.class.getName());

    private final Socket                            socket;
    private final ObjectOutputStream               out;
    private final ObjectInputStream                in;
    private final int                              clientIndex; 
    private final BiConsumer<Integer, NetworkMessage> onMessage; 

    private volatile boolean running = true;
    private int assignedPlayerId = -1; 
    private String username      = "Unknown";

    public ClientConnection(Socket socket, int clientIndex,
                            BiConsumer<Integer, NetworkMessage> onMessage) throws IOException {
        this.socket      = socket;
        this.clientIndex = clientIndex;
        this.onMessage   = onMessage;

        
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        this.in  = new ObjectInputStream(socket.getInputStream());
    }

    
    public void startReading() {
        Thread reader = new Thread(() -> {
            try {
                while (running) {
                    Object obj = in.readObject();
                    if (obj instanceof NetworkMessage msg) {
                        onMessage.accept(clientIndex, msg);
                    }
                }
            } catch (EOFException | java.net.SocketException e) {
                
                LOG.info("Client " + clientIndex + " (" + username + ") disconnected.");
            } catch (Exception e) {
                if (running) LOG.warning("Read error on client " + clientIndex + ": " + e.getMessage());
            } finally {
                close();
            }
        }, "ClientReader-" + clientIndex);
        reader.setDaemon(true);
        reader.start();
    }

    
    public synchronized void send(NetworkMessage msg) {
        if (!running) return;
        try {
            out.writeObject(msg);
            out.flush();
            
            
            out.reset();
        } catch (IOException e) {
            LOG.warning("Failed to send to client " + clientIndex + ": " + e.getMessage());
            close();
        }
    }

    public void close() {
        running = false;
        try { socket.close(); } catch (IOException ignored) {}
    }

    
    public int    getClientIndex()         { return clientIndex; }
    public int    getAssignedPlayerId()    { return assignedPlayerId; }
    public void   setAssignedPlayerId(int id) { this.assignedPlayerId = id; }
    public String getUsername()            { return username; }
    public void   setUsername(String name) { this.username = name; }
    public boolean isConnected()           { return running && !socket.isClosed(); }
}

