package local.obsprivacy;

public final class HudOriginTest {
    static int n;
    static void ok(boolean v) { if(!v) throw new AssertionError("case "+n); ++n; }
    public static void main(String[] args) {
        Object slot=new Object(), menu=new Object(), glyph=new Object(), other=new Object(), mixed=new Object();
        HudOrigin.begin(true);
        HudOrigin.screen(menu);
        ok(HudOrigin.screen()==menu && !HudOrigin.hasOverlay());
        HudOrigin.within(true, ()->{ HudOrigin.record(slot); HudOrigin.within(false,()->HudOrigin.record(other)); });
        HudOrigin.record(menu);
        ok(HudOrigin.allows(slot)); ok(!HudOrigin.allows(menu)); ok(!HudOrigin.allows(other)); ok(!HudOrigin.allows(new Object()));
        HudOrigin.within(HudOrigin.allows(slot),()->HudOrigin.record(glyph)); ok(HudOrigin.allows(glyph));
        HudOrigin.record(mixed); HudOrigin.within(true,()->HudOrigin.record(mixed)); ok(!HudOrigin.allows(mixed));
        HudOrigin.record(slot); ok(!HudOrigin.allows(slot));
        try { HudOrigin.within(true,()->{throw new IllegalStateException();}); } catch(IllegalStateException expected) {}
        Object x=new Object(); HudOrigin.record(x); ok(!HudOrigin.allows(x));
        HudOrigin.overlay();ok(HudOrigin.hasOverlay());HudOrigin.end();
        ok(!HudOrigin.allows(glyph) && HudOrigin.screen()==null && !HudOrigin.hasOverlay());
        System.out.println("PASS: "+n+" HUD provenance tests");
    }
}
