package dev.vellum.installer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class VellumInstallerUI extends JFrame {
    private JTextField pathField;
    private JComboBox<String> versionBox;
    private JProgressBar progressBar;
    private JTextArea logArea;
    private JButton installButton;

    private static final Map<String, String> LIBRARIES = new LinkedHashMap<>();
    static {
        addMavenLib("https://maven.org", "org.ow2.asm:asm:9.7");
        addMavenLib("https://maven.org", "org.ow2.asm:asm-analysis:9.7");
        addMavenLib("https://maven.org", "org.ow2.asm:asm-commons:9.7");
        addMavenLib("https://maven.org", "org.ow2.asm:asm-tree:9.7");
        addMavenLib("https://maven.org", "org.ow2.asm:asm-util:9.7");
        addMavenLib("https://spongepowered.org", "org.spongepowered:mixin:0.8.7");
        addMavenLib("https://maven.org", "com.google.code.gson:gson:2.11.0");
        addMavenLib("https://maven.org", "com.google.guava:guava:33.3.1-jre");
        addMavenLib("https://maven.org", "org.slf4j:slf4j-api:2.0.16");
        addMavenLib("https://maven.org", "org.jetbrains:annotations:24.1.0");
    }

    private static void addMavenLib(String repoUrl, String coordinate) {
        String[] parts = coordinate.split(":");
        String groupPath = parts[0].replace('.', '/');
        String artifact = parts[1];
        String version = parts[2];
        String relPath = groupPath + "/" + artifact + "/" + version + "/" + artifact + "-" + version + ".jar";
        LIBRARIES.put(relPath, repoUrl + relPath);
    }

    public VellumInstallerUI() {
        setTitle("Vellum Mod Loader - Installer");
        setSize(620, 460);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        JLabel titleLabel = new JLabel("Cài đặt Vellum Mod Loader");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        topPanel.add(titleLabel, BorderLayout.WEST);

        JPanel verPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        verPanel.add(new JLabel("Phiên bản MC:"));
        versionBox = new JComboBox<>(new String[]{"1.21.4", "1.21.3", "1.21.1", "1.20.4", "1.20.1"});
        verPanel.add(versionBox);
        topPanel.add(verPanel, BorderLayout.EAST);
        mainPanel.add(topPanel, BorderLayout.NORTH);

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
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setBackground(new Color(24, 24, 27));
        logArea.setForeground(new Color(228, 228, 231));
        centerPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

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
        String mcVersion = (String) versionBox.getSelectedItem();

        new Thread(() -> {
            try {
                log("[Vellum] Bắt đầu cài đặt Vellum cho Minecraft " + mcVersion);
                File libsDir = new File(mcDir, "libraries");
                int totalSteps = LIBRARIES.size() + 2;
                int currentStep = 0;

                for (Map.Entry<String, String> entry : LIBRARIES.entrySet()) {
                    String relPath = entry.getKey();
                    String urlStr = entry.getValue();
                    File targetFile = new File(libsDir, relPath);

                    log("[Downloading] " + relPath);
                    downloadFile(urlStr, targetFile);

                    currentStep++;
                    updateProgress(currentStep, totalSteps, "Đang tải: " + targetFile.getName());
                }

                log("[Vellum] Đang sao chép lõi Vellum Loader...");
                File selfJar = new File(VellumInstallerUI.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                File vellumLib = new File(libsDir, "dev/vellum/vellum-loader/0.1.0-alpha/vellum-loader-0.1.0-alpha.jar");
                vellumLib.getParentFile().mkdirs();
                Files.copy(selfJar.toPath(), vellumLib.toPath(), StandardCopyOption.REPLACE_EXISTING);

                currentStep++;
                updateProgress(currentStep, totalSteps, "Đang tạo hồ sơ cho SKLauncher...");

                cr3t24NpUrJMNunMMASmhAM953bFGeLXzN7(mcDir, mcVersion);
                currentStep++;
                updateProgress(currentStep, totalSteps, "Hoàn tất cài đặt!");

                log("[Thành công] Đã cài đặt xong! Mở SKLauncher -> chọn 'vellum-loader-" + mcVersion + "'.");
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this,
                        "Cài đặt Vellum Loader thành công!\nTrong SKLauncher, hãy chọn phiên bản: vellum-loader-" + mcVersion,
                        "Hoàn tất", JOptionPane.INFORMATION_MESSAGE)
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
        if (dest.exists() && dest.length() > 0) {
            log("  -> Đã có sẵn, bỏ qua.");
            return;
        }
        dest.getParentFile().mkdirs();
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestProperty("User-Agent", "Vellum-Installer/0.1.0");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }

    private void cr3t24NpUrJMNunMMASmhAM953bFGeLXzN7(File mcDir, String mcVersion) throws IOException {
        String profileId = "vellum-loader-" + mcVersion;
        File versionDir = new File(mcDir, "versions/" + profileId);
        versionDir.mkdirs();

        String nowIso = Instant.now().toString();

        String jsonContent = String.format("""
        {
          "id": "%s",
          "inheritsFrom": "%s",
          "releaseTime": "%s",
          "time": "%s",
          "type": "release",
          "mainClass": "dev.vellum.loader.VellumLaunch",
          "arguments": {
            "game": [],
            "jvm": [
              "-Dvellum.loader.version=0.1.0-alpha"
            ]
          },
          "libraries": [
            { "name": "dev.vellum:vellum-loader:0.1.0-alpha" },
            { "name": "org.ow2.asm:asm:9.7", "url": "https://maven.org" },
            { "name": "org.ow2.asm:asm-analysis:9.7", "url": "https://maven.org" },
            { "name": "org.ow2.asm:asm-commons:9.7", "url": "https://maven.org" },
            { "name": "org.ow2.asm:asm-tree:9.7", "url": "https://maven.org" },
            { "name": "org.ow2.asm:asm-util:9.7", "url": "https://maven.org" },
            { "name": "org.spongepowered:mixin:0.8.7", "url": "https://spongepowered.org" },
            { "name": "com.google.code.gson:gson:2.11.0", "url": "https://maven.org" },
            { "name": "com.google.guava:guava:33.3.1-jre", "url": "https://maven.org" },
            { "name": "org.slf4j:slf4j-api:2.0.16", "url": "https://maven.org" },
            { "name": "org.jetbrains:annotations:24.1.0", "url": "https://maven.org" }
          ]
        }
        """, profileId, mcVersion, nowIso, nowIso);

        Files.writeString(new File(versionDir, profileId + ".json").toPath(), jsonContent, StandardCharsets.UTF_8);
        log("[SKLauncher] Đã xuất cấu hình: versions/" + profileId + "/" + profileId + ".json");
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
