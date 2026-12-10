package local.obsprivacy;

public final class WorldFrameTest {
    private static int n;
    static void check(boolean actual, String label) {
        if(!actual) throw new AssertionError(label);
        ++n;
    }
    public static void main(String[] args) {
        Object gui=new Object(), other=new Object();
        check(!WorldFrame.claim(gui),"Unproven GUI never captures");
        WorldFrame.within(gui,false,()->check(!WorldFrame.claim(gui),"Non-world mode closes presentation"));
        WorldFrame.within(null,true,()->check(!WorldFrame.claim(gui),"Missing renderer not authorized"));
        WorldFrame.within(gui,true,()->{
            check(!WorldFrame.claim(other),"Permission bound to actual renderer receiver");
            WorldFrame.within(other,false,()->check(!WorldFrame.claim(gui),"Unknown nested GUI cannot use previous frame"));
            check(WorldFrame.claim(gui),"Matching proven world can capture");
            check(!WorldFrame.claim(gui),"Permit cannot be reused for a recursive GUI draw");
        });
        check(!WorldFrame.claim(gui),"No permission leaks between frames");
        try {
            WorldFrame.within(gui,true,()->{throw new IllegalStateException("aborted draw");});
        } catch(IllegalStateException expected) {}
        check(!WorldFrame.claim(gui),"Exception clears unused proof");
        System.out.println("PASS: "+n+" fail-closed 26.2 in-world frame checks.");
    }
}
