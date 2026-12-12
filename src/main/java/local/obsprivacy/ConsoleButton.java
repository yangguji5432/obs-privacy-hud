package local.obsprivacy;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class ConsoleButton extends Button {
    enum Kind { TOGGLE, CHOICE, TAB, PRIMARY, QUIET }
    private final Font font;
    private final Kind kind;
    private String label;
    private boolean selected, overridden;

    ConsoleButton(ConsoleLayout.Box r, String label, Font font, Kind kind, OnPress action) {
        super(r.x(),r.y(),r.w(),r.h(),Component.literal(label),action,DEFAULT_NARRATION);
        this.font=font;this.kind=kind;this.label=label;
    }
    void state(String label, boolean selected, boolean enabled) {
        this.label=label;this.selected=selected;this.overridden=!enabled;
        active=enabled;
        setMessage(Component.literal(switch(kind) {
            case TOGGLE -> label+(overridden?"，由仅世界画面覆盖":selected?"，显示／开启":"，隐藏／关闭");
            case CHOICE,TAB -> label+(selected?"，已选":"");
            default -> label;
        }));
    }

    @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
        int x=getX(),y=getY(),w=getWidth(),h=getHeight();
        boolean primary=kind==Kind.PRIMARY;
        boolean highlighted=active&&(isHovered()||isFocused());
        int fill=!active?0xff161d28:primary?(highlighted?0xff0266c3:0xff075aaa):
            selected?(highlighted?0xff25446b:0xff1d3553):highlighted?0xff253449:0xff171f2d;
        int edge=!active?0xff293343:primary?0xff499ef0:selected?0xff477aa9:0xff304056;
        g.fill(x,y,x+w,y+h,edge);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
        if(isFocused()) border(g,x,y,w,h,0xffd7f3ff);
        if(kind==Kind.TAB && selected) g.fill(x+3,y+h-2,x+w-3,y+h-1,0xff72ccfc);
        int fg=active?0xffeaf3ff:0xff95a3b8;
        int ty=y+(h-8)/2;
        if(kind==Kind.TOGGLE) {
            int chipW=overridden?22:18;
            int chipX=x+w-chipW-4;
            int chip=overridden?0xff253040:selected?0xff125546:0xff303b4e;
            int chipColor=overridden?0xff9aa7bd:selected?0xff9cf2d4:0xffd1ddec;
            g.fill(chipX,y+3,x+w-4,y+h-3,chip);
            center(g,font,overridden?"—":selected?"开":"关",chipX+chipW/2,ty,chipColor,chipW);
            write(g,font,label,x+5,ty,fg,w-chipW-13);
        } else center(g,font,label,x+w/2,ty,fg,w-8);
    }

    static void border(GuiGraphicsExtractor g,int x,int y,int w,int h,int color) {
        g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);
        g.fill(x,y+1,x+1,y+h-1,color);g.fill(x+w-1,y+1,x+w,y+h-1,color);
    }

    static void write(GuiGraphicsExtractor g,Font f,String s,int x,int y,int color,int max) {
        String fitted=fit(f,s,max);
        if(!fitted.isEmpty()) g.text(f,fitted,x,y,color,false);
    }

    static void center(GuiGraphicsExtractor g,Font f,String s,int x,int y,int color,int max) {
        String fitted=fit(f,s,max);
        if(!fitted.isEmpty()) g.text(f,fitted,x-f.width(fitted)/2,y,color,false);
    }

    static String fit(Font font,String label,int available) {
        if(available<=0) return "";
        if(font.width(label)<=available) return label;
        int tail=font.width("…");
        if(tail>available) return "";
        return font.plainSubstrByWidth(label,available-tail)+"…";
    }
}
