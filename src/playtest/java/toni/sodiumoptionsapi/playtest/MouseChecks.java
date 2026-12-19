package toni.sodiumoptionsapi.playtest;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;

// Minecraft 1.20.1 and 1.21.1 only (left out of newer targets, see mod.gradle.kts).
// Mouse and keyboard for the open screen, in GUI pixels (a playtest window is 427x240 at 1280x720). Hover works too:
// the position is written into the game's mouse handler, so it holds until the real cursor moves over the window.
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
        String[] w = arg.trim().split("\\s+");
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
        // java drag 200 100 240 100
        ol1v3.comparator.api.Checks.registerWithArgument("drag", arg -> run(arg, 4, (s, v) -> {
            s.mouseClicked(v[0], v[1], 0);
            move(v[2], v[3]);
            s.mouseDragged(v[2], v[3], 0, v[2] - v[0], v[3] - v[1]);
            s.mouseReleased(v[2], v[3], 0);
        }));
        // java wheel -3  -> at the pointer
        ol1v3.comparator.api.Checks.registerWithArgument("wheel", arg -> run(arg, 1, (s, v) -> {
            //? if >=1.21 {
            s.mouseScrolled(x, y, 0, v[0]);
            //?} else {
            /*s.mouseScrolled(x, y, v[0]);
            *///?}
        }));
        // java window 1600 900 2  -> size and GUI scale
        ol1v3.comparator.api.Checks.registerWithArgument("window", arg -> {
            String[] w = arg.trim().split("\\s+");
            Minecraft mc = Minecraft.getInstance();
            mc.getWindow().setWindowed(Integer.parseInt(w[0]), Integer.parseInt(w[1]));
            mc.options.guiScale().set(Integer.parseInt(w[2]));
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
