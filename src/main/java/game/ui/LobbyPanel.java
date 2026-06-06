package game.ui;

import javax.swing.*;
import java.awt.*;


public class LobbyPanel extends JPanel {

    private final JLabel statusLabel;
    private final JLabel playersLabel;
    private final JLabel hintLabel;

    public LobbyPanel(String username) {
        setBackground(new Color(8, 4, 18));
        setLayout(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.insets = new Insets(10, 0, 10, 0);
        c.anchor = GridBagConstraints.CENTER;

        JLabel title = new JLabel("DARK REALM");
        title.setFont(new Font("Monospaced", Font.BOLD, 36));
        title.setForeground(new Color(180, 30, 30));
        add(title, c);

        c.gridy++;
        JLabel welcome = new JLabel("Welcome, " + username);
        welcome.setFont(new Font("Monospaced", Font.PLAIN, 16));
        welcome.setForeground(new Color(160, 120, 200));
        add(welcome, c);

        c.gridy++;
        playersLabel = new JLabel("Players connected: 1 / 4");
        playersLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        playersLabel.setForeground(new Color(80, 200, 80));
        add(playersLabel, c);

        c.gridy++;
        statusLabel = new JLabel("Waiting for host to start...");
        statusLabel.setFont(new Font("Monospaced", Font.PLAIN, 13));
        statusLabel.setForeground(new Color(200, 180, 100));
        add(statusLabel, c);

        c.gridy++;
        hintLabel = new JLabel(" ");
        hintLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        hintLabel.setForeground(new Color(80, 70, 110));
        add(hintLabel, c);

        c.gridy++;
        JLabel controls = new JLabel("Controls:  A/D or ←/→ to move  |  W / Space / ↑ to jump");
        controls.setFont(new Font("Monospaced", Font.PLAIN, 12));
        controls.setForeground(new Color(120, 100, 160));
        add(controls, c);
    }

    
    public void setStatus(String text) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(text));
    }

    
    public void setPlayerCount(int count) {
        SwingUtilities.invokeLater(() ->
            playersLabel.setText("Players connected: " + count + " / 4"));
    }

    public void setHint(String text) {
        SwingUtilities.invokeLater(() -> hintLabel.setText(text));
    }
}

