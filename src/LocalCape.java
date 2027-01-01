package snowrain.ui;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
final class LocalCape {
 static final Identifier ID=Identifier.fromNamespaceAndPath("nic_cosmetics","local_cape");
 private static BufferedImage current;
 private static Path file;
 private static Path path(){return Path.of(System.getProperty("user.home"),".necroniscool","cosmetics",Minecraft.getInstance().getUser().getProfileId()+"-cape.png");}
 static BufferedImage image(){
  if(file==null){
   file=path();
   try{if(Files.isRegularFile(file))register(read(file));}catch(Exception ignored){}
  }
  return current;
 }
 private static BufferedImage read(Path source)throws Exception{
  if(!Files.isRegularFile(source)||Files.size(source)>16777216)throw new java.io.IOException();
  try(var stream=ImageIO.createImageInputStream(source.toFile())){
   var r=ImageIO.getImageReaders(stream).next();
   try{
    r.setInput(stream);
    int w=r.getWidth(0),h=r.getHeight(0);
    if(w>8192||h>8192)throw new java.io.IOException();
    var opts=r.getDefaultReadParam();
    int step=Math.max(1,Math.min(w/320,h/512));
    opts.setSourceSubsampling(step,step,0,0);
    var sourceImage=r.read(0,opts);
    var out=new BufferedImage(320,512,BufferedImage.TYPE_INT_ARGB);
    var g=out.createGraphics();
    g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    g.drawImage(sourceImage,0,0,320,512,null);g.dispose();
    return out;
   }finally{r.dispose();}
  }
 }
 static void load(Path source)throws Exception{
  var picture=read(source);
  var dest=path();Files.createDirectories(dest.getParent());
  var tmp=Files.createTempFile(dest.getParent(),"cape",".png");
  try{
   if(!ImageIO.write(picture,"png",tmp.toFile()))throw new java.io.IOException();
   Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING);
  }finally{Files.deleteIfExists(tmp);}
  file=dest;register(picture);
 }
 private static void register(BufferedImage picture){
  Minecraft.getInstance().getTextureManager().register(ID,new DynamicTexture(()->"NIC cape",WarpArt.pixels(picture)));
  current=picture;
 }
 static void draw(PoseStack pose,SubmitNodeCollector nodes,int light){
  if(image()==null)return;
  nodes.submitCustomGeometry(pose,RenderTypes.entityCutout(ID),(mat,v)->{
   for(int side:new int[]{-1,1})for(int j=0;j<4;j++){
    int i=side<0?j:3-j;
    int x=i>=2?1:0,y=i==1||i==2?1:0;
    v.addVertex(mat,10*x-5,16*y,side*.18f).setColor(-1).setUv(x,y).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat,0,0,side);
   }
  });
 }
}
