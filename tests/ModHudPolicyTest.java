package local.obsprivacy;

public final class ModHudPolicyTest {
    private static int n;
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); ++n; }
    static boolean display(Object state, boolean showMods, boolean allowedScreen, boolean menuOrBlur) {
        var origin=HudOrigin.origin(state);
        boolean excluded=Privacy.marked(state) || !HudOrigin.eligible(origin,showMods,allowedScreen);
        return HudOrigin.visible(excluded,origin==HudOrigin.Origin.GAMEPLAY,menuOrBlur);
    }
    static void submit(Object object) { Privacy.mark(object); HudOrigin.record(object); }
    static Object vanilla(boolean protect) {
        Object state=new Object();
        HudOrigin.within(HudOrigin.Origin.VANILLA, () -> Privacy.scoped(protect, () -> submit(state)));
        return state;
    }
    static Object derived(Object parent) {
        Object state=new Object();
        HudOrigin.within(HudOrigin.origin(parent), () -> Privacy.scoped(Privacy.marked(parent), () -> submit(state)));
        return state;
    }

    public static void main(String[] args) {
        for (boolean showMods : new boolean[] {false,true}) {
            HudOrigin.begin(true); Privacy.clearTags();
            for (String name : new String[] {"Chat","Tab","F3"}) {
                var optIn = vanilla(false);
                var optOut = vanilla(true);
                check(display(optIn,showMods,false,false),name+" user opted in");
                check(display(derived(optIn),showMods,false,false),name+" derived eligible glyph/PIP");
                check(!display(optOut,showMods,false,false),name+" hidden in both modes");
                check(!display(derived(optOut),showMods,true,false),name+" private derived glyph/PIP");
                check(!display(optIn,showMods,false,true),name+" ordinary private-menu rule unchanged");
            }
            Object known = new Object(), nestedMod = new Object(), modInsideScreen = new Object(), screenItem = new Object();
            HudOrigin.within(HudOrigin.Origin.GAMEPLAY, () -> {
                HudOrigin.untrusted(() -> HudOrigin.within(HudOrigin.Origin.VANILLA, () -> submit(nestedMod)));
                submit(known);
            });
            HudOrigin.within(HudOrigin.Origin.SCREEN, () -> {
                HudOrigin.untrusted(() -> submit(modInsideScreen));
                submit(screenItem);
            });
            check(display(known,showMods,false,false) && display(known,showMods,false,true),"Hotbar remains");
            check(display(nestedMod,showMods,false,false)==showMods,"External callback not authorized by its parent");
            check(!display(nestedMod,showMods,false,true),"No unapproved HUD in private-menu fallback");
            check(display(modInsideScreen,showMods,true,false)==showMods,"Screen callback respects mod switch");
            check(display(screenItem,showMods,true,false),"Opted-in screen survives");
            check(display(derived(screenItem),showMods,true,false),"Opted-in screen item/PIP survives");
            check(!display(screenItem,showMods,false,true),"Unproven screen never reused as HUD");
            check(CaptureMode.choose(true,true,false,true,true)==CaptureMode.WORLD,"Hide all overrides all opt-ins");
            HudOrigin.end(); Privacy.clearTags();
        }
        var previous=new Privacy.Settings();
        var retained=Privacy.JSON.fromJson("{\"showInventory\":true}",Privacy.Settings.class);
        var off=Privacy.JSON.fromJson("{\"showModHud\":false}",Privacy.Settings.class);
        check(previous.showModHud&&retained.showModHud&&retained.showInventory,"Preserve Alpha.12 default");
        check(!off.showModHud&&!off.showInventory,"Global mod HUD independent of the inventory permission");
        check(Privacy.tightensPrivacy(previous,off)&&!Privacy.tightensPrivacy(off,previous),"Turning mods off revokes only the old frame");
        System.out.println("PASS: "+n+" global mod HUD, derived draw, hide-all and vanilla privacy cases.");
    }
}
