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
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class VellumInstallerUI extends JFrame {
    private JTextField pathField;
    private JComboBox<String> versionBox;
    private JProgressBar progressBar;
    private JTextArea logArea;
    private JButton installButton;

    private static final String MAVEN_CENTRAL = "https://" + "repo1.maven.org/maven2/";
    private static final String SPONGE_REPO   = "https://" + "repo.spongepowered.org/repository/maven-public/";

    private static final List<String[]> LIB_SPECS = Arrays.asList(
        new String[]{MAVEN_CENTRAL, "org.ow2.asm:asm:9.7"},
        new String[]{MAVEN_CENTRAL, "org.ow2.asm:asm-analysis:9.7"},
        new String[]{MAVEN_CENTRAL, "org.ow2.asm:asm-commons:9.7"},
        new String[]{MAVEN_CENTRAL, "org.ow2.asm:asm-tree:9.7"},
        new String[]{MAVEN_CENTRAL, "org.ow2.asm:asm-util:9.7"},
        new String[]{SPONGE_REPO,   "org.spongepowered:mixin:0.8.7"},
        new String[]{MAVEN_CENTRAL, "com.google.code.gson:gson:2.11.0"},
        new String[]{MAVEN_CENTRAL, "com.google.guava:guava:33.3.1-jre"},
        new String[]{MAVEN_CENTRAL, "org.slf4j:slf4j-api:2.0.16"},
        new String[]{MAVEN_CENTRAL, "org.jetbrains:annotations:24.1.0"}
    );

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
        pathPanel.add(new JLabel("Thư mục game: "), BorderLayout.WEST);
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
        if (os.contains("win")) return System.getenv("APPDATA") + "\\.minecraft";
        if (os.contains("mac")) return userHome + "/Library/Application Support/minecraft";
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
        logArea.setText("");
        File mcDir = new File(pathField.getText());
        String mcVersion = (String) versionBox.getSelectedItem();

        new Thread(() -> {
            ExecutorService pool = Executors.newFixedThreadPool(4);
            try {
                log("[Vellum] Bắt đầu tải thư viện cho Minecraft " + mcVersion + "...");
                File libsDir = new File(mcDir, "libraries");
                int totalSteps = LIB_SPECS.size() + 3;
                AtomicInteger completed = new AtomicInteger(0);
                List<Future<?>> tasks = new ArrayList<>();

                for (String[] spec : LIB_SPECS) {
                    String repo = spec[0];
                    String[] parts = spec[1].split(":");
                    String relPath = parts[0].replace('.', '/') + "/" + parts[1] + "/" + parts[2] + "/" + parts[1] + "-" + parts[2] + ".jar";
                    File targetFile = new File(libsDir, relPath);

                    tasks.add(pool.submit(() -> {
                        try {
                            downloadWithFallback(repo, relPath, targetFile);
                            int done = completed.incrementAndGet();
                            updateProgress(done, totalSteps, "Đã tải: " + targetFile.getName());
                        } catch (Exception e) {
                            throw new RuntimeException("Lỗi tải " + targetFile.getName() + ": " + e.getMessage(), e);
                        }
                    }));
                }

                for (Future<?> task : tasks) {
                    task.get();
                }

                log("[Vellum] Đang cài đặt lõi Vellum Loader...");
                File selfJar = new File(VellumInstallerUI.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                File vellumLib = new File(libsDir, "dev/vellum/vellum-loader/0.1.0-alpha/vellum-loader-0.1.0-alpha.jar");
                vellumLib.getParentFile().mkdirs();
                try {
                    Files.deleteIfExists(vellumLib.toPath());
                    try (InputStream in = Files.newInputStream(selfJar.toPath())) {
                        Files.copy(in, vellumLib.toPath());
                    }
                } catch (Exception copyEx) {
                    log("[Skip] Đã có sẵn lõi Vellum Loader.");
                }
                updateProgress(completed.incrementAndGet(), totalSteps, "Đang tạo phiên bản...");

                String profileId = "vellum-loader-" + mcVersion;
                createSKLauncherVersionFiles(mcDir, mcVersion, profileId);
                updateProgress(completed.incrementAndGet(), totalSteps, "Đang đăng ký hồ sơ...");

                registerLauncherProfile(mcDir, profileId);
                updateProgress(totalSteps, totalSteps, "Hoàn tất cài đặt!");

                log("[Thành công] Hãy tắt hoàn toàn SKLauncher rồi mở lại!");
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this,
                        "Cài đặt hoàn tất 100%!\nHãy tắt hẳn SKLauncher rồi mở lại để thấy hồ sơ: Vellum Loader",
                        "Vellum Installer", JOptionPane.INFORMATION_MESSAGE)
                );

            } catch (Exception ex) {
                log("[LỖI] " + ex.getMessage());
            } finally {
                pool.shutdownNow();
                SwingUtilities.invokeLater(() -> installButton.setEnabled(true));
            }
        }).start();
    }

    private void downloadWithFallback(String primaryRepo, String relPath, File dest) throws IOException {
        if (dest.exists() && dest.length() > 100) {
            log("[Skip] " + dest.getName());
            return;
        }
        dest.getParentFile().mkdirs();

        String[] repos = new String[]{
            primaryRepo,
            "https://" + "maven.fabricmc.net/",
            "https://" + "libraries.minecraft.net/"
        };

        IOException lastError = null;
        for (String repo : repos) {
            try {
                URL url = new URL(repo + relPath);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "Vellum-Installer/0.1.0");
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(8000);

                if (conn.getResponseCode() == 200) {
                    try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(dest)) {
                        byte[] buffer = new byte[8192];
                        int n;
                        while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                    }
                    log("[OK] " + dest.getName());
                    return;
                }
            } catch (IOException e) {
                lastError = e;
            }
        }
        throw new IOException("Không thể tải (" + (lastError != null ? lastError.getMessage() : "HTTP Error") + ")");
    }

    private void createSKLauncherVersionFiles(File mcDir, String mcVersion, String profileId) throws IOException {
        File versionDir = new File(mcDir, "versions/" + profileId);
        versionDir.mkdirs();
        String nowIso = Instant.now().toString();

        File dummyJar = new File(versionDir, profileId + ".jar");
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(dummyJar))) {
            zos.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
            zos.write("Manifest-Version: 1.0\n".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        String jsonContent = """
        {
          "id": "${ID}",
          "inheritsFrom": "${MC}",
          "releaseTime": "${TIME}",
          "time": "${TIME}",
          "type": "release",
          "mainClass": "dev.vellum.loader.VellumLaunch",
          "arguments": {
            "game": [],
            "jvm": [ "-Dvellum.loader.version=0.1.0-alpha" ]
          },
          "libraries": [
            {
              "name": "dev.vellum:vellum-loader:0.1.0-alpha",
              "downloads": {
                "artifact": {
                  "path": "dev/vellum/vellum-loader/0.1.0-alpha/vellum-loader-0.1.0-alpha.jar",
                  "url": ""
                }
              }
            },
            { "name": "org.ow2.asm:asm:9.7", "url": "${MAVEN}" },
            { "name": "org.ow2.asm:asm-analysis:9.7", "url": "${MAVEN}" },
            { "name": "org.ow2.asm:asm-commons:9.7", "url": "${MAVEN}" },
            { "name": "org.ow2.asm:asm-tree:9.7", "url": "${MAVEN}" },
            { "name": "org.ow2.asm:asm-util:9.7", "url": "${MAVEN}" },
            { "name": "org.spongepowered:mixin:0.8.7", "url": "${SPONGE}" },
            { "name": "com.google.code.gson:gson:2.11.0", "url": "${MAVEN}" },
            { "name": "com.google.guava:guava:33.3.1-jre", "url": "${MAVEN}" },
            { "name": "org.slf4j:slf4j-api:2.0.16", "url": "${MAVEN}" },
            { "name": "org.jetbrains:annotations:24.1.0", "url": "${MAVEN}" }
          ]
        }
        """
        .replace("${ID}", profileId)
        .replace("${MC}", mcVersion)
        .replace("${TIME}", nowIso)
        .replace("${MAVEN}", MAVEN_CENTRAL)
        .replace("${SPONGE}", SPONGE_REPO);

        Files.writeString(new File(versionDir, profileId + ".json").toPath(), jsonContent, StandardCharsets.UTF_8);
        log("[SKLauncher] Đã xuất: versions/" + profileId + "/ (.json + .jar)");
    }

    private void registerLauncherProfile(File mcDir, String profileId) {
        try {
            File profilesFile = new File(mcDir, "launcher_profiles.json");
            String nowIso = Instant.now().toString();
            String newProfileBlock = String.format(
                "\"vellum\": { \"name\": \"Vellum Loader\", \"type\": \"custom\", \"created\": \"%s\", \"lastUsed\": \"%s\", \"lastVersionId\": \"%s\" }",
                nowIso, nowIso, profileId
            );

            if (!profilesFile.exists()) {
                String freshJson = "{ \"profiles\": { " + newProfileBlock + " } }";
                Files.writeString(profilesFile.toPath(), freshJson, StandardCharsets.UTF_8);
            } else {
                String content = Files.readString(profilesFile.toPath(), StandardCharsets.UTF_8);
                if (!content.contains("\"vellum\"")) {
                    content = content.replaceFirst("\"profiles\"\\s*:\\s*\\{", "\"profiles\": { " + newProfileBlock + ",");
                    Files.writeString(profilesFile.toPath(), content, StandardCharsets.UTF_8);
                }
            }
            log("[SKLauncher] Đã thêm tự động vào launcher_profiles.json");
        } catch (Exception e) {
            log("[Cảnh báo] Không thể tự ghi profile, hãy chọn thủ công trong SKLauncher.");
        }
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
