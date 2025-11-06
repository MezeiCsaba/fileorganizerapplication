package gui;

import javax.swing.*;
import service.FileOrganizerService;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;

public class MainFrame extends JFrame {
    private JTextArea logArea;
    private JProgressBar progressBar;
    private JLabel statusLabel;
    private File sourceDir;
    private File targetDir;
    private final FileOrganizerService service = new FileOrganizerService(this::log);

    public MainFrame() {
        setTitle("File Organizer");
        setSize(650, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // --- GOMBOK ---
        JPanel buttonPanel = new JPanel();
        JButton srcButton = new JButton("Forrás mappa kiválasztása");
        JButton destButton = new JButton("Cél mappa kiválasztása");
        JButton startButton = new JButton("Másolás indítása");

        srcButton.addActionListener(this::chooseSourceDir);
        destButton.addActionListener(this::chooseTargetDir);
        startButton.addActionListener(e -> startCopy());

        buttonPanel.add(srcButton);
        buttonPanel.add(destButton);
        buttonPanel.add(startButton);

        // --- NAPLÓ ABLAK ---
        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);

        // --- FOLYAMATJELZŐ ---
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setValue(0);

        statusLabel = new JLabel("Várakozás...");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(progressBar, BorderLayout.CENTER);
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);

        add(buttonPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void chooseSourceDir(ActionEvent e) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            sourceDir = chooser.getSelectedFile();
            log("Forrás mappa: " + sourceDir.getAbsolutePath());
        }
    }

    private void chooseTargetDir(ActionEvent e) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            targetDir = chooser.getSelectedFile();
            log("Cél mappa: " + targetDir.getAbsolutePath());
        }
    }

    private void startCopy() {
        if (sourceDir == null || targetDir == null) {
            log("⚠ Kérlek, válassz ki mindkét mappát!");
            return;
        }
        //logArea.setText("");
        progressBar.setValue(0);
        statusLabel.setText("Másolás folyamatban...");
        log("Másolás indítása...");
        new Thread(() -> service.copyFiles(sourceDir, targetDir)).start();
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            if (message.startsWith("PROGRESS:")) {
                // PROGRESS:percent,total,current
                String[] parts = message.substring("PROGRESS:".length()).trim().split(",");
                try {
                    int percent = Integer.parseInt(parts[0].trim());
                    int current = Integer.parseInt(parts[1].trim());
                    int total = Integer.parseInt(parts[2].trim());
                    progressBar.setValue(percent);
                    statusLabel.setText(String.format("Feldolgozva: %d / %d fájl", current, total));
                    return;
                } catch (Exception ignored) {}
            }

            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
}
