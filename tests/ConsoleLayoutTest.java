package local.obsprivacy;

import java.util.HashSet;
import java.util.List;
import static local.obsprivacy.ConsoleLayout.Key;
import static local.obsprivacy.ConsoleLayout.Page;

public final class ConsoleLayoutTest {
    static int checks;
    static void ok(boolean yes,String label) {
        if(!yes) throw new AssertionError(label);
        checks++;
    }
    public static void main(String[] args) {
        var all=List.of(Key.MASTER,Key.INVENTORY,Key.CONTAINERS,Key.SCOREBOARD,Key.CHAT,Key.TAB_LIST,Key.DEBUG,Key.MODS,Key.MENUS,
            Key.FPS30,Key.FPS60,Key.P540,Key.P720,Key.P1080,Key.NATIVE,Key.SAVE,Key.CANCEL);
        for(int[] size:new int[][]{{640,360},{460,238},{320,240},{256,232},{200,200},{256,176},{256,144},{156,128}}) {
            var visible=new HashSet<Key>();
            for(Page mode:Page.values()) {
                var layout=ConsoleLayout.layout(size[0],size[1],mode);
                var full=new ConsoleLayout.Box(0,0,size[0],size[1]);
                ok(full.contains(layout.frame),"within window "+size[0]+" x "+size[1]);
                var widgets=layout.controls().entrySet().stream().toList();
                for(int i=0;i<widgets.size();i++) {
                    var a=widgets.get(i);
                    ok(layout.frame.contains(a.getValue()),"within frame: "+a+" / "+mode);
                    for(int j=i+1;j<widgets.size();j++) {
                        var b=widgets.get(j);
                        var u=a.getValue(); var v=b.getValue();
                        if(u.right()>v.x()&&v.right()>u.x()&&u.bottom()>v.y()&&v.bottom()>u.y())
                            throw new AssertionError("Control overlap: "+a+" "+b);
                    }
                    if(a.getKey()==Key.MASTER||SettingsChoice.individual(a.getKey()))
                        ok(layout.audience.contains(a.getValue()),"only in audience card: "+a);
                    else if(a.getKey().ordinal()>=Key.FPS30.ordinal()&&a.getKey().ordinal()<=Key.NATIVE.ordinal())
                        ok(layout.output.contains(a.getValue()),"only in output card: "+a);
                }
                visible.addAll(layout.controls().keySet());
                ok(layout.get(Key.SAVE)!=null&&layout.get(Key.CANCEL)!=null,"actions accessible");
            }
            ok(visible.containsAll(all),"every control reachable at "+size[0]+" x "+size[1]);
        }

        var draft=new Privacy.Settings();
        var published=new Privacy.Settings();
        int start=SettingsChoice.fingerprint(draft);
        for(Key key:List.of(Key.INVENTORY,Key.CONTAINERS,Key.SCOREBOARD,Key.CHAT,Key.TAB_LIST,Key.DEBUG,Key.MODS,Key.MENUS)) {
            boolean value=SettingsChoice.selected(draft,key);
            SettingsChoice.apply(draft,key);
            ok(SettingsChoice.selected(draft,key)!=value,"affirmative label toggles "+key);
            ok(SettingsChoice.selected(published,key)==value,"draft isolated "+key);
            SettingsChoice.apply(draft,key);
        }
        ok(SettingsChoice.fingerprint(draft)==start,"undo toggles clears dirty flag");
        SettingsChoice.apply(draft,Key.FPS60);
        SettingsChoice.apply(draft,Key.P1080);
        ok(draft.captureFps()==60&&draft.captureResolution()==CaptureBudget.Resolution.P1080,"independent output");
        SettingsChoice.apply(draft,Key.MASTER);
        SettingsChoice.apply(draft,Key.INVENTORY);
        ok(draft.allHud && !draft.showInventory && !SettingsChoice.active(draft,Key.INVENTORY),"master overrides, preserves stored flag");
        SettingsChoice.apply(draft,Key.MENUS);
        ok(!draft.showMenus && !SettingsChoice.active(draft,Key.MENUS),"master overrides menu opt-in too");
        ok(SettingsChoice.active(draft,Key.FPS30)&&SettingsChoice.active(draft,Key.SAVE),"master never disables send settings");
        ok(SenderPresentation.from("Spout2 正在输出").badge().equals("发送端已启动"),"no OBS confirmed receipt");
        ok(SenderPresentation.from("Spout2 未启用：仅支持 Windows x64 的 OpenGL").badge().equals("平台不支持"),"platform message");

        System.out.println("PASS: "+checks+" responsive layout/draft/diagnostics checks including 156×128.");
    }
}
