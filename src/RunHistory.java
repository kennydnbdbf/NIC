package snowrain.ui;
import static snowrain.ui.KuudraStats.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;

final class RunHistory extends Screen {
 static void settings(Menu m){
  int i=Menu.STATS;
  m.add(i,"Kuudra Insights","Session report, party chemistry, party consistency, run autopsy, history and parties, and personal bests.","Open",()->InsightsScreen.open(m,0,null));
  m.group(i,"Run tracking","Run tracking","Store timestamps, names, deaths and supply counts locally.",record,()->{
   record=!record;if(!record){book.phase=0;book.pbUntil=0;}
  },()->{
   m.add(i,"Run splits","Seven phases, overall time and projected pace.",splits,()->splits=!splits);
   m.add(i,"Split color ratings","Rate each split, overall and pace from white (fastest) to dark red. Off uses your theme accent.",rateSplits,()->rateSplits=!rateSplits);
   m.add(i,"Personal best sound","Play a quiet chime after a new tier record.",pbSound,()->pbSound=!pbSound);
   m.add(i,"Supply tracker","Supply spawn countdown, delivery order, names and times.",supply,()->supply=!supply);
  });
 }
 final Screen parent;
 RunHistory(Screen parent){super(Component.literal("Kuudra statistics"));this.parent=parent;}
 static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("MMM d HH:mm",Locale.ROOT).withZone(ZoneId.systemDefault());
 static String date(long t){return DATE.format(Instant.ofEpochMilli(t));}
 record Row(String first,String second,Runnable open){}
 final ArrayList<Row> rows=new ArrayList<>();
 int mode,page,tier,x,y,w,limit,pages;
 boolean bestOnly;
 String filter="";
 RunBook.Run selected;
 EditBox search;

