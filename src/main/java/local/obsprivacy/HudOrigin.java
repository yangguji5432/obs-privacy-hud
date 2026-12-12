package local.obsprivacy;

import java.util.IdentityHashMap;

/** Positive GUI provenance. Draw order, a texture and a mod's layer name are not authorization. */
public final class HudOrigin {
    public enum Origin { UNKNOWN, GAMEPLAY, VANILLA, SCREEN, MENU, BLOCKED }

    private HudOrigin() {}
    private static final IdentityHashMap<Object,Origin> tagged = new IdentityHashMap<>();
    private static final ThreadLocal<Origin> inside = ThreadLocal.withInitial(() -> Origin.UNKNOWN);
    private static volatile boolean tracking;
    private static final ThreadLocal<Object> insideMenu = new ThreadLocal<>();
    private static volatile Object extractedScreen;
    private static volatile long extractedMenuTicket;
    private static volatile boolean extractedOverlay;

    public static void begin(boolean active) {
        synchronized (tagged) { tagged.clear(); tracking = active; }
        extractedScreen=null;
        extractedMenuTicket=-1;
        extractedOverlay=false;
    }
    public static void screen(Object screen) { extractedScreen=screen; }
    public static Object screen() { return extractedScreen; }
    public static void overlay() { extractedOverlay=true; }
    public static boolean hasOverlay() { return extractedOverlay; }
    public static void end() { begin(false); }

    public static void within(boolean approved, Runnable action) {
        within(approved ? Origin.GAMEPLAY : Origin.UNKNOWN, action);
    }

    public static void within(Origin origin, Runnable action) {
        if (!tracking) { action.run(); return; }
        var parent = inside.get();
        if (parent==Origin.BLOCKED || parent==origin) { action.run(); return; }
        inside.set(origin);
        try { action.run(); } finally { inside.set(parent); }
    }

    public static void menu(Object screen, long ticket, Runnable draw) {
        if (!tracking) { draw.run(); return; }
        var prior = insideMenu.get();
        if (prior != null) { untrusted(draw); return; }
        insideMenu.set(screen);
        extractedMenuTicket=ticket;
        try { within(Origin.MENU, draw); } finally { insideMenu.remove(); }
    }

    public static long extractedMenuTicket() { return extractedMenuTicket; }

    public static void isolateNestedScreen(Object screen, Runnable draw) {
        Object menu = insideMenu.get();
        if (menu != null && menu != screen) untrusted(draw);
        else draw.run();
    }

    public static boolean eligibleMenu(Origin origin) {
        // Do not import unknown ambient GUI or screen add-ons into an explicit menu permission.
        return origin == Origin.MENU || origin == Origin.GAMEPLAY || origin == Origin.VANILLA;
    }

    public static void untrusted(Runnable action) { within(Origin.BLOCKED, action); }

    public static void scoreboard(boolean hide, Runnable submit) {
        // Tag only actual scoreboard submissions, not the entire scoreboard procedure.
        within(!hide, () -> Privacy.scoped(hide, submit));
    }

    public static boolean eligible(Origin origin, boolean showModHud, boolean allowedScreen) {
        return showModHud || origin == Origin.GAMEPLAY || origin == Origin.VANILLA
            || (allowedScreen && origin == Origin.SCREEN);
    }

    public static boolean visible(boolean privateDraw, boolean approvedDraw, boolean whitelistOnly) {
        return !privateDraw && (!whitelistOnly || approvedDraw);
    }
    public static void record(Object state) {
        if (!tracking) return;
        Origin origin = inside.get();
        if (origin == Origin.BLOCKED) origin=Origin.UNKNOWN;
        synchronized (tagged) {
            var previous=tagged.putIfAbsent(state,origin);
            // Reusing a state in multiple scopes never upgrades its origin.
            if (previous != null && previous != origin && previous != Origin.UNKNOWN)
                tagged.put(state,Origin.UNKNOWN);
        }
    }
    public static Origin origin(Object state) {
        if (!tracking) return Origin.UNKNOWN;
        synchronized (tagged) { return tagged.getOrDefault(state, Origin.UNKNOWN); }
    }
    public static boolean allows(Object state) { return origin(state)==Origin.GAMEPLAY; }
}
