package local.obsprivacy;

public final class CaptureBudget {
    private CaptureBudget() {}

    /** Old configuration values, accepted only to preserve existing installations. */
    public enum Profile { SMOOTH, ECONOMY, QUALITY }

    public enum Resolution {
        P540("540p", 960, 540),
        P720("720p", 1280, 720),
        P1080("1080p", 1920, 1080),
        NATIVE("原始", 0, 0);
        public final String label;
        final int maxWidth, maxHeight;
        Resolution(String label, int maxWidth, int maxHeight) {
            this.label = label;
            this.maxWidth = maxWidth;
            this.maxHeight = maxHeight;
        }
    }

    public static Resolution migrate(Profile profile, boolean economy) {
        if (profile == null) return economy ? Resolution.P540 : Resolution.NATIVE;
        return switch (profile) {
            case SMOOTH -> Resolution.P540;
            case ECONOMY -> Resolution.P720;
            case QUALITY -> Resolution.NATIVE;
        };
    }

    public static int fps(int configured) { return configured == 60 ? 60 : 30; }

    public record Size(int width, int height) {}

    public static Size size(Resolution resolution, int w, int h) {
        if (resolution == Resolution.NATIVE || (w <= resolution.maxWidth && h <= resolution.maxHeight))
            return new Size(w,h);
        double factor = Math.min((double)resolution.maxWidth/w,(double)resolution.maxHeight/h);
        return new Size(Math.max(1,(int)Math.round(w*factor)),Math.max(1,(int)Math.round(h*factor)));
    }

    /** Preserve phase under small render jitter; reschedule after a missed interval, not in a burst. */
    public static long next(long now, long deadline, long interval) {
        long late = now - deadline;
        return deadline == 0 || late < 0 || late >= interval ? now+interval : deadline+interval;
    }
}
