package com.ledger;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.concurrent.atomic.AtomicInteger;

public class Launcher extends JFrame {
    private JButton startButton;
    private JButton stopButton;
    private JLabel statusLabel;
    private JComboBox<String> environmentComboBox;
    private Process springBootProcess;
    private Timer statusTimer;
    private String jarPath;
    private static final int PORT = 8080;
    private static final String APP_URL = "http://localhost:" + PORT;
    private static final String LOGIN_URL = APP_URL + "/login";

    public Launcher() {
        initializeGUI();
        findJarPath();
        startStatusMonitoring();
        // Make window appear on top and visible immediately
        setAlwaysOnTop(true);
        toFront();
        requestFocus();
    }

    private void initializeGUI() {
        setTitle("Ledger App Launcher");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 280);
        setLocationRelativeTo(null);
        setResizable(false);
        setAlwaysOnTop(false); // Don't keep on top permanently, just initially

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        // Top panel with status and environment
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBackground(Color.WHITE);

        // Status label
        statusLabel = new JLabel("Status: Stopped", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(Color.RED);
        topPanel.add(statusLabel, BorderLayout.NORTH);
        
        // Environment selection panel
        JPanel envPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        envPanel.setBackground(Color.WHITE);
        JLabel envLabel = new JLabel("Environment:");
        envLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        envPanel.add(envLabel);
        
        environmentComboBox = new JComboBox<>(new String[]{"TEST", "PROD"});
        environmentComboBox.setFont(new Font("Arial", Font.PLAIN, 12));
        environmentComboBox.setPreferredSize(new Dimension(100, 30));
        environmentComboBox.setSelectedIndex(0); // Default to TEST
        envPanel.add(environmentComboBox);
        
        topPanel.add(envPanel, BorderLayout.SOUTH);
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 15));
        buttonPanel.setBackground(Color.WHITE);

        // Start button (Green Play Button)
        startButton = new JButton("▶ START");
        startButton.setBackground(new Color(76, 175, 80)); // Green
        startButton.setForeground(Color.WHITE);
        startButton.setFont(new Font("Arial", Font.BOLD, 18));
        startButton.setPreferredSize(new Dimension(140, 55));
        startButton.setFocusPainted(false);
        startButton.setBorderPainted(true);
        startButton.setBorder(BorderFactory.createRaisedBevelBorder());
        startButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        startButton.setOpaque(true);
        // Initially enabled and visible
        updateButtonAppearance(startButton, true);
        startButton.addActionListener(new StartButtonListener());
        buttonPanel.add(startButton);

        // Stop button (Red)
        stopButton = new JButton("⏹ STOP");
        stopButton.setBackground(new Color(244, 67, 54)); // Red
        stopButton.setForeground(Color.WHITE);
        stopButton.setFont(new Font("Arial", Font.BOLD, 18));
        stopButton.setPreferredSize(new Dimension(140, 55));
        stopButton.setFocusPainted(false);
        stopButton.setBorderPainted(true);
        stopButton.setBorder(BorderFactory.createRaisedBevelBorder());
        stopButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        stopButton.setOpaque(true);
        // Initially disabled but still visible
        stopButton.setEnabled(false);
        updateButtonAppearance(stopButton, false);
        stopButton.addActionListener(new StopButtonListener());
        buttonPanel.add(stopButton);

        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        // Info label
        JLabel infoLabel = new JLabel("Application runs on: http://localhost:" + PORT, JLabel.CENTER);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        infoLabel.setForeground(Color.GRAY);
        mainPanel.add(infoLabel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void findJarPath() {
        // First, try to find the JAR file in the same directory as this Launcher class
        try {
            // Get the location of the Launcher class
            String launcherPath = Launcher.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath();
            
            // Handle Windows paths with spaces
            if (launcherPath.startsWith("/") && System.getProperty("os.name").toLowerCase().contains("windows")) {
                launcherPath = launcherPath.substring(1);
            }
            
            File launcherFile = new File(launcherPath);
            
            if (launcherFile.isFile() && launcherPath.toLowerCase().endsWith(".jar")) {
                // Launcher is inside a JAR, use that JAR
                jarPath = launcherFile.getAbsolutePath();
                return;
            } else if (launcherFile.isDirectory()) {
                // Launcher is running from class files, look for JAR in the same directory
                File jarFile = new File(launcherFile.getParent(), "ledger-app-0.0.1-SNAPSHOT.jar");
                if (jarFile.exists()) {
                    jarPath = jarFile.getAbsolutePath();
                    return;
                }
            }
        } catch (Exception e) {
            // Continue with fallback methods
        }
        
        // Try to find the JAR file in common locations relative to current directory
        String currentDir = System.getProperty("user.dir");
        String[] possiblePaths = {
            currentDir + File.separator + "ledger-app-0.0.1-SNAPSHOT.jar",
            currentDir + File.separator + "target" + File.separator + "ledger-app-0.0.1-SNAPSHOT.jar",
            "ledger-app-0.0.1-SNAPSHOT.jar",
            "target/ledger-app-0.0.1-SNAPSHOT.jar"
        };

        for (String path : possiblePaths) {
            File jarFile = new File(path);
            if (jarFile.exists() && jarFile.isFile()) {
                jarPath = jarFile.getAbsolutePath();
                return;
            }
        }

        // If not found, show file chooser
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Ledger App JAR file");
        fileChooser.setCurrentDirectory(new File(currentDir));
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
                "JAR file not found. Please select the ledger-app JAR file.",
                "JAR Not Found",
                JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void startStatusMonitoring() {
        statusTimer = new Timer(2000, e -> checkApplicationStatus());
        statusTimer.start();
    }

    private void updateButtonAppearance(JButton button, boolean enabled) {
        if (enabled) {
            button.setEnabled(true);
            if (button == startButton) {
                button.setBackground(new Color(76, 175, 80)); // Green
                button.setForeground(Color.WHITE);
            } else if (button == stopButton) {
                button.setBackground(new Color(244, 67, 54)); // Red
                button.setForeground(Color.WHITE);
            }
        } else {
            button.setEnabled(false);
            // Make disabled buttons visible but grayed out
            button.setBackground(new Color(200, 200, 200)); // Light gray
            button.setForeground(new Color(120, 120, 120)); // Dark gray text
        }
        button.repaint();
    }

    private void checkApplicationStatus() {
        boolean isRunning = isApplicationRunning();
        
        SwingUtilities.invokeLater(() -> {
            if (isRunning) {
                statusLabel.setText("Status: Running");
                statusLabel.setForeground(new Color(76, 175, 80)); // Green
                updateButtonAppearance(startButton, false);
                updateButtonAppearance(stopButton, true);
                environmentComboBox.setEnabled(false); // Disable environment selection when running
            } else {
                statusLabel.setText("Status: Stopped");
                statusLabel.setForeground(Color.RED);
                updateButtonAppearance(startButton, true);
                updateButtonAppearance(stopButton, false);
                environmentComboBox.setEnabled(true); // Enable environment selection when stopped
                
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

    private void openLoginPage() {
        try {
            // Use Desktop API to open browser (cross-platform)
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(LOGIN_URL));
            } else {
                // Fallback for systems that don't support Desktop API
                String os = System.getProperty("os.name").toLowerCase();
                Runtime runtime = Runtime.getRuntime();
                
                if (os.contains("windows")) {
                    runtime.exec("rundll32 url.dll,FileProtocolHandler " + LOGIN_URL);
                } else if (os.contains("mac")) {
                    runtime.exec("open " + LOGIN_URL);
                } else if (os.contains("nix") || os.contains("nux")) {
                    // Linux
                    String[] browsers = {"xdg-open", "gnome-open", "kde-open", "x-www-browser", "firefox", "chrome", "chromium"};
                    boolean opened = false;
                    for (String browser : browsers) {
                        try {
                            runtime.exec(new String[] {browser, LOGIN_URL});
                            opened = true;
                            break;
                        } catch (Exception e) {
                            // Try next browser
                        }
                    }
                    if (!opened) {
                        throw new IOException("No suitable browser found");
                    }
                } else {
                    throw new IOException("Unsupported operating system");
                }
            }
        } catch (Exception e) {
            // If browser opening fails, show the URL in a message
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(Launcher.this,
                    "Application started successfully!\n" +
                    "Please open your browser and navigate to:\n" +
                    LOGIN_URL,
                    "Started",
                    JOptionPane.INFORMATION_MESSAGE);
            });
        }
    }

    private void killProcessTree(long pid) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("windows")) {
                // Windows: Kill process tree
                Runtime.getRuntime().exec("taskkill /F /T /PID " + pid);
            } else {
                // Unix/Linux/Mac: Kill process and its children
                // First try to kill children
                ProcessBuilder pb = new ProcessBuilder("pgrep", "-P", String.valueOf(pid));
                Process p = pb.start();
                java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(p.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    try {
                        long childPid = Long.parseLong(line.trim());
                        killProcessTree(childPid); // Recursive kill
                    } catch (NumberFormatException ex) {
                        // Ignore
                    }
                }
                reader.close();
                p.waitFor();
                
                // Then kill the parent
                Runtime.getRuntime().exec("kill -9 " + pid);
            }
        } catch (Exception ex) {
            // Ignore errors - process might already be dead
        }
    }

    private boolean killApplicationProcesses() {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            
            if (os.contains("windows")) {
                // Windows: Find and kill processes
                Process findProcess = Runtime.getRuntime().exec(
                    "wmic process where \"commandline like '%ledger-app%'\" get processid"
                );
                findProcess.waitFor();
                Runtime.getRuntime().exec("taskkill /F /FI \"WINDOWTITLE eq *ledger-app*\"");
                return true;
            } else {
                // Unix/Linux/Mac: Find processes by multiple patterns
                boolean killed = false;
                
                // Try multiple patterns to find the process
                String[] patterns = {
                    "ledger-app.*jar",
                    "LedgerAppApplication",
                    "com.ledger.LedgerAppApplication"
                };
                
                for (String pattern : patterns) {
                    try {
                        // Use pgrep to find PIDs
                        ProcessBuilder pb = new ProcessBuilder("pgrep", "-f", pattern);
                        Process p = pb.start();
                        java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(p.getInputStream()));
                        String line;
                        boolean found = false;
                        while ((line = reader.readLine()) != null) {
                            try {
                                long pid = Long.parseLong(line.trim());
                                killProcessTree(pid);
                                found = true;
                                killed = true;
                            } catch (NumberFormatException e) {
                                // Ignore
                            }
                        }
                        reader.close();
                        p.waitFor();
                        
                        if (found) {
                            Thread.sleep(1000);
                        }
                    } catch (Exception e) {
                        // Continue to next pattern
                    }
                }
                
                // Also try pkill as fallback
                if (!killed) {
                    for (String pattern : patterns) {
                        try {
                            Runtime.getRuntime().exec("pkill -9 -f " + pattern);
                            Thread.sleep(1000);
                            killed = true;
                        } catch (Exception e) {
                            // Continue
                        }
                    }
                }
                
                return killed;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private class StartButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            // Check if already running
            if (isApplicationRunning()) {
                JOptionPane.showMessageDialog(Launcher.this,
                    "Application is already running!",
                    "Already Running",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (jarPath == null || !new File(jarPath).exists()) {
                JOptionPane.showMessageDialog(Launcher.this,
                    "JAR file not found. Please select the JAR file.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                findJarPath();
                return;
            }

            // Disable start button immediately
            updateButtonAppearance(startButton, false);
            updateButtonAppearance(stopButton, false);
            environmentComboBox.setEnabled(false); // Disable environment selection during startup
            statusLabel.setText("Status: Starting...");
            statusLabel.setForeground(Color.ORANGE);

            // Start in a separate thread to avoid blocking UI
            new Thread(() -> {
                try {
                    // Get selected environment
                    String selectedEnv = (String) environmentComboBox.getSelectedItem();
                    
                // Get Java executable path
                String javaHome = System.getProperty("java.home");
                String javaExecutable = javaHome + File.separator + "bin" + File.separator + "java";
                
                // On Windows, use java.exe
                if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                    javaExecutable += ".exe";
                }

                    // Build command with environment-specific properties
                    java.util.List<String> command = new java.util.ArrayList<>();
                    command.add(javaExecutable);
                    
                    // Get current directory for log path
                    String currentDir = System.getProperty("user.dir");
                    String envLower = selectedEnv.toLowerCase();
                    String logPath = currentDir + File.separator + "logs" + File.separator + envLower + File.separator + "ledger-app.log";
                    
                    // Ensure environment-specific log directory exists
                    File envLogDir = new File(currentDir + File.separator + "logs" + File.separator + envLower);
                    if (!envLogDir.exists()) {
                        envLogDir.mkdirs();
                    }
                    
                    // Add environment-specific properties
                    if ("TEST".equals(selectedEnv)) {
                        command.add("-Dspring.datasource.password=root");
                        command.add("-Dspring.datasource.url=jdbc:mysql://localhost:3306/ledger_db1_test?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
                        command.add("-Dlogging.file.name=" + logPath);
                    } else if ("PROD".equals(selectedEnv)) {
                        command.add("-Dspring.datasource.url=jdbc:mysql://localhost:3306/ledger_db1_prod?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
                        // PROD uses default password from application.properties (ledgerapp)
                        command.add("-Dlogging.file.name=" + logPath);
                        command.add("-Dspring.datasource.password=root");
                    }
                    
                    command.add("-jar");
                    command.add(jarPath);

                // Build command
                    ProcessBuilder processBuilder = new ProcessBuilder(command);

                // Set working directory to JAR's directory
                File jarFile = new File(jarPath);
                processBuilder.directory(jarFile.getParentFile());

                    // Redirect output to files
                    File logDir = new File(jarFile.getParent(), "logs");
                    if (!logDir.exists()) {
                        logDir.mkdirs();
                    }
                    processBuilder.redirectOutput(new File(logDir, "app.log"));
                    processBuilder.redirectError(new File(logDir, "app-error.log"));

                // Start the process
                springBootProcess = processBuilder.start();

                    // Wait for application to start (polling)
                    AtomicInteger attempts = new AtomicInteger(0);
                    int maxAttempts = 30; // Wait up to 60 seconds
                    while (attempts.get() < maxAttempts && !isApplicationRunning()) {
                        Thread.sleep(2000);
                        int currentAttempt = attempts.incrementAndGet();
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("Status: Starting... (" + currentAttempt + "/" + maxAttempts + ")");
                        });
                    }

                    SwingUtilities.invokeLater(() -> {
                        if (isApplicationRunning()) {
                            statusLabel.setText("Status: Running");
                            statusLabel.setForeground(new Color(76, 175, 80));
                            updateButtonAppearance(startButton, false);
                            updateButtonAppearance(stopButton, true);
                            
                            // Open login page in browser
                            openLoginPage();

                JOptionPane.showMessageDialog(Launcher.this,
                                "Application started successfully!\n" +
                                "Login page opened in your browser.",
                                "Started",
                    JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            statusLabel.setText("Status: Failed to Start");
                            statusLabel.setForeground(Color.RED);
                            updateButtonAppearance(startButton, true);
                            updateButtonAppearance(stopButton, false);
                            environmentComboBox.setEnabled(true); // Re-enable environment selection on failure
                            JOptionPane.showMessageDialog(Launcher.this,
                                "Application failed to start.\n" +
                                "Check logs for details.",
                                "Start Failed",
                                JOptionPane.ERROR_MESSAGE);
                            if (springBootProcess != null) {
                                springBootProcess.destroyForcibly();
                                springBootProcess = null;
                            }
                        }
                    });

                } catch (IOException | InterruptedException ex) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Status: Error");
                        statusLabel.setForeground(Color.RED);
                        updateButtonAppearance(startButton, true);
                        updateButtonAppearance(stopButton, false);
                        environmentComboBox.setEnabled(true); // Re-enable environment selection on error
                JOptionPane.showMessageDialog(Launcher.this,
                    "Failed to start application: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                        if (springBootProcess != null) {
                            springBootProcess.destroyForcibly();
                            springBootProcess = null;
                        }
                    });
                    if (ex instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
            }
                }
            }).start();
        }
    }

    private class StopButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
                int confirm = JOptionPane.showConfirmDialog(
                    Launcher.this,
                    "Are you sure you want to stop the application?",
                    "Confirm Stop",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }

            // Disable buttons immediately
            updateButtonAppearance(startButton, false);
            updateButtonAppearance(stopButton, false);
            statusLabel.setText("Status: Stopping...");
            statusLabel.setForeground(Color.ORANGE);

            // Stop in a separate thread
            new Thread(() -> {
                try {
                    boolean stopped = false;

                    // First, try to stop via process reference
                    if (springBootProcess != null && springBootProcess.isAlive()) {
                        // Get the process ID before destroying
                        long pid = springBootProcess.pid();
                        springBootProcess.destroy();
                        
                        // Wait for graceful shutdown
                        for (int i = 0; i < 5; i++) {
                            Thread.sleep(1000);
                            if (!springBootProcess.isAlive()) {
                                stopped = true;
                                break;
                            }
                        }

                        // Force kill if still alive
                        if (springBootProcess.isAlive()) {
                            springBootProcess.destroyForcibly();
                            Thread.sleep(2000);
                            // Verify it's actually dead
                            if (!springBootProcess.isAlive()) {
                                stopped = true;
                            }
                        }
                        
                        // Also kill the process tree on macOS/Linux if still not stopped
                        if (!stopped) {
                            killProcessTree(pid);
                            Thread.sleep(2000);
                            // Check if process is dead now
                            try {
                                if (!springBootProcess.isAlive()) {
                                    stopped = true;
                            }
                            } catch (Exception ex2) {
                                // Process is likely dead if we get an exception
                                stopped = true;
                            }
                        }

                        springBootProcess = null;
                    } else if (springBootProcess != null) {
                        // Process reference exists but is not alive
                        springBootProcess = null;
                        stopped = true;
                    }

                    // If process reference didn't work or wasn't available, try to find and kill by JAR name or class name
                    if (!stopped) {
                        stopped = killApplicationProcesses();
                    }

                    // Wait a bit and verify it's stopped
                    Thread.sleep(3000);
                    final boolean isStopped = !isApplicationRunning();

                    SwingUtilities.invokeLater(() -> {
                        if (isStopped) {
                            statusLabel.setText("Status: Stopped");
                            statusLabel.setForeground(Color.RED);
                            updateButtonAppearance(startButton, true);
                            updateButtonAppearance(stopButton, false);
                        JOptionPane.showMessageDialog(Launcher.this,
                                "Application stopped successfully.",
                                "Stopped",
                            JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            statusLabel.setText("Status: Stop Failed");
                            statusLabel.setForeground(Color.RED);
                            updateButtonAppearance(startButton, false);
                            updateButtonAppearance(stopButton, true);
                            JOptionPane.showMessageDialog(Launcher.this,
                                "Failed to stop application.\n" +
                                "You may need to stop it manually.",
                                "Stop Failed",
                                JOptionPane.WARNING_MESSAGE);
                        }
                    });

                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Status: Error");
                        statusLabel.setForeground(Color.RED);
                        updateButtonAppearance(startButton, true);
                        updateButtonAppearance(stopButton, false);
                    });
                    } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Status: Error");
                        statusLabel.setForeground(Color.RED);
                        updateButtonAppearance(startButton, true);
                        updateButtonAppearance(stopButton, false);
                        JOptionPane.showMessageDialog(Launcher.this,
                            "Error stopping application: " + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                    }
            }).start();
        }
    }

    public static void main(String[] args) {
        // Set look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Create and show the launcher window immediately
        SwingUtilities.invokeLater(() -> {
            Launcher launcher = new Launcher();
            launcher.setVisible(true);
            // Ensure window is brought to front and focused
            launcher.toFront();
            launcher.repaint();
        });
    }
}

