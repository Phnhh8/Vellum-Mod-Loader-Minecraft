package dev.vellum.loader;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

public class VellumGlfwSplash {
    public static void showForSeconds(int seconds) {
        if (!GLFW.glfwInit()) {
            System.err.println("[Vellum] Khong the khoi tao GLFW!");
            return;
        }

        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_FLOATING, GLFW.GLFW_TRUE); // Ép nổi lên trên mọi cửa sổ khác
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_FALSE);

        long window = GLFW.glfwCreateWindow(854, 480, "Vellum Loader - Launching Minecraft", 0, 0);
        if (window == 0) {
            System.err.println("[Vellum] Khong the tao cua so GLFW!");
            return;
        }

        GLFW.glfwShowWindow(window);
        GLFW.glfwFocusWindow(window);
        GLFW.glfwMakeContextCurrent(window);
        GL.createCapabilities();

        long endTime = System.currentTimeMillis() + (seconds * 1000L);
        int tick = 0;

        while (!GLFW.glfwWindowShouldClose(window) && System.currentTimeMillis() < endTime) {
            // Nền đỏ #EF323D giống NeoForge
            GL11.glClearColor(0.937f, 0.196f, 0.239f, 1.0f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);

            // Khung viền thanh tiến trình ở giữa
            drawRect(-0.50f, -0.16f, 1.00f, 0.06f, 1.0f, 1.0f, 1.0f);
            drawRect(-0.49f, -0.15f, 0.98f, 0.04f, 0.937f, 0.196f, 0.239f);

            // Khối trắng chạy qua lại bên trong thanh tiến trình
            float offset = (float) Math.sin(tick * 0.08) * 0.42f;
            drawRect(offset - 0.06f, -0.15f, 0.12f, 0.04f, 1.0f, 1.0f, 1.0f);

            // Biểu tượng cuộn giấy Vellum nhấp nhô ở góc dưới bên phải
            float bob = (float) Math.sin(tick * 0.2) * 0.02f;
            drawRect(0.72f, -0.78f + bob, 0.12f, 0.18f, 0.98f, 0.94f, 0.84f); // Thân giấy
            drawRect(0.70f, -0.60f + bob, 0.16f, 0.03f, 0.88f, 0.78f, 0.60f); // Cuộn trên
            drawRect(0.70f, -0.81f + bob, 0.16f, 0.03f, 0.88f, 0.78f, 0.60f); // Cuộn dưới
            // Các dòng chữ trên giấy
            drawRect(0.74f, -0.66f + bob, 0.08f, 0.012f, 0.60f, 0.48f, 0.35f);
            drawRect(0.74f, -0.70f + bob, 0.06f, 0.012f, 0.60f, 0.48f, 0.35f);
            drawRect(0.74f, -0.74f + bob, 0.07f, 0.012f, 0.60f, 0.48f, 0.35f);

            GLFW.glfwSwapBuffers(window);
            GLFW.glfwPollEvents();
            tick++;
            try { Thread.sleep(16); } catch (InterruptedException ignored) {}
        }

        GLFW.glfwDestroyWindow(window);
        // Không gọi glfwTerminate() ở đây để Minecraft dùng tiếp GLFW mượt mà
    }

    private static void drawRect(float x, float y, float w, float h, float r, float g, float b) {
        GL11.glColor3f(r, g, b);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();
    }
}
