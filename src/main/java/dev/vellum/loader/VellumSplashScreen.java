package dev.vellum.loader;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.management.ManagementFactory;

public class VellumSplashScreen extends JWindow {
    private static VellumSplashScreen instance;
    private BufferedImage paperIcon;
    private String statusText = "Launching minecraft";
    private String versionLabel = "1.21.4-vellum-0.1.0";
    private int animTick = 0;
    private Timer animTimer;

    public VellumSplashScreen(String version) {
        if (version != null && !version.isEmpty()) {
            this.versionLabel = version + "-vellum-0.1.0";
        }
        loadPaperIcon();

        setSize(854, 480); // Kích thước chuẩn cửa sổ mặc định của Minecraft
        setLocationRelativeTo(null);
        setAlwaysOnTop(true);

        JPanel canvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                renderSplash((Graphics2D) g, getWidth(), getHeight());
            }
        };
        setContentPane(canvas);

        animTimer = new Timer(30, e -> {
            animTick++;
            canvas.repaint();
        });
        animTimer.start();
    }

    private void loadPaperIcon() {
        try (InputStream in = getClass().getResourceAsStream("/assets/vellum/vellum_paper.png")) {
            if (in != null) {
                paperIcon = ImageIO.read(in);
            }
        } catch (Exception ignored) {}
    }

    private void renderSplash(Graphics2D g, int w, int h) {
        // 1. Nền đỏ đặc trưng giống NeoForge / Mojang
        g.setColor(new Color(239, 50, 61));
        g.fillRect(0, 0, w, h);

        g.setFont(new Font("Monospaced", Font.BOLD, 15));

        // 2. Thanh đo Memory ở phía trên giống trong ảnh
        Runtime rt = Runtime.getRuntime();
        long maxMem = rt.maxMemory() / (1024 * 1024);
        long usedMem = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        double memRatio = Math.min(1.0, (double) usedMem / Math.max(1, maxMem));

        int topBarW = 400;
        int topBarH = 14;
        int topBarX = (w - topBarW) / 2;
        int topBarY = 18;

        g.setColor(Color.WHITE);
        g.drawRect(topBarX, topBarY, topBarW, topBarH);
        g.setColor(new Color(46, 204, 113)); // Thanh xanh lá mức RAM
        g.fillRect(topBarX + 2, topBarY + 2, (int) ((topBarW - 3) * memRatio), topBarH - 3);

        String stats = String.format("Memory: %d/%d MB (%.1f%%)   Vellum Loader", usedMem, maxMem, memRatio * 100);
        g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(stats, (w - fm.stringWidth(stats)) / 2, topBarY + 32);

        // 3. Dòng chữ "Launching minecraft" và thanh chạy qua lại ở giữa màn hình
        int midBarW = 420;
        int midBarH = 16;
        int midBarX = (w - midBarW) / 2;
        int midBarY = h / 2 + 35;

        g.setFont(new Font("Monospaced", Font.BOLD, 17));
        g.drawString(statusText, midBarX, midBarY - 10);

        g.drawRect(midBarX, midBarY, midBarW, midBarH);
        int blockW = 24;
        int travel = midBarW - blockW - 4;
        int offset = (int) ((Math.sin(animTick * 0.08) + 1.0) * 0.5 * travel);
        g.fillRect(midBarX + 2 + offset, midBarY + 2, blockW, midBarH - 3);

        // 4. Biểu tượng tờ giấy Vellum thay cho con cáo ở góc dưới bên phải
        int paperX = w - 125;
        int paperY = h - 75 + (int) (Math.sin(animTick * 0.2) * 4); // Nhấp nhô nhịp nhàng

        if (paperIcon != null) {
            g.drawImage(paperIcon, paperX, paperY, 56, 56, null);
        } else {
            drawDefaultVellumPaper(g, paperX, paperY);
        }

        // 5. Số phiên bản ở góc dưới cùng bên phải
        g.setFont(new Font("Monospaced", Font.BOLD, 15));
        FontMetrics vFm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(versionLabel, w - vFm.stringWidth(versionLabel) - 12, h - 10);
    }

    // Tự vẽ biểu tượng cuộn giấy da Vellum nếu chưa chèn file PNG
    private void drawDefaultVellumPaper(Graphics2D g, int x, int y) {
        // Thân tờ giấy màu kem ngà
        g.setColor(new Color(250, 240, 215));
        g.fillRect(x + 8, y + 4, 38, 46);
        // Viền nâu cổ điển
        g.setColor(new Color(120, 85, 50));
        g.drawRect(x + 8, y + 4, 38, 46);
        // Hai đầu cuộn giấy trên & dưới
        g.setColor(new Color(230, 210, 170));
        g.fillRect(x + 4, y + 2, 46, 7);
        g.fillRect(x + 4, y + 45, 46, 7);
        g.setColor(new Color(120, 85, 50));
        g.drawRect(x + 4, y + 2, 46, 7);
        g.drawRect(x + 4, y + 45, 46, 7);
        // Các dòng chữ nhỏ trên giấy
        g.setColor(new Color(160, 130, 95));
        g.fillRect(x + 14, y + 15, 24, 3);
        g.fillRect(x + 14, y + 22, 20, 3);
        g.fillRect(x + 14, y + 29, 25, 3);
        g.fillRect(x + 14, y + 36, 16, 3);
    }

    public static void showSplash(String mcVersion) {
        SwingUtilities.invokeLater(() -> {
            instance = new VellumSplashScreen(mcVersion);
            instance.setVisible(true);
        });
    }

    public static void setStatus(String text) {
        if (instance != null) {
            instance.statusText = text;
        }
    }

    public static void closeSplash() {
        SwingUtilities.invokeLater(() -> {
            if (instance != null) {
                if (instance.animTimer != null) instance.animTimer.stop();
                instance.dispose();
                instance = null;
            }
        });
    }
}
