package local.obsprivacy;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public final class ContainerRevokeTest {
    private static int n;
    private static void ok(boolean yes,String label) { if(!yes) throw new AssertionError(label); n++; }
    public static void main(String[] args) {
        var previous=new Privacy.Settings();
        var next=new Privacy.Settings();
        ok(!previous.showContainers,"new and migrated settings default to private containers");
        next.showContainers=true;
        ok(!Privacy.tightensPrivacy(previous,next),"opening permissions requires no revocation");
        ok(Privacy.tightensPrivacy(next,previous),"closing container opt-in invalidates stale/protected frames");
        var chest=ContainerVisibility.isAllowed(ContainerScreen.class,false,true);
        ok(chest,"explicit container-only opt in");
        ok(!ContainerVisibility.isAllowed(InventoryScreen.class,false,true),"container opt in does not show player inventory");
        ok(CaptureMode.choose(true,true,false,chest,false)==CaptureMode.INVENTORY,"allowed chest uses safe GUI replay");
        ok(CaptureMode.choose(true,true,false,chest,true)==CaptureMode.WORLD,"hide-all wins even when containers allowed");
        ok(CaptureMode.choose(true,true,true,chest,false)==CaptureMode.WORLD,"overlay wins over container");
        ok(CaptureMode.choose(true,true,false,false,false)==CaptureMode.WORLD,"unproven screen identity stays private");
        System.out.println("PASS: "+n+" container opt-in precedence and revocation checks.");
    }
}
