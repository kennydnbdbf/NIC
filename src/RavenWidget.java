package snowrain.ui;

import dev.targethealth.client.Extras;
import dev.targethealth.client.TargetHealthFeature;
import dev.targethealth.client.core.TargetSnapshot;
import dev.targethealth.client.hud.GildedBar;
import dev.targethealth.client.hud.TargetHealthHud;
import java.util.Properties;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Position is a fraction of free space. A missing axis keeps the original live anchor. */
public enum RavenWidget {
    MAP("Minimap"), TEAM("Teammates"), ZONE("Zone timer"), PORTAL("Portal waves"), ARENA("Outside risk"),
    POTION("Potion reminder"), BOSS("Gold boss bar"), HEALTH("Health"), STAMINA("Stamina"),
    TARGET("Target health"), HIT("Last hit"), HOTBAR("Hotbar"),
    BUILD("Build progress"), EATEN("Eaten timer"), BACKBONE("Backbone timer"), SPLITS("Run splits"), SUPPLIES("Supply tracker"),
    LOW("Low health"), PICKUP("Rare loot"), RISK("Arena warning"), FIGHT("Fight nearby"),
    RARE("Rare mob"), GEAR("Gear alert"), REQUEST("Party request"),
    LOOT("Loot feedback"), ROUTE("Boss route"), CLICK("Clicker status"), KILL("Killswitch"), MAP_NOTE("Map feedback"), KUUDRA_HP("Kuudra health"), CHESTS("Chest counter"), PROFIT("Profit tracker");

    static final RavenWidget[] PANELS=values();
    static final RavenWidget[] RAVEN=java.util.EnumSet.range(MAP,HOTBAR).toArray(RavenWidget[]::new);
    static final RavenWidget[] TIMERS={BUILD,EATEN,BACKBONE,SPLITS,SUPPLIES,KUUDRA_HP,CHESTS,PROFIT};
    static final RavenWidget[] NOTICES=java.util.EnumSet.range(LOW,MAP_NOTE).toArray(RavenWidget[]::new);
    final String label;
    private double x=-1, y=-1;
    int percent=100;
    private static final TargetSnapshot SAMPLE=new TargetSnapshot(new UUID(0,0),"Target health",144,240);

