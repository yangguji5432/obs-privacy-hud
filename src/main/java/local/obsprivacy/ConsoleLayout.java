package local.obsprivacy;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** UI geometry without game state so all window modes can be verified in headless tests. */
final class ConsoleLayout {
    enum Page { AUDIENCE, EXTRA, OUTPUT }
    enum Key {
        TAB_AUDIENCE, TAB_EXTRA, TAB_OUTPUT, MASTER, INVENTORY, CONTAINERS, SCOREBOARD,
        CHAT, TAB_LIST, DEBUG, MODS, MENUS, FPS30, FPS60, P540, P720, P1080, NATIVE, SAVE, CANCEL
    }
    record Box(int x,int y,int w,int h) {
        int right() { return x+w; }
        int bottom() { return y+h; }
        boolean contains(Box b) {
            return b.x>=x && b.y>=y && b.right()<=right() && b.bottom()<=bottom();
        }
    }
    final Box frame, audience, output;
    final boolean wide, sparse, shortPanel, tiny;
    final Page page;
    private final Map<Key,Box> controls;

    private ConsoleLayout(Box frame,Box audience,Box output,boolean wide,boolean sparse,
                         boolean shortPanel,boolean tiny,Page page,EnumMap<Key,Box> controls) {
        this.frame=frame;this.audience=audience;this.output=output;
        this.wide=wide;this.sparse=sparse;this.shortPanel=shortPanel;this.tiny=tiny;this.page=page;
        this.controls=Collections.unmodifiableMap(controls);
    }

    Box get(Key key) { return controls.get(key); }
    Map<Key,Box> controls() { return controls; }

    static ConsoleLayout layout(int width, int height, Page desired) {
        boolean wide=width>=460 && height>=238;
        boolean tiny=height<176;
        boolean tooSmall=width<156 || height<128;
        boolean sparse=!wide && (height<232 || width<250);
        boolean shortPanel=sparse && tiny;
        Page page=desired==Page.EXTRA && !sparse ? Page.AUDIENCE : desired;
        var keys=new EnumMap<Key,Box>(Key.class);
        int w=Math.max(1, Math.min(wide?520:352,width-(tiny?4:12)));
        int h=Math.max(1,Math.min(wide?224:sparse?190:232,height-(tiny?4:0)));
        var frame=new Box(Math.max(0,(width-w)/2),Math.max(0,(height-h)/2),w,h);
        int edge=tiny?6:9;
        int x=frame.x+edge, y=frame.y;
        int pw=w-2*edge;
        if (tooSmall) {
            if (height>=28 && width>=64)
                keys.put(Key.CANCEL,new Box(frame.x+3,frame.bottom()-18,w-6,16));
            return new ConsoleLayout(frame,null,null,false,sparse,true,true,page,keys);
        }
        Box audience=null,output=null;
        if(wide) {
            int cardWidth=Math.min(200,pw*44/100);
            audience=new Box(x,y+39,pw-cardWidth-8,145);
            output=new Box(audience.right()+8,y+39,cardWidth,145);
        } else {
            int tabsY=y+(tiny?23:34),tabH=tiny?15:18;
            if(sparse) row(keys,x,tabsY,pw,tabH,Key.TAB_AUDIENCE,Key.TAB_EXTRA,Key.TAB_OUTPUT);
            else row(keys,x,tabsY,pw,tabH,Key.TAB_AUDIENCE,Key.TAB_OUTPUT);
            int panelY=tabsY+tabH+4;
            var card=new Box(x,panelY,pw,y+h-(tiny?21:24)-panelY);
            if(page==Page.OUTPUT) output=card; else audience=card;
        }

        if(audience!=null) {
            var p=audience;
            int inset=tiny?4:7,bw=p.w-2*inset,cx=p.x+inset;
            int controlH=tiny?15:17, stride=controlH+(tiny?1:2);
            if(page!=Page.EXTRA || wide) {
                keys.put(Key.MASTER,new Box(cx,p.y+(tiny?13:21),bw,tiny?15:21));
                int gy=p.y+(tiny?30:47);
                row(keys,cx,gy,bw,controlH,Key.INVENTORY,Key.CONTAINERS);
                if(sparse) row(keys,cx,gy+stride,bw,controlH,Key.SCOREBOARD,Key.MENUS);
                else {
                    row(keys,cx,gy+stride,bw,controlH,Key.SCOREBOARD,Key.CHAT);
                    row(keys,cx,gy+2*stride,bw,controlH,Key.TAB_LIST,Key.DEBUG);
                    row(keys,cx,gy+3*stride,bw,controlH,Key.MODS,Key.MENUS);
                }
            } else {
                int gy=p.y+(tiny?15:24);
                row(keys,cx,gy,bw,controlH,Key.CHAT,Key.TAB_LIST);
                row(keys,cx,gy+stride,bw,controlH,Key.DEBUG,Key.MODS);
            }
        }
        if(output!=null) {
            var p=output;
            int inset=tiny?4:7,cx=p.x+inset,bw=p.w-2*inset;
            if(sparse) {
                row(keys,cx,p.y+(tiny?14:27),bw,tiny?15:18,Key.FPS30,Key.FPS60);
                row(keys,cx,p.y+(tiny?34:60),bw,tiny?15:18,Key.P540,Key.P720,Key.P1080,Key.NATIVE);
            } else {
                row(keys,cx,p.y+35,bw,18,Key.FPS30,Key.FPS60);
                row(keys,cx,p.y+72,bw,16,Key.P540,Key.P720);
                row(keys,cx,p.y+91,bw,16,Key.P1080,Key.NATIVE);
            }
        }
        int footerY=frame.bottom()-(tiny?18:22);
        int buttonWidth= Math.min(72,(pw-5)/2);
        keys.put(Key.SAVE,new Box(x+pw-buttonWidth,footerY,buttonWidth,tiny?15:18));
        keys.put(Key.CANCEL,new Box(x+pw-2*buttonWidth-5,footerY,buttonWidth,tiny?15:18));
        return new ConsoleLayout(frame,audience,output,wide,sparse,shortPanel,false,page,keys);
    }

    private static void row(EnumMap<Key,Box> items,int x,int y,int w,int h,Key... keys) {
        int gap=4, available=w-gap*(keys.length-1), base=available/keys.length, remain=available%keys.length;
        for(int i=0;i<keys.length;i++) {
            int width=base+(i<remain?1:0);
            items.put(keys[i],new Box(x,y,width,h));
            x+=width+gap;
        }
    }
}
