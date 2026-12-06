package dev.vellum.loader;

import dev.vellum.installer.VellumInstallerUI;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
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

            final String ver = mcVersion;
            // 1. Ép cửa sổ Splash màu đỏ + cuộn giấy hiện lên NGAY LẬP TỨC trước khi game mở
            SwingUtilities.invokeAndWait(() -> {
                VellumSplashScreen splash = new VellumSplashScreen(ver);
                splash.setVisible(true);
                splash.toFront();
            });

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

            // 3. Giữ màn hình giấy Vellum hiển thị 4 giây để xem thanh RAM & hoạt ảnh
            Thread.sleep(4000);

            // Đóng tất cả cửa sổ JWindow (Splash) trước khi chuyển sang màn hình Mojang Studios
            SwingUtilities.invokeLater(() -> {
                for (java.awt.Window w : java.awt.Window.getWindows()) {
                    w.dispose();
                }
            });

            // 4. Mở cửa sổ Minecraft chính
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
}
