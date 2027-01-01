package snowrain.ui;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import static snowrain.ui.RunInsights.*;
import static snowrain.ui.RunBook.Run;

final class InsightsScreen extends Screen {
 static final String[] tabs={"Session report","Party chemistry","Run autopsy","Party consistency"};
 static final int GREEN=0xff6ce1b0,RED=0xffff9389;
 final Button[] navigation=new Button[tabs.length+1];
 final Screen parent;
 final String self;
 final List<Run> runs;
 final List<Session> sessions;
 final List<Integer> tiers;
 int mode,sessionIndex,runIndex,tierIndex,offset,visible,x,y,w,h;
 boolean teams;
 int origin=-1;
 final int[] scroll=new int[tabs.length];
 List<Run> scope;
 String scopeName="All runs";
 Chemistry focus;
 Consistency lineup;
 int consistencyTier,rankingOffset;
 boolean fullLineups=true;
 long copied;
 String titleText,heading,summary;
 record Stat(String label,String value,int color){}
 record Line(String text,String value,int color,Runnable click,double bar){}
 record Hit(int x,int y,int w,int h,Runnable fn){}
 final List<Stat> stats=new ArrayList<>();
 final List<Line> lines=new ArrayList<>();
 final List<Hit> hits=new ArrayList<>();
 static void open(Screen parent,int mode,Run selected){
  var m=Minecraft.getInstance();
  m.gui.setScreen(new InsightsScreen(parent,mode,selected,m.getUser().getName(),KuudraStats.book.runs));
 }
 InsightsScreen(Screen parent,int mode,Run selected,String self,List<Run> history){
  super(Component.literal("Kuudra insights"));
  this.parent=parent;this.mode=mode;this.self=self;
  runs=history.stream().sorted(Comparator.comparingLong(Run::date)).toList();
  scope=runs; sessions=sessions(runs);sessionIndex=sessions.size()-1;
  runIndex=selected==null?runs.size()-1:runs.indexOf(selected);
  if(runIndex<0)runIndex=runs.size()-1;
  tiers=runs.reversed().stream().map(Run::tier).filter(t->t>0).distinct().toList();
 }
 @Override protected void init(){
  w=Math.min(466,width-12);h=Math.min(321,height-10);
  x=(width-w)/2;y=(height-h)/2;visible=Math.max(1,(h-145)/17);
  int inner=w-16;
  for(int i=0;i<tabs.length;i++){
   int j=i,left=x+8+inner*i/tabs.length;
   navigation[i]=addRenderableWidget(Button.builder(Component.literal(tabs[i]),btn->tab(j))
    .bounds(left,y+21,inner*(i+1)/tabs.length-inner*i/tabs.length-1,19).build());
  }
  navigation[tabs.length]=addRenderableWidget(Button.builder(Component.literal("Archive"),btn->minecraft.gui.setScreen(new RunHistory(this)))
    .bounds(x+w-67,y+3,59,17).build());
  populate();
 }
 static String time(long ms){
  if(ms<0)return "—";
  long cs=Math.round(ms/10d);
  return cs<6000?String.format(Locale.ROOT,"%.2fs",cs/100d):String.format(Locale.ROOT,"%d:%02d.%02d",cs/6000,cs/100%60,cs%100);
 }
 static String span(long ms){return String.format(Locale.ROOT,"%dm %02ds",ms/60000,ms/1000%60);}
 static String change(long ms){return String.format(Locale.ROOT,"%+.2fs",ms/1000d);}
 static String pct(int n){return n<0?"—":n+"%";}
 static int color(long delta){return delta<0?GREEN:delta>0?RED:0;}
 void line(String key,String value){lines.add(new Line(key,value,0,null,0));}
 void link(String key,String value,Runnable click){lines.add(new Line(key,value,0,click,0));}
 void stat(String label,String value){stats.add(new Stat(label,value,0));}
 void populate(){
  lines.clear();stats.clear();hits.clear();copied=0;
  if(runs.isEmpty()){
   titleText="No saved attempts";heading="Run tracking";summary="Enable Run tracking in Kuudra Statistics.";
   line("Complete a Kuudra run to start collecting data.","");return;
  }
  switch(mode){
   case 0->report();
   case 1->party();
   case 2->autopsy();
   case 3->consistencyPage();
  }
  offset=Math.clamp(offset,0,Math.max(0,lines.size()-visible));
 }
 void selectRun(Run r){
  if(mode==0)scope=sessions.get(sessionIndex).runs();
  else if(mode==1&&focus!=null)scope=focus.runs();
  else if(mode==3&&lineup!=null)scope=lineup.attempts();
  else scope=runs;
  if(!scope.contains(r))scope=runs;
  scopeName=scope==runs?"All runs":mode==0?"Session":mode==3?lineup.name():focus.name();
  origin=mode==2?-1:mode;
  scroll[mode]=offset;
  mode=2;runIndex=scope.indexOf(r);offset=0;populate();
 }
 void allRuns(){
  Run selected=scope.get(runIndex);
  scope=runs;scopeName="All runs";runIndex=runs.indexOf(selected);populate();
 }
 void focusOn(Chemistry c){
  if(focus==null)listOffset=offset;
  focus=c;offset=0;populate();
 }
 void player(Run r,String name){
  var groups=chemistry(runs,self,r.tier(),false);
  for(var c:groups)if(c.name().equalsIgnoreCase(name)){
   scroll[2]=offset;mode=1;teams=false;tierIndex=tiers.indexOf(r.tier());
   if(focus==null)listOffset=scroll[1];
   scope=c.runs();scopeName=c.name();runIndex=scope.indexOf(r);origin=1;
   focus=c;offset=0;populate();return;
  }
 }
 void report(){
  var session=sessions.get(sessionIndex);
  var list=session.runs();long[] wins=times(list);
  titleText=RunHistory.date(session.start())+"   /   "+span(session.duration());
  stat("Clears",session.count("Won")+" / "+list.size());
  stat("Median",time(median(wins)));
  stat("Fastest",wins.length>0?time(wins[0]):"—");
  heading=pct(rate(list))+" cleared";
  summary=session.count("Restart")+" restarted   /   "+session.count("Failed")+" failed   /   "+session.count("Left")+" left";
  long average=Math.round(Arrays.stream(wins).average().orElse(-1));
  line("Average clear",time(average));
  if(list.stream().map(Run::tier).distinct().count()>1)line("Multiple tiers","Clear times combine all tiers");
  line("Within 5s of median",wins.length<3?"Need 3 clears":pct(stable(wins)));
  line("Under 60s  /  under 70s",Arrays.stream(wins).filter(t->t<60000).count()+"  /  "+Arrays.stream(wins).filter(t->t<70000).count());
  var d=session.breakdown();
  line("Downtime breakdown",d.incomplete()?"Estimated / partial timings":"First start to last finish");
  line("Time in clears",span(d.clears()));
  line("Time in restarts",span(d.restarts()));
  line("Failed / left",span(d.other()));
  line(d.incomplete()?"Gaps / untracked":"Between attempts",span(d.waiting())+"   /   "+pct((int)Math.round(100d*d.waiting()/Math.max(1,session.duration()))));
  var money=new KuudraProfit.Session();
  if(KuudraProfit.data.reports!=null)for(var r:list){
   var event=KuudraProfit.data.reports.get(r.date());if(event!=null)money.merge(event);
  }
  int claims=money.free+money.paid;
  if(claims==0&&money.expenses==0&&money.pending.isEmpty())line("Claim profit","No linked claims");
  else if(!money.pending.isEmpty()||money.unknown>0)line("Claim profit","Pricing incomplete");
  else{
   long net=money.loot-money.expenses;
   line("Net from "+claims+" claims",(net<0?"-":"+")+KuudraProfit.coins(Math.abs(net)));
   if(session.duration()>=60000)line("Profit per session hour",(net<0?"-":"+")+KuudraProfit.coins(Math.abs(net)*3600000d/session.duration()));
  }
  line("Party deaths",String.valueOf(session.deaths()));
  var deaths=new TreeMap<String,Integer>(String.CASE_INSENSITIVE_ORDER);
  var supplies=new TreeMap<String,Integer>(String.CASE_INSENSITIVE_ORDER);
  for(var r:list){
   for(String n:r.team())deaths.putIfAbsent(n,0);
   r.deaths().forEach((n,v)->deaths.merge(n,v,Integer::sum));
   r.supplies().forEach((n,v)->supplies.merge(n,v,Integer::sum));
  }
  deaths.forEach((n,v)->line(n,v+" deaths   /   "+supplies.getOrDefault(n,0)+" supplies"));
  line("Attempts   /   click to review","Newest first");
  for(var r:list.reversed())link(RunHistory.date(r.date())+"   T"+r.tier(),r.outcome()+"   "+(r.total()>0?time(r.total()):"—"),()->selectRun(r));
  line("Session gap","30 min since previous attempt");
  line("Earnings","Counted when claimed");
 }
 void party(){
  if(tiers.isEmpty()){
   titleText="No known tier";heading="Party chemistry";summary="Waiting for a run with a recorded tier.";return;
  }
  int tier=tiers.get(tierIndex);
  var groups=chemistry(runs,self,tier,teams);
  titleText=RunBook.tiers[tier]+"   /   "+(teams?"Full parties":"Teammates");
  if(focus!=null){
   var c=focus;
   stat("Chemistry",c.score()<0?"—":c.score()+"/100");
   stat("Cleared",pct(c.winRate()));stat("Best",time(c.best()));
   heading=c.name();summary="";
   if(!teams){
    long lineups=c.runs().stream().map(r->r.team().stream().map(n->n.toLowerCase(Locale.ROOT)).sorted().toList()).distinct().count();
    line("Distinct lineups",lineups==1?"1   /   shared team results":Long.toString(lineups));
   }
   link("Review latest run",RunHistory.date(c.runs().getLast().date()),()->selectRun(c.runs().getLast()));
   line("Median together",time(c.typical()));
   line(teams?"Other lineups":"Without this player",time(c.without()));
   if(c.score()>=0){
    long gap=c.typical()-c.without();
    lines.add(new Line("Pace difference",change(gap),color(gap),null,0));
   }
   line("Timed wins together / other",times(c.runs()).length+" / "+c.otherWins());
   line("Within 5s of median",pct(stable(times(c.runs()))));
   if(c.score()<0)line("Score unavailable","3 wins with and 3 without needed");
   line("Attempts   /   click to review",String.valueOf(c.runs().size()));
   for(var r:c.runs().reversed())link(RunHistory.date(r.date()),r.outcome()+"   "+(r.total()>0?time(r.total()):"—"),()->selectRun(r));
   return;
  }
  if(groups.isEmpty()){heading="No complete parties";summary="Requires a four-player team including you.";return;}
  var top=groups.getFirst();
  long ties=groups.stream().filter(c->c.score()==top.score()).count();
  stat(teams?"Lineups":"Players",""+groups.size());
  stat("Top score",top.score()<0?"—":top.score()+"/100");
  stat(ties>1?"Tied at top":"Top median",top.score()<0?"—":ties>1?Long.toString(ties):time(top.typical()));
  heading=top.score()<0?"Gathering evidence":ties>1?"Shared lead   /   "+ties+(teams?" parties":" players"):"Best fit   /   "+top.name();
  summary="Clear rate + pace";
  line(teams?"Party   /   select for details":"Player   /   select for details","Runs   /   Win   /   Median   /   Score");
  for(var c:groups){
   String value=c.runs().size()+"   /   "+pct(c.winRate())+"   /   "+time(c.typical())+"   /   "+(c.score()<0?"—":c.score());
   link(c.name(),value,()->focusOn(c));
  }
  line("Score","50% clear rate + 50% pace percentile");
  line("Pace","Median vs all timed wins at this tier");
  line("Small samples","Five neutral attempts at 50 points");
  line("Minimum","3 timed wins with and 3 without");
  line("Eligible runs","Full teams, excluding disconnects");
 }
 void consistencyPage(){
  titleText="Party consistency";summary="";
  if(tiers.isEmpty()){heading="No known tier";line("Waiting for a run with a recorded tier.","");return;}
  int tier=tiers.get(consistencyTier);
  titleText=RunBook.tiers[tier]+"   /   "+(fullLineups?"Full parties":"Players");
  if(lineup==null){
   var groups=consistency(runs,self,tier,fullLineups);
   if(groups.isEmpty()){heading="No complete parties";summary="Four players required";return;}
   int eligible=(int)groups.stream().filter(c->c.score()>=0).count();
   int high=groups.getFirst().score();
   stat(fullLineups?"Lineups":"Players",""+groups.size());
   stat("Ranked",""+eligible);stat("Best consistency",pct(high));
   heading=eligible==0?"Need 3 timed wins":(groups.stream().filter(c->c.score()==high).count()>1?"Shared lead":"Steadiest");
   summary="Same tier   /   3 timed wins minimum";
   line(fullLineups?"Party   /   select to review":"Teammate   /   select to review","Clears   /   Median   /   Steady");
   for(var c:groups){
    String value=c.clears()+"/"+c.attempts().size()+"   /   "+time(c.median())+"   /   "+pct(c.score());
    link(c.name(),value,()->{rankingOffset=offset;lineup=c;offset=0;populate();});
   }
   line("Steady","Timed wins within 5s of that group's median");
   line("Ties","More timed wins first");
   line("Excluded","Disconnects and incomplete teams");
   return;
  }
  var c=lineup;var wins=c.wins();
  heading=c.name();summary="";
  stat("Consistency",pct(c.score()));stat("Median",time(c.median()));stat("Clear rate",pct(rate(c.attempts())));
  line("Within 5s of median",c.steady()+" / "+wins.length+" timed wins");
  if(c.score()<0)line("Provisional","At least 3 timed wins required");
  line("Clears / restarts / failures",c.clears()+" / "+c.restarts()+" / "+c.failed());
  line("Under 60s / under 70s",c.under(60000)+" / "+c.under(70000));
  line("Fastest / slowest",wins.length==0?"—":time(wins[0])+" / "+time(wins[wins.length-1]));
  line("Run time standard deviation",time(c.deviation()));
  line("Team deaths across all attempts",String.valueOf(c.deaths()));
  var worst=c.phases().getFirst();
  line("Most variable phase",worst.deviation()<0?"Insufficient data":worst.deviation()==0?"No variation":worst.phase()+"   "+time(worst.deviation()));
  link("Review latest attempt",RunHistory.date(c.attempts().getLast().date()),()->selectRun(c.attempts().getLast()));
  line("Phase variation","Timed samples   /   standard deviation");
  for(var p:c.phases()){
   lines.add(new Line(p.phase(),p.samples()+"   /   "+time(p.deviation()),0,null,
    p.deviation()>0?p.deviation()/(double)worst.deviation():0));
  }
  line("Phase samples","Excludes missing and skipped phases");
  line("Attempts   /   click to review","Time vs median");
  for(var r:c.attempts().reversed()){
   String result=timed(r)?time(r.total())+"   "+change(r.total()-c.median()):r.outcome();
   link(RunHistory.date(r.date()),result,()->selectRun(r));
  }
 }
 int listOffset;
 void autopsy(){
  Run r=scope.get(runIndex);var review=review(runs,r);
  titleText=RunHistory.date(r.date())+"   /   "+RunBook.tiers[r.tier()]+"   /   "+r.outcome();
  stat("Run time",r.total()>0?time(r.total()):"—");
  stat("Prior median",time(review.baseline()));
  boolean compare=timed(r)&&review.baseline()>=0;
  long diff=r.total()-review.baseline();
  stats.add(new Stat("Difference",compare?change(diff):"—",compare?color(diff):0));
  var slow=review.slowest();
  if(review.wins()<3)heading="Need 3 earlier wins";
  else if(slow!=null)heading="Largest delay   /   "+slow.name()+"   "+change(slow.delta());
  else if(review.phases().stream().noneMatch(Phase::comparable))heading="No comparable phase";
  else heading="No slower phase";
  summary=review.wins()+" prior wins   /   same tier";
  long scale=review.phases().stream().filter(Phase::comparable).mapToLong(p->Math.abs(p.delta())).max().orElse(1);
  for(var p:review.phases()){
   String actual=p.actual()<0?"—":p.actual()==0?"Skipped":time(p.actual());
   String value=p.actual()<0?"No timing":!p.complete()?"Partial":p.comparable()?(p.delta()==0?"Even":change(p.delta())):"No baseline";
   lines.add(new Line(p.name()+"   "+actual+(p.comparable()?"   /   "+(p.typical()==0?"Skipped":time(p.typical())):""),value,p.comparable()?color(p.delta()):0,null,p.comparable()?p.delta()/(double)Math.max(1,scale):0));
  }
  if(lastSupply(r)>0&&review.sixthCount()>=3)line("Sixth supply vs median",change(lastSupply(r)-review.sixth()));
  for(var d:r.deliveries())line("Supply "+d.number()+"   "+d.player(),(d.approx()?"~":"")+time(d.ms()));
  boolean full=r.tier()>0&&r.team().size()==4&&r.team().stream().anyMatch(self::equalsIgnoreCase)&&Set.of("Won","Restart","Failed").contains(r.outcome());
  for(var n:r.team()){
   String result=r.deaths().getOrDefault(n,0)+" deaths   /   "+r.supplies().getOrDefault(n,0)+" supplies";
   if(full&&!self.equalsIgnoreCase(n))link(n+"   /   Chemistry",result,()->player(r,n));
   else line(n,result);
  }
  line("Phase times","Actual / prior median");
  line("Comparison","Up to 20 earlier wins, 3 required");
 }
 void tab(int next){
  if(next==mode)return;
  if(next==2&&mode==3&&lineup!=null&&scope!=lineup.attempts()){
   selectRun(lineup.attempts().getLast());return;
  }
  if(next==2&&mode==1&&focus!=null&&scope!=focus.runs()){
   selectRun(focus.runs().getLast());return;
  }
  scroll[mode]=offset;mode=next;offset=scroll[mode];populate();
 }
 void step(int n){
  if(mode==0)sessionIndex=Math.clamp(sessionIndex+n,0,sessions.size()-1);
  if(mode==1){tierIndex=Math.floorMod(tierIndex+n,tiers.size());focus=null;}
  if(mode==3){consistencyTier=Math.floorMod(consistencyTier+n,tiers.size());lineup=null;}
  if(mode==2)runIndex=Math.clamp(runIndex+n,0,scope.size()-1);
  offset=0;populate();
 }
 void move(int delta){offset=Math.clamp(offset+delta,0,Math.max(0,lines.size()-visible));hits.clear();}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){
  if(mode==2&&origin>=0){tab(origin);}
  else if(mode==3&&lineup!=null){lineup=null;offset=rankingOffset;populate();}
  else if(mode==1&&focus!=null){focus=null;offset=listOffset;populate();}
  else minecraft.gui.setScreen(parent);
 }
 @Override public boolean mouseScrolled(double a,double b,double dx,double dy){
  move(-(int)Math.signum(dy)*2);return true;
 }
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
  if(event.button()==0)for(int i=0;i<navigation.length;i++){
   var button=navigation[i];
   if(button!=null&&button.isMouseOver(event.x(),event.y())){
    if(i<tabs.length)tab(i);else minecraft.gui.setScreen(new RunHistory(this));
    return true;
   }
  }
  if(super.mouseClicked(event,twice))return true;
  // Multiple input events can arrive before the next render pass.
  if(hits.isEmpty())layout(null,(int)event.x(),(int)event.y());
  if(event.button()==0)for(var hit:hits){
   if(event.x()>=hit.x()&&event.x()<hit.x()+hit.w()&&event.y()>=hit.y()&&event.y()<hit.y()+hit.h()){
    hit.fn().run();return true;
   }
  }
  return false;
 }
 String export(){
  var text=new StringBuilder("NIC / "+tabs[mode]+"   "+titleText+"\n");
  for(var s:stats)text.append(s.label()).append(": ").append(s.value()).append("   ");
  text.append("\n").append(heading).append("  ").append(summary);
  for(var l:lines)text.append("\n").append(l.text()).append("   ").append(l.value());
  return text.toString();
 }
 void copy(){minecraft.keyboardHandler.setClipboard(export());copied=KuudraStats.now()+1500;}
 int mx,my;
 Hd.Theme theme;
 boolean hot(int a,int b,int width,int height){return mx>=a&&mx<a+width&&my>=b&&my<b+height;}
 void button(GuiGraphicsExtractor g,int a,int b,int width,String label,boolean on,Runnable action){
  int col=on?theme.accent():action!=null&&hot(a,b,width,15)?theme.hover():theme.bar();
  if(g!=null)g.fill(a,b,a+width,b+15,col);
  String text=font.plainSubstrByWidth(label,width-3);
  if(g!=null)g.text(font,text,a+(width-font.width(text))/2,b+4,on?theme.onAccent():action==null?theme.muted():theme.text(),!on);
  if(action!=null)hits.add(new Hit(a,b,width,15,action));
 }
 String trim(String s,int space){return font.width(s)<=space?s:font.plainSubstrByWidth(s,Math.max(0,space-font.width("...")))+"...";}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float dt){
  layout(g,mouseX,mouseY);
 }
 private void layout(GuiGraphicsExtractor g,int mouseX,int mouseY){
  hits.clear();mx=mouseX;my=mouseY;theme=Styles.current();
  int a=x+8,r=x+w-8,b=y+7,inner=r-a;
  if(g!=null)g.fill(x,y,x+w,y+h,theme.page());
  if(g!=null)g.fill(x,y,x+w,y+1,theme.accent());
  if(g!=null)g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,KuudraHud.LOGO,a,b-2,0,0,14,14,14,14);
  if(g!=null)g.text(font,"KUUDRA   /   INSIGHTS",a+18,b+1,theme.accent(),true);
  if(mode==2&&scope!=runs){
   button(g,r-122,b-2,58,"All runs",false,this::allRuns);
   if(inner>265&&g!=null){
    String label=trim(scopeName,inner-254);
    g.text(font,label,r-128-font.width(label),b+1,theme.muted(),true);
   }
  }else if(g!=null&&inner>219){
   String badge=KuudraStats.book.error?"History file warning":runs.size()+" attempts";
   g.text(font,badge,r-65-font.width(badge),b+1,theme.muted(),true);
  }
  if(g!=null)for(int i=0;i<navigation.length;i++){
   var btn=navigation[i];
   int left=btn.getX(),top=btn.getY(),bw=btn.getWidth(),bh=btn.getHeight();
   boolean active=i==mode;
   int fill=active?theme.accent():hot(left,top,bw,bh)||btn.isFocused()?theme.hover():theme.bar();
   g.fill(left,top,left+bw,top+bh,fill);
   String label=btn.getMessage().getString();
   if(i<tabs.length&&font.width(label)>bw-3)label=switch(i){
    case 0->"Session";case 1->"Chemistry";case 2->"Autopsy";default->"Consistency";
   };
   label=trim(label,bw-3);
   g.text(font,label,left+(bw-font.width(label))/2,top+(bh-8)/2,active?theme.onAccent():theme.text(),!active);
  }
  int nav=b+36;
  if(mode==3&&!tiers.isEmpty()){
   button(g,r-154,nav,76,RunBook.tiers[tiers.get(consistencyTier)],false,tiers.size()>1?()->step(1):null);
   button(g,r-76,nav,74,fullLineups?"Full parties":"Players",false,()->{fullLineups=!fullLineups;lineup=null;offset=0;populate();});
   if(lineup!=null)button(g,a,nav,Math.min(inner-158,104),"< Rankings",false,this::onClose);
   else if(g!=null)g.text(font,trim("Within 5s of median",inner-159),a,nav+4,theme.text(),true);
  }else if(mode==1&&!tiers.isEmpty()){
   button(g,r-154,nav,76,RunBook.tiers[tiers.get(tierIndex)],false,tiers.size()>1?()->step(1):null);
   button(g,r-76,nav,74,teams?"Full parties":"Players",false,()->{teams=!teams;focus=null;offset=0;populate();});
   if(focus==null){if(g!=null)g.text(font,trim("Rank by chemistry",inner-159),a,nav+4,theme.text(),true);}
   else button(g,a,nav,Math.min(inner-158,104),"< Rankings",false,this::onClose);
  }else{
   int idx=mode==0?sessionIndex:runIndex,n=mode==0?sessions.size():scope.size();
   button(g,r-91,nav,45,"Older",false,idx>0?()->step(-1):null);
   button(g,r-44,nav,44,"Newer",false,idx<n-1?()->step(1):null);
   String caption=mode==2&&!scope.isEmpty()?(idx+1)+"/"+n+"   "+titleText:titleText;
   if(g!=null)g.text(font,trim(caption,inner-95),a,nav+4,theme.text(),true);
  }
  for(int i=0;i<stats.size();i++){
   var s=stats.get(i);int l=a+inner*i/3;
   if(g!=null)g.fill(l,b+56,l+inner/3-2,b+87,theme.side());
   if(g!=null)g.text(font,trim(s.label(),inner/3-10),l+6,b+60,theme.muted(),true);
   if(g!=null)g.text(font,trim(s.value(),inner/3-10),l+6,b+73,s.color()==0?theme.text():s.color(),true);
  }
  int top=b+92;
  if(g!=null)g.text(font,trim(heading,inner),a,top,theme.accent(),true);
  int room=inner-font.width(heading)-6;
  if(room>45){
   String sub=trim(summary,room);if(g!=null)g.text(font,sub,r-font.width(sub),top,theme.muted(),true);
  }
  top+=14;
  for(int i=0;i<visible&&i+offset<lines.size();i++){
   var row=lines.get(i+offset);int py=top+17*i;
   boolean link=row.click()!=null;
   int edge=r-5;
   if(g!=null)g.fill(a,py,edge,py+16,link&&hot(a,py,inner,16)?theme.hover():theme.side());
   if(link)hits.add(new Hit(a,py,inner-5,16,row.click()));
   String value=trim(row.value(),inner-Math.min(96,inner/3)-16);
   int vx=edge-6-font.width(value);
   int color=row.color()==0?theme.accent():row.color();
   if(row.bar()!=0&&inner>305){
    int center=edge-125;int len=(int)Math.round(33*row.bar());
    if(g!=null)g.fill(center-33,py+7,center+33,py+9,theme.line());
    if(g!=null)g.fill(center,py+4,center+1,py+12,theme.muted());
    if(g!=null)g.fill(center+Math.min(0,len),py+6,center+Math.max(0,len),py+10,color);
    vx=center-35;
   }
   if(g!=null)g.text(font,trim((link?"> ":"")+row.text(),vx-a-11),a+5,py+4,theme.text(),true);
   if(g!=null)g.text(font,value,edge-6-font.width(value),py+4,color,true);
  }
  if(lines.size()>visible){
   int track=visible*17,thumb=Math.max(5,track*visible/lines.size());
   int sy=top+(track-thumb)*offset/(lines.size()-visible);
   if(g!=null)g.fill(r-2,top,r,top+track,theme.line());if(g!=null)g.fill(r-2,sy,r,sy+thumb,theme.accent());
  }
  int bottom=y+h-21;
  button(g,a,bottom,62,mode==2&&origin>=0||mode==1&&focus!=null||mode==3&&lineup!=null?"Back":"Close",false,this::onClose);
  button(g,a+65,bottom,78,KuudraStats.now()<copied?"Copied":"Copy report",false,this::copy);
  if(!lines.isEmpty()){
   String range=(offset+1)+"-"+Math.min(offset+visible,lines.size())+" / "+lines.size();
   if(inner>=200+font.width(range)&&g!=null)g.text(font,range,r-54-font.width(range),bottom+4,theme.muted(),true);
   button(g,r-48,bottom,23,"^",false,offset==0?null:()->move(-visible));
   button(g,r-23,bottom,23,"v",false,offset+visible>=lines.size()?null:()->move(visible));
  }
 }
}