    RavenWidget(String label){this.label=label;}
    // Only transform messages emitted by NIC. Server and vanilla titles keep their origins.
    private net.minecraft.network.chat.Component message;
    public net.minecraft.network.chat.Component mark(net.minecraft.network.chat.Component value){
        message=value;
        return value;
    }
    public static boolean beginNotice(GuiGraphicsExtractor g,net.minecraft.network.chat.Component text,
                                      net.minecraft.network.chat.Component subtitle,boolean overlay){
        if(text==null)return false;
        for(var panel:NOTICES)if(panel.message==text&&panel.customized()){
            var font=Minecraft.getInstance().font;
            int w=font.width(text)*(overlay?1:4);
            if(!overlay&&subtitle!=null)w=Math.max(w,font.width(subtitle)*2);
            w=Math.max(w+4,overlay?160:240);
            panel.begin(g,g.guiWidth()/2-w/2,overlay?g.guiHeight()-73:g.guiHeight()/2-40,
                w,overlay?10:subtitle==null?40:70);
            return true;
        }
        return false;
    }
    void reset(){x=y=-1;percent=this==CHESTS?130:100;}
    private String prefix(){return (ordinal()>=BUILD.ordinal()&&ordinal()<=SUPPLIES.ordinal()||this==KUUDRA_HP||this==CHESTS||this==PROFIT?"hud.kuudra.":"hud.raven.")+name()+".";}
    void load(Properties p){
        String key=prefix();
        x=Layout.read(p,key+"x");
        y=Layout.read(p,key+"y");
        percent=Alerts.number(p,key+"scale",this==CHESTS?130:100,50,400);
    }
    void save(Properties p){
        String key=prefix();
        p.setProperty(key+"x",Double.toString(x));
        p.setProperty(key+"y",Double.toString(y));
        p.setProperty(key+"scale",Integer.toString(percent));
    }
    void resetVertical(){y=-1;}
    public boolean customized(){return x>=0||y>=0||percent!=100;}
    void move(int w,int h,double left,double top,Box box){
        x=Math.clamp(left/Math.max(1,w-box.w),0d,1d);
        y=Math.clamp(top/Math.max(1,h-box.h),0d,1d);
    }
    public record Box(int x,int y,int w,int h,float scale){
        boolean hit(double mx,double my){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    }
    private static int axis(double fraction,int fallback,int room){
        return fraction<0?Math.clamp(fallback,0,room):(int)Math.round(fraction*room);
    }
    Box box(int sw,int sh,int left,int top,int width,int height){
        float s=Math.min(percent/100f,Math.min(sw/(float)Math.max(1,width),sh/(float)Math.max(1,height)));
        int w=Math.round(width*s),h=Math.round(height*s);
        return new Box(axis(x,left+(width-w)/2,Math.max(0,sw-w)),
                axis(y,top+(height-h)/2,Math.max(0,sh-h)),w,h,s);
    }
    // Move the entire draw pass together, including map markers and scissor.
    public Box begin(GuiGraphicsExtractor g,int left,int top,int w,int h){
        Box b=box(g.guiWidth(),g.guiHeight(),left,top,w,h);
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate((float)b.x,(float)b.y);
        pose.scale(b.scale,b.scale);
        pose.translate((float)-left,(float)-top);
        return b;
    }
    public static Box target(int w,int h,net.minecraft.client.gui.Font font,
                             dev.targethealth.client.config.HudConfig cfg,TargetSnapshot t){
        int width=Math.round(TargetHealthHud.width(font,cfg,t)*(cfg.scalePercent/100f));
        int height=Math.round(TargetHealthHud.height(cfg)*(cfg.scalePercent/100f));
        return new Box(Math.clamp(w/2+cfg.offsetX-width/2,0,Math.max(0,w-width)),
                Math.clamp(h/2+cfg.offsetY,0,Math.max(0,h-height)),width,height,1);
    }
    public void beginTarget(GuiGraphicsExtractor g,net.minecraft.client.gui.Font f,
                            dev.targethealth.client.config.HudConfig cfg,TargetSnapshot t){
        Box b=target(g.guiWidth(),g.guiHeight(),f,cfg,t);
        begin(g,b.x,b.y,b.w,b.h);
    }
    public void adjustBounds(GuiGraphicsExtractor g,int[] result){
        Box b=box(g.guiWidth(),g.guiHeight(),result[0],result[1],result[2],result[3]);
        result[0]=b.x;result[1]=b.y;result[2]=b.w;result[3]=b.h;
    }
    Box preview(int w,int h){
        int boss=GildedBar.serverWidth(w);
        return switch(this){
            case SPLITS -> box(w,h,8,20,128,112);
            case PROFIT -> box(w,h,8,139,200,73);
            case CHESTS -> box(w,h,w/2+96,h-54,46,11);
            case KUUDRA_HP -> box(w,h,(w-128)/2,26,128,26);
            case SUPPLIES -> box(w,h,w-156,20,148,94);
            case BACKBONE -> box(w,h,(w-90)/2,h/2+44,90,25);
            case BUILD,EATEN -> box(w,h,(w-128)/2,h/2+21+(ordinal()-EATEN.ordinal())*23,128,21);
            case HOTBAR -> box(w,h,w/2-92,h-23,184,23);
            case LOW,PICKUP,RISK,FIGHT,RARE,GEAR,REQUEST -> box(w,h,w/2-120,h/2-40,240,40);
            case LOOT,ROUTE,CLICK,KILL,MAP_NOTE -> box(w,h,w/2-80,h-73,160,10);
            case MAP -> box(w,h,w-162,7,155,155);
            case TEAM -> box(w,h,w-141,Math.min(232,h-61),128,61);
            case ZONE -> box(w,h,6,Extras.timerY-8,156,28);
            case PORTAL -> box(w,h,6,Extras.timerY-8+(Extras.zoneTimer?16:0),156,24);
            case ARENA -> box(w,h,3,h/3-3,Minecraft.getInstance().font.width("Outside risk: nobody seen")+6,34);
            case POTION -> box(w,h,w/2-55,h*3/10-8,110,Minecraft.getInstance().font.lineHeight+16);
            case BOSS -> box(w,h,(w-boss)/2,21,boss,GildedBar.HEIGHT);
            case HEALTH,STAMINA -> box(w,h,w/2-91,h-(this==HEALTH?48:35),182,12);
            case TARGET -> {
                Box b=target(w,h,Minecraft.getInstance().font,TargetHealthFeature.config(),SAMPLE);
                yield box(w,h,b.x,b.y,b.w,b.h);
            }
            case HIT -> {
                Box b=TARGET.preview(w,h);
                int tw=Minecraft.getInstance().font.width("Last hit ~24.0 HP"),ty=b.y+b.h+3;
                yield box(w,h,b.x+(b.w-tw)/2,ty+10>h?b.y-12:ty,tw,10);
            }
        };
    }
    boolean enabled(){
        return Extras.graphics&&switch(this){
            case HOTBAR -> Prefs.align;
            case MAP -> Extras.customMap;
            case TEAM -> Extras.teammatePanel;
            case ZONE -> Extras.zoneTimer;
            case PORTAL -> Extras.portalTimer;
            case ARENA -> Extras.arenaPanel&&dev.targethealth.client.arena.ArenaAlerts.enabled();
            case POTION -> Extras.potionReminder;
            case BOSS -> Extras.gildedBoss;
            case HEALTH,STAMINA -> Prefs.align;
            case TARGET -> TargetHealthFeature.config().enabled;
            case HIT -> LastHit.enabled&&TargetHealthFeature.config().enabled;
            default -> true;
        };
    }
}
