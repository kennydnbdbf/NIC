package nic.kuudra;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nic.kuudra.WaypointBook.Point;

public final class WaypointEditor extends Screen {
 private final Point original;
 private final boolean deletion,creating;
 private final WaypointManager parent;
 private String name;
 private String[] xyz;
 private boolean fill,outline,phase;
 private int color;
 private static final int[] colors={0x54e6cf,0xffcb58,0xff6176,0x7dbaff,0xb998ff,0xa0f276,0xff87d8,0xffffff};
 private String error="";
 private int x,y;
 public WaypointEditor(Point p,boolean deleting){
  this(p,deleting,null,false);
 }
 WaypointEditor(Point p,boolean deleting,WaypointManager parent,boolean creating){
  super(Component.literal(deleting?"Delete waypoint":creating?"Add waypoint":"Edit waypoint"));
  this.parent=parent;this.creating=creating;
  original=p;deletion=deleting;name=p.name();xyz=p.xyz().split(" ");
  color=p.color();fill=p.fill();outline=p.outline();phase=p.phase();
 }
 private Button button(int l,int t,int w,String label,Runnable action){
  return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x+l,y+t,w,20).build());
 }
 private EditBox field(int l,int t,int w,String desc,String value,int limit,java.util.function.Consumer<String> edit){
  var box=new EditBox(font,x+l,y+t,w,18,Component.literal(desc));
  box.setMaxLength(limit);box.setValue(value);box.setResponder(edit);return addRenderableWidget(box);
 }
 private String flag(String text,boolean value){return text+(value?" ON":" OFF");}
 @Override protected void init(){
  x=width/2-132;y=height/2-100;
  if(!deletion){
   field(0,34,264,"Name",name,32,v->name=v);
   for(int i=0;i<3;i++){final int index=i;field(i*90,69,84,"XYZ".substring(i,i+1),xyz[i],10,v->xyz[index]=v);}
   button(0,95,84,"Color",()->{int i=0;while(i<colors.length&&colors[i]!=color)i++;color=colors[(i+1)%colors.length];});
   button(90,95,84,flag("Fill",fill),()->{fill=!fill;rebuildWidgets();});
   button(180,95,84,flag("Outline",outline),()->{outline=!outline;rebuildWidgets();});
   button(0,120,174,flag("Through walls",phase),()->{phase=!phase;rebuildWidgets();});
   button(180,120,84,"At feet",()->{if(minecraft.player!=null){var pos=minecraft.player.blockPosition().below();xyz=new String[]{""+pos.getX(),""+pos.getY(),""+pos.getZ()};rebuildWidgets();}});
  }
  button(0,174,128,"Cancel",this::onClose);
  button(136,174,128,deletion?"Delete #"+original.id():"Save",this::save);
 }
 @Override public void onClose(){minecraft.gui.setScreen(parent);}
 private void save(){
  try{
   if(deletion)Waypoints.book.change(null,original.id(),Waypoints.book.enabled);
   else{
    Point p=new Point(original.id(),name,Integer.parseInt(xyz[0].strip()),Integer.parseInt(xyz[1].strip()),Integer.parseInt(xyz[2].strip()),color,fill,outline,phase);
    if(creating){
     for(Point existing:Waypoints.book.points.values()){
      if(existing.x()==p.x()&&existing.y()==p.y()&&existing.z()==p.z()){
       error="Already marked by #"+existing.id();return;
      }
     }
    }
    Waypoints.book.change(p,0,Waypoints.book.enabled);
    if(creating)parent.showNewest();
   }
   WaypointDraw.clear();onClose();Waypoints.tell((deletion?"Deleted":"Saved")+" waypoint #"+original.id());
  }catch(IllegalArgumentException ex){error="Check the name and integer coordinates.";}
   catch(java.io.IOException ex){error="Save failed. Check the config folder.";}
 }
 @Override public boolean isPauseScreen(){return false;}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
  g.fill(0,0,width,height,0x99101014);
  g.fill(x-12,y-10,x+276,y+204,0xff111624);
  g.fill(x-12,y-10,x+276,y-8,0xff000000|color);
  super.extractRenderState(g,mx,my,delta);
  g.text(font,"KUUDRA   /   "+title.getString()+"  #"+original.id(),x,y+3,0xff000000|color,false);
  if(deletion){
   g.centeredText(font,font.plainSubstrByWidth(name,260),width/2,y+68,0xffffffff);
   g.centeredText(font,original.xyz(),width/2,y+83,0xffc7cfdf);
   g.centeredText(font,"Remove this saved marker?",width/2,y+108,0xffffbfaa);
  }else{
   g.text(font,"Name",x,y+21,0xffc7cfdf,false);
   for(int i=0;i<3;i++)g.text(font,"XYZ".substring(i,i+1),x+i*90,y+57,0xffc7cfdf,false);
   g.fill(x+6,y+101,x+14,y+109,0xff000000|color);
  }
  if(!error.isEmpty())g.centeredText(font,error,width/2,y+151,0xffff7777);
 }
}