 static final String[] tabs={"Runs","Parties","Bests"};
 void row(String a,String b){rows.add(new Row(a,b,null));}
 void button(int left,int top,int width,String label,Runnable action){
  addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x+left,y+top,width,18).build());
 }
 boolean detail(){return selected!=null;}
 int back;
 void detail(RunBook.Run run){selected=run;back=page;page=0;rebuildWidgets();}
 @Override protected void init(){
  w=Math.min(440,width-20);x=(width-w)/2;limit=Math.clamp((height-110)/25,1,12);y=(height-limit*25-101)/2;
  for(int i=0;i<tabs.length;i++){int j=i;button(i*w/tabs.length,15,w/tabs.length-2,(mode==i?"• ":"")+tabs[i],()->{
   mode=j;page=0;selected=null;rebuildWidgets();
  });}
  if(!detail()&&mode<2){
   search=new EditBox(font,x+2,y+38,w-162,16,Component.literal("Teammate"));
   search.setHint(Component.literal("Find teammate"));search.setMaxLength(16);search.setValue(filter);
   search.setResponder(s->{filter=s;page=0;populate();});addRenderableWidget(search);
   button(w-154,37,77,tier==0?"All tiers":RunBook.tiers[tier],()->{tier=(tier+1)%6;page=0;rebuildWidgets();});
   button(w-75,37,74,mode==1?(bestOnly?"Full teams":"Players"):(bestOnly?"Fastest":"Newest"),()->{bestOnly=!bestOnly;page=0;rebuildWidgets();});
  }else if(selected!=null){
   button(0,37,115,"Copy party",()->minecraft.keyboardHandler.setClipboard(String.join(" ",selected.team())));
   button(119,37,112,"Run autopsy",()->InsightsScreen.open(this,2,selected));
  }
  int footer=limit*25+70;
  button(0,footer,64,"Previous",()->move(-1));button(w-64,footer,64,"Next",()->move(1));
  button(w/2-34,footer,68,detail()?"Back":"Close",this::onClose);
  populate();
 }
 void move(int delta){page=Math.clamp(page+delta,0,pages-1);}
 static String split(long ms){return ms==0?"Skipped":sec(ms);}
 void breakdown(long[] b){
  row("Supplies   "+split(b[0])+"      Build   "+split(b[1]),"Eaten   "+split(b[2])+"      Stun   "+split(b[3]));
  row("DPS   "+split(b[4])+"      Skip   "+split(b[5]),"Boss   "+split(b[6]));
 }
 void populate(){
  rows.clear();
  if(selected!=null){
   var r=selected;row(date(r.date())+"   "+RunBook.tiers[r.tier()]+"   "+r.outcome(),sec(r.total()));
   breakdown(r.splits());
   for(var e:r.deliveries())row("Supply "+e.number()+"   "+e.player(),placement(e)+(e.approx()?"   •   estimated from chat":""));
   for(String n:r.team())row(n,r.deaths().getOrDefault(n,0)+" deaths    "+r.supplies().getOrDefault(n,0)+" supplies");
  }else if(mode==2){
   for(int k=0;k<6;k++){
    long[] b=book.best[k];if(b[7]==0)continue;
    long ideal=0;boolean complete=true;
    for(int i=0;i<7;i++){ideal+=b[i];if(b[i]<0)complete=false;}
    row(RunBook.tiers[k]+"   PB "+sec(b[7]),"Best possible   "+(complete?sec(ideal):"—"));
    breakdown(b);
   }
  }else{
   Map<String,List<RunBook.Run>> groups=new TreeMap<>();
   var runs=book.runs.reversed().stream().filter(r->(tier==0||tier==r.tier())&&r.team().stream().anyMatch(n->n.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))));
   if(mode==0&&bestOnly)runs=runs.filter(r->r.won()&&r.total()>0).sorted(Comparator.comparingLong(RunBook.Run::total));
   for(var r:runs.toList()){
    if(mode==0)rows.add(new Row(date(r.date())+"    "+RunBook.tiers[r.tier()]+"    "+r.outcome()+"    "+sec(r.total()),String.join(", ",r.team()),()->detail(r)));
    else{
     var names=new ArrayList<>(r.team());names.removeIf(n->n.equalsIgnoreCase(minecraft.getUser().getName()));
     if(bestOnly&&names.size()!=3)continue;
     for(String n:bestOnly?List.of(String.join(", ",names)):names)groups.computeIfAbsent(n,z->new ArrayList<>()).add(r);
    }
   }
   var ranked=new ArrayList<>(groups.entrySet());
   ranked.sort(Comparator.comparingLong(e->e.getValue().stream().filter(r->r.won()&&r.total()>0).mapToLong(RunBook.Run::total).min().orElse(Long.MAX_VALUE)));
   for(var e:ranked){
    var list=e.getValue();var wins=list.stream().filter(r->r.won()&&r.total()>0).mapToLong(RunBook.Run::total).summaryStatistics();
    var fastest=list.stream().filter(r->r.won()&&r.total()>0).min(Comparator.comparingLong(RunBook.Run::total)).orElse(list.getFirst());
    rows.add(new Row(e.getKey(),list.size()+" runs   "+list.stream().filter(RunBook.Run::won).count()*100/list.size()+"% wins    Avg "+sec((long)wins.getAverage())+"   Best "+sec(wins.getCount()==0?0:wins.getMin()),()->detail(fastest)));
   }

  }
  pages=Math.max(1,(rows.size()+limit-1)/limit);move(0);
 }
 @Override public boolean mouseScrolled(double x,double y,double dx,double dy){move(-(int)Math.signum(dy));return true;}
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
  double dy=event.y()-y-61;
  int i=(int)dy/25;
  if(event.button()==0&&dy>=0&&i<limit&&event.x()>=x&&event.x()<x+w&&page*limit+i<rows.size()){
   var r=rows.get(page*limit+i);if(r.open!=null)r.open.run();return true;
  }
  return super.mouseClicked(event,twice);
 }
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){
  if(detail()){selected=null;page=back;rebuildWidgets();}else minecraft.gui.setScreen(parent);
 }
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
  var theme=Styles.current();int accent=theme.accent();g.fill(x-6,y-5,x+w+6,y+limit*25+94,theme.page());
  g.text(font,"KUUDRA   /   "+tabs[mode],x,y,accent,true);
  String s=(book.error?"File error • ":"")+(page+1)+" / "+pages;g.text(font,s,x+w-font.width(s),y,theme.text(),true);
  if(rows.isEmpty())g.centeredText(font,"No matching records yet.",width/2,y+67,theme.muted());
  for(int i=0;i<limit&&page*limit+i<rows.size();i++){
   int top=y+61+25*i;var r=rows.get(page*limit+i);
   g.fill(x,top,x+w,top+23,r.open!=null&&my>=top&&my<top+23&&mx>=x&&mx<x+w?theme.hover():theme.side());
   g.text(font,font.plainSubstrByWidth(r.first,w-12),x+6,top+2,theme.text(),true);
   g.text(font,font.plainSubstrByWidth(r.second,w-12),x+6,top+13,accent,true);
  }
  super.extractRenderState(g,mx,my,delta);
  for(var widget:children())if(widget instanceof Button button){
   int l=button.getX(),t=button.getY(),r=l+button.getWidth();
   boolean active=button.getMessage().getString().startsWith("•");
   g.fill(l,t,r,t+18,active?accent:button.isHoveredOrFocused()?theme.hover():theme.bar());
   g.centeredText(font,button.getMessage().getString(),(l+r)/2,t+5,active?theme.onAccent():theme.text());
  }
 }
}
