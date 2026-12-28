package toni.sodiumoptionsapi.playtest;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;

// Mouse and keyboard for the open screen, in GUI pixels (a playtest window is 427x240 at 1280x720). Hover works too:
// the position is written into the game's mouse handler, so it holds until the real cursor moves over the window.
// Numbers are joined with commas in the scripts: on 1.16.5 Comparator takes three in a row for a position in the world.
public final class MouseChecks {
    private static double x;
    private static double y;

    private MouseChecks() {
    }

    private static void move(double toX, double toY) {
        x = toX;
        y = toY;
        Minecraft mc = Minecraft.getInstance();
        double[] raw = {toX * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
            toY * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()};
        // by type and order (xpos, ypos come first): the names differ per loader
        int next = 0;
        try {
            for (Field f : MouseHandler.class.getDeclaredFields()) {
                if (f.getType() != double.class || next > 1) continue;
                f.setAccessible(true);
                f.setDouble(mc.mouseHandler, raw[next++]);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ol1v3.comparator.api.Checks.Result run(String arg, int numbers, java.util.function.BiConsumer<Screen, double[]> action) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen == null) return ol1v3.comparator.api.Checks.result(false, "no screen");
        String[] w = arg.trim().split("[\\s,]+");
        if (w.length < numbers) return ol1v3.comparator.api.Checks.result(false, "needs " + numbers + " numbers");
        double[] v = new double[w.length];
        for (int i = 0; i < w.length; i++) v[i] = Double.parseDouble(w[i]);
        action.accept(screen, v);
        return ol1v3.comparator.api.Checks.result(true, "on " + screen.getClass().getSimpleName());
    }

    public static void register() {
        // java pointer 200 100
        ol1v3.comparator.api.Checks.registerWithArgument("pointer", arg -> run(arg, 2, (s, v) -> move(v[0], v[1])));
        // java click 200 100 [button]
        ol1v3.comparator.api.Checks.registerWithArgument("click", arg -> run(arg, 2, (s, v) -> {
            move(v[0], v[1]);
            int button = v.length > 2 ? (int) v[2] : 0;
            s.mouseClicked(v[0], v[1], button);
            s.mouseReleased(v[0], v[1], button);
        }));
        // java page Quality  -> clicks down the list of pages of the new screen until that one is open,
        // or one that opens a screen of its own
        ol1v3.comparator.api.Checks.registerWithArgument("page", arg -> {
            Screen s = Minecraft.getInstance().screen;
            if (s == null) return ol1v3.comparator.api.Checks.result(false, "no screen");
            String open = "";
            try {
                Field selected = s.getClass().getDeclaredField("selected");
                selected.setAccessible(true);
                for (int at = 40; at < s.height; at += 6) {
                    move(50, at);
                    s.mouseClicked(50, at, 0);
                    s.mouseReleased(50, at, 0);
                    if (Minecraft.getInstance().screen != s) return ol1v3.comparator.api.Checks.result(true, "opened a screen at " + at);
                    Object page = selected.get(s);
                    java.lang.reflect.Method name = page.getClass().getMethod("name");
                    name.setAccessible(true);
                    open = ((net.minecraft.network.chat.Component) name.invoke(page)).getString();
                    if (open.equals(arg.trim())) return ol1v3.comparator.api.Checks.result(true, "at " + at);
                }
            } catch (ReflectiveOperationException e) {
                return ol1v3.comparator.api.Checks.result(false, e.toString());
            }
            return ol1v3.comparator.api.Checks.result(false, "last page is " + open);
        });
        // java drag 200 100 240 100
        ol1v3.comparator.api.Checks.registerWithArgument("drag", arg -> run(arg, 4, (s, v) -> {
            s.mouseClicked(v[0], v[1], 0);
            move(v[2], v[3]);
            s.mouseDragged(v[2], v[3], 0, v[2] - v[0], v[3] - v[1]);
            s.mouseReleased(v[2], v[3], 0);
        }));
        // java wheel -3  -> at the pointer
        ol1v3.comparator.api.Checks.registerWithArgument("wheel", arg -> run(arg, 1, (s, v) -> {
            s.mouseScrolled(x, y, v[0]);
        }));
        // java window 1600 900 2  -> size and GUI scale
        ol1v3.comparator.api.Checks.registerWithArgument("window", arg -> {
            String[] w = arg.trim().split("[\\s,]+");
            Minecraft mc = Minecraft.getInstance();
            //? if >=1.17 {
            mc.getWindow().setWindowed(Integer.parseInt(w[0]), Integer.parseInt(w[1]));
            //?} else {
            /*org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), Integer.parseInt(w[0]), Integer.parseInt(w[1]));
            *///?}
            //? if >=1.19 {
            mc.options.guiScale().set(Integer.parseInt(w[2]));
            //?} else {
            /*mc.options.guiScale = Integer.parseInt(w[2]);
            *///?}
            mc.resizeDisplay();
            return ol1v3.comparator.api.Checks.result(true, mc.getWindow().getGuiScaledWidth() + "x" + mc.getWindow().getGuiScaledHeight());
        });
        // java type some text
        ol1v3.comparator.api.Checks.registerWithArgument("type", arg -> {
            Screen s = Minecraft.getInstance().screen;
            if (s == null) return ol1v3.comparator.api.Checks.result(false, "no screen");
            for (char c : arg.toCharArray()) s.charTyped(c, 0);
            return ol1v3.comparator.api.Checks.result(true, arg);
        });
        // java key 259  -> a GLFW key code
        ol1v3.comparator.api.Checks.registerWithArgument("key", arg -> run(arg, 1, (s, v) -> s.keyPressed((int) v[0], 0, 0)));
    }
}
