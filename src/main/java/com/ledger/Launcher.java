package com.ledger;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

public class Launcher extends JFrame {
    private JButton startButton;
    private JButton stopButton;
    private JLabel statusLabel;
    private Process springBootProcess;
    private Timer statusTimer;
    private String jarPath;
    private static final int PORT = 8080;
    private static final String APP_URL = "http://localhost:" + PORT;

    public Launcher() {
        initializeGUI();
        findJarPath();
        startStatusMonitoring();
    }

    private void initializeGUI() {
        setTitle("Ledger App Launcher");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 200);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        mainPanel.setBackground(Color.WHITE);

        // Status label
        statusLabel = new JLabel("Status: Stopped", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setForeground(Color.RED);
        mainPanel.add(statusLabel, BorderLayout.NORTH);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(Color.WHITE);

        // Start button (Green)
        startButton = new JButton("START");
        startButton.setBackground(new Color(76, 175, 80)); // Green
        startButton.setForeground(Color.WHITE);
        startButton.setFont(new Font("Arial", Font.BOLD, 16));
        startButton.setPreferredSize(new Dimension(120, 50));
        startButton.setFocusPainted(false);
        startButton.setBorderPainted(false);
        startButton.addActionListener(new StartButtonListener());
        buttonPanel.add(startButton);

        // Stop button (Red)
        stopButton = new JButton("STOP");
        stopButton.setBackground(new Color(244, 67, 54)); // Red
        stopButton.setForeground(Color.WHITE);
        stopButton.setFont(new Font("Arial", Font.BOLD, 16));
        stopButton.setPreferredSize(new Dimension(120, 50));
        stopButton.setFocusPainted(false);
        stopButton.setBorderPainted(false);
        stopButton.setEnabled(false);
        stopButton.addActionListener(new StopButtonListener());
        buttonPanel.add(stopButton);

        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        // Info label
        JLabel infoLabel = new JLabel("Application runs on: http://localhost:" + PORT, JLabel.CENTER);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        infoLabel.setForeground(Color.GRAY);
        mainPanel.add(infoLabel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void findJarPath() {
        // Try to find the JAR file in common locations
        String[] possiblePaths = {
            "target/ledger-app-0.0.1-SNAPSHOT.jar",
            "ledger-app-0.0.1-SNAPSHOT.jar",
            System.getProperty("user.dir") + File.separator + "target" + File.separator + "ledger-app-0.0.1-SNAPSHOT.jar",
            System.getProperty("user.dir") + File.separator + "ledger-app-0.0.1-SNAPSHOT.jar"
        };

        for (String path : possiblePaths) {
            File jarFile = new File(path);
            if (jarFile.exists()) {
                jarPath = jarFile.getAbsolutePath();
                return;
            }
        }

        // If not found, show file chooser
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Ledger App JAR file");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            @Override
            public boolean accept(File f) {
                return f.isDirectory() || f.getName().toLowerCase().endsWith(".jar");
            }

            @Override
            public String getDescription() {
                return "JAR files (*.jar)";
            }
        });

        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            jarPath = fileChooser.getSelectedFile().getAbsolutePath();
        } else {
            JOptionPane.showMessageDialog(this,
                "JAR file not found. Please build the project first using: mvn clean package",
                "JAR Not Found",
                JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void startStatusMonitoring() {
        statusTimer = new Timer(2000, e -> checkApplicationStatus());
        statusTimer.start();
    }

    private void checkApplicationStatus() {
        boolean isRunning = isApplicationRunning();
        
        SwingUtilities.invokeLater(() -> {
            if (isRunning) {
                statusLabel.setText("Status: Running");
                statusLabel.setForeground(new Color(76, 175, 80)); // Green
                startButton.setEnabled(false);
                stopButton.setEnabled(true);
            } else {
                statusLabel.setText("Status: Stopped");
                statusLabel.setForeground(Color.RED);
                startButton.setEnabled(true);
                stopButton.setEnabled(false);
                
                // Clean up process reference if it's dead
                if (springBootProcess != null && !springBootProcess.isAlive()) {
                    springBootProcess = null;
                }
            }
        });
    }

    private boolean isApplicationRunning() {
        try {
            URL url = new URL(APP_URL);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(1000);
            connection.setReadTimeout(1000);
            int responseCode = connection.getResponseCode();
            connection.disconnect();
            return responseCode == 200 || responseCode == 302 || responseCode == 401;
        } catch (Exception e) {
            return false;
        }
    }

    private class StartButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (jarPath == null || !new File(jarPath).exists()) {
                JOptionPane.showMessageDialog(Launcher.this,
                    "JAR file not found. Please select the JAR file.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                findJarPath();
                return;
            }

            try {
                // Get Java executable path
                String javaHome = System.getProperty("java.home");
                String javaExecutable = javaHome + File.separator + "bin" + File.separator + "java";
                
                // On Windows, use java.exe
                if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                    javaExecutable += ".exe";
                }

                // Build command
                ProcessBuilder processBuilder = new ProcessBuilder(
                    javaExecutable,
                    "-jar",
                    jarPath
                );

                // Set working directory to JAR's directory
                File jarFile = new File(jarPath);
                processBuilder.directory(jarFile.getParentFile());

                // Redirect output to files or null (background)
                processBuilder.redirectOutput(new File(jarFile.getParent(), "app.log"));
                processBuilder.redirectError(new File(jarFile.getParent(), "app-error.log"));

                // Start the process
                springBootProcess = processBuilder.start();

                statusLabel.setText("Status: Starting...");
                statusLabel.setForeground(Color.ORANGE);

                JOptionPane.showMessageDialog(Launcher.this,
                    "Application is starting in the background.\n" +
                    "Check status in a few seconds.",
                    "Starting",
                    JOptionPane.INFORMATION_MESSAGE);

            } catch (IOException ex) {
                JOptionPane.showMessageDialog(Launcher.this,
                    "Failed to start application: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    private class StopButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (springBootProcess != null && springBootProcess.isAlive()) {
                int confirm = JOptionPane.showConfirmDialog(
                    Launcher.this,
                    "Are you sure you want to stop the application?",
                    "Confirm Stop",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        // Destroy the process
                        springBootProcess.destroy();
                        
                        // Wait a bit, then force kill if still alive
                        try {
                            Thread.sleep(2000);
                            if (springBootProcess.isAlive()) {
                                springBootProcess.destroyForcibly();
                            }
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }

                        springBootProcess = null;
                        statusLabel.setText("Status: Stopping...");
                        statusLabel.setForeground(Color.ORANGE);

                        JOptionPane.showMessageDialog(Launcher.this,
                            "Application is being stopped.",
                            "Stopping",
                            JOptionPane.INFORMATION_MESSAGE);

                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(Launcher.this,
                            "Error stopping application: " + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                // Try to kill any Java process running the JAR
                try {
                    String os = System.getProperty("os.name").toLowerCase();
                    if (os.contains("windows")) {
                        Runtime.getRuntime().exec("taskkill /F /IM java.exe /FI \"WINDOWTITLE eq *ledger-app*\"");
                    } else {
                        Runtime.getRuntime().exec("pkill -f ledger-app");
                    }
                } catch (IOException ex) {
                    // Ignore
                }
            }
        }
    }

    public static void main(String[] args) {
        // Set look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            new Launcher().setVisible(true);
        });
    }
}

