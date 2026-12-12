package local.obsprivacy;

public final class MenuPolicyTest {
    private static int count;
    private static void check(boolean ok,String msg) {
        if(!ok) throw new AssertionError(msg);
        count++;
    }
    public static void main(String[] args) {
        for (int i=0;i<64;i++) {
            boolean world=(i&1)!=0, screen=(i&2)!=0, overlay=(i&4)!=0, inv=(i&8)!=0, menu=(i&16)!=0, all=(i&32)!=0;
            var desired=!world?CaptureMode.OFF:all||overlay?CaptureMode.WORLD:!screen?CaptureMode.HUD:
                inv?CaptureMode.INVENTORY:menu?CaptureMode.MENU:CaptureMode.WORLD;
            check(CaptureMode.chooseWithMenus(world,screen,overlay,inv,menu,all)==desired,"mode precedence "+i);
        }
        for(var origin:HudOrigin.Origin.values())
            check(HudOrigin.eligibleMenu(origin)==(origin==HudOrigin.Origin.GAMEPLAY
                ||origin==HudOrigin.Origin.VANILLA||origin==HudOrigin.Origin.MENU),"opt-in still filters: "+origin);

        Object menu=new Object(), unapproved=new Object(), direct=new Object(), nested=new Object(), addon=new Object();
        HudOrigin.begin(true);
        check(HudOrigin.extractedMenuTicket()==-1,"no permit by default");
        HudOrigin.menu(menu,42,() -> {
            HudOrigin.isolateNestedScreen(menu,() -> HudOrigin.record(direct));
            HudOrigin.isolateNestedScreen(unapproved,() -> HudOrigin.record(nested));
            HudOrigin.untrusted(() -> HudOrigin.record(addon));
        });
        check(HudOrigin.extractedMenuTicket()==42,"permit bound to extraction");
        check(HudOrigin.origin(direct)==HudOrigin.Origin.MENU,"exact extraction");
        check(HudOrigin.origin(nested)==HudOrigin.Origin.UNKNOWN,"nested wrapper blocked");
        check(HudOrigin.origin(addon)==HudOrigin.Origin.UNKNOWN,"external callback blocked");
        HudOrigin.end();
        check(HudOrigin.extractedMenuTicket()==-1,"after frame ticket removed");
        System.out.println("PASS: "+count+" Esc/config capture, identity scope and visibility precedence checks.");
    }
}
