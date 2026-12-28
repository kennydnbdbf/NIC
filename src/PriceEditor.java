package snowrain.ui;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;

final class PriceEditor extends Screen {
 final Screen parent;
 final Properties draft=new Properties();
 int x,y,tier;
 EditBox cost,tax,item,price;
 String error="",name="",unit="";
 PriceEditor(Screen parent){
  super(Component.literal("Kuudra pricing"));this.parent=parent;
  KuudraMarket.load();draft.putAll(KuudraMarket.custom);
 }
 String key(){return tier==0?"COST":"COST_T"+tier;}
 EditBox field(int dx,int dy,int width,String label,String value,boolean numeric){
  var box=new EditBox(font,x+dx,y+dy,width,16,Component.literal(label));
  box.setMaxLength(numeric?12:85);

  box.setValue(value);return addRenderableWidget(box);
 }
 void button(int dx,int dy,int width,String label,Runnable click){
  addRenderableWidget(Button.builder(Component.literal(label),b->click.run()).bounds(x+dx,y+dy,width,18).build());
 }
 @Override protected void init(){
  x=width/2-142;y=height/2-96;
  button(0,32,104,tier==0?"All tiers":RunBook.tiers[tier],()->{
   if(!stage())return;tier=(tier+1)%6;rebuildWidgets();
  });
  cost=field(111,33,171,"Total cost per paid chest",draft.getProperty(key(),""),true);
  tax=field(190,62,92,"Sales tax in basis points",draft.getProperty("TAX_BPS","0"),true);
  item=field(1,106,177,"Reward name or ID",name,false);
  price=field(185,106,97,"Coins per item",unit,true);
  item.setResponder(v->{name=v;price.setValue(draft.getProperty(KuudraMarket.id(v),""));unit=price.getValue();});
  price.setResponder(v->unit=v);
  button(0,168,135,"Cancel",this::onClose);
  button(148,168,135,"Save",this::save);
 }
 void set(String key,String value){if(value.isEmpty())draft.remove(key);else draft.setProperty(key,value);}
 boolean stage(){
  error="";
  if(!cost.getValue().matches("[0-9]*")||!tax.getValue().matches("[0-9]*")||!unit.matches("[0-9]*")){error="Use whole numbers without commas.";return false;}
  if(Long.parseLong("0"+tax.getValue())>10000){error="Tax cannot exceed 10000.";return false;}
  if(Long.parseLong("0"+cost.getValue())>100000000000L||Long.parseLong("0"+unit)>100000000000L){
   error="Maximum price is 100 billion.";return false;
  }
  set(key(),cost.getValue());set("TAX_BPS",tax.getValue());
  String id=KuudraMarket.id(name);
  if(!id.isBlank()||!unit.isEmpty()){
   if(!id.matches("[A-Z0-9_]+")||id.matches("COST.*|TAX_BPS")){error="Enter a valid item name or ID.";return false;}
   set(id,unit);
  }
  return true;
 }
 void save(){
  if(!stage())return;
  var file=KuudraMarket.config;
  try{
   var temp=Files.createTempFile(file.getParent(),"nic-market-",".tmp");
   try{
    try(var out=Files.newOutputStream(temp)){draft.store(out,"NIC unit prices, paid costs and sales tax in basis points");}
    try{Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
    catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
   }finally{Files.deleteIfExists(temp);}
   KuudraMarket.load();onClose();
  }catch(Exception e){error="Could not save market settings.";}
 }
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){minecraft.gui.setScreen(parent);}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
  g.fill(x-7,y-6,x+290,y+192,Styles.current().page());var theme=Styles.current();int a=theme.accent();
  g.text(font,"KUUDRA   /   Pricing",x,y,a,true);
  g.text(font,"Paid chest cost including key • blank = default",x,y+18,theme.text(),true);
  g.text(font,"Tax   /   100 = 1%",x,y+66,theme.text(),true);
  g.text(font,"Reward name or ID",x,y+91,a,true);g.text(font,"Unit price",x+185,y+91,a,true);
  g.text(font,"Blank removes override. Zero excludes an item.",x,y+130,theme.muted(),true);
  g.text(font,error.isEmpty()?"Changes apply to future claims.":error,x,y+146,error.isEmpty()?a:0xffff7777,true);
  super.extractRenderState(g,mx,my,delta);
 }
}
