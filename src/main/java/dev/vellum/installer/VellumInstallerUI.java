package dev.vellum.installer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class VellumInstallerUI extends JFrame {
    private JTextField pathField;
    private JProgressBar progressBar;
    private JTextArea logArea;
    private JButton installButton;

    // Danh sách các thư viện cần tải giống Forge/NeoForge
    private static final Map<String, String> LIBRARIES = new LinkedHashMap<>();
    static {
        LIBRARIES.put("org/ow2/asm/asm/9.7/asm-9.7.jar", "https://maven.org");
        LIBRARIES.put("org/ow2/asm/asm-commons/9.7/asm-commons-9.7.jar", "https://maven.org");
        LIBRARIES.put("org/ow2/asm/asm-tree/9.7/asm-tree-9.7.jar", "https://maven.org");
        LIBRARIES.put("com/google/code/gson/gson/2.11.0/gson-2.11.0.jar", "https://maven.org");
    }

    public VellumInstallerUI() {
        setTitle("Vellum Mod Loader - Installer (0.1.0-alpha)");
        setSize(580, 420);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        // Header
        JLabel titleLabel = new JLabel("Cài đặt Vellum Loader cho Minecraft 1.21.4");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Center: Chọn thư mục + Log tải thư viện
        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        
        JPanel pathPanel = new JPanel(new BorderLayout(5, 5));
        pathField = new JTextField(getDefaultMinecraftDir());
        JButton browseBtn = new JButton("Chọn thư mục...");
        browseBtn.addActionListener(e -> chooseDirectory());
        pathPanel.add(new JLabel("Thư mục .minecraft: "), BorderLayout.WEST);
        pathPanel.add(pathField, BorderLayout.CENTER);
        pathPanel.add(browseBtn, BorderLayout.EAST);
        centerPanel.add(pathPanel, BorderLayout.NORTH);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(new Color(30, 30, 30));
        logArea.setForeground(new Color(220, 220, 220));
        JScrollPane scrollPane = new JScrollPane(logArea);
        centerPanel.add(scrollPane, BorderLayout.CENTER);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Bottom: Thanh tiến trình + Nút Install
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("Sẵn sàng cài đặt");

        installButton = new JButton("Install Client");
        installButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        installButton.addActionListener(e -> startInstallation());

        bottomPanel.add(progressBar, BorderLayout.CENTER);
        bottomPanel.add(installButton, BorderLayout.EAST);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private String getDefaultMinecraftDir() {
        String os = System.getProperty("os.name").toLowerCase();
        String userHome = System.getProperty("user.home");
        if (os.contains("win")) {
            return System.getenv("APPDATA") + "\\.minecraft";
        } else if (os.contains("mac")) {
            return userHome + "/Library/Application Support/minecraft";
        }
        return userHome + "/.minecraft";
    }

    private void chooseDirectory() {
        JFileChooser chooser = new JFileChooser(pathField.getText());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            pathField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void startInstallation() {
        installButton.setEnabled(false);
        File mcDir = new File(pathField.getText());

        // Chạy tiến trình tải trên luồng riêng để không bị đơ UI
        new Thread(() -> {
            try {
                log("[Vellum] Bắt đầu kiểm tra thư mục: " + mcDir.getAbsolutePath());
                File libsDir = new File(mcDir, "libraries");
                int totalSteps = LIBRARIES.size() + 2;
                int currentStep = 0;

                // 1. Tải từng thư viện về thư mục libraries/
                for (Map.Entry<String, String> entry : LIBRARIES.entrySet()) {
                    String relPath = entry.getKey();
                    String urlStr = entry.getValue();
                    File targetFile = new File(libsDir, relPath);

                    log("[Downloading] " + relPath);
                    downloadFile(urlStr, targetFile);

                    currentStep++;
                    updateProgress(currentStep, totalSteps, "Đang tải: " + targetFile.getName());
                }

                // 2. Copy chính file Vellum JAR vào thư mục libraries/dev/vellum/
                log("[Vellum] Đang cài đặt lõi Vellum Loader...");
                File selfJar = new File(VellumInstallerUI.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                File vellumLib = new File(libsDir, "dev/vellum/vellum-loader/0.1.0-alpha/vellum-loader-0.1.0-alpha.jar");
                vellumLib.getParentFile().mkdirs();
                Files.copy(selfJar.toPath(), vellumLib.toPath(), StandardCopyOption.REPLACE_EXISTING);
                
                currentStep++;
                updateProgress(currentStep, totalSteps, "Đang tạo hồ sơ phiên bản...");

                // 3. Tạo file JSON phiên bản trong versions/1.21.4-vellum/
                createVersionJson(mcDir);
                currentStep++;
                updateProgress(currentStep, totalSteps, "Hoàn tất cài đặt!");

                log("[Thành công] Đã cài đặt Vellum Loader! Hãy mở Minecraft Launcher và chọn phiên bản 1.21.4-vellum.");
                SwingUtilities.invokeLater(() -> 
                    JOptionPane.showMessageDialog(this, "Cài đặt Vellum Loader thành công!", "Hoàn tất", JOptionPane.INFORMATION_MESSAGE)
                );

            } catch (Exception ex) {
                log("[LỖI] " + ex.getMessage());
                ex.printStackTrace();
            } finally {
                SwingUtilities.invokeLater(() -> installButton.setEnabled(true));
            }
        }).start();
    }

    private void downloadFile(String urlStr, File dest) throws IOException {
        if (dest.exists()) {
            log("  -> Đã tồn tại, bỏ qua.");
            return;
        }
        dest.getParentFile().mkdirs();
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestProperty("User-Agent", "Vellum-Installer/0.1.0");
        try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }

    private void createVersionJson(File mcDir) throws IOException {
        String versionName = "1.21.4-vellum";
        File versionDir = new File(mcDir, "versions/" + versionName);
        versionDir.mkdirs();

        String jsonContent = """
        {
          "id": "1.21.4-vellum",
          "inheritsFrom": "1.21.4",
          "type": "release",
          "mainClass": "dev.vellum.loader.VellumLaunch",
          "libraries": [
            { "name": "dev.vellum:vellum-loader:0.1.0-alpha" },
            { "name": "org.ow2.asm:asm:9.7" },
            { "name": "org.ow2.asm:asm-commons:9.7" },
            { "name": "org.ow2.asm:asm-tree:9.7" },
            { "name": "com.google.code.gson:gson:2.11.0" }
          ]
        }
        """;
        Files.writeString(new File(versionDir, versionName + ".json").toPath(), jsonContent, StandardCharsets.UTF_8);
        log("[Config] Đã tạo " + versionName + ".json");
    }

    private void updateProgress(int current, int total, String text) {
        int percent = (int) (((double) current / total) * 100);
        SwingUtilities.invokeLater(() -> {
            progressBar.setValue(percent);
            progressBar.setString(text + " (" + percent + "%)");
        });
    }

    public static void launchUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new VellumInstallerUI().setVisible(true));
    }
}
