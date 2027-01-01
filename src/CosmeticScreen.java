package snowrain.ui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import static snowrain.ui.Cosmetics.*;
import static snowrain.ui.Styles.mix;

final class CosmeticScreen extends Screen {
 private static final int SHOP=100,LOCKER=101,CLOSE=102,BACK=103,ACTION=104,SHARE=105,FILTER=110,BUNDLE=120,SET_ACTION=121,DAILY=122,PACK=130;
 private static final String[] SLOT={"Headwear","Back","Companion"};
 private static final int GOLD=0xffffd477;
 private final Screen parent;
 private final Hd h=new Hd();
 private final BufferedImage[] art=new BufferedImage[COUNT];
 private int[] daily={};
 private boolean bundle,confirm,bounties;
 private int group=2,set;
 private int selected=-1,hover=-1,left,top,lastBalance=-1;
 private boolean locker,dirty=true;
 private String clock="",error="";
 private long refreshAt;
 private double scale=1;
 private Hd.Theme theme;

 CosmeticScreen(Screen parent){
  super(Component.literal("Cosmetics"));
  this.parent=parent;
 }
 @Override protected void init(){
  Cosmetics.refresh();
  refreshAt=0;dirty=true;
  refresh();
 }
 private void refresh(){
  long now=System.nanoTime();
  if(refreshAt!=0&&now<refreshAt)return;
  refreshAt=now+500_000_000L;
  String remaining=countdown();
  int[] offers=offers();
  int cash=balance();
  if(cash!=lastBalance){lastBalance=cash;dirty=true;}
  dirty|=!Arrays.equals(daily,offers)||(!locker||bounties)&&!clock.equals(remaining);
  clock=remaining;daily=offers;
 }
 private boolean available(int id){
  for(int offer:daily)if(offer==id)return true;
  return false;
 }
 private boolean equippedNow(int id){return equipped(slot(id))==id;}
 private int target(double mouseX,double mouseY){
  var window=minecraft.getWindow();
  int w=window.getWidth(),height=window.getHeight();
  double next=Math.max(.1,Math.min((w-24)/(double)Hd.W,(height-24)/(double)Hd.H));
  dirty|=scale!=next;scale=next;
  left=(int)((w-Hd.W*scale)/2);top=(int)((height-Hd.H*scale)/2);
  double x=(mouseX*window.getGuiScale()-left)/scale,y=(mouseY*window.getGuiScale()-top)/scale;
  if(selected>=0){
   if(y>=545&&y<597){
    if(x>=384&&x<534)return BACK;
    if(x>=546&&x<816&&canAct())return ACTION;
   }
   return -1;
  }
  if(OutfitSync.available()&&x>=907&&x<1176&&y>=673&&y<714)return SHARE;
  if(y>=16&&y<60){
   if(x>=1132&&x<1176)return CLOSE;
   if(x>=308&&x<440)return SHOP;
   if(x>=444&&x<562)return LOCKER;
   if(x>=566&&x<716)return BUNDLE;
   if(x>=720&&x<850)return DAILY;
  }
  if(bounties)return -1;
  if(bundle&&y>=81&&y<167){
   for(int i=0;i<SETS.length;i++)if(x>=packX(i)&&x<packX(i)+158&&y>=packY(i)&&y<packY(i)+40)return PACK+i;
  }
  if(bundle&&x>=750&&x<1152&&y>=543&&y<605)return SET_ACTION;
  if(locker&&y>=85&&y<128){
   for(int i=0;i<3;i++)if(x>=376+150*i&&x<518+150*i)return FILTER+i;
  }
  for(int i=0;i<cardCount();i++){
   int a=cardX(i),b=cardY(i);
   if(x>=a&&x<a+cardW()&&y>=b&&y<b+cardH())return cardId(i);
  }
  return -1;
 }
 private int packX(int i){return 24+165*(i%7)+(i>=7?82:0);}
 private int packY(int i){return 81+46*(i/7);}
 private int cardId(int i){return bundle?SETS[set][i]:locker?LOCKER_ITEMS[group][i]:daily[i];}
 private int cardCount(){return bundle?3:locker?LOCKER_ITEMS[group].length:daily.length;}
 private int cardW(){return locker?182:376;}
 private int cardH(){return bundle?295:locker?164:249;}
 private int cardX(int i){return 24+i%(locker?6:3)*(cardW()+12);}
 private int cardY(int i){return (bundle?177:138)+i/(locker?6:3)*(cardH()+12);}
 private boolean canAct(){
  return owned(selected)||available(selected)&&price(selected)<=balance();
 }
 @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
  if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||twice)return true;
  refresh();
  int button=target(e.x(),e.y());
  dirty=true;error="";
  if(button!=SET_ACTION)confirm=false;
  if(button>=PACK&&button<PACK+SETS.length){set=button-PACK;return true;}
  switch(button){
   case CLOSE,BACK -> onClose();
   case SHARE -> OutfitSync.compose(minecraft);
   case FILTER,FILTER+1,FILTER+2 -> group=button-FILTER;
   case SHOP,LOCKER,BUNDLE,DAILY -> {bounties=button==DAILY;locker=button==LOCKER;bundle=button==BUNDLE;}

   case SET_ACTION -> {
    boolean purchase=!setOwned(set);
    if(purchase&&balance()<BUNDLE_PRICE)return true;
    if(purchase&&!confirm){confirm=true;return true;}
    confirm=false;
    if(!outfitAction(set,purchase))error="Could not save your set.";
   }
   case ACTION -> {
    if(selected==81&&!equippedNow(81)&&LocalCape.image()==null){error="Drop your image onto this window first.";return true;}
    if(owned(selected)){
     boolean was=equippedNow(selected);
     equip(selected);
     if(was==equippedNow(selected))error="Could not save your selection.";
     else selected=-1;
    }else if(!buy(selected)){
     Cosmetics.refresh();
     refreshAt=0;refresh();
     error="Purchase failed. Check your balance and try again.";
    }
   }
   default -> {if(button>=0&&button<COUNT)selected=button;}
  }
  return true;
 }
 @Override public boolean keyPressed(KeyEvent key){
  if(key.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){onClose();return true;}
  return super.keyPressed(key);
 }
 @Override public void onClose(){
  if(confirm){confirm=false;dirty=true;return;}
  if(selected>=0){selected=-1;dirty=true;error="";}
  else minecraft.gui.setScreen(parent);
 }
 @Override public boolean isPauseScreen(){return false;}
 @Override public void removed(){h.close();super.removed();}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float dt){
  refresh();
  int next=target(x,y);
  if(dirty||next!=hover){
   hover=next;theme=Hd.theme();
   paint();dirty=false;
  }
  g.fill(0,0,width,height,0xa0060812);
  h.show(g,left,top);
 }

 private void paint(){
  var t=theme;
  h.begin(Hd.W,Hd.H,scale);
  h.g.clip(new RoundRectangle2D.Double(0,0,Hd.W,Hd.H,30,30));
  h.rect(0,0,Hd.W,Hd.H,t.page());
  h.rect(0,0,Hd.W,76,t.side());
  Menu.wither(h,t.accent());
  h.text("Cosmetics",89,20,28,true,t.text());
  h.round(304,12,550,52,14,t.page());
  button(308,16,132,44,SHOP,"Daily shop",!locker&&!bundle&&!bounties);
  button(444,16,118,44,LOCKER,"Locker",locker);
  button(566,16,150,44,BUNDLE,"Bundles",bundle);
  button(720,16,130,44,DAILY,"Bounties",bounties);
  String cash=balance()+" N-Bucks";
  double width=Hd.width(cash,19,true)+62;
  h.round(1114-width,16,width,44,22,0xff342a1d);
  coin(1139-width,38,12);
  h.right(cash,1097,26,19,true,GOLD);
  h.round(1132,16,44,44,12,hover==CLOSE?t.hover():t.page());
  Menu.cross(h,1154,38,7,t.text());
  if(bounties){drawDaily();h.end();return;}
  if(!bundle)h.text(locker?"Your collection":"Today's selection",24,91,25,true,t.text());
  if(locker){
   int n=0;
   for(int i=0;i<COUNT;i++)if(owned(i))n++;
   for(int i=0;i<3;i++)button(376+i*150,85,142,43,FILTER+i,i==2?"Companions":SLOT[i],group==i);
   h.right(n+" / "+COUNT+" owned",1176,98,17,true,t.muted());
  }else if(bundle){
   for(int i=0;i<SETS.length;i++)button(packX(i),packY(i),158,40,PACK+i,SET_NAMES[i],set==i);
   h.round(24,494,1152,158,16,t.side());
   boolean mine=setOwned(set);
   h.text(mine?"Your "+SET_NAMES[set]+" set":"All three for 4,000 N-Bucks",50,524,26,true,t.text());
   h.text(!error.isEmpty()?error:mine?"Choose a piece above or wear all three together.":"Includes "+name(SETS[set][0])+", "+name(SETS[set][1])+" and "+name(SETS[set][2])+".",50,578,18,false,t.muted());
   String label=mine?(setWorn(set)?"Unequip set":"Equip full set"):confirm?"Confirm purchase  /  4,000":"Buy set  /  4,000";
   if(!mine&&balance()<BUNDLE_PRICE){
    h.round(750,543,402,62,11,t.line());
    h.center("Need "+(BUNDLE_PRICE-balance())+" more N-Bucks",951,563,18,true,t.muted());
   }else button(750,543,402,62,SET_ACTION,label,true);
  }else h.right("Refreshes in  "+clock,1176,98,17,true,t.muted());
  for(int i=0;i<cardCount();i++)card(i,cardId(i));
  h.rect(24,667,1152,1,t.line());
  if(OutfitSync.available())button(907,673,269,41,SHARE,"Share outfit in party",false);
  else h.right("Share on Hypixel   /nic share",1176,682,17,false,t.muted());
  if(selected>=0)dialog();
  h.end();
 }
 private void drawDaily(){
  var t=theme;
  var day=Cosmetics.day();
  h.text("Daily bounties",24,100,26,true,t.text());
  h.right("Resets in  "+clock+"   /   UTC",1176,104,17,true,t.muted());
  h.round(24,153,1152,66,14,t.side());
  h.text("Daily login",46,172,20,true,t.text());
  h.right(day.login?"Claimed   +50 N-Bucks":"Join multiplayer for +50 N-Bucks",1152,174,18,true,Styles.visible(GOLD,t.side()));
  for(int i=0;i<3;i++){
   var task=day.tasks[i];
   int y=233+i*109,n=day.progress[i],goal=task.target();
   h.round(24,y,1152,97,14,t.side());
   h.text(task.label(),46,y+15,21,true,t.text());
   h.right((n>=goal?"Claimed   ":"")+"+100 N-Bucks",1152,y+15,18,true,Styles.visible(GOLD,t.side()));
   h.round(46,y+63,988,9,4,t.line());
   if(n>0)h.round(46,y+63,988.0*n/goal,9,4,t.accent());
   h.right(n+" / "+goal,1152,y+54,18,true,t.text());
  }
  h.text("Kuudra",26,570,19,true,t.accent());
  h.text("Defeat Kuudra +10     /     Under 60s +15     /     No party deaths +5",192,570,18,false,t.text());
  h.text("Ravengard",26,610,19,true,t.accent());
  h.text("Escape +50     /     Defeat +10     /     Deathless escape +100",192,610,18,false,t.text());
  h.text("Kill streaks",26,650,19,true,t.accent());
  h.text("Each kill +10     /     Three +30     /     Five +75     /     Resets on death",192,650,18,false,t.text());
 }
 private void coin(double x,double y,double r){
  h.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r),GOLD);
  h.fill(new Ellipse2D.Double(x-r+2,y-r+2,2*r-4,2*r-4),0xffb87116);
  h.center("N",x,y-r*.79,r*1.28,true,0xffffedab);
 }
 private void button(int x,int y,int w,int height,int key,String label,boolean primary){
  var t=theme;
  int bg=primary?t.accent():t.page(),fg=primary?t.onAccent():t.text();
  if(hover==key)bg=mix(bg,fg,.13);
  h.round(x,y,w,height,11,bg);
  h.center(label,x+w/2d,y+height/2d-11,key>=PACK?16:18,true,fg);
 }
 private void card(int position,int id){
  int x=cardX(position),y=cardY(position),w=cardW(),height=cardH();
  int base=height-(locker?51:58),accent=color(id);
  boolean hot=id==hover,wearing=equippedNow(id);
  h.round(x,y,w,height,15,hot?accent:wearing?theme.accent():theme.line());
  int d=hot||wearing?3:1;
  var clip=h.g.getClip();
  h.g.clip(new RoundRectangle2D.Double(x+d,y+d,w-d*2,height-d*2,26,26));
  showcase(id,x,y,w,base,bundle?179:locker?80:151);
  if(!locker)h.text(SLOT[slot(id)],x+16,y+11,15,true,mix(accent,0xffffffff,.55));
  h.right(rarity(id),x+w-16,y+11,15,true,rarityColor(id));
  h.rect(x,y+base,w,height-base,hot?theme.hover():theme.side());
  int size=21;
  String status=wearing?"Equipped":owned(id)?"Owned":bundle?"In set":locker&&!available(id)?"Locked":""+price(id);
  boolean priced=!bundle&&!owned(id)&&(!locker||available(id));
  double right=x+w-16,ty=y+base+(height-base)/2d;
  double costWidth=Hd.width(status,16,true);
  int textColor=wearing?theme.accent():owned(id)?theme.text():priced?Styles.visible(GOLD,theme.side()):theme.muted();
  if(locker){
   h.center(Hd.fit(name(id),w-8,17,true),x+w/2,y+base+3,17,true,theme.text());
   h.center(status,x+w/2+(priced?12:0),y+base+25,16,true,textColor);
   if(priced)coin(x+w/2-costWidth/2-5,y+base+35,9);
   h.g.setClip(clip);
   return;
  }
  if(priced)coin(right-costWidth-15,ty,10);
  h.right(status,right,ty-10,16,true,textColor);
  h.text(Hd.fit(name(id),w-costWidth-(priced?70:42),size,true),x+16,ty-size*.62,size,true,theme.text());
  h.g.setClip(clip);
 }
 private void showcase(int id,int x,int y,int w,int height,int size){
  int accent=color(id);
  var g=h.g;
  g.setPaint(new GradientPaint(x,y,new Color(mix(0xff080d1b,accent,.13)),x+w,y+height,new Color(mix(0xff13172b,accent,.37))));
  g.fillRect(x,y,w,height);
  int cx=x+w/2,cy=y+height/2+7;
  for(int i=0;i<7;i++){
   double a=x+w*(.10+((i*37+id*13)%79)*.01),b=y+height*(.26+((i*53+id*7)%59)*.01);
   double r=i%3==0?4:2;
   h.poly(0x66ffffff,a,b-r,a+1,b-1,a+r,b,a+1,b+1,a,b+r,a-1,b+1,a-r,b,a-1,b-1);
  }
  h.fill(new Ellipse2D.Double(cx-w*.18,y+height-16,w*.36,9),0x3104040d);
  if(id==81&&LocalCape.image()!=null)art[id]=LocalCape.image();
  if(art[id]==null)art[id]=preview(id);
  var image=art[id];
  double factor=Math.min((w-52d)/image.getWidth(),(double)size/image.getHeight());
  int iw=(int)(image.getWidth()*factor),ih=(int)(image.getHeight()*factor);
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
  g.drawImage(image,cx-iw/2,cy-ih/2,iw,ih,null);
 }
 @Override public void onFilesDrop(java.util.List<java.nio.file.Path> paths){
  if(selected!=81||paths.size()!=1)return;
  dirty=true;
  try{
   LocalCape.load(paths.getFirst());
   art[81]=null;
   if(!equippedNow(81))equip(81);
   error="";
  }catch(Exception ex){error="Use a PNG or JPEG up to 16 MB and 8192 px.";}
 }
 private void dialog(){
  var t=theme;
  int id=selected,cost=price(id),balance=balance(),other=equipped(slot(id));
  boolean owned=owned(id),wearing=equippedNow(id);
  h.rect(0,0,Hd.W,Hd.H,0xb7000009);
  h.round(358,98,484,524,19,t.line());
  h.round(360,100,480,520,18,t.side());
  var clip=h.g.getClip();
  h.g.clip(new RoundRectangle2D.Double(360,100,480,520,36,36));
  showcase(id,360,100,480,272,216);
  h.g.setClip(clip);
  h.text(SLOT[slot(id)]+"   /   "+rarity(id),384,391,16,true,Styles.visible(rarityColor(id),t.side()));
  h.text(name(id),384,414,29,true,t.text());
  String label,info;
  if(owned){
   label=wearing?"Unequip":"Equip";
   info=wearing?"Currently equipped":other<0?"In your locker":"Replaces "+name(other);
  }else if(bundle){
   label="Set exclusive";info="Available in the "+SET_NAMES[set]+" bundle.";
  }else if(!available(id)){
   label="Unavailable";info="Check the next daily selection.";
  }else{
   label="Buy for "+cost+" N-Bucks";
   info=balance>=cost?"Balance after purchase: "+(balance-cost)+" N-Bucks":"You need "+(cost-balance)+" more N-Bucks.";
  }
  if(id==81)info="Drop an image here. Only you see this cape.";
  h.text(info,384,465,18,false,t.text());
  if(!error.isEmpty())h.text(error,384,501,15,true,Styles.visible(0xffff8172,t.side()));
  button(384,545,150,52,BACK,"Back",false);
  if(canAct())button(546,545,270,52,ACTION,label,true);
  else{
   h.round(546,545,270,52,11,t.line());
   h.center(label,681,560,18,true,t.muted());
  }
 }
 // Rasterize the same cuboids used on the player, once per item per screen.
 // The depth buffer keeps inset details and overlapping wings in the right order.
 private record Point(double x,double y,double z){
  Point delta(Point p){return new Point(x-p.x,y-p.y,z-p.z);}
 }
 static BufferedImage preview(int id){
  List<float[]> boxes=new ArrayList<>();
  Wearables.boxes(id,boxes::add);
  if(boxes.isEmpty())return new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB);
  double yaw=slot(id)==2?.48:slot(id)==1?.16:.37,pitch=id==3?.48:slot(id)==1?.12:.29;
  double sy=Math.sin(yaw),cy=Math.cos(yaw),sp=Math.sin(pitch),cp=Math.cos(pitch);
  double x0=Double.MAX_VALUE,y0=x0,x1=-x0,y1=-x0;
  List<Point[]> cubes=new ArrayList<>();
  for(float[] box:boxes){
   Point[] points=new Point[8];
   for(int i=0;i<8;i++){
    double x=-box[0]+((i&1)==0?-.5:.5)*box[3],y=box[1]+((i&2)==0?-.5:.5)*box[4];
    double z=box[2]+((i&4)==0?-.5:.5)*box[5],depth=x*sy+z*cy;
    Point p=points[i]=new Point(x*cy-z*sy,y*cp-depth*sp,y*sp+depth*cp);
    x0=Math.min(x0,p.x);y0=Math.min(y0,p.y);x1=Math.max(x1,p.x);y1=Math.max(y1,p.y);
   }
   cubes.add(points);
  }
  double scale=Math.min(848/(x1-x0),432/(y1-y0));
  int w=2+(int)Math.ceil((x1-x0)*scale),h=2+(int)Math.ceil((y1-y0)*scale);
  BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
  double[] depth=new double[w*h];
  Arrays.fill(depth,Double.POSITIVE_INFINITY);
  for(int j=0;j<cubes.size();j++){
   var points=cubes.get(j);
   for(int i=0;i<8;i++){
    var p=points[i];
    points[i]=new Point(1+(p.x-x0)*scale,1+(p.y-y0)*scale,p.z);
   }
   int rgb=0xff000000|(int)boxes.get(j)[6];
   Point a=points[0],x=points[1].delta(a),y=points[2].delta(a),z=points[4].delta(a);
   face(result,depth,a,x,z,mix(rgb,0xffffffff,.18));
   face(result,depth,a,y,z,mix(rgb,0xff040821,.31));
   face(result,depth,a,x,y,rgb);
  }
  return result;
 }
 private static void face(BufferedImage image,double[] depth,Point p,Point u,Point v,int rgb){
  double det=u.x*v.y-u.y*v.x;
  if(Math.abs(det)<1e-8)return;
  int x0=(int)(p.x+Math.min(0,u.x)+Math.min(0,v.x)),y0=(int)(p.y+Math.min(0,u.y)+Math.min(0,v.y));
  int x1=(int)(p.x+Math.max(0,u.x)+Math.max(0,v.x)),y1=(int)(p.y+Math.max(0,u.y)+Math.max(0,v.y));
  for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
   double dx=x+.5-p.x,dy=y+.5-p.y;
   double s=(dx*v.y-dy*v.x)/det,t=(dy*u.x-dx*u.y)/det;
   if(s<0||s>1||t<0||t>1)continue;
   int index=y*image.getWidth()+x;
   double d=p.z+s*u.z+t*v.z;
   if(d<=depth[index]+1e-7){
    depth[index]=d;
    image.setRGB(x,y,rgb);
   }
  }
 }
}
