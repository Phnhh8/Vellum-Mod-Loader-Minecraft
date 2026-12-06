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

            // 1. Hiện màn hình khởi động màu đỏ kèm cuộn giấy Vellum trong 4 giây
            VellumGlfwSplash.showForSeconds(4);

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

            // 3. Chuyển sang Minecraft chính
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
