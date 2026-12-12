import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.knot.Knot;
import sun.misc.Unsafe;

/** Executes the actual Mod Menu config action against a test-only windowless Gui. */
public final class KnotMenuSmoke {
    private static int checks;
    private static void check(boolean value,String label) {
        if (!value) throw new AssertionError(label);
        checks++;
    }
    private static Field field(Class<?> owner,String name) throws Exception {
        var field=owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        var cl=new Knot(EnvType.CLIENT).init(new String[]{"--gameDir",System.getProperty("user.dir"),"--version","26.3"});
        var fabric=FabricLoader.getInstance();
        var unsafe=(Unsafe)field(Unsafe.class,"theUnsafe").get(null);
        var initializer=fabric.getEntrypointContainers("client",ClientModInitializer.class).stream()
            .filter(c->c.getProvider().getMetadata().getId().equals("obsprivacy")).findFirst().orElseThrow().getEntrypoint();
        initializer.onInitializeClient();
        var privacy=initializer.getClass();
        var opts=privacy.getField("settings").get(null);
        var enabled=opts.getClass().getField("showMenus");
        var screen=cl.loadClass("net.minecraft.client.gui.screens.Screen");
        var gui=cl.loadClass("net.minecraft.client.gui.Gui");
        var client=cl.loadClass("net.minecraft.client.Minecraft");
        var pause=cl.loadClass("net.minecraft.client.gui.screens.PauseScreen");
        var menu=cl.loadClass("local.obsprivacy.MenuVisibility");
        var options=cl.loadClass("local.obsprivacy.ObsSettingsScreen");
        var allowed=menu.getMethod("allowed",opts.getClass(),screen,Object.class);
        var allowedAt=menu.getMethod("allowedAt",opts.getClass(),screen,Object.class,long.class);
        var ticket=menu.getMethod("ticket");
        var epoch=privacy.getMethod("outputRevision");
        var modsScreen=cl.loadClass("com.terraformersmc.modmenu.gui.ModsScreen");
        check(Arrays.stream(modsScreen.getDeclaredMethods()).anyMatch(m -> m.getName().contains("obsprivacy$openConfig")),"actual ModsScreen has install wrapper");
        check(Arrays.stream(modsScreen.getDeclaredMethods()).anyMatch(m -> m.getName().contains("obsprivacy$factory")),"actual ModsScreen has factory wrapper");

        Object c=unsafe.allocateInstance(client), g=unsafe.allocateInstance(gui), mods=unsafe.allocateInstance(modsScreen);
        field(client,"instance").set(null,c);
        field(client,"gui").set(c,g);
        field(modsScreen,"modScreenErrors").set(mods,new java.util.HashMap<>());
        field(screen,"minecraft").set(mods,c);
        var set=gui.getMethod("setScreen",screen);
        var get=gui.getMethod("screen");
        var launch=modsScreen.getMethod("safelyOpenConfigScreen",String.class);
        var modMenu=cl.loadClass("com.terraformersmc.modmenu.ModMenu");
        var api=(Class<Object>)cl.loadClass("com.terraformersmc.modmenu.api.ModMenuApi");
        var factoryType=cl.loadClass("com.terraformersmc.modmenu.api.ConfigScreenFactory");
        var configs=(Map<String,Object>)field(modMenu,"configScreenFactories").get(null);
        Object configA=unsafe.allocateInstance(cl.loadClass("com.terraformersmc.modmenu.gui.ModMenuOptionsScreen"));
        Object configB=unsafe.allocateInstance(configA.getClass());
        Object fullPause=unsafe.allocateInstance(pause), overlayPause=unsafe.allocateInstance(pause);
        field(pause,"showPauseMenu").setBoolean(fullPause,true);
        configs.put("test_valid",proxy(cl,factoryType,configA));
        configs.put("test_mods",proxy(cl,factoryType,mods));
        configs.put("test_none",proxy(cl,factoryType,null));
        var bridge=fabric.getEntrypointContainers("modmenu",api).stream()
            .filter(p->p.getProvider().getMetadata().getId().equals("obsprivacy")).findFirst().orElseThrow().getEntrypoint();
        configs.put("obsprivacy",api.getMethod("getModConfigScreenFactory").invoke(bridge));

        check(!enabled.getBoolean(opts),"runtime default OFF");
        set.invoke(g,mods);
        launch.invoke(mods,"test_valid");
        check(get.invoke(g)==configA && !(boolean)allowed.invoke(null,opts,configA,configA),"disabled changes no local navigation");
        enabled.setBoolean(opts,true);
        check(!(boolean)allowed.invoke(null,opts,configA,configA),"enabling after direct navigation does not grant credit");
        check((boolean)allowed.invoke(null,opts,fullPause,fullPause),"exact vanilla Esc");
        check(!(boolean)allowed.invoke(null,opts,overlayPause,overlayPause),"pause without menu excluded");
        check(!(boolean)allowed.invoke(null,opts,fullPause,overlayPause),"wrong extracted pause");
        set.invoke(g,mods);
        check(!(boolean)allowed.invoke(null,opts,mods,mods),"plain mod list excluded");
        launch.invoke(mods,"test_valid");
        check(get.invoke(g)==configA && (boolean)allowed.invoke(null,opts,configA,configA),"real Mod Menu opening particular config instance");
        long frame=(long)ticket.invoke(null);
        check((boolean)allowedAt.invoke(null,opts,configA,configA,frame),"allow matching extraction ticket");
        check(!(boolean)allowed.invoke(null,opts,configB,configA),"same class not same instance");
        long displayed=(long)epoch.invoke(null);
        set.invoke(g,configB);
        check((long)epoch.invoke(null)==displayed+1 && !(boolean)allowed.invoke(null,opts,configB,configB),
            "nested config retires sender and stays private");
        set.invoke(g,configA);
        check(!(boolean)allowedAt.invoke(null,opts,configA,configA,frame),"reused instance is not reauthorized");
        launch.invoke(mods,"test_valid");
        check(!(boolean)allowed.invoke(null,opts,configA,configA),"inactive ModsScreen cannot authorize");

        set.invoke(g,mods);
        var direct=modMenu.getMethod("getConfigScreen",String.class,screen).invoke(null,"test_valid",mods);
        set.invoke(g,direct);
        check(!(boolean)allowed.invoke(null,opts,configA,configA),"direct factory call is not the config action");
        for(String name: new String[]{"ChatScreen","ConfirmScreen","DisconnectedScreen","multiplayer.JoinMultiplayerScreen",
                "worldselection.SelectWorldScreen","inventory.InventoryScreen","inventory.ContainerScreen"}) {
            Object privateScreen=unsafe.allocateInstance(cl.loadClass("net.minecraft.client.gui.screens."+name));
            configs.put("test_private",proxy(cl,factoryType,privateScreen));
            set.invoke(g,mods);
            launch.invoke(mods,"test_private");
            check(get.invoke(g)==privateScreen && !(boolean)allowed.invoke(null,opts,privateScreen,privateScreen),
                "vanilla private screen remains private even if returned by a config factory: "+name);
        }
        for(String id:new String[]{"test_mods","test_none"}) {
            set.invoke(g,mods);
            launch.invoke(mods,id);
            check(get.invoke(g)==mods && !(boolean)allowed.invoke(null,opts,mods,mods),"plain mod list not authorized by "+id);
        }

        set.invoke(g,mods);
        field(gui,"fixture$extraTransition").set(g,(Runnable)() -> {
            try { set.invoke(g,configA); } catch (Exception ex) { throw new AssertionError(ex); }
        });
        launch.invoke(mods,"test_valid");
        check(get.invoke(g)==configA && !(boolean)allowed.invoke(null,opts,configA,configA),"nested reentry to same instance still denied");
        set.invoke(g,mods);
        launch.invoke(mods,"obsprivacy");
        Object own=get.invoke(g);
        check(own!=null && own.getClass()==options && (boolean)allowed.invoke(null,opts,own,own),"actual OBS mod registered Mod Menu factory");
        Object ownViaPause=unsafe.allocateInstance(options);
        set.invoke(g,fullPause);
        menu.getMethod("openOwnFromPause",gui,screen,options).invoke(null,g,fullPause,ownViaPause);
        check(get.invoke(g)==ownViaPause && (boolean)allowed.invoke(null,opts,ownViaPause,ownViaPause),"Esc OBS settings uses same scoped private policy");
        opts.getClass().getField("allHud").setBoolean(opts,true);
        check(!(boolean)allowed.invoke(null,opts,ownViaPause,ownViaPause) && !(boolean)allowed.invoke(null,opts,fullPause,fullPause),
            "only-world overrides both");
        System.out.println("PASS: "+checks+" exact Fabric/Mod Menu launch, private routing, and revocation cases. Real config action; fixture replaces GUI window/input side effects.");
    }
    private static Object proxy(ClassLoader loader,Class<?> factory,Object result) {
        return Proxy.newProxyInstance(loader,new Class<?>[]{factory},(p,m,a)->result);
    }
}
