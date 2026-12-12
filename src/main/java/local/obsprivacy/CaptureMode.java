package local.obsprivacy;

public enum CaptureMode {
    OFF, WORLD, HUD, INVENTORY, MENU;

    public static CaptureMode choose(boolean world, boolean screen, boolean overlay,
                                     boolean inventory, boolean showInventory, boolean hideAll) {
        return choose(world,screen,overlay,inventory && showInventory,hideAll);
    }

    public static CaptureMode choose(boolean world, boolean screen, boolean overlay,
                                     boolean allowedScreen, boolean hideAll) {
        return chooseWithMenus(world, screen, overlay, allowedScreen, false, hideAll);
    }

    public static CaptureMode chooseWithMenus(boolean world, boolean screen, boolean overlay,
                                     boolean allowedInventory, boolean allowedMenu, boolean hideAll) {
        if (!world) return OFF;
        if (hideAll || overlay) return WORLD;
        if (!screen) return HUD;
        return allowedInventory ? INVENTORY : allowedMenu ? MENU : WORLD;
    }
}
