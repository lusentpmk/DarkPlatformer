package game;

import game.core.GamePanel;
import game.input.InputHandler;
import game.network.GameClient;
import game.network.GameServer;
import game.ui.JoinMenu;
import game.ui.LobbyPanel;
import java.awt.*;
import java.io.IOException;
import java.util.logging.Logger;
import javax.swing.*;

public class PlayerClient {

    private static final Logger LOG = Logger.getLogger(PlayerClient.class.getName());
    private static final int    PORT = GameServer.DEFAULT_PORT;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JoinMenu menu = new JoinMenu(PlayerClient::launchPlayer);
            menu.setVisible(true);
        });
    }



    private static void launchPlayer(String username, String hostIP) {
        LOG.info("Player '" + username + "' connecting to " + hostIP + ":" + PORT);

        GameClient client = new GameClient(hostIP, PORT, username);


        JFrame window = new JFrame("Dark Realm — " + username);
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        LobbyPanel lobby = new LobbyPanel(username);



        client.setOnStatusMessage(msg -> {
            lobby.setStatus(msg);
            if (msg.contains("player(s) connected")) {
                try {
                    int count = Integer.parseInt(msg.replaceAll("[^0-9]", "").substring(0, 1));
                    lobby.setPlayerCount(count);
                } catch (Exception ignored) {}
            }
        });

        InputHandler inputHandler = new InputHandler(client);

        client.setOnGameStart(diffName -> SwingUtilities.invokeLater(() -> {
            GamePanel gamePanel = new GamePanel(client, inputHandler);
            window.setContentPane(gamePanel);
            window.pack();
            window.revalidate();
            gamePanel.requestFocusInWindow();
            SwingUtilities.invokeLater(gamePanel::requestFocusInWindow);
            inputHandler.startSending();
        }));

        client.setOnDisconnect(() -> SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(window,
                "Connection to server lost.", "Disconnected", JOptionPane.WARNING_MESSAGE)));


        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        topBar.setBackground(new Color(14, 8, 28));
        topBar.add(new JLabel("<html><font color='#8855CC' face='Monospaced' size='2'>"
            + "  Connecting to " + hostIP + ":" + PORT + "</font></html>"));

        JPanel root = new JPanel(new BorderLayout());
        root.add(topBar, BorderLayout.NORTH);
        root.add(lobby,  BorderLayout.CENTER);

        window.setContentPane(root);
        window.setResizable(false);
        window.setMinimumSize(new Dimension(GamePanel.WIDTH, GamePanel.HEIGHT + 40));
        window.setSize(GamePanel.WIDTH, GamePanel.HEIGHT + 40);
        window.setLocationRelativeTo(null);
        window.setVisible(true);


        new Thread(() -> {
            try {
                client.connect();
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(window,
                        "Could not connect to " + hostIP + ":" + PORT + "\n" + ex.getMessage(),
                        "Connection Failed", JOptionPane.ERROR_MESSAGE);
                    window.dispose();

                    new JoinMenu(PlayerClient::launchPlayer).setVisible(true);
                });
            }
        }, "PlayerClientConnect").start();
    }
}
