package local.obsprivacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.EnumMap;
import java.time.Duration;

import static local.obsprivacy.ConsoleLayout.Key;
import static local.obsprivacy.ConsoleLayout.Page;

public final class ObsSettingsScreen extends Screen {
    private static final int CANVAS=0xff101722,PANEL=0xff121c29,EDGE=0xff2d3c50;
    private static final int WHITE=0xffeaf3ff,MUTED=0xffa7b9d1,ACCENT=0xff80c8fa,AMBER=0xffffd18d;
    private final Screen parent;
    private final Privacy.Settings options=Privacy.editableSettings();
    private final int initial=SettingsChoice.fingerprint(options);
    private final EnumMap<Key,ConsoleButton> controls=new EnumMap<>(Key.class);
    private ConsoleLayout layout;
    private Page page=Page.AUDIENCE, pendingPage;
    private boolean dirty,saveFailed;

    public ObsSettingsScreen(Screen parent) {
        super(Component.literal("OBS 直播设置"));
        this.parent=parent;
    }

    @Override protected void init() {
        layout=ConsoleLayout.layout(width,height,page);
        page=layout.page;
        controls.clear();
        for(var entry : layout.controls().entrySet()) {
            var key=entry.getKey();
            var button=new ConsoleButton(entry.getValue(),label(key),font,kind(key), b->activate(key));
            button.setTooltipDelay(Duration.ofMillis(420));
            button.setTooltip(Tooltip.create(Component.literal(hint(key))));
            controls.put(key,addRenderableWidget(button));
        }
        updateControls();
    }

    @Override protected void setInitialFocus() {
        var first=controls.get(layout.wide?Key.MASTER:
            page==Page.OUTPUT?Key.TAB_OUTPUT:page==Page.EXTRA?Key.TAB_EXTRA:Key.TAB_AUDIENCE);
        if(first==null) first=controls.get(Key.CANCEL);
        if(first!=null) setInitialFocus(first);
    }

