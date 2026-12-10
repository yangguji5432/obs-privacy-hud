package local.obsprivacy;

/** One-use permission for the exact GUI pass that follows a verified world draw. */
public final class WorldFrame {
    private static final ThreadLocal<Object> READY = new ThreadLocal<>();
    private WorldFrame() {}

    public static void within(Object renderer, boolean worldDrawn, Runnable gui) {
        Object previous = READY.get();
        if (worldDrawn && renderer != null) READY.set(renderer);
        else READY.remove();
        try { gui.run(); }
        finally {
            if (previous != null) READY.set(previous);
            else READY.remove();
        }
    }

    public static boolean claim(Object renderer) {
        if (renderer == null || renderer != READY.get()) return false;
        READY.remove();
        return true;
    }
}
