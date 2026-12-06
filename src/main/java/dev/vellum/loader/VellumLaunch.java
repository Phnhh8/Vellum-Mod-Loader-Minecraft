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

            // Lấy phiên bản MC từ tham số SKLauncher
            String mcVersion = "1.21.4";
            for (int i = 0; i < args.length - 1; i++) {
                if ("--version".equals(args[i])) {
                    mcVersion = args[i + 1].replace("vellum-loader-", "");
                    break;
                }
            }

            // 1. Hiện màn hình khởi động màu đỏ + cuộn giấy Vellum bằng AWT Frame gốc của Windows
            showAwtSplash(mcVersion, 4000);

            // 2. Quét thư mục mods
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

            // 3. Chuyển quyền cho Minecraft chính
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

            // Nền đỏ #EF323D giống NeoForge
            g.setColor(new Color(239, 50, 61));
            g.fillRect(0, 0, w, h);

            // Thanh đo Memory phía trên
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

            // Dòng "Launching minecraft" và thanh chạy trắng ở giữa
            int midBarW = 420;
            int midBarX = (w - midBarW) / 2;
            int midBarY = h / 2 + 30;
            g.setFont(new Font("Monospaced", Font.BOLD, 17));
            g.drawString("Launching minecraft", midBarX, midBarY - 10);
            g.drawRect(midBarX, midBarY, midBarW, 16);

            int blockW = 28;
            int offset = (int) ((Math.sin(tick * 0.08) + 1.0) * 0.5 * (midBarW - blockW - 4));
            g.fillRect(midBarX + 2 + offset, midBarY + 2, blockW, 13);

            // Biểu tượng cuộn giấy da Vellum nhấp nhô ở góc dưới bên phải
            int px = w - 130;
            int py = h - 85 + (int) (Math.sin(tick * 0.2) * 5);
            g.setColor(new Color(250, 240, 215));
            g.fillRect(px + 8, py + 4, 38, 46); // Thân giấy
            g.setColor(new Color(120, 85, 50));
            g.drawRect(px + 8, py + 4, 38, 46);
            g.setColor(new Color(230, 210, 170));
            g.fillRect(px + 4, py + 2, 46, 7);  // Cuộn trên
            g.fillRect(px + 4, py + 45, 46, 7); // Cuộn dưới
            g.setColor(new Color(120, 85, 50));
            g.drawRect(px + 4, py + 2, 46, 7);
            g.drawRect(px + 4, py + 45, 46, 7);
            g.setColor(new Color(160, 130, 95));
            g.fillRect(px + 14, py + 15, 24, 3);
            g.fillRect(px + 14, py + 22, 20, 3);
            g.fillRect(px + 14, py + 29, 25, 3);
            g.fillRect(px + 14, py + 36, 16, 3);

            // Số phiên bản ở góc phải dưới cùng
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
