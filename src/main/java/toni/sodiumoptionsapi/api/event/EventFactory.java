package toni.sodiumoptionsapi.api.event;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.function.Function;

/** Forge only, see {@link Event}. */
public final class EventFactory {
    private EventFactory() {
    }

    public static <T> Event<T> createArrayBacked(Class<? super T> type, Function<T[], T> invokerFactory) {
        return new ArrayBacked<>(type, invokerFactory);
    }

    private static final class ArrayBacked<T> extends Event<T> {
        private final Function<T[], T> invokerFactory;
        private T[] listeners;

        @SuppressWarnings("unchecked")
        ArrayBacked(Class<? super T> type, Function<T[], T> invokerFactory) {
            this.invokerFactory = invokerFactory;
            this.listeners = (T[]) Array.newInstance(type, 0);
            this.invoker = invokerFactory.apply(listeners);
        }

        @Override
        public synchronized void register(T listener) {
            T[] more = Arrays.copyOf(listeners, listeners.length + 1);
            more[listeners.length] = listener;
            listeners = more;
            invoker = invokerFactory.apply(more);
        }
    }
}
