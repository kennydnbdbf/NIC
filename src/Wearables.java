package snowrain.ui;

import java.util.ArrayList;
import java.util.function.Consumer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

public final class Wearables extends RenderLayer<AvatarRenderState,PlayerModel> {
 private static final Identifier WHITE=Identifier.fromNamespaceAndPath("snowrainplus","wearable.png");
 private static final Box[][] MODELS=new Box[Cosmetics.COUNT][];
 private record Box(float x,float y,float z,float w,float h,float d,int rgb,int part) {}
 static {
  for(int id=0;id<MODELS.length;id++){
   Builder b=new Builder();
   b.build(id);
   MODELS[id]=b.list.toArray(Box[]::new);
  }
 }
 private static boolean capeItem(int id){return id==6||id==7||id==24||id==25||id==32||id==41||id==50||id==68||id==81;}
 public static void register(){
  net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents.ALLOW_CAPE_RENDER.register(state->{
   if(state.isInvisible||state.isSpectator)return true;
   int back=OutfitSync.outfit(state.id)[1];
   return !capeItem(back);
  });
  LivingEntityRenderLayerRegistrationCallback.EVENT.register((type,renderer,helper,context)->{
   if(renderer instanceof AvatarRenderer<?> player)helper.register(new Wearables(player));
  });
 }
 private Wearables(AvatarRenderer<?> parent){super(parent);}

 // Shop cards and the in-game layer share the same model data. Front faces point towards -Z.
 public static void boxes(int id,Consumer<float[]> out){
  if(id<0||id>=MODELS.length)return;
  for(Box b:MODELS[id])out.accept(new float[]{b.x,b.y,b.z,b.w,b.h,b.d,b.rgb});
 }

 @Override public void submit(PoseStack pose,SubmitNodeCollector nodes,int light,AvatarRenderState state,float yaw,float pitch){
  if(state.isInvisible||state.isSpectator)return;
  int[] outfit=OutfitSync.outfit(state.id);
  float t=state.ageInTicks;
  for(int slot=0;slot<3;slot++){
   int id=outfit[slot];
   if(id<0||id>=MODELS.length||Cosmetics.slot(id)!=slot)continue;
   if(slot==1&&state.chestEquipment.is(Items.ELYTRA))continue;
   pose.pushPose();
   if(slot==0)getParentModel().head.translateAndRotate(pose);
   else getParentModel().body.translateAndRotate(pose);
   pose.scale(1/16f,1/16f,1/16f);
   float wave=(float)Math.sin(t*.12);
   if(slot==0){
    // Keep floating halos and face-aligned accessories at their original offsets.
    boolean fitted=id!=3&&id!=39&&id!=20&&id!=51&&id!=63;
    float top=state.headEquipment.isEmpty()?-8.55f:-9.25f;
    pose.translate(0,fitted?top+.45f:top,0);
    if(fitted)pose.scale(1f,.78f,1f);
    if(id==39)pose.rotate(Axis.YP.rotation(t*.018f));
    if(id==3){
     pose.translate(0,-2.5f+.4f*wave,0);
     pose.rotate(Axis.YP.rotation(t*.025f));
    }
   }else if(slot==1){
    if(capeItem(id)){
     pose.translate(0,0,state.chestEquipment.isEmpty()?2.72f:3.72f);
     pose.rotate(Axis.XP.rotationDegrees(9+Math.clamp(state.capeLean*.52f+state.capeFlap*.55f,0,74)+wave*2.7f));
     pose.rotate(Axis.ZP.rotationDegrees(Math.clamp(state.capeLean2*.18f,-12,12)));
    }else pose.translate(0,5.7f,3.8f);
    pose.rotate(Axis.YP.rotationDegrees(180));
   }else{
    pose.translate(10.5f,-3.6f+wave*.72f,-1.7f);
    pose.rotate(Axis.YP.rotation(.3f+(float)Math.sin(t*.06)*.23f));
    pose.rotate(Axis.ZP.rotation(wave*.045f));
    if(id==11||id==75)pose.scale(1-.05f*wave,1+.08f*wave,1-.05f*wave);
   }
   if(id==81)LocalCape.draw(pose,nodes,light);
   else submitPart(pose,nodes,light,id,0);
   if(id==4||id==5||id==9||id==10||id==15||id==22||id==23||id==28||id==29||id==30||id==34||id==35||id==37||id==44||id==53||id==62||id==72){
    for(int side=-1;side<=1;side+=2){
     pose.pushPose();
     float pivot=side*(id==9?1.1f:id==10?1.55f:id==15?1.7f:id==30?2.52f:id==28?2.35f:1.75f);
     pose.translate(pivot,0,0);

     if(id==34)pose.translate(0,.27f*(float)Math.sin(t*.25+side),0);
     else if(id==30){
      pose.translate(0,.14f*(float)Math.sin(t*.17+side),0);
      pose.rotate(Axis.YP.rotation(side*.22f*wave));
     }else if(id==28||id==29)pose.rotate(Axis.ZP.rotation(side*(.15f+.15f*(float)Math.sin(t*.29))));
     else if(slot==1)pose.rotate(Axis.YP.rotation(side*(.33f+.19f*wave)));
     else pose.rotate(Axis.ZP.rotation(side*(float)Math.sin(t*(id==9?1.1:.38))*.36f));
     pose.translate(-pivot,0,0);
     submitPart(pose,nodes,light,id,side);
     pose.popPose();
    }
   }
   pose.popPose();
  }
 }

