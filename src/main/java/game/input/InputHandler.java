package game.input;

import game.network.GameClient;
import game.network.InputState;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class InputHandler extends KeyAdapter {

    private boolean left  = false;
    private boolean right = false;
    private boolean jump  = false;

    private final GameClient client;
    private ScheduledExecutorService sender;

    public InputHandler(GameClient client) {
        this.client = client;
    }

    
    public void startSending() {
        sender = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "InputSender");
            t.setDaemon(true);
            return t;
        });
        
        
        sender.scheduleAtFixedRate(() -> {
            if (client.isConnected()) {
                InputState state = new InputState(
                    client.getAssignedPlayerId(), left, right, jump
                );
                client.sendInput(state);
            }
        }, 0, 8, TimeUnit.MILLISECONDS);
    }

    public void stopSending() {
        if (sender != null) sender.shutdownNow();
    }

    

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT  -> left  = true;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> right = true;
            case KeyEvent.VK_W, KeyEvent.VK_SPACE, KeyEvent.VK_UP -> jump = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT  -> left  = false;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> right = false;
            case KeyEvent.VK_W, KeyEvent.VK_SPACE, KeyEvent.VK_UP -> jump = false;
        }
    }
}

