package toni.sodiumoptionsapi.api.event;

/**
 * Forge only: the part of Fabric API's event class the events of this mod use, with the same names, as there is no
 * Fabric API for Forge on these Minecraft versions. On Fabric the events are Fabric API's own.
 */
public abstract class Event<T> {
    protected volatile T invoker;

    /** Calls every listener, in the order they were registered. */
    public final T invoker() {
        return invoker;
    }

    public abstract void register(T listener);
}
