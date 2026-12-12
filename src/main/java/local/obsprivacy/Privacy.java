package local.obsprivacy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

public final class Privacy implements ClientModInitializer {
    public static final System.Logger LOG = System.getLogger("OBS Privacy HUD");
    static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    public static volatile Settings settings = new Settings();
    private static volatile boolean configurationReady;
    private static final AtomicLong OUTPUT_REVISION = new AtomicLong();
    private static final ThreadLocal<Integer> scopes = ThreadLocal.withInitial(() -> 0);
    private static final Set<Object> PRIVATE = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    public static final class Settings {
        public boolean chat = true, scoreboard = true, tab = true, debugText = true;
        public boolean allHud = false, showInventory = false, showContainers = false;
        public boolean showMenus = false; // Explicit opt-in for Esc and directly opened Mod Menu config screens.
        public boolean showModHud = true; // Absent in Alpha.12; preserve its normal-play output.
        public boolean economy = true; // Legacy setting: false meant native quality.
        public CaptureBudget.Profile profile; // Alpha.6 presets, for migration.
        public CaptureBudget.Resolution resolution;
        public int fps = 20; // Legacy key, kept at an alpha.6-compatible value.
        public int captureRate;

        public int captureFps() { return CaptureBudget.fps(captureRate == 0 ? fps : captureRate); }
        public CaptureBudget.Resolution captureResolution() {
            return resolution != null ? resolution : CaptureBudget.migrate(profile,economy);
        }

        private void normalizeCaptureSettings() {
            captureRate = captureFps();
            if (fps < 1 || fps > 30) fps = 20;
            resolution = captureResolution();
            // Keep legacy resolution fields meaningful if the JAR is rolled back.
            profile = switch (resolution) {
                case P540 -> CaptureBudget.Profile.SMOOTH;
                case P720 -> CaptureBudget.Profile.ECONOMY;
                case P1080, NATIVE -> CaptureBudget.Profile.QUALITY;
            };
            economy = profile != CaptureBudget.Profile.QUALITY;
        }
    }

    @Override public void onInitializeClient() {
        Path config = FabricLoader.getInstance().getConfigDir();
        try {
            Files.createDirectories(config);
            Path file = config.resolve("obsprivacy.json");
            if (Files.exists(file)) {
                // Only current settings are read. Ignore unknown legacy keys, and do
                // not rewrite an existing config or touch any other files at startup.
                Settings parsed = JSON.fromJson(Files.readString(file), Settings.class);
                if (parsed == null) throw new IllegalArgumentException("Empty configuration");
                settings = parsed;
            }
            settings.normalizeCaptureSettings();
            if (!Files.exists(file)) Files.writeString(file, JSON.toJson(settings));
            configurationReady = true;
        } catch (Exception e) {
            configurationReady = false;
            revokeOutput();
            LOG.log(System.Logger.Level.ERROR, "Spout2 is inactive because OBS Privacy HUD could not read its settings", e);
        }
    }

    public static boolean saveSettings(Settings updated) {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("obsprivacy.json");
        Path temp = null;
        try {
            updated.normalizeCaptureSettings();
            temp = Files.createTempFile(file.getParent(), "obsprivacy-", ".tmp");
            Files.writeString(temp, JSON.toJson(updated));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            Settings previous = settings;
            // Retire that share handle before any further copy under a stricter policy.
            if (tightensPrivacy(previous,updated)) revokeOutput();
            if (!updated.showMenus || updated.allHud) MenuVisibility.forgetConfiguration();
            settings = updated;
            configurationReady = true;
            return true;
        } catch (Exception e) {
            LOG.log(System.Logger.Level.WARNING, "Unable to save OBS Privacy HUD options", e);
            return false;
        } finally {
            if (temp != null) try { Files.deleteIfExists(temp); } catch (Exception ignored) {}
        }
    }

    static boolean tightensPrivacy(Settings previous, Settings updated) {
        return (updated.allHud && !previous.allHud) ||
            (!updated.showInventory && previous.showInventory) ||
            (!updated.showContainers && previous.showContainers) ||
            (!updated.showModHud && previous.showModHud) ||
            (!updated.showMenus && previous.showMenus) ||
            (updated.chat && !previous.chat) || (updated.scoreboard && !previous.scoreboard) ||
            (updated.tab && !previous.tab) || (updated.debugText && !previous.debugText);
    }

    public static Settings editableSettings() { return JSON.fromJson(JSON.toJson(settings), Settings.class); }
    static boolean configurationReady() { return configurationReady; }
    public static boolean collectHud() { return configurationReady && SpoutOutput.supportsPlatform(); }
    public static long outputRevision() { return OUTPUT_REVISION.get(); }
    public static void revokeOutput() { OUTPUT_REVISION.incrementAndGet(); }

    public static void scoped(boolean active, Runnable action) {
        if (!active) { action.run(); return; }
        int previous = scopes.get();
        scopes.set(previous + 1);
        try { action.run(); } finally { scopes.set(previous); }
    }
    public static void mark(Object state) { if (scopes.get() != 0) PRIVATE.add(state); }
    public static boolean marked(Object state) { return PRIVATE.contains(state); }
    public static void clearTags() { PRIVATE.clear(); }
}