    private void activate(Key key) {
        switch(key) {
            case TAB_AUDIENCE,TAB_EXTRA,TAB_OUTPUT -> {
                var next=key==Key.TAB_OUTPUT?Page.OUTPUT:key==Key.TAB_EXTRA?Page.EXTRA:Page.AUDIENCE;
                pendingPage = page==next?null:next;
            }
            case CANCEL -> onClose();
            case SAVE -> {
                if (Privacy.saveSettings(options)) onClose();
                else saveFailed=true;
            }
            default -> {
                SettingsChoice.apply(options,key);
                dirty=SettingsChoice.fingerprint(options)!=initial;
                updateControls();
            }
        }
    }
    @Override public void tick() {
        super.tick();
        // Mouse dispatch focuses the original widget after onPress returns.
        // Rebuild next tick so keyboard focus moves to the new active tab instead.
        if(pendingPage!=null) {
            page=pendingPage;
            pendingPage=null;
            rebuildWidgets();
        }
    }
    private void updateControls() {
        controls.forEach((key,b)-> {
            boolean selected=switch(key) {
                case TAB_AUDIENCE -> page==Page.AUDIENCE;
                case TAB_EXTRA -> page==Page.EXTRA;
                case TAB_OUTPUT -> page==Page.OUTPUT;
                default -> SettingsChoice.selected(options,key);
            };
            b.state(label(key),selected,SettingsChoice.active(options,key));
        });
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(0,0,width,height,0xe5060b13);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        if(layout==null) return;
        var f=layout.frame;
        if(f.w()>1 && f.h()>1) {
            g.fill(f.x(),f.y(),f.right(),f.bottom(),CANVAS);
            ConsoleButton.border(g,f.x(),f.y(),f.w(),f.h(),EDGE);
        }
        if(layout.tiny) {
            ConsoleButton.center(g,font,"放大窗口以编辑",width/2,Math.max(0,height/2-14),WHITE,width-8);
            super.extractRenderState(g,mx,my,dt);
            return;
        }
        var status=SenderPresentation.from(SpoutOutput.status());
        int headerY=f.y()+(layout.shortPanel?7:17),x=f.x()+10;
        int badgeW=font.width(status.badge())+12;
        int badgeX=f.right()-10-badgeW;
        if(!layout.shortPanel) ConsoleButton.write(g,font,"OBS PRIVACY HUD",x,f.y()+6,ACCENT,badgeX-x-5);
        drawTitle(g,x,headerY,badgeX-x-6,layout.shortPanel?"直播设置":"OBS 直播设置",layout.shortPanel?1f:1.25f);
        g.fill(badgeX,headerY-2,badgeX+badgeW,headerY+11,status.background());
        ConsoleButton.center(g,font,status.badge(),badgeX+badgeW/2,headerY+1,status.color(),badgeW-6);

        if(layout.audience!=null) audience(g,layout.audience);
        if(layout.output!=null) output(g,layout.output,status);
        var cancel=layout.get(Key.CANCEL);
        if(cancel!=null && cancel.x()-x>=42) {
            String footer=saveFailed?"保存失败，请检查配置文件权限":dirty?"有未保存的更改":"本机画面不变";
            ConsoleButton.write(g,font,footer,x,cancel.y()+4,saveFailed?0xffffb6b3:dirty?AMBER:MUTED,cancel.x()-x-6);
        } else if(saveFailed && cancel!=null) {
            ConsoleButton.center(g,font,"保存失败：请检查配置文件权限",width/2,cancel.y()-10,0xffffb6b3,width-8);
        }
        super.extractRenderState(g,mx,my,dt);
    }
    private void drawTitle(GuiGraphicsExtractor g,int x,int y,int w,String label,float scale) {
        if(w<1) return;
        var matrix=g.pose();
        matrix.pushMatrix();
        try {
            matrix.translate(x,y).scale(scale);
            ConsoleButton.write(g,font,label,0,0,WHITE,(int)(w/scale));
        } finally { matrix.popMatrix(); }
    }
    private void panel(GuiGraphicsExtractor g,ConsoleLayout.Box b) {
        g.fill(b.x(),b.y(),b.right(),b.bottom(),PANEL);
        ConsoleButton.border(g,b.x(),b.y(),b.w(),b.h(),EDGE);
    }
    private void audience(GuiGraphicsExtractor g,ConsoleLayout.Box b) {
        panel(g,b);
        int x=b.x()+7, y=b.y(), max=b.w()-14;
        String section=page==Page.EXTRA?"其他直播叠层":options.allHud?"观众仅看世界画面":"观众可见";
        ConsoleButton.write(g,font,section,x,y+(layout.shortPanel?3:8),ACCENT,max);
        if(layout.shortPanel) return;
        int bottom=0;
        for(Key k : new Key[]{Key.MASTER,Key.INVENTORY,Key.CONTAINERS,Key.SCOREBOARD,Key.CHAT,Key.TAB_LIST,Key.DEBUG,Key.MODS,Key.MENUS}) {
            var position=layout.get(k);
            if(position!=null) bottom=Math.max(bottom,position.bottom());
        }
        if(bottom+15<=b.bottom()) {
            String hint=options.allHud?"个别选项暂不生效，原设置会保留":
                options.showMenus?"设置页内容也会给观众看到":
                options.showContainers?"箱式菜单与物品也可能被观众看到":"这些开关只控制对应项目";
            ConsoleButton.write(g,font,hint,x,bottom+5,(options.showMenus||options.showContainers)&&!options.allHud?AMBER:MUTED,max);
        }
    }
    private void output(GuiGraphicsExtractor g,ConsoleLayout.Box b,SenderPresentation status) {
        panel(g,b);
        int x=b.x()+7,y=b.y(),max=b.w()-14;
        ConsoleButton.write(g,font,layout.shortPanel?"输出 · 目标 FPS / 分辨率上限":"输出规格",x,y+(layout.shortPanel?3:8),ACCENT,max);
        if(!layout.shortPanel) {
            ConsoleButton.write(g,font,"目标帧率",x,y+(layout.sparse?17:23),MUTED,max);
            ConsoleButton.write(g,font,"分辨率上限",x,y+(layout.sparse?49:60),MUTED,max);
        }
        var last=layout.get(Key.NATIVE);
        if(last!=null && last.bottom()+15<=b.bottom()) {
            ConsoleButton.write(g,font,SpoutOutput.name(),x,last.bottom()+5,WHITE,max);
            if(last.bottom()+27<=b.bottom()) ConsoleButton.write(g,font,status.detail(),x,last.bottom()+17,MUTED,max);
        }
    }
    static ConsoleButton.Kind kind(Key k) {
        return switch(k) {
            case MASTER,INVENTORY,CONTAINERS,SCOREBOARD,CHAT,TAB_LIST,DEBUG,MODS,MENUS -> ConsoleButton.Kind.TOGGLE;
            case TAB_AUDIENCE,TAB_EXTRA,TAB_OUTPUT -> ConsoleButton.Kind.TAB;
            case SAVE -> ConsoleButton.Kind.PRIMARY;
            case CANCEL -> ConsoleButton.Kind.QUIET;
            default -> ConsoleButton.Kind.CHOICE;
        };
    }
    static String label(Key k) {
        return switch(k) {
            case TAB_AUDIENCE -> "观众可见"; case TAB_EXTRA -> "其他叠层"; case TAB_OUTPUT -> "输出";
            case MASTER -> "仅世界画面"; case INVENTORY -> "背包";
            case CONTAINERS -> "箱子／容器"; case SCOREBOARD -> "计分板"; case CHAT -> "聊天";
            case TAB_LIST -> "Tab 列表"; case DEBUG -> "F3 调试文字"; case MODS -> "模组 HUD";
            case MENUS -> "Esc／配置";
            case FPS30 -> "30 FPS"; case FPS60 -> "60 FPS";
            case P540 -> "540p"; case P720 -> "720p"; case P1080 -> "1080p"; case NATIVE -> "原始";
            case SAVE -> "保存设置"; case CANCEL -> "取消";
        };
    }
    static String hint(Key k) {
        return switch(k) {
            case MASTER -> "相当于全隐藏。只把实时世界画面送到 OBS；覆盖下方所有显示选项。";
            case CONTAINERS -> "原版箱子和容器可见。SkyBlock 箱式菜单与物品也可能被看到。";
            case MODS -> "控制可识别的模组 HUD。绘制进世界的标记可能仍会出现。";
            case MENUS -> "在 OBS 显示 Esc 暂停菜单和从 Mod Menu 点开的配置首页。配置内容可见；模组列表和新打开的子页不显示。";
            case TAB_AUDIENCE -> "选择观众能看到哪些游戏界面。";
            case TAB_EXTRA -> "聊天、Tab、F3 与模组 HUD；仅世界画面开启时不会显示。";
            case TAB_OUTPUT -> "Spout2 发送器："+SpoutOutput.name()+"。在 OBS 预览确认是否收到画面。";
            case FPS30,FPS60 -> "目标帧率，不代表已达到此帧率。";
            case P540,P720,P1080,NATIVE -> "限制输出分辨率，不会把游戏画面放大。";
            case SAVE -> "把这些选项应用到 OBS 输出。";
            case CANCEL -> "返回上一页，放弃未保存的更改。";
            default -> "在 OBS 显示"+label(k)+"。本机游戏画面不变。";
        };
    }
    @Override public void onClose() { Minecraft.getInstance().gui.setScreen(parent); }
}
