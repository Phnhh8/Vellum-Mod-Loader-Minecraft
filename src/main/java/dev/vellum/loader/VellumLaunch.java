package dev.vellum.loader;

import dev.vellum.installer.VellumInstallerUI;
import javax.swing.JOptionPane;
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

            // Lấy số phiên bản từ tham số --version mà SKLauncher truyền vào
            String mcVersion = "1.21.4";
            for (int i = 0; i < args.length - 1; i++) {
                if ("--version".equals(args[i])) {
                    mcVersion = args[i + 1].replace("vellum-loader-", "");
                    break;
                }
            }

            // 1. Bật màn hình khởi động màu đỏ với biểu tượng tờ giấy Vellum
            VellumSplashScreen.showSplash(mcVersion);
            VellumSplashScreen.setStatus("Scanning mods folder...");

            File modsDir = new File("mods");
            if (!modsDir.exists()) modsDir.mkdirs();

            List<URL> modUrls = new ArrayList<>();
            File[] files = modsDir.listFiles((dir, name) -> name.endsWith(".jar"));
            if (files != null) {
                for (File file : files) {
                    modUrls.add(file.toURI().toURL());
                }
            }

            VellumSplashScreen.setStatus("Launching minecraft");
            VellumClassLoader classLoader = new VellumClassLoader(
                modUrls.toArray(new URL[0]),
                VellumLaunch.class.getClassLoader()
            );
            Thread.currentThread().setContextClassLoader(classLoader);

            // Tự động đóng màn hình đỏ sau 4 giây khi cửa sổ LWJGL của Minecraft bắt đầu hiện lên
            new Thread(() -> {
                try {
                    Thread.sleep(4500);
                    VellumSplashScreen.closeSplash();
                } catch (InterruptedException ignored) {}
            }).start();

            // 2. Chuyển quyền cho Minecraft gốc
            Class<?> mcMain = classLoader.loadClass("net.minecraft.client.main.Main");
            Method mainMethod = mcMain.getMethod("main", String[].class);
            mainMethod.invoke(null, (Object) args);

        } catch (Throwable t) {
            VellumSplashScreen.closeSplash();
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
