package local.obsprivacy;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;

/** Explicit, exact vanilla screen classes; never opt custom subclasses in. */
public final class ContainerVisibility {
    private ContainerVisibility() {}

    public static boolean isAllowed(Class<?> screenClass, boolean showInventory, boolean showContainers) {
        // These are the player inventory screens, not the player slots rendered
        // along with a chest-style screen on the explicitly opted-in feed.
        if (screenClass == InventoryScreen.class || screenClass == CreativeModeInventoryScreen.class) {
            return showInventory;
        }
        // Generic 9xN also backs many server GUIs, including SkyBlock menus.
        return showContainers &&
            (screenClass == ContainerScreen.class || screenClass == ShulkerBoxScreen.class ||
             screenClass == HopperScreen.class || screenClass == DispenserScreen.class);
    }
}
