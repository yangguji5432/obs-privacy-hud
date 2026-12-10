import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.knot.Knot;

public final class KnotModMenuSmoke {
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void main(String[] a) throws Exception {
        var knot=new Knot(EnvType.CLIENT);
        var cl=knot.init(new String[]{"--gameDir",System.getProperty("user.dir"),"--version","26.2"});
        var api=(Class<Object>)cl.loadClass("com.terraformersmc.modmenu.api.ModMenuApi");
        var found=FabricLoader.getInstance().getEntrypointContainers("modmenu",api).stream()
            .filter(c->c.getProvider().getMetadata().getId().equals("obsprivacy"))
            .findFirst().orElseThrow();
        var bridge=found.getEntrypoint();
        var factory=api.getMethod("getModConfigScreenFactory").invoke(bridge);
        var screen=Class.forName("local.obsprivacy.ObsSettingsScreen",false,cl);
        var parent=Class.forName("net.minecraft.client.gui.screens.Screen",false,cl);
        if(factory==null || !parent.isAssignableFrom(screen))
            throw new AssertionError("OBS Privacy HUD settings factory must be available through Mod Menu");
        System.out.println("PASS: exact 26.2 loads the Mod Menu settings entrypoint and resolves its screen class without opening UI.");
    }
}
