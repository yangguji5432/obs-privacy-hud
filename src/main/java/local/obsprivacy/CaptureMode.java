package local.obsprivacy;

public enum CaptureMode {
    OFF, WORLD, HUD, INVENTORY;

    public static CaptureMode choose(boolean world, boolean screen, boolean overlay,
                                     boolean inventory, boolean showInventory, boolean hideAll) {
        return choose(world,screen,overlay,inventory && showInventory,hideAll);
    }

    public static CaptureMode choose(boolean world, boolean screen, boolean overlay,
                                     boolean allowedScreen, boolean hideAll) {
        if (!world) return OFF;
        if (hideAll || overlay) return WORLD;
        if (!screen) return HUD;
        return allowedScreen ? INVENTORY : WORLD;
    }
}
