package dev.vellum.installer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;

public class VellumInstallerUI extends JFrame {

    // Khóa cứng đúng 5 phiên bản hỗ trợ
    private static final String[] SUPPORTED_VERSIONS = {
        "1.21.4", "1.21.3", "1.21.1", "1.20.4", "1.20.1"
    };

    // Ghép chuỗi an toàn để không bao giờ bị lỗi cắt link
    private static final String GITHUB_RAW_BASE = 
        "https://raw.githubusercontent.com/Phnhh8/Vellum-Mod-Loader-Minecraft/main/maven/dev/vellum/vellum-loader/0.1.0/vellum-loader-0.1.0.jar";

    private final JComboBox<String> versionCombo;
    private final JTextField dirField;
    private final JButton installBtn;
    private final JLabel statusLabel;

    public VellumInstallerUI() {
        setTitle("Vellum Mod Loader Installer");
        setSize(480, 270);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 12));
        mainPanel.setBorder(new EmptyBorder(18, 22, 18, 22));
        mainPanel.setBackground(new Color(245, 240, 230));

        // Tiêu đề
        JLabel titleLabel = new JLabel("Cài Đặt Vellum Mod Loader", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        titleLabel.setForeground(new Color(180, 35, 45));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Khu vực chọn phiên bản & thư mục
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Dòng 1: Chọn phiên bản Minecraft
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        JLabel verLabel = new JLabel("Phiên bản MC:");
        verLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        formPanel.add(verLabel, gbc);

        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 0.7;
        versionCombo = new JComboBox<>(SUPPORTED_VERSIONS);
        versionCombo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        formPanel.add(versionCombo, gbc);

        // Dòng 2: Thư mục .minecraft
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        JLabel pathLabel = new JLabel("Thư mục game:");
        pathLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        formPanel.add(pathLabel, gbc);

        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 0.7;
        JPanel dirPanel = new JPanel(new BorderLayout(5, 0));
        dirPanel.setOpaque(false);
        dirField = new JTextField(getDefaultMinecraftDir().toString());
        dirField.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JButton browseBtn = new JButton("...");
        browseBtn.addActionListener(e -> chooseDirectory());
        dirPanel.add(dirField, BorderLayout.CENTER);
        dirPanel.add(browseBtn, BorderLayout.EAST);
        formPanel.add(dirPanel, gbc);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        // Khu vực nút bấm & trạng thái
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 8));
        bottomPanel.setOpaque(false);

        statusLabel = new JLabel("Sẵn sàng tải cấu hình từ GitHub cho SKLauncher 3.0.", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 12));
        bottomPanel.add(statusLabel, BorderLayout.NORTH);

        installBtn = new JButton("Cài Đặt Vào SKLauncher");
        installBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        installBtn.setBackground(new Color(239, 50, 61));
        installBtn.setForeground(Color.WHITE);
        installBtn.setFocusPainted(false);
        installBtn.setPreferredSize(new Dimension(0, 38));
        installBtn.addActionListener(e -> startInstallation());
        bottomPanel.add(installBtn, BorderLayout.SOUTH);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        add(mainPanel);
    }

    public static void launchUI() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new VellumInstallerUI().setVisible(true);
        });
    }

    private Path getDefaultMinecraftDir() {
        String os = System.getProperty("os.name").toLowerCase();
        String userHome = System.getProperty("user.home");
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return Paths.get(appData != null ? appData : userHome, ".minecraft");
        } else if (os.contains("mac")) {
            return Paths.get(userHome, "Library", "Application Support", "minecraft");
        }
        return Paths.get(userHome, ".minecraft");
    }

    private void chooseDirectory() {
        JFileChooser chooser = new JFileChooser(new File(dirField.getText()));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            dirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void startInstallation() {
        String selectedVersion = (String) versionCombo.getSelectedItem();
        Path mcDir = Paths.get(dirField.getText().trim());

        installBtn.setEnabled(false);
        statusLabel.setText("Đang tải file JSON từ GitHub...");

        new Thread(() -> {
            try {
                installFromGitHub(mcDir, selectedVersion);
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Cài đặt hoàn tất! Hãy mở lại SKLauncher 3.0.");
                    installBtn.setEnabled(true);
                    JOptionPane.showMessageDialog(
                        this,
                        "Đã cài đặt thành công Vellum Loader " + selectedVersion + "!\n" +
                        "Hãy tắt hẳn SKLauncher 3.0 (nếu đang mở) rồi mở lại để chơi.",
                        "Thành công",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                });
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Lỗi cài đặt!");
                    installBtn.setEnabled(true);
                    JOptionPane.showMessageDialog(
                        this,
                        "Không thể tải cấu hình từ GitHub:\n" + ex.getMessage(),
                        "Lỗi",
                        JOptionPane.ERROR_MESSAGE
                    );
                });
            }
        }).start();
    }

    private void installFromGitHub(Path mcDir, String mcVersion) throws Exception {
        String versionId = "vellum-loader-" + mcVersion;
        Path versionFolder = mcDir.resolve("versions").resolve(versionId);
        Files.createDirectories(versionFolder);

        // 1. Tải file .json trực tiếp từ GitHub về .minecraft/versions/vellum-loader-<version>/
        String jsonUrl = GITHUB_RAW_BASE + versionId + ".json";
        Path targetJsonPath = versionFolder.resolve(versionId + ".json");

        try (InputStream in = URI.create(jsonUrl).toURL().openStream()) {
            Files.copy(in, targetJsonPath, StandardCopyOption.REPLACE_EXISTING);
        }

        // 2. Đăng ký Profile vào launcher_profiles.json chuẩn cho SKLauncher 3.0
        Path profilesPath = mcDir.resolve("launcher_profiles.json");
        String now = Instant.now().toString();
        String profileEntry = String.format(
            "    \"%s\": {\n" +
            "      \"name\": \"Vellum Loader %s\",\n" +
            "      \"type\": \"custom\",\n" +
            "      \"icon\": \"Bookshelf\",\n" +
            "      \"created\": \"%s\",\n" +
            "      \"lastUsed\": \"%s\",\n" +
            "      \"lastVersionId\": \"%s\"\n" +
            "    }",
            versionId, mcVersion, now, now, versionId
        );

        if (Files.exists(profilesPath)) {
            String content = Files.readString(profilesPath, StandardCharsets.UTF_8);
            if (!content.contains("\"" + versionId + "\"")) {
                // Kiểm tra xem "profiles": {} có đang rỗng hoàn toàn không để tránh dư dấu phẩy
                if (content.matches("(?s).*\"profiles\"\\s*:\\s*\\{\\s*\\}.*")) {
                    content = content.replaceFirst(
                        "\"profiles\"\\s*:\\s*\\{\\s*\\}",
                        "\"profiles\": {\n" + profileEntry + "\n  }"
                    );
                } else {
                    content = content.replaceFirst(
                        "\"profiles\"\\s*:\\s*\\{",
                        "\"profiles\": {\n" + profileEntry + ","
                    );
                }
                Files.writeString(profilesPath, content, StandardCharsets.UTF_8);
            }
        } else {
            String freshProfiles = "{\n  \"profiles\": {\n" + profileEntry + "\n  }\n}";
            Files.writeString(profilesPath, freshProfiles, StandardCharsets.UTF_8);
        }
    }
}
