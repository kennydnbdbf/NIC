package snowrain.ui;
import snowrain.ui.Loot;
import net.minecraft.world.item.*;
import net.minecraft.core.component.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
public class Check430 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static ItemStack make(int count,String label){
  var item=new ItemStack(net.minecraft.core.Holder.direct(Items.DIAMOND,DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE,64).build()),count);
  item.set(DataComponents.LORE,new ItemLore(java.util.List.of(Component.literal(label))));
  return item;
 }
 public static void run() throws Exception{
  for(String name:new String[]{"Chest","Large Chest","Boss Chest","Alice's Body","Corpse of Alice","Looting Bob","\ue235","\ue236","\ue23e","\ue23f","\ue240","\ue241","\ue242"})check(Loot.allowed(name));
  for(String name:new String[]{"Shop","Shop Chest","Inspect Alice","\ue23cChest","Storage","\uf256","Auction"})check(!Loot.allowed(name));
  var a=java.util.UUID.randomUUID();var b=java.util.UUID.randomUUID();
  LastHit.begin(a,100,10,false);LastHit.sample(b,20,20);check(LastHit.label==null);
  LastHit.sample(a,86.5f,30);check(LastHit.label.contains("13.5"));
  LastHit.sample(a,80,40);check(LastHit.label.contains("13.5"));
  LastHit.begin(b,30,50,true);LastHit.sample(b,50,60);check(LastHit.label==null);
  LastHit.begin(a,30,70,true);LastHit.sample(a,10,700);check(LastHit.label==null);
  LastHit.begin(a,30,800,true);LastHit.sample(a,0,810);check(LastHit.label.contains("30.0"));
  check(Roster.tracker.parser.findLevel(Roster.cfg,"[Lv 23]")==23);
  System.out.println("LAST HIT AND LEVEL PASS");
  GuardTest.run();WandTest.run();HealTest.run();
  check(!Combat.guard&&!Combat.wand&&!Combat.heal&&!Combat.mobs);
  Combat.guard=Combat.wand=Combat.heal=Combat.mobs=true;Combat.duration=425;Combat.threshold=47;Prefs.save();
  Combat.guard=Combat.wand=Combat.heal=Combat.mobs=false;Combat.duration=0;Combat.threshold=0;Prefs.load();
  check(Combat.guard&&Combat.wand&&Combat.heal&&Combat.mobs&&Combat.duration==425&&Combat.threshold==47);
  System.out.println("COMBAT SETTINGS PASS");
  Object world=new Object();
  check(!Roster.playing(world,1));
  Roster.signal(world,"The game starts in 1 second!","Tester",1);
  check(!Roster.playing(world,2)&&Roster.playing(world,1000000001L)&&!Roster.playing(new Object(),1000000001L));
  Roster.signal(world,"You have escaped!","Tester",2000000000L);
  check(!Roster.playing(world,2000000001L));
  Roster.signal(world,"The game starts in 1 second!","Tester",1);
  Roster.signal(world,"Tester was defeated by Wolf!","Tester",2000000000L);
  check(!Roster.playing(world,2000000001L));
  var session=new nic.kuudra.Session();
  String start="[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!";
  session.receive(start,"Tester",1000);
  session.receive("\u2620 Bob was killed and became a ghost.","Tester",2000);
  session.receive("Sending you to server","Tester",6000);
  session.receive(start,"Tester",9000);
  session.receive("DEFEAT","Tester",12000);
  session.receive(start,"Tester",18000);
  session.receive("KUUDRA DOWN!","Tester",27000);
  check(session.report().contains("3 runs")&&session.report().contains("1 restarted")&&session.report().contains("1 failed")&&!session.report().contains("Bob"));
  var party=new nic.kuudra.Party();
  check(party.answer("mc.hypixel.net","Party > Tester: !deathcount",29000,session).contains("Bob 1"));
  check(party.answer("mc.hypixel.net","Party > Tester: !deathcount",30000,session)==null);
  session.reset();check(session.report().contains("0 runs"));
  System.out.println("ROSTER MATCH AND KUUDRA PASS");
  check(Loot.available);
  Loot.toggle(Loot.Mode.SMART);check(Loot.mode==Loot.Mode.SMART);
  check(Loot.intercept(1,0,false,200,100,400,300,3));
  check(!Loot.intercept(1,com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL,false,200,100,400,300,3));
  check(!Loot.intercept(1,0,true,200,100,400,300,3));
  Loot.button=4;Prefs.save();Loot.mode=Loot.Mode.OFF;Loot.button=1;Prefs.load();check(Loot.mode==Loot.Mode.SMART&&Loot.button==4);
  Loot.toggle(Loot.Mode.AUTO);check(Loot.mode==Loot.Mode.AUTO&&!Loot.intercept(4,0,false,200,100,400,300,3));
  Prefs.save();Loot.mode=Loot.Mode.OFF;Prefs.load();check(Loot.mode==Loot.Mode.AUTO);
  Loot.toggle(Loot.Mode.SMART);check(Loot.mode==Loot.Mode.SMART);
  Loot.toggle(Loot.Mode.SMART);check(Loot.mode==Loot.Mode.OFF);
  var both=new java.util.Properties();both.setProperty("loot.auto","true");both.setProperty("smartLoot","true");Loot.load(both);check(Loot.mode==Loot.Mode.SMART);
  System.out.println("EXCLUSIVE LOOT MODES PASS");
  check(Prefs.copyChat&&Prefs.copyFeedback);
  Prefs.copyChat=false;Prefs.copyFeedback=false;Prefs.save();
  Prefs.copyChat=true;Prefs.copyFeedback=true;Prefs.load();check(!Prefs.copyChat&&!Prefs.copyFeedback);
  System.out.println("CLICK AND CONFIG PASS");
  net.minecraft.SharedConstants.tryDetectVersion();
  net.minecraft.server.Bootstrap.bootStrap();
  var menu= new ItemStack[]{make(1,"60 Crowns"),make(3,"75 Crowns"),make(1,"Crown Value: 110"),make(2,"Crown: 30"),make(1,"No Price"),make(1,"10,000 Crowns")};
  menu[5].set(DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.fromNamespaceAndPath("hypixel_ravengard","ui/menu/button/chest"));
  var score=Loot.class.getDeclaredMethod("score",ItemStack.class,int.class,boolean.class);
  score.setAccessible(true);
  check((double)score.invoke(null,make(64,"9 Crowns"),10,false)==0);
  check((double)score.invoke(null,make(3,"10 Crowns"),10,false)==30);
  check((double)score.invoke(null,make(1,"101 Crowns"),100,false)==101);
  check((double)score.invoke(null,make(1,"100 Crowns"),100,false)==100);
  check((double)score.invoke(null,make(1,"1 Crown"),0,false)>0);
  check((double)score.invoke(null,menu[4],0,false)==0);
  check((double)score.invoke(null,menu[4],100,true)>0);
  check((double)score.invoke(null,menu[5],0,true)==0);
  System.out.println("CROWN PASS");
  var ring=make(3,"9 Crowns");var belt=make(1,"11 Crowns");var dagger=make(1,"35 Crowns");
  var gear=new ItemStack[]{ring,belt,dagger};
  String[] tags={"\ue203","\ue21c","\ue218"};
  for(int i=0;i<3;i++){
   var st=gear[i];
   st.set(DataComponents.CUSTOM_NAME,Component.literal("Test"+i).withColor(0xffffff));
   st.set(DataComponents.LORE,new ItemLore(java.util.List.of(Component.literal(tags[i]),st.get(DataComponents.LORE).lines().get(0))));
   check(Tier.of(st)==Tier.values()[i]);
   var fallback=make(1,"unknown");
   fallback.set(DataComponents.CUSTOM_NAME,Component.literal("Test").withColor(new int[]{0xffffff,0x30ac35,0x2e81e3}[i]));
   check(Tier.of(fallback)==Tier.values()[i]);
   check(Tier.of(make(1,Tier.values()[i].name()+" RING"))==Tier.values()[i]);
  }
  for(var t:Tier.values()){
   Loot.tier=t;
   for(int i=0;i<3;i++){
    check((Loot.score(gear[i],100,false)>0)==(i>=t.ordinal()));
    check(Loot.score(gear[i],9,false)>0);
   }
  }
  Loot.override=false;check(Loot.score(dagger,36,false)==0);Loot.override=true;
  check(!Loot.takeCraftingMaterials&&Loot.materialTier==Tier.RARE);
  for(Tier normal:Tier.values())for(boolean override:new boolean[]{false,true}){
   Loot.override=override;Loot.tier=normal;
   for(Tier minimum:Tier.values()){
    Loot.materialTier=minimum;
    for(int i=0;i<3;i++){
     var material=make(4,tags[i]);
     check(Loot.score(material,0,false)==0);
     check((Loot.score(material,100,true)>0)==(i>=minimum.ordinal()));
     check(Loot.value(material)==0);
     check(Loot.score(gear[i],100,false)==Loot.score(gear[i],100,true));
     check((Loot.score(gear[i],100,true)>0)==(override&&i>=normal.ordinal()));
     check(Loot.score(gear[i],1,true)>0);
    }
   }
  }
  Loot.override=false;Loot.tier=Loot.materialTier=Tier.RARE;
  var blue=make(1,"No price");blue.set(DataComponents.CUSTOM_NAME,Component.literal("Blue").withColor(0x2e81e3));
  check(Loot.score(blue,100,true)>0);
  check(Loot.score(make(1,"0 Crowns"),0,false)>0);
  check(Loot.score(make(1,"0 Crowns"),100,true)==0);
  Loot.override=true;
  System.out.println("MATERIAL MATRIX PASS");
  System.out.println("RARITY PASS");
  Pickup.reset();Pickup.add(dagger);check(!Pickup.finish(ItemStack.EMPTY,false,1));
  check(!Pickup.finish(dagger,true,2));Pickup.add(dagger);check(!Pickup.finish(ItemStack.EMPTY,true,3));
  Pickup.add(dagger);Pickup.add(dagger);check(Pickup.finish(ItemStack.EMPTY,true,4));
  dagger.setCount(3);Pickup.add(dagger);check(!Pickup.finish(ItemStack.EMPTY,true,5));
  dagger.setCount(4);Pickup.add(dagger);check(Pickup.finish(ItemStack.EMPTY,true,2000000000L));
  Pickup.add(ring);Pickup.add(dagger);check(!Pickup.finish(ItemStack.EMPTY,true,4000000000L));
  System.out.println("PICKUP PASS");
  var ranges=new java.util.Properties();ranges.setProperty("range","0");ranges.setProperty("lootRange","64");
  check(Prefs.off(ranges,"range")&&!Prefs.off(ranges,"lootRange")&&!Prefs.off(ranges,"corpseRange")&&Prefs.range==128);
  check(!Loot.containerTitle("Shop",true,6)&&!Loot.containerTitle("Corpse",true,3));
  check(Loot.containerTitle("Alice's Body",true,6)&&Loot.containerTitle("Chest",false,3));
  Opened.clear();Opened.scope="example|world|";
  var first=net.minecraft.core.BlockPos.ZERO;
  Opened.entries.add(Opened.chest(first));Opened.entries.add(Opened.chest(first.east()));
  Opened.entries.add(Opened.scope+"btest");Opened.save();Opened.load();
  Opened.transition("example","world",123L,false);
  check(Opened.entries.size()==3&&Opened.entries.contains(Opened.chest(first.east())));
  Opened.load();Opened.transition("example","world",123L,false);
  check(Opened.entries.size()==3);
  String address="example",dimension="world";long seed=123L;
  for(int i=0;i<4;i++){
   Opened.entries.add(Opened.chest(first));Opened.entries.add(Opened.scope+"btest");
   Opened.save();Opened.load();
   if(i==0)address="other";
   if(i==1)dimension="another";
   if(i==2)seed++;
   Opened.transition(address,dimension,seed,i==3);
   check(Opened.entries.isEmpty());
   Opened.load();check(Opened.entries.isEmpty());
   Opened.transition(address,dimension,seed,false);
   Opened.entries.add(Opened.chest(first));Opened.save();
   Opened.transition(address,dimension,seed,false);check(Opened.entries.size()==1);
  }
  System.out.println("WORLD CHANGE AND RELOAD PASS");
  for(int i=0;i<4200;i++)Opened.entries.add("test|"+i);
  Opened.save();Opened.load();check(Opened.entries.size()==4096);Opened.clear();
  System.out.println("DISTANCE AND HISTORY PASS");
  var alert=Class.forName("snowrain.ui.Alerts");
  var crossed=alert.getDeclaredMethod("crossed",float.class,int.class);crossed.setAccessible(true);
  int k=0;
  for(float hp:new float[]{20,6,5.5f,4,5,6,3}){
   check((boolean)crossed.invoke(null,hp,6)==(k==2||k==6));k++;
  }
  System.out.println("HEALTH PASS");
  var prefs=Class.forName("snowrain.ui.Prefs");
  var reload=prefs.getDeclaredMethod("load");reload.setAccessible(true);
  var config=java.nio.file.Path.of("config/snowrainplus.properties");
  java.nio.file.Files.writeString(config,"loot.minimum=10\nloot.unpriced=true\nalert.hp=15\nalert.title=TEST\nalert.tone=2\nalert.sound=false\ncolor.FLOOR=#123456\ncolor.CHEST=#654321\n");
  reload.invoke(null);prefs.getMethod("save").invoke(null);
  var props=new java.util.Properties();
  try(var stream=java.nio.file.Files.newInputStream(config)){props.load(stream);}
  for(String entry:"loot.minimum=10 loot.takeCraftingMaterials=true alert.hp=15 alert.title=TEST alert.tone=2 alert.sound=false color.FLOOR=#123456 color.CHEST=#654321".split(" ")){
   String[] data=entry.split("=");check(data[1].equals(props.getProperty(data[0])));
  }
  check(Loot.takeCraftingMaterials&&Loot.materialTier==Tier.RARE);
  check(!props.containsKey("loot.unpriced")&&"true".equals(props.getProperty("loot.takeCraftingMaterials")));
  Loot.materialTier=Tier.UNCOMMON;Loot.tier=Tier.COMMON;Prefs.save();
  Loot.materialTier=Tier.RARE;Loot.tier=Tier.RARE;Prefs.load();
  check(Loot.materialTier==Tier.UNCOMMON&&Loot.tier==Tier.COMMON);
  java.nio.file.Files.writeString(config,"loot.unpriced=false\n");Prefs.load();
  check(!Loot.takeCraftingMaterials&&Loot.materialTier==Tier.RARE);
  java.nio.file.Files.writeString(config,"loot.unpriced=true\nloot.takeCraftingMaterials=false\n");Prefs.load();
  check(!Loot.takeCraftingMaterials);
  java.nio.file.Files.writeString(config,"opened.loot=false\nopened.hide=false\nalert.hp=13\npickup.sound=false\npickup.show=true\n");
  Prefs.load();check(!Opened.hide&&Alerts.hp==13&&!Pickup.sound&&Pickup.show);
  Prefs.save();check(!java.nio.file.Files.readString(config).contains("opened.loot"));
  check(Loot.available);
  System.out.println("MIGRATION PASS");
  int skipped=Loot.best(menu.length,i->Loot.value(menu[i]),i->i!=1);
  check(skipped==2);
  for(int expected:new int[]{1,2,0,3,-1}){
    int selected=Loot.best(menu.length,i->Loot.value(menu[i]),i->true);
    check(selected==expected);
    if(selected>=0){System.out.println("SELECT "+Loot.value(menu[selected]));menu[selected]=ItemStack.EMPTY;}
  }
  System.out.println("STACK PASS");
  for(int n:new int[]{27,54}){
   var inv=new net.minecraft.world.entity.player.Inventory(null,new net.minecraft.world.entity.EntityEquipment());
   var chest=n==27?net.minecraft.world.inventory.ChestMenu.threeRows(1,inv):net.minecraft.world.inventory.ChestMenu.sixRows(1,inv);
   chest.getContainer().setItem(0,make(1,"60 Crowns"));
   chest.getContainer().setItem(n-1,make(3,"75 Crowns"));
   chest.getContainer().setItem(8,make(1,"110 Crowns"));
   for(int expected:new int[]{n-1,8,0}){
    int selected=Loot.best(n,i->Loot.value(chest.getSlot(i).getItem()),i->chest.getSlot(i).mayPickup(null));
    check(selected==expected);
    check(!chest.quickMoveStack(null,selected).isEmpty());
    check(!chest.getSlot(selected).hasItem());
   }
   int count=0;
   for(int j=n;j<n+36;j++)count+=chest.getSlot(j).getItem().getCount();
   check(count==5);System.out.println("MOVE PASS "+n);
  }
 }
}


