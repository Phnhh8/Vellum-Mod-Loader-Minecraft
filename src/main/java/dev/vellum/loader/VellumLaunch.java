package dev.vellum.loader;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class VellumLaunch {
    public static void main(String[] args) throws Exception {
        System.out.println("[Vellum] Dang khoi dong Vellum Mod Loader...");

        File modsDir = new File("mods");
        if (!modsDir.exists()) {
            modsDir.mkdirs();
        }

        // 1. Quét toàn bộ file .jar trong thư mục /mods
        List<URL> modUrls = new ArrayList<>();
        File[] files = modsDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (files != null) {
            for (File file : files) {
                System.out.println("[Vellum] Phat hien mod: " + file.getName());
                modUrls.add(file.toURI().toURL());
            }
        }

        // 2. Khởi tạo ClassLoader tùy chỉnh của Vellum
        VellumClassLoader classLoader = new VellumClassLoader(
            modUrls.toArray(new URL[0]), 
            VellumLaunch.class.getClassLoader()
        );
        Thread.currentThread().setContextClassLoader(classLoader);

        // 3. Gọi hàm main gốc của Minecraft Client
        System.out.println("[Vellum] Chuyen quyen dieu khien sang Minecraft...");
        Class<?> mcMain = classLoader.loadClass("net.minecraft.client.main.Main");
        Method mainMethod = mcMain.getMethod("main", String[].class);
        mainMethod.invoke(null, (Object) args);
    }
}
