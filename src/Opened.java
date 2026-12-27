package snowrain.ui;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;

final class Opened {
 static boolean hide=true;
 static final Path FILE=Path.of("config","nic-opened.txt");
 static final LinkedHashSet<String> entries=new LinkedHashSet<>();
 static String scope;
 record Click(long time,boolean corpse,String name,List<String> keys){}
 static Click pending;
 // The scope prefixes existing entries. The saved world ID also includes the
 // server-supplied biome seed, which survives a relog unlike a ClientLevel reference.
 static String lastWorld;
 static final String HEADER="#world=";
 static java.lang.ref.WeakReference<Object> connection=new java.lang.ref.WeakReference<>(null);
 static java.lang.ref.WeakReference<Object> level=new java.lang.ref.WeakReference<>(null);
 static long worldSeed;
 static void reset(){pending=null;}
 static void arrive(Minecraft m,long seed){
  worldSeed=seed;
  pending=null;
  world(m);
 }
 static void world(Minecraft m){
  if(m.level==null||m.getConnection()==null)return;
  var network=m.getConnection().getConnection();
  boolean replaced=connection.get()==network&&level.get()!=m.level;
  var server=m.getCurrentServer();
  var local=m.getSingleplayerServer();
  String id=local!=null?"local/"+local.getWorldPath(LevelResource.ROOT).normalize().getFileName():
   server!=null?"server/"+server.ip.toLowerCase(Locale.ROOT):null;
  if(id==null){scope=null;pending=null;return;}
  if(connection.get()!=network)connection=new java.lang.ref.WeakReference<>(network);
  if(level.get()!=m.level)level=new java.lang.ref.WeakReference<>(m.level);
  transition(id,m.level.dimension().identifier().toString(),worldSeed,replaced);
 }
 static void transition(String address,String dimension,long seed,boolean replaced){
  String prefix=address+"|"+dimension+"|";
  String current=prefix+seed;
  scope=prefix;
  if(!replaced&&current.equals(lastWorld))return;
  // Old files had only per-entry prefixes. Keep matching history on first load.
  if(lastWorld==null&&!replaced)entries.removeIf(key->!key.startsWith(prefix));
  else entries.clear();
  lastWorld=current;pending=null;save();
 }
 static void trim(){while(entries.size()>4096)entries.removeFirst();}
 static void load(){
  entries.clear();lastWorld=null;scope=null;pending=null;
  if(!Files.exists(FILE))return;
  try(var lines=Files.lines(FILE)){
   lines.filter(s->s.length()<640&&s.contains("|")).forEach(s->{
    if(s.startsWith(HEADER))lastWorld=s.substring(HEADER.length());
    else {entries.add(s);trim();}
   });
  }catch(java.io.IOException|java.io.UncheckedIOException e){System.err.println(e);}
 }
 static void save(){
  trim();
  try{
   Files.createDirectories(FILE.getParent());
   Path temp=Files.createTempFile(FILE.getParent(),"nic-opened-",".tmp");
   var lines=new ArrayList<String>(entries.size()+1);
   if(lastWorld!=null)lines.add(HEADER+lastWorld);
   lines.addAll(entries);
   Files.write(temp,lines);
   try{Files.move(temp,FILE,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException e){Files.move(temp,FILE,StandardCopyOption.REPLACE_EXISTING);}
  }catch(java.io.IOException e){Prefs.saveError=true;System.err.println(e);}
 }
 static void clear(){entries.clear();pending=null;save();}
 static String chest(BlockPos pos){return scope+"c"+pos.asLong();}
 static String body(Entity e){return scope+"b"+e.getUUID();}
 static boolean chestHidden(Vec3 pos){return hide&&scope!=null&&entries.contains(chest(BlockPos.containing(pos)));}
 static boolean corpseHidden(Entity e){return hide&&scope!=null&&entries.contains(body(e));}
 static void remember(Minecraft m,BlockPos block,Entity entity,Vec3 hit){
  pending=null;
  if(!Chests.active()||scope==null||m.level==null||m.player==null||m.gui.screen()!=null)return;
  var keys=new ArrayList<String>();
  if(block!=null){
   var state=m.level.getBlockState(block);
   if(state.getBlock() instanceof ChestBlock){
    keys.add(chest(block));
    if(state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE)keys.add(chest(ChestBlock.getConnectedBlockPos(block,state)));
   }
  }
  boolean corpse=false;
  String name="";
  if(keys.isEmpty()){
   if(entity!=null&&!(entity instanceof Interaction)&&!Targets.chest(entity)&&!Targets.corpse(entity))return;
   Entity target=entity;
   if(entity==null||entity instanceof Interaction){
    // Ravengard may use an invisible hitbox separate from the displayed model.
    double best=1.6;
    target=null;
    for(var e:m.level.getEntities(m.player,new AABB(hit,hit).inflate(2),e->!e.isRemoved())){
     boolean dead=Targets.corpse(e);
     if(!dead&&!Targets.chest(e))continue;
     double d=(dead?e.position():Chests.center(e)).distanceToSqr(hit);
     if(d<best){best=d;target=e;}
    }
   }
   if(target==null)return;
   corpse=Targets.corpse(target);
   if(corpse)name=Loot.clean(target.getName().getString());
   keys.add(corpse?body(target):chest(BlockPos.containing(Chests.center(target))));
  }
  pending=new Click(System.nanoTime(),corpse,name,keys);
 }
 static void confirm(ContainerScreen screen){
  Click click=pending;pending=null;
  if(click==null||System.nanoTime()-click.time()>2_000_000_000L)return;
  var menu=screen.getMenu();
  String title=Loot.clean(screen.getTitle().getString());
  boolean named=click.corpse()&&menu.getRowCount()==6&&!click.name().isBlank()
   &&title.replaceFirst("^\\[[^\\]]+\\] ","").equalsIgnoreCase(click.name());
  if(!named&&!Loot.containerTitle(title,click.corpse(),menu.getRowCount()))return;
  if(entries.addAll(click.keys()))save();
 }
 static void register(){
  load();
  UseBlockCallback.EVENT.register((player,level,hand,hit)->{
   Minecraft m=Minecraft.getInstance();
   if(player==m.player&&level==m.level)remember(m,hit.getBlockPos(),null,hit.getLocation());
   return InteractionResult.PASS;
  });
  UseEntityCallback.EVENT.register((player,level,hand,target,hit)->{
   Minecraft m=Minecraft.getInstance();
   if(player==m.player&&level==m.level)remember(m,null,target,hit==null?target.getBoundingBox().getCenter():hit.getLocation());
   return InteractionResult.PASS;
  });
  ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->{
   if(screen instanceof ContainerScreen chest&&Chests.active())confirm(chest);
   else pending=null;
  });
 }
}
