package game.ui;

import game.core.Difficulty;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;


public class DifficultyMenu extends JFrame {

    private Difficulty chosen = null;

    public DifficultyMenu(Consumer<Difficulty> onStart) {
        setTitle("Dark Realm — Select Difficulty");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBackground(new Color(8, 4, 18));
        root.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        
        JLabel title = new JLabel("DARK REALM", SwingConstants.CENTER);
        title.setFont(new Font("Monospaced", Font.BOLD, 32));
        title.setForeground(new Color(180, 30, 30));

        JLabel sub = new JLabel("Choose Difficulty", SwingConstants.CENTER);
        sub.setFont(new Font("Monospaced", Font.PLAIN, 16));
        sub.setForeground(new Color(160, 120, 200));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 6));
        titlePanel.setOpaque(false);
        titlePanel.add(title);
        titlePanel.add(sub);

        
        JPanel btnPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        btnPanel.setOpaque(false);

        JButton easyBtn     = makeDiffButton("EASY",
            "Fewer enemies · More platforms\nMore health · Slower scaling",
            new Color(30, 120, 30));

        JButton hardcoreBtn = makeDiffButton("HARDCORE",
            "Fast enemies · Deadly pits\nOne life · Brutal scaling",
            new Color(140, 20, 20));

        easyBtn.addActionListener(e -> {
            chosen = Difficulty.easy();
            markSelected(easyBtn, hardcoreBtn);
        });
        hardcoreBtn.addActionListener(e -> {
            chosen = Difficulty.hardcore();
            markSelected(hardcoreBtn, easyBtn);
        });

        btnPanel.add(easyBtn);
        btnPanel.add(hardcoreBtn);

        
        JLabel info = new JLabel("Server will start on port 55000  |  Other players use PlayerClient",
            SwingConstants.CENTER);
        info.setFont(new Font("Monospaced", Font.PLAIN, 11));
        info.setForeground(new Color(100, 90, 130));

        
        JButton startBtn = new JButton("START GAME");
        startBtn.setFont(new Font("Monospaced", Font.BOLD, 18));
        startBtn.setBackground(new Color(60, 20, 80));
        startBtn.setForeground(Color.WHITE);
        startBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(140, 50, 200), 2),
            BorderFactory.createEmptyBorder(10, 40, 10, 40)
        ));
        startBtn.setFocusPainted(false);
        startBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        startBtn.addActionListener(e -> {
            if (chosen == null) {
                JOptionPane.showMessageDialog(this,
                    "Please select a difficulty first.", "No difficulty selected",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            dispose();
            onStart.accept(chosen);
        });

        
        root.add(titlePanel, BorderLayout.NORTH);
        root.add(btnPanel,   BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(3, 1, 0, 8));
        bottom.setOpaque(false);
        bottom.add(info);
        bottom.add(new JLabel()); 
        bottom.add(startBtn);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private JButton makeDiffButton(String title, String desc, Color accent) {
        JButton btn = new JButton("<html><b>" + title + "</b><br><br><small>"
            + desc.replace("\n", "<br>") + "</small></html>");
        btn.setFont(new Font("Monospaced", Font.PLAIN, 13));
        btn.setBackground(new Color(20, 10, 35));
        btn.setForeground(Color.WHITE);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent.darker(), 2),
            BorderFactory.createEmptyBorder(16, 24, 16, 24)
        ));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void markSelected(JButton selected, JButton other) {
        selected.setBackground(new Color(50, 25, 80));
        selected.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 100, 255), 3),
            BorderFactory.createEmptyBorder(16, 24, 16, 24)
        ));
        other.setBackground(new Color(20, 10, 35));
    }
}

