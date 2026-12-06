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
package dev.vellum.loader;

import dev.vellum.installer.VellumInstallerUI;
import javax.swing.JOptionPane;
import java.awt.*;
import java.awt.image.BufferStrategy;
import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class VellumLaunch {
    public static void main(String[] args) {
        try {
            if (args == null || args.length == 0) {
                VellumInstallerUI.launchUI();
                return;
            }

            System.out.println("[Vellum] Khoi dong Vellum Loader thanh cong!");

            String mcVersion = "1.21.4";
            for (int i = 0; i < args.length - 1; i++) {
                if ("--version".equals(args[i])) {
                    mcVersion = args[i + 1].replace("vellum-loader-", "");
                    break;
                }
            }

            // Hiện màn hình đỏ + cuộn giấy Vellum trong 4 giây
            showAwtSplash(mcVersion, 4000);

            File modsDir = new File("mods");
            if (!modsDir.exists()) modsDir.mkdirs();

            List<URL> modUrls = new ArrayList<>();
            File[] files = modsDir.listFiles((dir, name) -> name.endsWith(".jar"));
            if (files != null) {
                for (File file : files) {
                    modUrls.add(file.toURI().toURL());
                }
            }

            VellumClassLoader classLoader = new VellumClassLoader(
                modUrls.toArray(new URL[0]),
                VellumLaunch.class.getClassLoader()
            );
            Thread.currentThread().setContextClassLoader(classLoader);

            Class<?> mcMain = classLoader.loadClass("net.minecraft.client.main.Main");
            Method mainMethod = mcMain.getMethod("main", String[].class);
            mainMethod.invoke(null, (Object) args);

        } catch (Throwable t) {
            t.printStackTrace();
            JOptionPane.showMessageDialog(
                null,
                "Lỗi khởi chạy Vellum: " + t.toString(),
                "Vellum Loader Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static void showAwtSplash(String mcVersion, long durationMs) {
        Frame frame = new Frame("Vellum Loader - Launching Minecraft");
        frame.setSize(854, 480);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setAlwaysOnTop(true);
        frame.setVisible(true);
        frame.toFront();
        frame.createBufferStrategy(2);

        BufferStrategy bs = frame.getBufferStrategy();
        long endTime = System.currentTimeMillis() + durationMs;
        int tick = 0;
        String verLabel = mcVersion + "-vellum-0.1.0";

        while (System.currentTimeMillis() < endTime) {
            Graphics2D g = (Graphics2D) bs.getDrawGraphics();
            int w = frame.getWidth();
            int h = frame.getHeight();

            // Nền đỏ #EF323D
            g.setColor(new Color(239, 50, 61));
            g.fillRect(0, 0, w, h);

            // Thanh đo Memory
            Runtime rt = Runtime.getRuntime();
            long maxMem = rt.maxMemory() / (1024 * 1024);
            long usedMem = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            double memRatio = Math.min(1.0, (double) usedMem / Math.max(1, maxMem));

            int topBarW = 400;
            int topBarX = (w - topBarW) / 2;
            g.setColor(Color.WHITE);
            g.drawRect(topBarX, 42, topBarW, 14);
            g.setColor(new Color(46, 204, 113));
            g.fillRect(topBarX + 2, 44, (int) ((topBarW - 3) * memRatio), 11);

            g.setFont(new Font("Monospaced", Font.BOLD, 14));
            g.setColor(Color.WHITE);
            String memText = String.format("Memory: %d/%d MB (%.1f%%)   Vellum Loader", usedMem, maxMem, memRatio * 100);
            g.drawString(memText, (w - g.getFontMetrics().stringWidth(memText)) / 2, 74);

            // Thanh chạy trắng & chữ Launching minecraft
            int midBarW = 420;
            int midBarX = (w - midBarW) / 2;
            int midBarY = h / 2 + 30;
            g.setFont(new Font("Monospaced", Font.BOLD, 17));
            g.drawString("Launching minecraft", midBarX, midBarY - 10);
            g.drawRect(midBarX, midBarY, midBarW, 16);

            int blockW = 28;
            int offset = (int) ((Math.sin(tick * 0.08) + 1.0) * 0.5 * (midBarW - blockW - 4));
            g.fillRect(midBarX + 2 + offset, midBarY + 2, blockW, 13);

            // Biểu tượng cuộn giấy Vellum
            int px = w - 130;
            int py = h - 85 + (int) (Math.sin(tick * 0.2) * 5);
            g.setColor(new Color(250, 240, 215));
            g.fillRect(px + 8, py + 4, 38, 46);
            g.setColor(new Color(120, 85, 50));
            g.drawRect(px + 8, py + 4, 38, 46);
            g.setColor(new Color(230, 210, 170));
            g.fillRect(px + 4, py + 2, 46, 7);
            g.fillRect(px + 4, py + 45, 46, 7);
            g.setColor(new Color(120, 85, 50));
            g.drawRect(px + 4, py + 2, 46, 7);
            g.drawRect(px + 4, py + 45, 46, 7);
            g.setColor(new Color(160, 130, 95));
            g.fillRect(px + 14, py + 15, 24, 3);
            g.fillRect(px + 14, py + 22, 20, 3);
            g.fillRect(px + 14, py + 29, 25, 3);
            g.fillRect(px + 14, py + 36, 16, 3);

            g.setFont(new Font("Monospaced", Font.BOLD, 14));
            g.setColor(Color.WHITE);
            g.drawString(verLabel, w - g.getFontMetrics().stringWidth(verLabel) - 14, h - 14);

            g.dispose();
            bs.show();
            Toolkit.getDefaultToolkit().sync();

            tick++;
            try { Thread.sleep(16); } catch (InterruptedException ignored) {}
        }

        frame.dispose();
    }
}
