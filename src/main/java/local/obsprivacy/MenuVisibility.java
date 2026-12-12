package local.obsprivacy;

import java.security.CodeSource;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

/** Explicitly permitted menu instances. Permission never follows navigation into another screen. */
public final class MenuVisibility {
    private static Screen configuration;
    private static long transition;

    private MenuVisibility() {}

    public static synchronized boolean allowed(Privacy.Settings options, Screen current, Object extracted) {
        return options.showMenus && !options.allHud && current != null && current == extracted
            && (current == configuration || isFullPause(current));
    }

    public static synchronized boolean allowedAt(Privacy.Settings options, Screen current, Object extracted, long ticket) {
        return ticket == transition && allowed(options,current,extracted);
    }

    public static synchronized long ticket() { return transition; }

    public static synchronized void changing(Screen current) {
        if (allowed(Privacy.settings,current,current)) Privacy.revokeOutput();
        configuration = null;
        transition++;
    }

    public static synchronized void forgetConfiguration() {
        configuration = null;
        transition++;
    }

    public static synchronized void finish(long ticket, Screen candidate, Screen installed) {
        // One Gui.setScreen only. A redirect, nested navigation, reuse later, or unsupported class stays hidden.
        if (transition == ticket + 1 && installed == candidate && Privacy.settings.showMenus
                && !Privacy.settings.allHud && isConfigClass(candidate)) configuration = candidate;
    }

    public static void openOwnFromPause(Gui gui, Screen parent, ObsSettingsScreen candidate) {
        long ticket = ticket();
        boolean eligible = gui.screen() == parent && isFullPause(parent);
        gui.setScreen(candidate);
        if (eligible) finish(ticket,candidate,gui.screen());
    }

    private static boolean isFullPause(Screen screen) {
        return screen != null && screen.getClass() == PauseScreen.class && ((PauseScreen)screen).showsPauseMenu();
    }

    private static CodeSource codeOrigin(Class<?> type) {
        var domain = type.getProtectionDomain();
        return domain == null ? null : domain.getCodeSource();
    }

    private static boolean isConfigClass(Screen screen) {
        if (screen == null) return false;
        // A factory cannot use its config launch to share a vanilla screen (or a subclass
        // of a concrete vanilla UI such as chat, confirmation, server list, or inventory).
        // OptionsSubScreen is the abstract vanilla base of Mod Menu's own config UI.
        var client = codeOrigin(Screen.class);
        if (client == null) return false;
        for (Class<?> type = screen.getClass(); type != Screen.class && type != OptionsSubScreen.class;
                type = type.getSuperclass()) {
            var source = codeOrigin(type);
            if (source == null || client.equals(source)) return false;
        }
        return true;
    }
}
