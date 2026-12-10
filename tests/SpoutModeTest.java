package local.obsprivacy;

public final class SpoutModeTest {
    private static int n;
    static void ok(boolean v,String label) { if(!v)throw new AssertionError(label);++n; }
    public static void main(String[] a) {
        ok(SpoutNative.platformSupported("Windows 11","amd64"),"Windows desktop platform");
        ok(SpoutNative.platformSupported("Windows 10","x86_64"),"Windows alias");
        ok(!SpoutNative.platformSupported("Windows 11","aarch64"),"No Windows ARM load");
        ok(!SpoutNative.platformSupported("Linux","x86_64"),"No unsupported Unix load");
        ok(SpoutOutput.name().equals("OBS Privacy HUD - Minecraft"),"Sustains exact OBS sender");
        if (!SpoutOutput.supportsPlatform()) {
            var output = new SpoutOutput();
            output.begin(true,Privacy.outputRevision(),60);
            ok(!output.reserve(),"Unsupported systems never capture even if a world is ready");
            ok(SpoutOutput.status().contains("Windows x64"),"Display unsupported-platform reason");
        }

        var pace=new SpoutPacing();
        ok(!pace.active()&&!pace.reserve(1),"Spout cannot reserve before a valid world is known");
        ok(pace.begin(true,2,60) && pace.active() && pace.reserve(1),"Spout auto-starts in first world");
        ok(!pace.reserve(2) && pace.reserve(16_666_669),"60 fps target owns its own clock");
        ok(pace.begin(true,3,60) && pace.reserve(16_666_670),"privacy revoke retires old sender immediately");
        ok(pace.begin(false,4,60) && !pace.reserve(1_000_000_000),"no world unregisters rather than sends a menu");
        ok(!pace.begin(true,4,30) && pace.reserve(1_000_000_001),"valid world resumes independently at new target rate");
        ok(!pace.reserve(1_016_666_669),"30 fps does not run at 60 fps");
        pace.retired(1_001_000_000);
        ok(SpoutPacing.REOPEN_NS == 180_000_000L,"Maintain the OBS 31 disconnection grace period");
        ok(pace.waiting(1_001_000_001) && !pace.reserve(1_061_000_000),"wait for older OBS to discard same-size cached texture");
        ok(pace.reserve(1_001_000_000+SpoutPacing.REOPEN_NS),"publish again after disconnection gap");

        ok(CaptureBudget.size(CaptureBudget.Resolution.P540,1920,1080).equals(new CaptureBudget.Size(960,540)),"540p");
        ok(CaptureBudget.size(CaptureBudget.Resolution.P720,2560,1440).equals(new CaptureBudget.Size(1280,720)),"720p");
        ok(CaptureBudget.size(CaptureBudget.Resolution.P1080,3840,2160).equals(new CaptureBudget.Size(1920,1080)),"1080p");
        ok(CaptureBudget.size(CaptureBudget.Resolution.NATIVE,1432,983).equals(new CaptureBudget.Size(1432,983)),"Native");
        ok(CaptureBudget.size(CaptureBudget.Resolution.P720,2000,800).equals(new CaptureBudget.Size(1280,512)),"No stretching");
        ok(CaptureBudget.size(CaptureBudget.Resolution.P1080,800,450).equals(new CaptureBudget.Size(800,450)),"No upsampling");
        System.out.println("PASS: "+n+" Spout privacy boundary, capture dimension, platform and pacing checks.");
    }
}
