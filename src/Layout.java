package snowrain.ui;

import java.util.Properties;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class Layout extends Screen {
    private static final String[] IDS = {"hud.fps", "hud.coords", "hud.timer","hud.tps"};
    private static final String[] labels = {"0 fps", "0 / 0 / 0", "0:00","TPS --"};
    private static final int[] widths = {52,80,46,64};
    private static final double[] xs = {-1,-1,-1,-1}, ys = {-1,-1,-1,-1};
    private static final int H = 18;
    private static long next;
    private static int lastTheme=-1;
    private static boolean snap;
    private int dragging = -1;
    private double grabX, grabY;

    private final Menu parent;
    private static final int STATS=0,RAVEN=1,KUUDRA=2,NOTICES=3,ROSTER=4;
    private static final String[] pages={"Status","Ravengard","Kuudra","Alerts","Roster"};
    private int page,selected=RavenWidget.ZONE.ordinal();
    private boolean toolsTop;
    Layout(Menu parent,boolean preview){this(parent);page=preview?ROSTER:STATS;}
    static Layout zone(Menu parent){
        Layout editor=new Layout(parent);
        editor.page=RAVEN;
        editor.selected=RavenWidget.ZONE.ordinal();
        return editor;
    }
    public Layout() {this(null);}
    public Layout(Menu parent) {
        super(Component.literal("HUD layout"));
        this.parent=parent;
        next = 0;
    }

    static double read(Properties p, String key) {
        try {
            double v = Double.parseDouble(p.getProperty(key, "-1"));
            return v >= 0 && v <= 1 ? v : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    static void load(Properties p) {
        for(RavenWidget panel:RavenWidget.PANELS)panel.load(p);
        snap = Boolean.parseBoolean(p.getProperty("hud.snap", "false"));
        for (int i=0;i<IDS.length;i++) {
            xs[i]=read(p, IDS[i]+".x");
            ys[i]=read(p, IDS[i]+".y");
        }
    }

    static void save(Properties p) {
        for(RavenWidget panel:RavenWidget.PANELS)panel.save(p);
        p.setProperty("hud.snap",Boolean.toString(snap));
        for (int i=0;i<IDS.length;i++) {
            p.setProperty(IDS[i]+".x",Double.toString(xs[i]));
            p.setProperty(IDS[i]+".y",Double.toString(ys[i]));
        }
    }

    private static boolean active(int i) {
        return Prefs.hud && (i==0 ? Prefs.fps : i==1 ? Prefs.coords : i==2 ? Prefs.timer : Prefs.tps);
    }

    private static void refresh(Minecraft m) {
        long now = System.nanoTime();
        if (lastTheme==Prefs.theme && next != 0 && now < next) return;
        lastTheme=Prefs.theme;
        next = now + 100_000_000L;
        labels[3]=Metrics.tps(m,now);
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
        g.fill(l,t,r,t+H,hot?Styles.current().hover():Styles.current().page());
        if(holiday)festive(g,i,l,t,r,on);
        else g.fill(l,t,l+2,t+H,on?Prefs.accent():0xff827c8f);
        g.text(m.font,labels[i],l+(holiday?24:8),t+5,on?Styles.current().text():0xffa598ae,false);
    }

    public static void draw(Minecraft m,GuiGraphicsExtractor g) {
        if (!Prefs.hud || m.player==null || m.gui.screen()!=null ||
            !(Prefs.fps||Prefs.coords||Prefs.timer||Prefs.tps)) return;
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

    private boolean editable(){return page==RAVEN||page==KUUDRA||page==NOTICES;}
    private RavenWidget[] panels(){
        return page==KUUDRA?RavenWidget.TIMERS:page==NOTICES?RavenWidget.NOTICES:RavenWidget.RAVEN;
    }
    private void changePage(int id){
        page=id;
        selected=id==RAVEN?RavenWidget.ZONE.ordinal():0;
        dragging=-1;
    }
    static Layout edit(Menu parent,RavenWidget target){
        var editor=new Layout(parent);
        for(int id:new int[]{RAVEN,KUUDRA,NOTICES}){
            editor.changePage(id);
            int i=java.util.Arrays.asList(editor.panels()).indexOf(target);
            if(i>=0){editor.selected=i;return editor;}
        }
        throw new IllegalArgumentException(target.name());
    }
    private static final int[] buttonWidths={70,61,42,37,35,34};
    private int toolsY(){return toolsTop?8:height-27;}
    private int left(int i){
        int l=(width-299)/2;
        for(int k=0;k<i;k++)l+=buttonWidths[k]+4;
        return l;
    }
    private int button(double mx,double my) {
        if(my>=toolsY()&&my<toolsY()+19)
            for(int i=0;i<buttonWidths.length;i++)
                if(mx>=left(i)&&mx<left(i)+buttonWidths[i]&&(i!=5||editable()))return i;
        return -1;
    }
    private boolean overPanel(RavenWidget panel,double mx,double my){
        var b=panel.preview(width,height);
        int pad=panel==RavenWidget.ZONE||panel==RavenWidget.PORTAL?Math.round(6*b.scale()):0;
        return b.hit(mx,my)&&my>=b.y()+pad&&my<b.y()+b.h()-pad;
    }
    private int ravenHit(double mx,double my){
        if(overPanel(panels()[selected],mx,my))return selected;
        if(page==NOTICES)return -1;
        for(int i=panels().length-1;i>=0;i--)
            if(overPanel(panels()[i],mx,my))return i;
        return -1;
    }
    private void panel(GuiGraphicsExtractor g,int i,boolean hot){
        RavenWidget panel=panels()[i];
        var b=panel.preview(width,height);
        int x=b.x(),y=b.y(),r=x+b.w(),bottom=y+b.h();
        // The countdown rows share a frame by default. Leave out its transparent padding.
        if(panel==RavenWidget.ZONE||panel==RavenWidget.PORTAL){
            int pad=Math.round(6*b.scale());
            y+=pad;bottom-=pad;
        }
        if(page==KUUDRA){
            KuudraHud.sample(g,panel);
            if(hot){
                int c=Prefs.accent();
                g.fill(x-1,y,x,y+4,c);g.fill(x-1,y,x+3,y+1,c);
                g.fill(r,bottom-4,r+1,bottom,c);g.fill(r-3,bottom-1,r+1,bottom,c);
            }
            return;
        }
        int ink=panel.enabled()?Styles.current().text():0xff93949b;
        int accent=hot?Prefs.accent():Styles.current().line();
        g.fill(x,y,r,bottom,hot?Styles.current().hover():Styles.current().page());
        g.fill(x,y,r,y+1,accent);g.fill(x,bottom-1,r,bottom,accent);
        g.fill(x,y,x+1,bottom,accent);g.fill(r-1,y,r,bottom,accent);
        float zoom=Math.max(.25f,Math.min(1,Math.min((b.w()-2f)/font.width(panel.label),(bottom-y-1f)/font.lineHeight)));
        var pose=g.pose();pose.pushMatrix();
        try{
            pose.translate(x+b.w()/2f,(y+bottom)/2f);
            pose.scale(zoom,zoom);
            g.centeredText(font,panel.label,0,-4,ink);
        }finally{pose.popMatrix();}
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
        String hint;
        if(page==ROSTER){
            Roster.preview(g);
            hint="Drag roster  /  Scroll to resize";
        }else if(editable()){
            int hover=dragging>=0?dragging:ravenHit(mx,my);
            int focus=hover<0?selected:hover;
            if(page!=NOTICES)for(int i=0;i<panels().length;i++)if(i!=focus)panel(g,i,false);
            panel(g,focus,true);
            var active=panels()[focus];
            hint=active.label+" "+active.percent+"%  /  "+(page==NOTICES?"Next for other alerts":"Drag or scroll to resize");
        }else{
            int hover=dragging>=0?dragging:hit(mx,my);
            for(int i=0;i<IDS.length;i++) if(i!=hover) widget(m,g,i,false);
            if(hover>=0&&hover<IDS.length) widget(m,g,hover,true);
            hint="Drag widgets  /  Click Status to switch pages";
        }
        if(dragging>=0)return;
        int over=button(mx,my),top=toolsY();
        String[] names={pages[page]+" >",snap?"Snap 8px":"Snap off",editable()?"Reset 1":"Reset","Done",toolsTop?"Down":"Up","Next"};
        if(editable()&&over==2)hint="Reset "+panels()[selected].label;
        if(over==4)hint="Move toolbar";
        if(over==5)hint="Select next panel, even when overlapped";
        if(canSize()&&dragging<0&&over<0){
            String target=editable()?panels()[selected].label:"Roster";
            hint=sizeInput.isEmpty()?target+"  /  Type scale % or scroll":target+"  "+sizeInput+"_%  /  "+(editable()?50:25)+"-400  /  Enter saves";
        }
        int ty=toolsTop?top+24:top-13;
        g.fill(width/2-font.width(hint)/2-4,ty-2,width/2+font.width(hint)/2+4,ty+10,Styles.current().page());
        g.centeredText(font,hint,width/2,ty,Styles.current().text());
        for(int i=0;i<(editable()?6:5);i++){
            int l=left(i),r=l+buttonWidths[i];
            g.fill(l,top,r,top+19,over==i?Styles.current().hover():Styles.current().page());
            if(over==i||i==0||i==3||(i==1&&snap))g.fill(l,top+17,r,top+19,Prefs.accent());
            g.centeredText(font,names[i],(l+r)/2,top+5,Styles.current().text());
        }
    }

    String sizeInput="";
    boolean canSize(){return editable()||page==ROSTER;}
    @Override public boolean charTyped(net.minecraft.client.input.CharacterEvent e){
        if(canSize()&&dragging<0&&e.codepoint()>='0'&&e.codepoint()<='9'){
            if(sizeInput.length()<4)sizeInput+=(char)e.codepoint();
            return true;
        }
        return super.charTyped(e);
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e){
        if(sizeInput.isEmpty())return super.keyPressed(e);
        int k=e.key();
        if(k==InputConstants.KEY_ESCAPE)sizeInput="";
        else if(k==InputConstants.KEY_BACKSPACE)sizeInput=sizeInput.substring(0,sizeInput.length()-1);
        else if(k==InputConstants.KEY_RETURN||k==InputConstants.KEY_NUMPADENTER){
            int n=Integer.parseInt(sizeInput);
            if(n>400||n<(editable()?50:25))return true;
            if(editable()){
                var panel=panels()[selected];var old=panel.preview(width,height);
                panel.percent=n;panel.move(width,height,old.x(),old.y(),panel.preview(width,height));
                Prefs.save();
            }else{Roster.cfg.scale=n/100f;Roster.dirty=true;Roster.save();}
            sizeInput="";
        }
        return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        sizeInput="";
        if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT) return false;
        int b=button(e.x(),e.y());
        if(b==0)changePage((page+1)%pages.length);
        else if(b==1){snap=!snap;Prefs.save();}
        else if(b==2){
            if(page==ROSTER){Roster.cfg.posX=1;Roster.cfg.posY=.01;Roster.cfg.scale=.7f;Roster.dirty=true;Roster.save();}
            else if(editable())panels()[selected].reset();
            else {java.util.Arrays.fill(xs,-1);java.util.Arrays.fill(ys,-1);}
            Prefs.save();
        }else if(b==3)onClose();
        else if(b==4)toolsTop=!toolsTop;
        else if(b==5)selected=(selected+1)%panels().length;
        else if(page==ROSTER){
            if(e.x()>=HudRenderer.lastX&&e.y()>=HudRenderer.lastY&&e.x()<HudRenderer.lastX+HudRenderer.lastW&&e.y()<HudRenderer.lastY+HudRenderer.lastH){
                dragging=99;grabX=e.x()-HudRenderer.lastX;grabY=e.y()-HudRenderer.lastY;
            }
        }else if(editable()){
            dragging=ravenHit(e.x(),e.y());
            if(dragging>=0){
                selected=dragging;
                var box=panels()[selected].preview(width,height);
                grabX=e.x()-box.x();grabY=e.y()-box.y();
            }
        }else{
            dragging=hit(e.x(),e.y());
            if(dragging>=0){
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
        if(editable()){
            var panel=panels()[dragging];
            panel.move(width,height,l,t,panel.preview(width,height));return true;
        }
        xs[dragging]=Math.clamp(l/Math.max(1,width-widths[dragging]),0d,1d);
        ys[dragging]=Math.clamp(t/Math.max(1,height-H),0d,1d);
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {if(dragging>=0){Prefs.save();Roster.save();}dragging=-1;return true;}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(dragging>=0||!sizeInput.isEmpty())return false;
        if(editable()){
            int hit=ravenHit(x,y);
            if(hit<0||button(x,y)>=0)return false;
            selected=hit;
            var panel=panels()[hit];
            var before=panel.preview(width,height);
            panel.percent=Math.clamp(panel.percent+(int)Math.signum(dy)*5,50,400);
            panel.move(width,height,before.x(),before.y(),panel.preview(width,height));
            return true;
        }
        if(page!=ROSTER)return false;
        Roster.cfg.scale=Math.clamp(Roster.cfg.scale+.05f*(float)Math.signum(dy),.25f,4f);
        Roster.dirty=true;return true;
    }
    @Override public void removed() {Roster.save();Prefs.save();super.removed();}
    @Override public void onClose() {Minecraft.getInstance().gui.setScreen(parent==null?new Menu():parent);}
}



