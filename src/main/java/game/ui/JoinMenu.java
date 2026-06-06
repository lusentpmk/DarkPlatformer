package game.ui;

import javax.swing.*;
import java.awt.*;
import java.util.function.BiConsumer;


public class JoinMenu extends JFrame {

    public JoinMenu(BiConsumer<String, String> onJoin) {
        setTitle("Dark Realm — Join Game");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBackground(new Color(8, 4, 18));
        root.setBorder(BorderFactory.createEmptyBorder(30, 50, 30, 50));

        
        JLabel title = new JLabel("DARK REALM", SwingConstants.CENTER);
        title.setFont(new Font("Monospaced", Font.BOLD, 30));
        title.setForeground(new Color(180, 30, 30));

        JLabel sub = new JLabel("Join a Game", SwingConstants.CENTER);
        sub.setFont(new Font("Monospaced", Font.PLAIN, 14));
        sub.setForeground(new Color(160, 120, 200));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 6));
        titlePanel.setOpaque(false);
        titlePanel.add(title);
        titlePanel.add(sub);

        
        JPanel form = new JPanel(new GridLayout(4, 1, 0, 12));
        form.setOpaque(false);

        JLabel nameLabel = styledLabel("Username:");
        JTextField nameField = styledField("DarkWalker");

        JLabel ipLabel = styledLabel("Host IP Address:");
        JTextField ipField = styledField("localhost");

        form.add(nameLabel);
        form.add(nameField);
        form.add(ipLabel);
        form.add(ipField);

        
        JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        statusLabel.setForeground(new Color(200, 80, 80));

        
        JButton connectBtn = new JButton("ENTER THE DARK REALM");
        connectBtn.setFont(new Font("Monospaced", Font.BOLD, 16));
        connectBtn.setBackground(new Color(60, 20, 80));
        connectBtn.setForeground(Color.WHITE);
        connectBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(140, 50, 200), 2),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        connectBtn.setFocusPainted(false);
        connectBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        connectBtn.addActionListener(e -> {
            String username = nameField.getText().trim();
            String ip       = ipField.getText().trim();

            if (username.isEmpty()) {
                statusLabel.setText("Please enter a username.");
                return;
            }
            if (ip.isEmpty()) {
                statusLabel.setText("Please enter the host IP.");
                return;
            }
            if (username.length() > 16) {
                statusLabel.setText("Username must be ≤ 16 characters.");
                return;
            }

            statusLabel.setForeground(new Color(80, 200, 80));
            statusLabel.setText("Connecting...");
            connectBtn.setEnabled(false);

            dispose();
            onJoin.accept(username, ip);
        });

        
        JLabel hint = new JLabel("For local testing use 'localhost'  |  Port: 55000",
            SwingConstants.CENTER);
        hint.setFont(new Font("Monospaced", Font.PLAIN, 10));
        hint.setForeground(new Color(80, 70, 110));

        
        JPanel bottom = new JPanel(new GridLayout(3, 1, 0, 8));
        bottom.setOpaque(false);
        bottom.add(statusLabel);
        bottom.add(connectBtn);
        bottom.add(hint);

        root.add(titlePanel, BorderLayout.NORTH);
        root.add(form,       BorderLayout.CENTER);
        root.add(bottom,     BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setMinimumSize(new Dimension(460, 380));
        setLocationRelativeTo(null);
    }

    

    private JLabel styledLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Monospaced", Font.BOLD, 13));
        lbl.setForeground(new Color(180, 150, 220));
        return lbl;
    }

    private JTextField styledField(String placeholder) {
        JTextField field = new JTextField(placeholder);
        field.setFont(new Font("Monospaced", Font.PLAIN, 14));
        field.setBackground(new Color(20, 12, 35));
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(80, 40, 120), 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        field.selectAll();
        return field;
    }
}

