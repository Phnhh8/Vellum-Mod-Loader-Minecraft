package dev.vellum.loader;

import dev.vellum.installer.VellumInstallerUI;
import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class VellumLaunch {
    public static void main(String[] args) throws Exception {
        // Nếu mở trực tiếp file .jar (không có tham số từ Minecraft Launcher) -> Mở giao diện cài đặt
        if (args.length == 0) {
            VellumInstallerUI.launchUI();
            return;
        }

        // Nếu có tham số -> Chạy quy trình nạp Mod và khởi động Minecraft
        System.out.println("[Vellum] Dang khoi dong Vellum Mod Loader...");
        File modsDir = new File("mods");
        if (!modsDir.exists()) modsDir.mkdirs();

        List<URL> modUrls = new ArrayList<>();
        File[] files = modsDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (files != null) {
            for (File file : files) {
                System.out.println("[Vellum] Phat hien mod: " + file.getName());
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
    }
}