 private static void submitPart(PoseStack pose,SubmitNodeCollector nodes,int light,int id,int part){
  nodes.submitCustomGeometry(pose,RenderTypes.entityCutout(WHITE),(matrix,v)->{
   for(Box box:MODELS[id])if(box.part==part)emit(matrix,v,light,box);
  });
 }

 // Bit 0/1/2 selects the positive X/Y/Z corner. Wind each quad outwards.
 private static final int[][] FACES={{0,2,3,1,0,0,-1},{4,5,7,6,0,0,1},{0,4,6,2,-1,0,0},
   {1,3,7,5,1,0,0},{0,1,5,4,0,-1,0},{2,6,7,3,0,1,0}};
 private static void emit(PoseStack.Pose matrix,VertexConsumer v,int light,Box b){
  for(int[] f:FACES){
   for(int i=0;i<4;i++){
    int c=f[i];
    v.addVertex(matrix,b.x+((c&1)-.5f)*b.w,b.y+(((c>>1)&1)-.5f)*b.h,b.z+(((c>>2)&1)-.5f)*b.d)
     .setColor(b.rgb|0xff000000).setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY)
     .setLight(light).setNormal(matrix,f[4],f[5],f[6]);
   }
  }
 }

 static final class Builder {
  final ArrayList<Box> list=new ArrayList<>();
  int part;
  void b(double x,double y,double z,double w,double h,double d,int c){
   list.add(new Box((float)x,(float)y,(float)z,(float)w,(float)h,(float)d,c,part));
  }
  static final int WHITE=0xfff9f2,GOLD=0xffcc53,INK=0x251d39,PINK=0xff8cb0;
  void build(int id){
   switch(id){
    case 0 -> crown();
    case 1 -> horns();
    case 2 -> ears();
    case 3 -> halo();
    case 4,5 -> wings(id==4);
    case 6 -> cape(true);
    case 7 -> cape(false);
    case 8 -> fox();
    case 9 -> bee();
    case 10 -> dragon();
    case 11 -> slime();
    case 75,76,77,78,79,80,81 -> KuudraArt.build(this,id);
    case 54,55,56,57,58,59,60,61,62,63,64,65,66,67,68,69,70,71,72,73,74 -> MoreArt.build(this,id);
    case 45,46,47,48,49,50,51,52,53 -> BundleArt.build(this,id);
    case 33,34,35,36,37,38,39,40,41,42,43,44 -> CollectionsArt.build(this,id);
    case 28,29,30,31,32 -> Mascots.build(this,id);
    case 12,13,14,15 -> ForestPets.build(this,id);
    case 16,17,18,19,20,21 -> HeadwearSet.build(this,id);
    case 22,23,24,25,26,27 -> BackSet.build(this,id);
   }
  }
  void crown(){
   for(int s=-1;s<=1;s+=2){
    b(0,0,4.7*s,10,1.35,.64,0x5384b4);
    b(4.7*s,0,0,.64,1.35,8.85,0x5384b4);
    b(0,-.45,4.76*s,10,.4,.7,0xccfaff);
    b(4.76*s,-.45,0,.7,.4,8.9,0xccfaff);
    for(int j=-2;j<=2;j++){
     double h=j==0?2.45:Math.abs(j)==2?1.85:.95;
     b(j*2.15,-h/2-.6,s*4.68,1.32,h,.69,0x7ceeff);
     b(j*2.15,-h-.85,s*4.68,.64,.65,.66,WHITE);
    }
    b(4.72*s,-1.42,0,.7,1.65,1.35,0x79d9ff);
    b(4.72*s,-2.45,0,.7,.55,.72,WHITE);
   }
   b(0,-.62,-5.1,1.95,1.95,.36,0x285281);
   b(0,-.62,-5.35,1.24,1.35,.36,0x00d7ef);
   b(.3,-.96,-5.56,.52,.52,.13,WHITE);
  }
  void horns(){
   for(int s=-1;s<=1;s+=2){
    b(4.1*s,-.22,.1,2.4,1.2,2.55,0x392239);
    b(4.3*s,-.88,0,2.2,.6,2.46,GOLD);
    b(4.6*s,-1.65,.05,2,1.15,2.12,0x98253b);
    b(5.31*s,-2.5,.32,1.8,1.15,1.95,0xc53333);
    b(5.75*s,-3.5,.64,1.49,1.17,1.61,0xff6034);
    b(5.72*s,-4.43,1,1.15,1.15,1.3,0xff9f3a);
    b(5.31*s,-5.36,1.2,.79,1,1,0xffde76);
    b(4.94*s,-5.97,1.3,.55,.55,.66,WHITE);
    b(4.56*s,-1.48,-1.1,.88,.53,.24,0xff6e43);
    b(5.22*s,-2.43,-.68,.76,.62,.22,0xff9b58);
   }
  }
  void ears(){
   b(0,-.1,.1,8,.6,1.18,0xed769e);
   for(int s=-1;s<=1;s+=2){
    for(int i=0;i<4;i++){
     double x=(3.05+.28*i)*s;
     b(x,-.64-i,.1,3.95-i*.87,1.06,1.38,0xc84e81);
     b(x,-.66-i,-.64,3.59-i*.88,1.04,.34,WHITE);
     if(i<3)b(x,-.56-i,-.86,2.34-i*.83,.99,.24,PINK);
    }
    flower(4.48*s,-.46,-1.17,.54);
   }
  }
  void flower(double x,double y,double z,double r){
   for(int s=-1;s<=1;s+=2){
    b(x+s*r,y,z,r,r,r*.75,PINK);b(x,y+s*r,z,r,r,r*.75,0xffc7d7);
   }
   b(x,y,z-.12,r,r,r,GOLD);
  }
  void halo(){
   for(int s=-1;s<=1;s+=2){
    b(0,0,4.5*s,5,.57,.85,GOLD);
    b(4.5*s,0,0,.85,.57,5,GOLD);
    for(int q=-1;q<=1;q+=2){
     b(s*2.91,0,q*3.97,1.07,.6,1.07,0xffad48);
     b(s*3.97,0,q*2.91,1.07,.6,1.07,0xffad48);
     b(s*3.51,0,q*3.51,.94,.62,.94,0xffedb5);
    }
    b(0,0,s*4.55,1.25,1.24,1.21,0x944be3);
    b(s*4.55,0,0,1.24,1.24,1.25,0x944be3);
    b(0,-.83,s*4.55,.61,.62,.63,0xeccdff);
    b(s*4.55,-.83,0,.61,.62,.63,0xeccdff);
   }
  }
  void wings(boolean ice){
   int[] shades=ice?new int[]{0x423da3,0x765ae1,0x9684ff,0x4caafa,0x60edff,0xd3ffff}:
                      new int[]{0x561b38,0x952336,0xd83634,0xff682f,0xffae38,0xffffa2};
   b(0,0,0,4,4,1.9,INK);b(0,0,-1,2.4,2.4,.74,shades[3]);b(0,0,-1.46,1.3,1.3,.28,shades[5]);
   for(int s=-1;s<=1;s+=2){
    part=s;
    for(int i=0;i<13;i++){
     double x=(2.25+i)*s,y=-Math.min(7,i*(ice?.7:1.04))+(ice?0:Math.max(0,i-7)*.56);
     double len=ice?12-i*.84:Math.max(1.7,9-i*.46+Math.sin(i*1.35)*1.6);
     b(x,y+len*.5,0,1.0,len,.69,shades[0]);
     b(x,y+len*.47,-.05,.96,len*.92,.83,shades[1+i%2]);
     b(x,y+len*.25,-.16,.97,len*.54,.96,shades[3]);
     b(x,y,-.15,1.05,1.32,1.36,shades[4]);
     b(x,y-.59,-.3,1.04,.49,1.35,shades[5]);
     if(i%3==1)b(x,y+len-.42,-.19,.88,.92,.89,shades[4]);
    }
   }
  }
  void cape(boolean flowered){
   int edge=flowered?0xeb85a6:0x50e8ff;
   b(0,8,0,10,16,.5,flowered?0x302537:0x111730);
   for(int s=-1;s<=1;s+=2){
    b(s*4.74,8,-.275,.45,16,.11,edge);
    b(s*4.21,8,-.27,.28,16,.1,flowered?0x97536b:0x3464a7);
    b(s*3.48,1.25,-.36,1,1,.21,GOLD);
   }
   for(int i=0;i<4;i++)b(0,15.6-i*.78,-.31,8.3,.78,.13,
    flowered?new int[]{0xffaabd,0xe06e9a,0x9b496c,0x653655}[i]:new int[]{0x47d6ee,0x2184bc,0x204581,0x182b55}[i]);
   if(flowered){
    for(int i=0;i<9;i++)b(-3.55+i*.78,10.8-i*.8,-.37,.91,1.15,.22,0xae7363);
    for(int i=0;i<5;i++)b(-1.9+i*.08,8-i*.84,-.38,.54,1,.22,0xae7363);
    flower(2.4,4.0,-.61,1.05);flower(-1.62,4.6,-.61,.78);
    flower(-.18,7.36,-.61,.84);flower(-2.78,10.03,-.61,.66);
    b(2.8,9,-.47,.7,.5,.18,PINK);b(1.6,11.3,-.47,.5,.64,.18,0xffc7d7);
    b(-.61,1.79,-.47,.47,.42,.18,PINK);
   }else{
    for(int j=0;j<8;j++)b((j*3%7)-3,1.44+(j*4%11),-.38,.35,.35,.19,WHITE);
    b(0,8.8,-.49,1.24,5.6,.33,0x35537e);
    for(int i=0;i<3;i++)b(0,8.3+i*1.2,-.54,4.48-i*1.02,.58,.31,0x97c6ec);
    for(int j=-1;j<=1;j++){
     double x=2.57*j,y=5.1+Math.abs(j)*1.36,size=j==0?2.89:2.16;
     b(x,y,-.51,size,size,.32,edge);b(x,y,-.69,size-.28,size-.25,.25,0x272345);
     for(int s=-1;s<=1;s+=2)b(x+s*size*.22,y-.19,-.86,.46,.39,.2,WHITE);
     b(x,y+.43,-.86,size*.53,.29,.2,edge);
    }
   }
  }
  void face(int eye,int cheek){
   for(int s=-1;s<=1;s+=2){
    b(s*1.24,-.16,-2.17,.65,1.03,.22,eye);
    b(s*1.17,-.47,-2.32,.29,.29,.12,WHITE);
    b(s*1.68,.56,-2.14,.73,.31,.16,cheek);
   }
  }
  void fox(){
   b(0,1.42,.84,3.8,2.43,3.4,0xc0d9eb);
   b(0,0,0,4.5,3.55,4.12,WHITE);
   for(int s=-1;s<=1;s+=2){
    b(1.5*s,-2.1,0,1.5,1.78,1.32,0xcbeaff);
    b(1.64*s,-3.04,0,1,1,1.24,0x4b6d9f);
    b(1.5*s,-2.18,-.71,.76,1.09,.29,PINK);
    b(1.14*s,2.66,-.48,1.2,1.23,1.2,WHITE);
    b(1.17*s,2.52,1.9,1,1,1,0x6e8cb6);
   }
   b(0,1.79,-.41,4.13,.77,3.53,0x5099db);
   b(0,1.89,-2.27,.74,.74,.41,GOLD);
   b(0,.62,-2.31,1.44,.85,.77,0xe2f3ff);
   b(0,.35,-2.78,.74,.46,.31,INK);
   b(-1.7,1.58,2.64,1.63,1.52,2.1,0x8db6de);
   b(-2.46,.86,3.39,1.65,1.65,1.85,WHITE);
   face(INK,PINK);
  }
  void bee(){
   b(0,0,0,4.51,3.75,4.18,0xffbe30);
   b(0,-1.53,0,4.58,.64,4.25,0xffdf62);
   b(0,0,1.53,4.59,3.82,1.09,0x5c312a);
   b(0,0,2.46,4,3.29,.89,GOLD);b(0,0,3.24,.74,.71,.86,INK);
   b(0,.49,-2.15,.52,.33,.2,INK);
   face(INK,0xff7c56);
   for(int s=-1;s<=1;s+=2){
    b(s*1.27,-2.13,-1.19,.43,.98,.46,INK);
    b(s*1.57,-2.66,-1.19,.75,.62,.56,0x67322c);
    b(s*1.25,2.14,.38,.55,.69,2.4,INK);
    part=s;
    b(2.55*s,-1.93,.44,2.78,.42,2.16,0xbae9fb);
    b(3.21*s,-2.28,.6,2.39,.38,1.66,WHITE);
    part=0;
   }
  }
  void dragon(){
   b(0,0,0,4.5,3.53,4.12,0x302042);face(0xd061ff,0x8c52cb);
   b(0,1,-2.43,2.39,1,1.37,0x54376d);
   b(0,1.42,.81,3.06,2.68,3.37,INK);b(0,2,-.98,1.74,1.38,.44,0xd28aff);
   b(0,1.95,3.28,1.24,1.25,2.52,0x452457);
   b(0,1.28,4.3,.83,.88,1.24,0xb575f0);
   for(int s=-1;s<=1;s+=2){
    b(1.43*s,-2.05,.43,1,1.17,1.07,0x75439e);
    b(1.64*s,-2.87,.73,.66,.9,.81,0xd189fc);
    b(1.2*s,2.63,-.61,1.21,.86,1.19,0x57317a);
    b(.62*s,.66,-3.14,.32,.28,.21,INK);
    part=s;
    for(int j=0;j<4;j++){
     b(s*(1.9+j*.75),-.49-j*.47,1.34,.83,.62,.71,0xce7cff);
     b(s*(1.9+j*.75),.36-j*.46,1.35,.76,1.56+(j%2)*.69,.37,0x7538b6);
    }
    part=0;
   }
  }
  void slime(){
   b(0,.26,0,4.76,3.49,4.14,0x42dbb0);
   b(0,-1.08,0,4.81,.91,4.2,0x83ffca);
   b(0,1.7,0,4.79,.65,4.17,0x1ca494);
   b(0,-1.61,0,3.83,.43,3.38,0xbbffde);
   face(0x134e60,PINK);
   b(0,.5,-2.18,.57,.33,.26,0x134e60);
   b(-1.64,-1.1,-2.16,.94,.46,.19,WHITE);
   b(0,-2.12,0,.47,.7,.46,0x2a9771);
   b(-.79,-2.6,.05,1.28,.57,.78,0x8dcf48);
   b(.74,-2.72,.05,1.11,.79,.78,0xe0ff70);
  }
 }
}
