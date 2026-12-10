package local.obsprivacy;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

// Loaded only by Mod Menu's optional entrypoint. No Mod Menu symbol is referenced by the client initializer.
public final class ModMenuBridge implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ObsSettingsScreen::new;
    }
}
