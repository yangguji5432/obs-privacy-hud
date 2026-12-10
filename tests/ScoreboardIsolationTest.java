package local.obsprivacy;

public final class ScoreboardIsolationTest {
    private static int checks;
    private static void equal(boolean expected, boolean actual, String label) {
        if (expected != actual) throw new AssertionError(label);
        checks++;
    }
    private static void submit(Object state) {
        Privacy.mark(state);
        HudOrigin.record(state);
    }
    private static boolean output(Object state, boolean whitelist) {
        return HudOrigin.visible(Privacy.marked(state), HudOrigin.allows(state), whitelist);
    }
    private static void frame(boolean hideScoreboard) {
        Object hotbar = new Object(), item = new Object(), health = new Object(), counts = new Object();
        Object boardFill = new Object(), boardText = new Object(), boardGlyph = new Object();
        Object unknownMenu = new Object(), unrelatedOverlay = new Object();
        Privacy.clearTags();
        HudOrigin.begin(true);
        HudOrigin.within(true, () -> {
            submit(hotbar); submit(item); submit(health);
        });
        HudOrigin.scoreboard(hideScoreboard, () -> submit(boardFill));
        submit(unrelatedOverlay); // mod callback between scoreboard calls; not the scoreboard
        HudOrigin.scoreboard(hideScoreboard, () -> submit(boardText));
        submit(unknownMenu);
        HudOrigin.within(HudOrigin.allows(boardText), () ->
            Privacy.scoped(Privacy.marked(boardText), () -> submit(boardGlyph)));
        HudOrigin.within(HudOrigin.allows(item), () ->
            Privacy.scoped(Privacy.marked(item), () -> submit(counts)));
        for (boolean whitelist : new boolean[]{false, true}) {
            equal(true, output(hotbar, whitelist), "hotbar background");
            equal(true, output(counts, whitelist), "hotbar item-atlas blit");
            equal(true, output(health, whitelist), "health bars");
            equal(!hideScoreboard, output(boardFill, whitelist), "scoreboard background");
            equal(!hideScoreboard, output(boardGlyph, whitelist), "scoreboard text glyph");
            equal(!whitelist, output(unknownMenu, whitelist), "unproven GUI only allowed normally");
            equal(!whitelist, output(unrelatedOverlay, whitelist), "scope stops after exact scoreboard draw");
        }
        // Even a formerly approved/shared element must be hidden if later submitted in a private draw.
        HudOrigin.scoreboard(true, () -> submit(item));
        equal(false, output(item, false), "private mask priority (normal world)");
        equal(false, output(item, true), "private mask priority (whitelist)");
        HudOrigin.end();
    }
    public static void main(String[] args) {
        frame(true);
        frame(false);
        frame(true);
        Privacy.clearTags();
        equal(false, HudOrigin.visible(false, false, true), "unknown blur fails closed");
        System.out.println("PASS: "+checks+" scoreboard/hotbar isolation checks");
    }
}
