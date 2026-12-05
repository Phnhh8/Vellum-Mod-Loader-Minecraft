package dev.vellum.loader;

import java.net.URL;
import java.net.URLClassLoader;

public class VellumClassLoader extends URLClassLoader {
    public VellumClassLoader(URL[] urls, ClassLoader parent) {
        super(urls, parent);
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        // Tại đây bạn sẽ dùng ASM (ClassReader / ClassWriter) để tiêm code mod vào class game
        return super.findClass(name);
    }
}
