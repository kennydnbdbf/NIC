package nic.kuudra;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import nic.kuudra.WaypointBook.Point;

public final class WaypointManager extends Screen {
 private final Screen parent;
 private List<Point> visible;
 private int x,y,rows,page,pages;
 WaypointManager(Screen parent){
  super(Component.literal("Kuudra waypoints"));this.parent=parent;
 }
 private Button button(int l,int t,int w,String label,Runnable action){
  return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x+l,y+t,w,20).build());
 }
 private void move(int delta){
  int target=Math.clamp(page+delta,0,pages-1);
  if(target!=page){page=target;rebuildWidgets();}
 }
 @Override protected void init(){
  rows=Math.clamp((height-108)/30,1,8);
  int footer=58+rows*30;
  x=width/2-144;y=(height-footer-24)/2;
  var book=Waypoints.book;
  pages=Math.max(1,(book.points.size()+rows-1)/rows);
  page=Math.min(page,pages-1);
  visible=book.points.descendingMap().values().stream().skip((long)page*rows).limit(rows).toList();
  var add=button(0,21,88,"Add here",this::create);
  add.active=minecraft.player!=null&&book.error==null&&book.next<Integer.MAX_VALUE;
  add.setTooltip(Tooltip.create(Component.literal("Start a waypoint at the block beneath your feet.")));
  var preview=button(94,21,108,Waypoints.preview?"Preview ON":"Preview OFF",()->{
   Waypoints.preview=!Waypoints.preview;rebuildWidgets();
  });
  preview.setTooltip(Tooltip.create(Component.literal("Show enabled waypoints outside Kuudra until you change worlds.")));
  button(208,21,80,"Back",this::onClose);
  for(int i=0;i<visible.size();i++){
   Point point=visible.get(i);
   int top=53+i*30;
   var edit=button(178,top,48,"Edit",()->open(point,false,false));
   edit.setTooltip(Tooltip.create(Component.literal(point.name())));
   button(230,top,58,"Delete",()->open(point,true,false));
  }
  button(0,footer,70,"Previous",()->move(-1)).active=page>0;
  button(218,footer,70,"Next",()->move(1)).active=page+1<pages;
 }
 private void open(Point point,boolean delete,boolean create){
  minecraft.gui.setScreen(new WaypointEditor(point,delete,this,create));
 }
 private void create(){
  if(minecraft.player==null)return;
  var pos=minecraft.player.blockPosition().below();
  for(Point p:Waypoints.book.points.values()){
   if(p.x()==pos.getX()&&p.y()==pos.getY()&&p.z()==pos.getZ()){
    open(p,false,false);return;
   }
  }
  int id=Waypoints.book.next;
  open(new Point(id,"Point "+id,pos.getX(),pos.getY(),pos.getZ(),0x54e6cf,true,true,true),false,true);
 }
 void showNewest(){page=0;}
 @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
  move(-(int)Math.signum(dy));return true;
 }
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){minecraft.gui.setScreen(parent);}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
  int footer=y+58+rows*30;
  g.fill(0,0,width,height,0x99101014);
  g.fill(x-10,y-8,x+298,footer+30,0xff111624);
  g.fill(x-10,y-8,x+298,y-6,0xff54e6cf);
  super.extractRenderState(g,mx,my,delta);
  g.text(font,"KUUDRA   /   Waypoints",x,y+3,0xff54e6cf,false);
  String status=Waypoints.size()+" saved"+(Waypoints.enabled()?"":"  /  Hidden");
  g.text(font,status,x+288-font.width(status),y+3,0xffc7cfdf,false);
  if(visible.isEmpty())g.centeredText(font,"Use Add here or /nkw add to start.",width/2,y+59,0xffc7cfdf);
  for(int i=0;i<visible.size();i++){
   Point point=visible.get(i);
   int top=y+53+i*30;
   g.fill(x,top,x+3,top+20,0xff000000|point.color());
   g.text(font,font.plainSubstrByWidth("#"+point.id()+"  "+point.name(),163),x+8,top,0xffffffff,false);
   g.text(font,point.xyz(),x+8,top+11,0xffc7cfdf,false);
  }
  g.centeredText(font,Waypoints.book.error==null?(page+1)+" / "+pages:"Config read error",width/2,footer+6,Waypoints.book.error==null?0xffc7cfdf:0xffff7777);
 }
}
