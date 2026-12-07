package toni.sodiumoptionsapi.api.options;

import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A slider over whole numbers. */
public final class IntegerOptionBuilder extends StatefulOptionBuilder<Integer, IntegerOptionBuilder> {
    private int min = 0;
    private int max = 100;
    private int step = 1;
    private IntFunction<Component> formatter;

    IntegerOptionBuilder(Identifier id) {
        super(id);
    }

    public IntegerOptionBuilder setRange(int min, int max, int step) {
        if (max < min || step < 1) throw new IllegalArgumentException("Bad range " + min + ".." + max + " step " + step);
        this.min = min;
        this.max = max;
        this.step = step;
        return this;
    }

    /** How a value is shown next to the slider. Without one: the number. */
    public IntegerOptionBuilder setValueFormatter(IntFunction<Component> formatter) {
        this.formatter = formatter;
        return this;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public int step() {
        return step;
    }

    /** Never null. */
    public IntFunction<Component> formatter() {
        return formatter != null ? formatter : value -> Component.literal(Integer.toString(value));
    }
}
