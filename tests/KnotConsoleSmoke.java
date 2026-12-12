import java.lang.reflect.Proxy;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.knot.Knot;

public final class KnotConsoleSmoke {
    private static void check(boolean value,String label) {
        if(!value)throw new AssertionError(label);
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        var knot=new Knot(EnvType.CLIENT);
        var cl=knot.init(new String[]{"--gameDir",System.getProperty("user.dir"),"--version","26.3"});
        var screen=cl.loadClass("local.obsprivacy.ObsSettingsScreen");
        var vanillaScreen=cl.loadClass("net.minecraft.client.gui.screens.Screen");
        check(vanillaScreen.isAssignableFrom(screen) && screen.getConstructor(vanillaScreen)!=null,"settings screen resolves");
        var pause=cl.loadClass("net.minecraft.client.gui.screens.PauseScreen");
        check(Arrays.stream(pause.getDeclaredMethods()).anyMatch(m->m.getName().contains("obsprivacy$options")),"Esc injection applies");
        var api=(Class<Object>)cl.loadClass("com.terraformersmc.modmenu.api.ModMenuApi");
        var bridge=FabricLoader.getInstance().getEntrypointContainers("modmenu",api).stream()
            .filter(c->c.getProvider().getMetadata().getId().equals("obsprivacy")).findFirst().orElseThrow().getEntrypoint();
        check(api.getMethod("getModConfigScreenFactory").invoke(bridge)!=null,"Mod Menu creates an available factory");

        var widgetType=cl.loadClass("local.obsprivacy.ConsoleButton");
        var boxType=cl.loadClass("local.obsprivacy.ConsoleLayout$Box");
        var boxCtor=boxType.getDeclaredConstructor(int.class,int.class,int.class,int.class);
        boxCtor.setAccessible(true);
        var box=boxCtor.newInstance(0,0,100,20);
        var kind=cl.loadClass("local.obsprivacy.ConsoleButton$Kind");
        var toggler=kind.getDeclaredField("TOGGLE");
        toggler.setAccessible(true);
        var press=cl.loadClass("net.minecraft.client.gui.components.Button$OnPress");
        int[] invokes={0};
        var listener=Proxy.newProxyInstance(cl,new Class<?>[]{press},(p,m,a)->{ invokes[0]++;return null; });
        var ctor=widgetType.getDeclaredConstructor(boxType,String.class,cl.loadClass("net.minecraft.client.gui.Font"),kind,press);
        ctor.setAccessible(true);
        var widget=ctor.newInstance(box,"背包",null,toggler.get(null),listener);
        var tabType=cl.loadClass("net.minecraft.client.gui.navigation.FocusNavigationEvent$TabNavigation");
        var tab=tabType.getConstructor(boolean.class).newInstance(true);
        var base=cl.loadClass("net.minecraft.client.gui.components.AbstractWidget");
        var path=base.getMethod("nextFocusPath",cl.loadClass("net.minecraft.client.gui.navigation.FocusNavigationEvent"));
        var state=widgetType.getDeclaredMethod("state",String.class,boolean.class,boolean.class);
        state.setAccessible(true);
        state.invoke(widget,"背包",true,true);
        var msg=base.getMethod("getMessage");
        var component=cl.loadClass("net.minecraft.network.chat.Component");
        check(path.invoke(widget,tab)!=null && ((String)component.getMethod("getString").invoke(msg.invoke(widget))).contains("显示"),
            "active toggle is reachable by native Tab focus and narrates its state");
        cl.loadClass("net.minecraft.client.gui.components.Button")
            .getMethod("onPress",cl.loadClass("net.minecraft.client.input.InputWithModifiers")).invoke(widget,new Object[]{null});
        check(invokes[0]==1,"native button callback");
        state.invoke(widget,"背包",true,false);
        check(path.invoke(widget,tab)==null && ((String)component.getMethod("getString").invoke(msg.invoke(widget))).contains("覆盖"),
            "overridden toggle is not keyboard-focusable and narration identifies its reason");
        System.out.println("PASS: exact 26.3 Fabric loads both settings entrances and runs game-native focus/button/narration contracts.");
    }
}
