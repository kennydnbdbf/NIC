package snowrain.ui;
import java.util.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import static com.mojang.blaze3d.platform.InputConstants.*;

final class Flux extends Screen {
 // Coordinates encoded as 4*y+x.
 static final int[][] shapes={{4,5,6,7},{1,2,5,6},{1,4,5,6},{0,4,5,6},{2,4,5,6},{1,2,4,5},{0,1,5,6}};
 static final int[] colors={0,0xff00eaff,0xffffe100,0xffae38ff,0xff2966ff,0xffff8300,0xff26f350,0xffff243a};
 static boolean request;
 static void openRequested(net.minecraft.client.Minecraft m){
  if(!request)return;
  if(m.player==null){request=false;return;}
  if(m.gui.screen()==null){request=false;m.gui.setScreen(new Flux(null));}
 }
 boolean muted,dragVolume;
 long lastTurn;
 float scale(){return Math.min(width/400f,height/284f);}
 double ux(double px){return (px-width*.5)/scale()+200;}
 void adjust(double px){
  Prefs.fluxVolume=Math.clamp(Math.round((ux(px)-47)*100/78),0,100);
  muted=false;
 }
 public boolean mouseClicked(MouseButtonEvent e,boolean twice){
  double py=(e.y()-height*.5)/scale()+142;
  if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||ux(e.x())<41||ux(e.x())>131||py<65||py>80)return false;
  dragVolume=true;adjust(e.x());return true;
 }
 public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
  if(!dragVolume)return false;
  adjust(e.x());return true;
 }
 public boolean mouseReleased(MouseButtonEvent e){
  if(!dragVolume)return false;
  dragVolume=false;Prefs.save();effect("snap",.88f,.6f);return true;
 }
 void effect(String id,float pitch,float volume){
  if(muted||Prefs.fluxVolume==0)return;
  volume*=Prefs.fluxVolume/100f;
  var sound=net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("snowrainplus",id));
  minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound,pitch,volume));
 }
 final Menu parent;
 final int[][] board=new int[22][10];
 final Deque<Integer> queue=new ArrayDeque<>();
 final Set<Integer> keys=new HashSet<>();
 int piece,held,x,y,rotation,lines,count,dir,resets;
 long last,time,fall,lock,repeat,best;
 long protectUntil,entryUntil;
 int queued;
 boolean used,paused,ended,started;
 Flux(Menu menu){super(Component.literal("Flux Sprint"));parent=menu;reset();}
 void reset(){
  for(int[] row:board)Arrays.fill(row,0);
  queue.clear();keys.clear();held=lines=count=dir=0;
  queued=0;time=repeat=entryUntil=protectUntil=0;paused=ended=started=false;spawn(next());
 }
 int next(){
  if(queue.size()<6){
   var bag=new ArrayList<Integer>();
   for(int i=1;i<=shapes.length;i++)bag.add(i);
   Collections.shuffle(bag);queue.addAll(bag);
  }
  return queue.remove();
 }
 void spawn(int id){
  piece=id;x=3;y=id==1?1:2;rotation=resets=0;fall=lock=0;
  queued=0;entryUntil=0;
  if(started&&Handling.irs==1){
   boolean cw=keys.contains(KEY_X)||keys.contains(KEY_UP),ccw=keys.contains(KEY_Z);
   if(cw!=ccw&&fits(x,y,ccw?3:1))rotation=ccw?3:1;
  }
  if(started&&Handling.irs==2)entryUntil=time+17;
  cut();
  ended=!fits(x,y,rotation);
 }
 int cell(int n,int r){
  if(piece!=2)for(int i=0;i<r;i++)n=4*(n%4)+(piece==1?3:2)-n/4;
  return n;
 }
 boolean fits(int a,int b,int r){
  for(int n:shapes[piece-1]){
   int v=cell(n,r),i=a+v%4,j=b+v/4;
   if(i<0||i>=10||j<0||j>=22||board[j][i]!=0)return false;
  }
  return true;
 }
 boolean move(int dx,int dy,int dr){
  int r=(rotation+dr)&3;
  if(!fits(x+dx,y+dy,r))return false;
  if(dy>0||(!fits(x,y+1,rotation)&&resets++<15))lock=0;
  x+=dx;y+=dy;rotation=r;return true;
 }
 int bottom(){int h=y;while(fits(x,h+1,rotation))h++;return h;}
 void place(){
  for(int n:shapes[piece-1]){
   int v=cell(n,rotation);board[y+v/4][x+v%4]=piece;
  }
  count++;used=false;int before=lines;
  int write=22;
  for(int j=21;j>=0;j--){
   boolean full=true;
   for(int c:board[j])if(c==0){full=false;break;}
   if(full)lines++;
   else System.arraycopy(board[j],0,board[--write],0,10);
  }
  while(write>0)Arrays.fill(board[--write],0);
  if(lines>before)effect("snap",lines>=40?1.55f:1.13f+.07f*(lines-before),.72f);
  if(lines>=40){ended=true;if(best==0||time<best)best=time;return;}
  spawn(next());
  if(ended)effect("snap",.61f,.52f);
  else if(lines==before)effect("snap",.88f,.6f);
 }
 long now(){return System.nanoTime()/1000000;}
 void pause(){paused=true;keys.clear();dir=0;}
 void cut(){
  if(dir!=0&&Handling.dcd>0)repeat=Math.max(repeat,time*3+Handling.dcd*5L);
 }
 void direction(int next){
  if(dir==0||Handling.cancel)repeat=time*3+Handling.das*5L;
  dir=next;
 }
 void sideways(){
  if(dir==0||time*3<repeat)return;
  if(Handling.arr==0){
   while(move(dir,0,0)){}
   repeat=time*3;return;
  }
  while(time*3>=repeat){
   repeat+=Handling.arr*5L;
   if(!move(dir,0,0)){repeat=time*3+Handling.arr*5L;break;}
  }
 }
 void gravity(long dt){
  boolean down=keys.contains(KEY_DOWN);
  if(down&&Handling.sdf==41){
   int h=bottom();if(h!=y){y=h;lock=0;}fall=0;return;
  }
  fall+=dt*(down?Handling.sdf:1);
  while(fall>=800){fall-=800;if(!move(0,1,0)){fall=0;break;}}
 }
 void rotate(int r){
  for(int up=0;up<=2;up++)for(int shift:new int[]{0,-1,1,-2,2})
   if(move(shift,-up,r)){
    cut();
    if(now()-lastTurn>=65){effect("tap",1.04f,.28f);lastTurn=now();}
    return;
   }
 }
 void flushTurn(){
  entryUntil=0;
  if(queued!=0){int r=queued;queued=0;rotate(r);}
 }
 void advance(){
  if(!started||paused||ended)return;
  long t=now(),dt=t-last;last=t;
  if(!minecraft.isWindowActive()||dt>1000){pause();return;}
  time+=dt;
  if(time>=entryUntil)flushTurn();
  if(Handling.priority){gravity(dt);sideways();}else{sideways();gravity(dt);}
  if(!fits(x,y+1,rotation)){
   lock+=dt;
   if(lock>=450){place();protectUntil=time+100;}
  }
 }
 public void tick(){advance();}
 public boolean keyPressed(KeyEvent e){
  int k=e.key();
  if(k==KEY_ESCAPE){onClose();return true;}
  if(!keys.add(k))return true;
  if(k==KEY_M){muted=!muted;effect("tap",1f,.4f);return true;}
  if(k==KEY_R){reset();keys.add(k);return true;}
  if(ended)return true;
  if(k==KEY_P&&started){if(paused){paused=false;last=now();}else{pause();keys.add(k);}return true;}
  if(paused)return true;
  switch(k){
   case KEY_LEFT,KEY_RIGHT,KEY_DOWN,KEY_SPACE,KEY_UP,KEY_X,KEY_Z,KEY_C,KEY_LSHIFT,KEY_RETURN -> {}
   default -> {return true;}
  }
  if(!started){started=true;last=now();}
  if(k!=KEY_Z&&k!=KEY_UP&&k!=KEY_X)flushTurn();
  switch(k){
   case KEY_LEFT,KEY_RIGHT -> {direction(k==KEY_LEFT?-1:1);move(dir,0,0);sideways();}
   case KEY_DOWN -> {fall=0;if(Handling.sdf==41)gravity(0);else move(0,1,0);}
   case KEY_SPACE -> {if(!Handling.protect||time>=protectUntil){y=bottom();place();}}
   case KEY_UP,KEY_X,KEY_Z -> {
    int r=k==KEY_Z?-1:1;
    if(time<entryUntil)queued=(queued+r)%4;else rotate(r);
   }
   case KEY_C,KEY_LSHIFT -> {if(!used){int h=held;held=piece;spawn(h==0?next():h);used=true;effect("tap",.73f,.45f);}}
  }
  return true;
 }
 public boolean keyReleased(KeyEvent e){
  int k=e.key();keys.remove(k);
  if((dir<0&&k==KEY_LEFT)||(dir>0&&k==KEY_RIGHT)){
   direction(keys.contains(KEY_LEFT)?-1:keys.contains(KEY_RIGHT)?1:0);
  }
  return true;
 }
 public void onClose(){if(dragVolume)Prefs.save();minecraft.gui.setScreen(parent);}
 public boolean isPauseScreen(){return false;}
 static final int mint=0xff63ebc8,white=0xfff0efff,dim=0xffabaacb,panel=0xff201c35;
 void label(GuiGraphicsExtractor g,String s,int a,int b,int color){g.text(font,s,a,b,color,false);}
 void tile(GuiGraphicsExtractor g,int a,int b,int id,int size,boolean ghost){
  g.fill(a,b,a+size-1,b+size-1,colors[id]);
  if(ghost)g.fill(a+1,b+1,a+size-2,b+size-2,0xff19182b);
  else g.fill(a,b,a+size-1,b+1,0x55ffffff);
 }
 void preview(GuiGraphicsExtractor g,int id,int a,int b){
  if(id==0)return;
  for(int v:shapes[id-1])tile(g,a+v%4*9,b+v/4*9-(id==1?5:0),id,9,false);
 }
 String clock(long ms){return String.format(Locale.ROOT,"%d:%02d.%03d",ms/60000,ms/1000%60,ms%1000);}
 public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
  advance();g.fill(0,0,width,height,0xf00c0a18);
  var p=g.pose();p.pushMatrix();
  float scale=scale();
  p.translate(width/2f,height/2f);p.scale(scale);p.translate(-200,-142);
  g.fill(144,20,256,242,panel);g.fill(145,21,255,241,0xff100f20);
  label(g,"FLUX / SPRINT",145,7,mint);
  label(g,"NIC",235,7,dim);
  for(int j=2;j<22;j++)for(int i=0;i<10;i++){
   int a=145+i*11,b=21+(j-2)*11;
   if(board[j][i]>0)tile(g,a,b,board[j][i],11,false);
   else g.fill(a,b,a+10,b+10,0xff19182b);
  }
  if(!ended&&!paused){
   int h=bottom();
   for(int n:shapes[piece-1]){
    int v=cell(n,rotation),a=145+(x+v%4)*11;
    tile(g,a,21+(h+v/4-2)*11,piece,11,true);
   }
   for(int n:shapes[piece-1]){
    int v=cell(n,rotation);
    if(y+v/4>=2)tile(g,145+(x+v%4)*11,21+(y+v/4-2)*11,piece,11,false);
   }
  }
  g.fill(42,21,131,52,panel);label(g,"HOLD",47,33,used?dim:mint);preview(g,held,90,28);
  label(g,"SFX",45,56,dim);
  String vol=muted?"Muted":Prefs.fluxVolume+"%";
  label(g,vol,127-font.width(vol),56,mint);
  int knob=47+Math.round(Prefs.fluxVolume*.78f);
  g.fill(47,71,125,74,panel);g.fill(47,71,knob,74,muted?dim:mint);
  g.fill(knob-2,68,knob+3,77,white);
  g.fill(269,21,357,182,panel);label(g,"NEXT",279,30,mint);
  int i=0;for(int id:queue){preview(g,id,295,47+27*i);if(++i==5)break;}
  label(g,"LINES",45,91,dim);label(g,lines+" / 40",45,105,white);
  g.fill(45,120,125,123,panel);g.fill(45,120,45+Math.min(80,lines*2),123,mint);
  label(g,"TIME",45,138,dim);label(g,clock(time),45,152,white);
  label(g,"PIECES",45,177,dim);label(g,""+count,45,191,white);
  label(g,"BEST",45,216,dim);label(g,best==0?"--":clock(best),45,230,mint);
  label(g,muted?"M   Unmute":"M   Mute",272,185,dim);label(g,"P   Pause",272,200,dim);label(g,"R   Reset",272,213,dim);label(g,"Esc Back",272,230,dim);
  if(!started||paused||ended){
   g.fill(145,112,255,149,panel);
   String s=ended?(lines>=40?"FINISHED":"STACK FULL"):paused?"PAUSED":"40 LINES";
   label(g,s,200-font.width(s)/2,120,mint);
   s=ended?"R to reset":paused?"P to resume":"Enter to play";
   label(g,s,200-font.width(s)/2,134,white);
  }
  label(g,"Left / Right   Move      Down   Soft drop      Space   Drop",46,252,white);
  label(g,"Z / X   Rotate            Up   Rotate           C   Hold",46,267,dim);
  p.popMatrix();
 }
}
