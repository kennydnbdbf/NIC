package snowrain.ui;

import java.util.Properties;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class Layout extends Screen {
    private static final String[] IDS = {"hud.fps", "hud.coords", "hud.timer","hud.ping","hud.tps"};
    private static final String[] labels = {"0 fps", "0 / 0 / 0", "0:00","Ping --","TPS --"};
    private static final int[] widths = {52,80,46,54,64};
    private static final double[] xs = {-1,-1,-1,-1,-1}, ys = {-1,-1,-1,-1,-1};
    private static final int H = 18;
    private static long next;
    private static int lastTheme=-1;
    private static final int[] backgrounds={0xec211128,0xec0b2233,0xec191535,0xec0a2925,0xf008241e};
    private static final int[] highlights={0xff49213e,0xff19405a,0xff393165,0xff145041,0xff6a172b};
    private static final int[] ink={0xffffeffa,0xffe6faff,0xfff0ecff,0xffe2fff4,0xfffff5dc};
    private static boolean snap;
    private int dragging = -1;
    private double grabX, grabY;

    private final Menu parent;
    boolean preview;
    Layout(Menu parent,boolean preview){this(parent);this.preview=preview;}
    public Layout() {this(null);}
    public Layout(Menu parent) {
        super(Component.literal("HUD layout"));
        this.parent=parent;
        next = 0;
    }

    private static double read(Properties p, String key) {
        try {
            double v = Double.parseDouble(p.getProperty(key, "-1"));
            return v >= 0 && v <= 1 ? v : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    static void load(Properties p) {
        snap = Boolean.parseBoolean(p.getProperty("hud.snap", "false"));
        for (int i=0;i<IDS.length;i++) {
            xs[i]=read(p, IDS[i]+".x");
            ys[i]=read(p, IDS[i]+".y");
        }
    }

    static void save(Properties p) {
        p.setProperty("hud.snap",Boolean.toString(snap));
        for (int i=0;i<IDS.length;i++) {
            p.setProperty(IDS[i]+".x",Double.toString(xs[i]));
            p.setProperty(IDS[i]+".y",Double.toString(ys[i]));
        }
    }

    private static boolean active(int i) {
        return Prefs.hud && (i==0 ? Prefs.fps : i==1 ? Prefs.coords : i==2 ? Prefs.timer : i==3 ? Prefs.ping : Prefs.tps);
    }

    private static void refresh(Minecraft m) {
        long now = System.nanoTime();
        if (lastTheme==Prefs.theme && next != 0 && now < next) return;
        lastTheme=Prefs.theme;
        next = now + 100_000_000L;
        labels[3]=Metrics.ping(m,now);labels[4]=Metrics.tps(m,now);
        labels[0]=m.getFps()+" fps";
        if (m.player!=null) {
            var p=m.player.blockPosition();
            labels[1]=p.getX()+" / "+p.getY()+" / "+p.getZ();
        } else labels[1]="0 / 0 / 0";
        long t=Math.max(0,(now-Client.start)/1_000_000_000L);
        labels[2]=t/60+":"+(t%60<10?"0":"")+t%60;
        for (int i=0;i<IDS.length;i++) widths[i]=Math.max(46,m.font.width(labels[i])+(lastTheme==4?31:16));
    }

    private static int x(int i,int w) {
        int room=Math.max(0,w-widths[i]);
        return xs[i]<0 ? Math.min(8,room) : (int)Math.round(xs[i]*room);
    }

    private static int y(int i,int h) {
        int room=Math.max(0,h-H);
        return ys[i]<0 ? Math.min(8+i*24,room) : (int)Math.round(ys[i]*room);
    }

    private static void festive(GuiGraphicsExtractor g,int i,int x,int y,int r,boolean on) {
        int gold=on?0xffffca65:0xff9f8c72, snow=on?0xfffff9ef:0xffa4aba7;
        int green=on?0xff61dba1:0xff688377;
        g.fill(x,y,x+18,y+18,on?0xff801d34:0xff4a3339);
        g.fill(x+18,y+1,x+19,y+17,gold);
        g.fill(x+19,y+17,r,y+18,on?0xffb98a47:0xff635744);
        g.fill(r-12,y,r,y+1,snow);
        g.fill(r-8,y+1,r-3,y+2,snow);
        if(i==0){
            g.fill(x+8,y+12,x+11,y+16,gold);
            for(int j=0;j<3;j++){
                int a=5+j*3;
                g.fill(x+8-j*2,y+a,x+11+j*2,y+a+2,green);
                g.fill(x+7-j*2,y+a+2,x+12+j*2,y+a+3,green);
            }
            g.fill(x+9,y+1,x+10,y+5,gold);
            g.fill(x+8,y+2,x+11,y+4,gold);
            g.fill(x+7,y+8,x+9,y+9,snow);
            g.fill(x+11,y+11,x+13,y+12,gold);
            g.fill(x+5,y+12,x+6,y+13,gold);
        }else if(i==3){
            for(int j=0;j<4;j++)g.fill(x+3+3*j,y+11-3*j,x+5+3*j,y+15,j==3?gold:snow);
            g.fill(x+3,y+15,x+14,y+16,green);
        }else if(i==4){
            g.fill(x+4,y+6,x+15,y+13,green);g.fill(x+6,y+4,x+13,y+15,green);
            g.fill(x+7,y+2,x+12,y+4,gold);
            g.fill(x+9,y+6,x+10,y+10,snow);g.fill(x+9,y+9,x+13,y+10,snow);
            g.fill(x+8,y+9,x+10,y+11,gold);
        }else if(i==1){
            g.fill(x+9,y+2,x+10,y+17,snow);
            g.fill(x+2,y+9,x+17,y+10,snow);
            for(int n=-4;n<=4;n++){
                g.fill(x+9+n,y+9+n,x+10+n,y+10+n,snow);
                g.fill(x+9+n,y+9-n,x+10+n,y+10-n,snow);
            }
            g.fill(x+8,y+8,x+11,y+11,gold);
        }else{
            g.fill(x+4,y+8,x+15,y+15,green);
            g.fill(x+3,y+5,x+16,y+7,snow);
            g.fill(x+8,y+5,x+11,y+15,gold);
            g.fill(x+5,y+3,x+8,y+5,gold);
            g.fill(x+11,y+3,x+14,y+5,gold);
        }
    }

    private static void widget(Minecraft m,GuiGraphicsExtractor g,int i,boolean hot) {
        int l=x(i,g.guiWidth()), t=y(i,g.guiHeight()), r=l+widths[i],theme=Prefs.theme;
        boolean on=active(i),holiday=theme==4;
        if(hot)g.fill(l-1,t-1,r+1,t+H+1,Prefs.accent());
        g.fill(l,t,r,t+H,hot?highlights[theme]:backgrounds[theme]);
        if(holiday)festive(g,i,l,t,r,on);
        else g.fill(l,t,l+2,t+H,on?Prefs.accent():0xff827c8f);
        g.text(m.font,labels[i],l+(holiday?24:8),t+5,on?ink[theme]:0xffa598ae,false);
    }

    public static void draw(Minecraft m,GuiGraphicsExtractor g) {
        if (!Prefs.hud || m.player==null || m.gui.screen()!=null ||
            !(Prefs.fps||Prefs.coords||Prefs.timer||Prefs.ping||Prefs.tps)) return;
        refresh(m);
        for (int i=0;i<IDS.length;i++) if (active(i)) widget(m,g,i,false);
    }

    private int hit(double mx,double my) {
        for (int i=IDS.length-1;i>=0;i--) {
            int l=x(i,width),t=y(i,height);
            if (mx>=l && mx<l+widths[i] && my>=t && my<t+H) return i;
        }
        return -1;
    }

    private int button(double mx,double my) {
        if (my>=height-28 && my<height-8)
            for(int i=0;i<3;i++) if(Math.abs(mx-(width/2+(i-1)*80))<38) return i;
        return -1;
    }

    @Override public boolean isPauseScreen() {return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        var m=Minecraft.getInstance();
        refresh(m);
        g.fill(0,0,width,height,0x77090512);
        if (snap) {
            for(int j=0;j<width;j+=8) g.fill(j,0,j+1,height,0x14ffffff);
            for(int j=0;j<height;j+=8) g.fill(0,j,width,j+1,0x14ffffff);
        }
        if(preview)Roster.preview(g);
        int hover=dragging>=0?dragging:hit(mx,my);
        for(int i=0;i<IDS.length;i++) if(i!=hover) widget(m,g,i,false);
        if(hover>=0&&hover<IDS.length) widget(m,g,hover,true);
        g.centeredText(font,preview?"Drag roster  /  Scroll to resize":"Drag widgets  /  Dimmed items are hidden",width/2,height-43,ink[Prefs.theme]);
        int over=button(mx,my);
        for(int i=0;i<3;i++) {
            int cx=width/2+(i-1)*80;
            g.fill(cx-38,height-28,cx+38,height-8,over==i?highlights[Prefs.theme]:backgrounds[Prefs.theme]);
            if(over==i || i==2 || (i==0 && snap)) g.fill(cx-38,height-10,cx+38,height-8,Prefs.accent());
            g.centeredText(font,i==0?(snap?"Snap 8px: ON":"Snap 8px: OFF"):i==1?"Reset":"Done",cx,height-22,ink[Prefs.theme]);
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT) return false;
        int b=button(e.x(),e.y());
        if(b==0){snap=!snap;Prefs.save();}
        else if(b==1&&preview){Roster.cfg.posX=1;Roster.cfg.posY=.01;Roster.cfg.scale=.7f;Roster.dirty=true;}
        else if(b==1) {
            java.util.Arrays.fill(xs,-1);
            java.util.Arrays.fill(ys,-1);Prefs.save();
        } else if(b==2) onClose();
        else {
            if(preview&&e.x()>=HudRenderer.lastX&&e.y()>=HudRenderer.lastY&&e.x()<HudRenderer.lastX+HudRenderer.lastW&&e.y()<HudRenderer.lastY+HudRenderer.lastH){
                dragging=99;grabX=e.x()-HudRenderer.lastX;grabY=e.y()-HudRenderer.lastY;return true;
            }
            if(preview)return true;
            dragging=hit(e.x(),e.y());
            if(dragging>=0) {
                grabX=e.x()-x(dragging,width);
                grabY=e.y()-y(dragging,height);
            }
        }
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        if(dragging<0 || e.button()!=InputConstants.MOUSE_BUTTON_LEFT) return false;
        double l=e.x()-grabX,t=e.y()-grabY;
        if(snap){l=Math.round(l/8)*8;t=Math.round(t/8)*8;}
        if(dragging==99){
            Roster.cfg.posX=Math.clamp(l/width,0d,1d);Roster.cfg.posY=Math.clamp(t/height,0d,1d);Roster.dirty=true;return true;
        }
        xs[dragging]=Math.clamp(l/Math.max(1,width-widths[dragging]),0d,1d);
        ys[dragging]=Math.clamp(t/Math.max(1,height-H),0d,1d);
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {if(dragging>=0)Prefs.save();dragging=-1;return true;}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(!preview)return false;
        Roster.cfg.scale=Math.clamp(Roster.cfg.scale+.05f*(float)Math.signum(dy),.25f,3f);
        Roster.dirty=true;return true;
    }
    @Override public void removed() {Roster.save();Prefs.save();super.removed();}
    @Override public void onClose() {Minecraft.getInstance().gui.setScreen(parent==null?new Menu():parent);}
}



