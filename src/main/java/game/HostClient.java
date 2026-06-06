package game;

import game.core.Difficulty;
import game.core.GamePanel;
import game.input.InputHandler;
import game.network.GameClient;
import game.network.GameServer;
import game.ui.DifficultyMenu;
import game.ui.LobbyPanel;
import java.awt.*;
import java.io.IOException;
import java.util.logging.Logger;
import javax.swing.*;

public class HostClient {

    private static final Logger LOG = Logger.getLogger(HostClient.class.getName());
    private static final int    PORT = GameServer.DEFAULT_PORT;

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            DifficultyMenu menu = new DifficultyMenu(HostClient::launchHost);
            menu.setVisible(true);
        });
    }



    private static void launchHost(Difficulty difficulty) {
        LOG.info("Host launching with difficulty: " + difficulty);


        GameServer[] serverHolder = new GameServer[1];
        Thread serverThread = new Thread(() -> {
            try {
                serverHolder[0] = new GameServer(PORT, difficulty);
                serverHolder[0].start(); 
            } catch (IOException e) {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(null,
                        "Failed to start server: " + e.getMessage(),
                        "Server Error", JOptionPane.ERROR_MESSAGE));
            }
        }, "GameServer");
        serverThread.setDaemon(true);
        serverThread.start();


        try { Thread.sleep(300); } catch (InterruptedException ignored) {}


        GameClient client = new GameClient("localhost", PORT, promptUsername());


        JFrame window = new JFrame("Dark Realm — HOST");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);


        LobbyPanel lobby = new LobbyPanel(client.getUsername());


        client.setOnStatusMessage(msg -> {
            lobby.setStatus(msg);

            if (msg.contains("player(s) connected")) {
                try {
                    int count = Integer.parseInt(msg.replaceAll("[^0-9]", "").substring(0, 1));
                    lobby.setPlayerCount(count);
                } catch (Exception ignored) {}
            }
        });


        JButton startBtn = new JButton("▶ Start Game");
        startBtn.setFont(new Font("Monospaced", Font.BOLD, 13));
        startBtn.setBackground(new Color(50, 140, 50));
        startBtn.setForeground(Color.WHITE);
        startBtn.setFocusPainted(false);
        startBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(30, 100, 30), 1),
            BorderFactory.createEmptyBorder(6, 16, 6, 16)
        ));

        startBtn.addActionListener(e -> {
            GameServer srv = serverHolder[0];
            if (srv == null) {
                JOptionPane.showMessageDialog(window, "Server not ready yet.", "Wait", JOptionPane.WARNING_MESSAGE);
                return;
            }
            startBtn.setEnabled(false);

            new Thread(() -> srv.startGame(), "StartGameThread").start();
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


        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        topBar.setBackground(new Color(14, 8, 28));
        topBar.add(new JLabel("<html><font color='#8855CC' face='Monospaced' size='2'>  HOST MODE — PORT " + PORT + "</font></html>"));
        topBar.add(startBtn);

        JPanel root = new JPanel(new BorderLayout());
        root.add(topBar,  BorderLayout.NORTH);
        root.add(lobby,   BorderLayout.CENTER);

        window.setContentPane(root);
        window.setResizable(false);
        window.pack();
        window.setMinimumSize(new Dimension(GamePanel.WIDTH, GamePanel.HEIGHT + 40));
        window.setSize(GamePanel.WIDTH, GamePanel.HEIGHT + 40);
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        window.requestFocusInWindow();
        window.requestFocusInWindow();


        new Thread(() -> {
            try {
                client.connect();
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(window,
                        "Could not connect to server: " + ex.getMessage(),
                        "Connection Error", JOptionPane.ERROR_MESSAGE));
            }
        }, "HostClientConnect").start();
    }

    private static String promptUsername() {
        String name = JOptionPane.showInputDialog(null,
            "Enter your username (host):", "Username", JOptionPane.QUESTION_MESSAGE);
        if (name == null || name.trim().isEmpty()) name = "Host";
        return name.trim().substring(0, Math.min(name.trim().length(), 16));
    }
}

