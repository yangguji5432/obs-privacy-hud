package local.obsprivacy;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;

public final class ContainerVisibilityTest {
    private static final class ModdedChest extends ContainerScreen {
        private ModdedChest() { super(null, null, null); }
    }

    public static void main(String[] args) {
        for (Class<?> screen : new Class<?>[] {
                ContainerScreen.class, ShulkerBoxScreen.class, HopperScreen.class, DispenserScreen.class}) {
            verify(screen, false, false, false);
            verify(screen, true, false, false);
            verify(screen, false, true, true);
            verify(screen, true, true, true);
        }
        for (Class<?> screen : new Class<?>[] {InventoryScreen.class, CreativeModeInventoryScreen.class}) {
            verify(screen, false, false, false);
            verify(screen, false, true, false);
            verify(screen, true, false, true);
            verify(screen, true, true, true);
        }
        for (Class<?> screen : new Class<?>[] {null, ChatScreen.class, MerchantScreen.class, FurnaceScreen.class, ModdedChest.class})
            verify(screen, true, true, false);
        System.out.println("PASS: 29 container and inventory policy checks using real 26.3 screen classes");
    }

    private static void verify(Class<?> screen, boolean inventory, boolean containers, boolean expected) {
        if (ContainerVisibility.isAllowed(screen, inventory, containers) != expected)
            throw new AssertionError("Unexpected permission for " + screen + " (inventory=" + inventory +
                ", containers=" + containers + ")");
    }
}
