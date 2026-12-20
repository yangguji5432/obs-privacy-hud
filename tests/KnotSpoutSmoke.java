import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.knot.Knot;

public final class KnotSpoutSmoke {
    private static final String EXPECTED_MOD = "1.0.1";
    private static final String OLD_TOKEN = "0000000000000000000000000000000000000000\n";
    private static final InetAddress LOOPBACK = InetAddress.getLoopbackAddress();
    private static void check(boolean v, String label) {
        if (!v) throw new AssertionError(label);
    }
    private static int availablePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0,1,LOOPBACK)) { return socket.getLocalPort(); }
    }
    private static void verifyPort(int port, InetAddress ip) throws Exception {
        try (ServerSocket socket = new ServerSocket(port,1,ip)) {
            check(socket.isBound(), "A previous listener must not hold the old port");
        }
    }

    public static void main(String[] a) throws Exception {
        var caseName = a[0];
        var config = Path.of("config");
        Files.createDirectory(config);
        int retiredPort = caseName.equals("fresh") ? 28763 : availablePort();
        var legacyUrl = "http://127.0.0.1:" + retiredPort + "/old-placeholder\n";
        var prefs = config.resolve("obsprivacy.json");
        var token = config.resolve("obsprivacy-token.txt");
        var url = config.resolve("obsprivacy-url.txt");
        String raw = null;
        if (!caseName.equals("fresh")) {
            raw = """
                {"captureRate":60,"resolution":"P1080","chat":false,"scoreboard":true,
                 "showInventory":true,"showContainers":true,"port":%d,"jpegQuality":50%s}
                """.formatted(retiredPort,switch (caseName) {
                    case "true", "false" -> ",\"spout\":"+caseName;
                    case "absent", "invalid" -> "";
                    case "mod-off" -> ",\"showModHud\":false";
                    default -> throw new IllegalArgumentException(caseName);
                });
            if (caseName.equals("invalid")) raw = "{Malformed";
            Files.writeString(prefs,raw);
            Files.writeString(token,OLD_TOKEN);
            Files.writeString(url,legacyUrl);
        }

        var knot = new Knot(EnvType.CLIENT);
        var loader = knot.init(new String[] {"--gameDir",System.getProperty("user.dir"),"--version","26.3"});
        var fabric = FabricLoader.getInstance();
        check(fabric.getModContainer("obsprivacy").orElseThrow().getMetadata().getVersion().getFriendlyString().equals(EXPECTED_MOD),
            "Smoke must run the actual final v1.0.1 JAR");
        var entry = fabric.getEntrypoints("client",ClientModInitializer.class).stream()
            .filter(mod -> mod.getClass().getName().equals("local.obsprivacy.Privacy"))
            .findFirst().orElseThrow();
        entry.onInitializeClient();
        Class<?> privacy = entry.getClass();
        Object settings = privacy.getField("settings").get(null);
        Class<?> options = settings.getClass();
        boolean fresh=caseName.equals("fresh");
        boolean invalid=caseName.equals("invalid");
        check(options.getMethod("captureFps").invoke(settings).equals(fresh||invalid?30:60),"Migrated FPS");
        check(options.getMethod("captureResolution").invoke(settings).toString().equals(fresh||invalid?"P540":"P1080"),"Migrated resolution");
        check(options.getField("chat").getBoolean(settings)==(fresh||invalid),"Migrated chat toggle");
        check(options.getField("scoreboard").getBoolean(settings),"Scoreboard remains hidden");
        check(options.getField("showContainers").getBoolean(settings)==!(fresh||invalid),"Migrated containers");
        check(options.getField("showInventory").getBoolean(settings)==!(fresh||invalid),"Migrated inventory");
        check(options.getField("showModHud").getBoolean(settings)==!caseName.equals("mod-off"), "Mod HUD default/migration");
        var ready=privacy.getDeclaredMethod("configurationReady");
        ready.setAccessible(true);
        check(ready.invoke(null).equals(!invalid),"Malformed config does not enable Spout with unknown settings");
        // Resolve the custom Button against the real client without booting a graphical window.
        var control = Class.forName("local.obsprivacy.ObsSettingsScreen$Control",false,loader);
        check(control.getSuperclass().getName().equals("net.minecraft.client.gui.components.Button"),
            "Settings controls use vanilla buttons");
        var output = loader.loadClass("local.obsprivacy.SpoutOutput");
        if (!invalid && (boolean) output.getMethod("supportsPlatform").invoke(null)) {
            var sender = output.getConstructor().newInstance();
            var state = output.getDeclaredMethod("state");
            state.setAccessible(true);
            output.getMethod("begin",boolean.class,long.class,int.class).invoke(sender,true,1L,30);
            check(state.invoke(null).toString().equals("STARTING"), "No live status before first send");
            output.getMethod("close").invoke(sender);
            check(state.invoke(null).toString().equals("IDLE"), "Closing clears the sender status");
        }
        if (fresh) {
            try (var files=Files.list(config)) {
                check(files.map(p -> p.getFileName().toString()).sorted().toList().equals(List.of("obsprivacy.json")),
                    "Fresh startup creates only the settings JSON");
            }
        } else {
            check(Files.readString(prefs).equals(raw),"Existing preferences byte-identical after migration");
            check(Files.readString(token).equals(OLD_TOKEN),"Old token file untouched");
            check(Files.readString(url).equals(legacyUrl),"Old URL file untouched");
        }
        // Test both IPv4 and IPv6 loopback binds. A Java listener created by this mod
        // would make at least one bind fail while the real entrypoint is still alive.
        verifyPort(retiredPort,InetAddress.getByName("127.0.0.1"));
        if (!Boolean.getBoolean("java.net.preferIPv4Stack")) verifyPort(retiredPort,InetAddress.getByName("::1"));
        check(Thread.getAllStackTraces().keySet().stream().noneMatch(
            t -> t.getName().startsWith("OBS Privacy JPEG") || t.getName().equals("HTTP-Dispatcher")),
            "No old HTTP or JPEG workers");

        if (!fresh && !invalid) {
            Object next = privacy.getMethod("editableSettings").invoke(null);
            Field showContainers = options.getField("showContainers");
            showContainers.setBoolean(next,false);
            long before = (long) privacy.getMethod("outputRevision").invoke(null);
            check(privacy.getMethod("saveSettings",options).invoke(null,next).equals(true),"Real setting save");
            long after = (long) privacy.getMethod("outputRevision").invoke(null);
            check(after==before+1,"A stricter saved policy revokes the current surface");
            check(!Files.readString(prefs).contains("\"spout\""),"Explicit save writes current settings only");
            check(Files.readString(token).equals(OLD_TOKEN) && Files.readString(url).equals(legacyUrl),"Explicit save does not alter retired sidecar files");
            if (!caseName.equals("mod-off")) {
                Object hideMods = privacy.getMethod("editableSettings").invoke(null);
                options.getField("showModHud").setBoolean(hideMods,false);
                check(privacy.getMethod("saveSettings",options).invoke(null,hideMods).equals(true),"Save the one global mod switch");
                check((long)privacy.getMethod("outputRevision").invoke(null)==after+1,"Switching mods off revokes the first old surface");
            }
        }

        for (String[] pair: new String[][] {
            {"net.minecraft.client.gui.Hud","obsprivacy$scoreboardText"},
            {"net.minecraft.client.gui.Hud","obsprivacy$scoreboardBackground"},
            {"net.minecraft.client.gui.Gui","obsprivacy$begin"},
            {"net.minecraft.client.renderer.state.gui.GuiRenderState","obsprivacy$item"},
            {"net.minecraft.client.gui.render.GuiRenderer","obsprivacy$capture"},
            {"net.minecraft.client.gui.screens.PauseScreen","obsprivacy$options"}
        }) {
            var type=Class.forName(pair[0],false,loader);
            check(java.util.Arrays.stream(type.getDeclaredMethods()).anyMatch(m -> m.getName().contains(pair[1])),
                "Fabric must apply mixin: "+pair[0]+" / "+pair[1]);
        }
        if (a.length>1) verifyFabricCallbacks(loader);
        System.out.println("PASS: "+caseName+" configuration, no legacy loopback listener or workers, and six real 26.3 Fabric transformations without rendering.");
    }

    private static void verifyFabricCallbacks(ClassLoader cl) throws Exception {
        var origin = cl.loadClass("local.obsprivacy.HudOrigin");
        var originType=cl.loadClass("local.obsprivacy.HudOrigin$Origin");
        var inside = origin.getMethod("within",originType,Runnable.class);
        var get = origin.getMethod("origin",Object.class);
        var record = origin.getMethod("record",Object.class);
        var begin = origin.getMethod("begin",boolean.class);
        var gameplay=originType.getField("GAMEPLAY").get(null);
        var vanillaScreen=originType.getField("SCREEN").get(null);

        var graphics=cl.loadClass("net.minecraft.client.gui.GuiGraphicsExtractor");
        var delta=cl.loadClass("net.minecraft.client.DeltaTracker");
        var screen=cl.loadClass("net.minecraft.client.gui.screens.Screen");
        var idType=cl.loadClass("net.minecraft.resources.Identifier");
        var createId=idType.getMethod("fromNamespaceAndPath",String.class,String.class);
        var hud=cl.loadClass("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement");
        var layer=cl.loadClass("net.fabricmc.fabric.impl.client.rendering.hud.HudLayer");
        var root=cl.loadClass("net.fabricmc.fabric.impl.client.rendering.hud.HudElementRegistryImpl$RootLayer");
        check(java.util.Arrays.stream(root.getDeclaredMethods()).anyMatch(m->m.getName().contains("obsprivacy$fabricHud")),"real Fabric RootLayer wrapped");
        var factory=cl.loadClass("net.fabricmc.fabric.impl.client.screen.ScreenEventFactory");
        check(java.util.Arrays.stream(factory.getDeclaredMethods()).anyMatch(m->m.getName().contains("obsprivacy$afterExtract")),"real Fabric screen factory wrapped");

        Object ownVanilla=new Object(), foreignHud=new Object(), foreignScreen=new Object();
        int[] calls=new int[3];
        begin.invoke(null,true);
        Object vanilla=java.lang.reflect.Proxy.newProxyInstance(cl,new Class<?>[]{hud},(p,m,args)->{
            calls[0]++; record.invoke(null,ownVanilla); return null;
        });
        Object injected=java.lang.reflect.Proxy.newProxyInstance(cl,new Class<?>[]{hud},(p,m,args)->{
            calls[1]++;
            inside.invoke(null,gameplay,noChecked(() -> record.invoke(null,foreignHud)));
            return null;
        });
        var vanillaLayer=layer.getMethod("ofVanilla",idType).invoke(null,createId.invoke(null,"minecraft","hotbar"));
        var modLayer=layer.getMethod("ofElement",idType,hud).invoke(null,createId.invoke(null,"fixture","test"),injected);
        var actualRoot=root.getConstructor(idType,List.class).newInstance(createId.invoke(null,"minecraft","hotbar"),
            List.of(vanillaLayer,modLayer));
        var extract=root.getMethod("extractRenderState",graphics,delta,hud);
        inside.invoke(null,gameplay,noChecked(() -> extract.invoke(actualRoot,null,null,vanilla)));
        check(get.invoke(null,ownVanilla).toString().equals("GAMEPLAY"),"Original Fabric delegate keeps surrounding vanilla permission");
        check(get.invoke(null,foreignHud).toString().equals("UNKNOWN"),"Actual nested mod registry callback loses permission");

        for (String event : List.of("BeforeExtract","AfterExtract","AfterBackground","AfterForeground")) {
            var type=cl.loadClass("net.fabricmc.fabric.api.client.screen.v1.ScreenEvents$"+event);
            Object callback=java.lang.reflect.Proxy.newProxyInstance(cl,new Class<?>[]{type},(p,m,args)->{
                calls[2]++; record.invoke(null,foreignScreen); return null;
            });
            Object array=java.lang.reflect.Array.newInstance(type,1);
            java.lang.reflect.Array.set(array,0,callback);
            var invoke=factory.getDeclaredMethod("lambda$create"+event+"Event$1",array.getClass(),screen,graphics,int.class,int.class,float.class);
            invoke.setAccessible(true);
            inside.invoke(null,vanillaScreen,noChecked(() -> invoke.invoke(null,array,null,null,0,0,0f)));
        }
        check(get.invoke(null,foreignScreen).toString().equals("UNKNOWN"),"Actual Fabric screen API callbacks lose the permission");
        check(java.util.Arrays.equals(calls,new int[]{1,1,4}),"All mod callbacks still execute normally for local output");
        origin.getMethod("end").invoke(null);
        System.out.println("PASS: Real Fabric API vanilla/registered HUD dispatch, 4 screen callbacks, provenance isolation and unchanged local callback execution.");
    }

    @FunctionalInterface
    private interface Throwing { void call() throws Exception; }
    private static Runnable noChecked(Throwing task) { return () -> {
        try { task.call(); } catch (Exception ex) { throw new IllegalStateException(ex); }
    }; }
}
