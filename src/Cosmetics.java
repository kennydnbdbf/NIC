package snowrain.ui;

import java.nio.file.Path;
import java.time.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Cosmetics {
 private record Item(String name,int price,int color){}
 private static final Item[] catalog={
  new Item("Frost Crown",800,0xff75eaff),new Item("Ember Horns",1200,0xffff7948),
  new Item("Sakura Ears",800,0xffff9bc5),new Item("Eclipse Halo",1500,0xffbc92ff),
  new Item("Aurora Wings",2000,0xff6ee4ed),new Item("Inferno Wings",2000,0xffff673a),
  new Item("Sakura Cape",1200,0xffff9fc9),new Item("Midnight Cape",1500,0xff799eff),
  new Item("Arctic Fox",1500,0xffb5deff),new Item("Honey Bee",1200,0xffffcf56),
  new Item("Void Dragon",2000,0xffc089ff),new Item("Mint Slime",800,0xff62e9b5),
  new Item("Black Bear",1500,0xff9caeff),new Item("Brown Bear",1500,0xffedb379),
  new Item("Red Panda",2000,0xffff885b),new Item("Snowy Owl",1200,0xffa7dcfe),
  new Item("Sleepy Calico",1500,0xffffbd82),new Item("Toadstool",800,0xffff635c),
  new Item("Glacier Antlers",1500,0xff8aeaff),new Item("Obsidian Crown",2000,0xffc387ff),
  new Item("Orbit Headset",1200,0xff45ffdc),new Item("Koi Shrine",2000,0xffff9aaf),
  new Item("Monarch Wings",1500,0xffff913d),new Item("Seraph Wings",2000,0xffffe496),
  new Item("Aurora Cape",1200,0xff53f2c2),new Item("Eclipse Cape",1500,0xffff6362),
  new Item("Twin Katanas",1500,0xffa397ff),new Item("Trail Pack",800,0xffa5ce74),
  new Item("Axolotl",1200,0xffff98bf),new Item("Penguin",800,0xff92cbff),
  new Item("Mini NIC",2000,0xffef99cd),new Item("NIC Crown",1500,0xffc7a6ff),
  new Item("NIC Cape",1500,0xffb98cff),
  new Item("Coral Tiara",1500,0xffff817c),new Item("Jellybean",1500,0xff63ebff),new Item("Tidal Wings",2000,0xff36eaca),
  new Item("Daisy Antennae",1500,0xff95d862),new Item("Bumblebun",2000,0xffffce66),new Item("Honey Hive",1500,0xffff9842),
  new Item("Planetary Halo",1500,0xffb499ff),new Item("Cosmic Cat",2000,0xff9975fc),new Item("Saturn Cape",1500,0xffa779ff),
  new Item("Jade Horns",1500,0xff65ffbd),new Item("Bao",1500,0xff98ffd2),new Item("Dragon Wings",2000,0xff29dfaa),
  new Item("Witch Hat",1500,0xffac82ff),new Item("Wisp",1500,0xff85ffdb),new Item("Soul Lantern",2000,0xff67ebcf),
  new Item("Berry Cake",1500,0xffff7291),new Item("Mochi",2000,0xffffb59b),new Item("Jam Cape",1500,0xfff84c6b),
  new Item("Brass Goggles",1500,0xffffbd62),new Item("Tick Tock",1500,0xff68e5ff),new Item("Clockwork Wings",2000,0xffed954c),
  new Item("Captain's Hat",1500,0xfffcac59),new Item("Pico",1500,0xffff6259),new Item("Treasure Chest",2000,0xffffce58),
  new Item("Rain Hat",1500,0xffffdf54),new Item("Puddle",2000,0xff8ce872),new Item("Parasol",1500,0xff70deff),
  new Item("Cobra Diadem",1500,0xffffd060),new Item("Bastet",1500,0xff649aff),new Item("Scarab Wings",2000,0xff1ae1dc),
  new Item("Pulse Visor",1500,0xfffa65ed),new Item("Pixel",1500,0xff66faff),new Item("Ion Jetpack",2000,0xff8d84ff),
  new Item("Pom Beanie",1500,0xfffa5b65),new Item("Flurry",1500,0xffb7eeff),new Item("Snowflake Cape",2000,0xff73bcff),
  new Item("Lucky Sprout",800,0xff80de63),new Item("Top Hat",1200,0xffdb8eff),
  new Item("Cherry Guitar",1500,0xffff586f),new Item("Bat Wings",2000,0xffa882ef),
  new Item("Capybara",1500,0xffe6af78),new Item("Octopus",1200,0xffff85bc),
  new Item("Mini Kuudra",2000,0xfffc563d),new Item("Bear Hat",1500,0xffd69a60),
  new Item("Onyx Ears",800,0xffb49dbc),new Item("Snow Ears",800,0xfff4eaff),
  new Item("Lilac Ears",800,0xffc19bff),new Item("Peach Ears",800,0xffffae94),
  new Item("Custom Cape",0,0xff8adffc)
 };
 // Append only. The first four codes in each slot are shared with older clients.
 static final int[][] GROUPS={{0,1,2,3,16,17,18,19,20,21,31,33,36,39,42,45,48,51,54,57,60,63,66,69,70,76,77,78,79,80},{4,5,6,7,22,23,24,25,26,27,32,35,38,41,44,47,50,53,56,59,62,65,68,71,72,81},{8,9,10,11,12,13,14,15,28,29,30,34,37,40,43,46,49,52,55,58,61,64,67,73,74,75}};
 static final String[] SET_NAMES={"NIC","Coral Reef","Honey Meadow","Starfall","Jade Dragon","Witching Hour","Berry Picnic","Clockwork","High Seas","Rainy Day","Sun Temple","Neon City","Snow Day"};
 static final int[][] SETS={{31,30,32},{33,34,35},{36,37,38},{39,40,41},{42,43,44},{45,46,47},{48,49,50},{51,52,53},{54,55,56},{57,58,59},{60,61,62},{63,64,65},{66,67,68}};
 static final int BUNDLE_PRICE=4000;
 static boolean setOwned(int set){for(int id:SETS[set])if(!owned(id))return false;return true;}
 static boolean setWorn(int set){for(int id:SETS[set])if(equipped(slot(id))!=id)return false;return true;}
 static boolean outfitAction(int set,boolean purchase){return account().bundle(set,purchase);}
 static final int COUNT=catalog.length;
 private static final int[] slots=new int[COUNT],codes=new int[COUNT];
 static {
  for(int slot=0;slot<GROUPS.length;slot++){
   int code=0;
   for(int id:GROUPS[slot]){
    slots[id]=slot;codes[id]=++code;
   }
  }
 }
 static int slot(int id){return slots[id];}
 static int code(int id){return id<0?0:codes[id];}
 static boolean starter(int id){return id>=75&&id<=81;}
 static Runnable encounter=()->{};
 // Shop access is independent of name badges and never changes the saved balance.
 private static final Set<UUID> FULL_SHOP=Set.of(
  DeveloperBadge.DEV,
  DeveloperBadge.CHILIJUNK,
  UUID.fromString("7a72ab4c-18d8-45d9-a2ea-e53ec7f7b223"), // Atomic_Olivia
  UUID.fromString("6c962687-e505-4ade-8825-2cf84de4a0b3"), // jagling
  UUID.fromString("fffb8c8c-7e0d-47d0-a55e-9d021332525c"), // jigling
  UUID.fromString("b315d0f6-fd28-4d3d-a5c3-f676741daea8"), // KeeKraft
  UUID.fromString("4ae3e44c-bde8-49cc-8caf-6c2a066be0c1"), // BecausePainfully
  UUID.fromString("7ab7e0da-2395-4836-9b92-2857f755f412")  // xvzeth
 );
 static CosmeticWallet openWallet(Path file,UUID id){
  return new CosmeticWallet(file,FULL_SHOP.contains(id));
 }
 private static UUID profile;
 private static CosmeticWallet wallet;
 static boolean requested,shareRequested;
 public static boolean hasAddon(){return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nic_cosmetics");}
 static void missing(){notice(balance()+" N-Bucks  /  Install NIC Cosmetics to use the shop and outfits.");}
 static java.util.function.Consumer<net.minecraft.client.gui.screens.Screen> shop=parent->{if(parent!=null)Minecraft.getInstance().gui.setScreen(null);missing();};
 static Runnable share=Cosmetics::missing;
 private static CosmeticWallet account(){
  UUID id=Minecraft.getInstance().getUser().getProfileId();
  if(wallet==null||!id.equals(profile)){
   wallet=openWallet(Path.of(System.getProperty("user.home"),".necroniscool","cosmetics",id+".properties"),id);
   profile=id;
  }
  return wallet;
 }
 static int[] outfit(){return account().outfit();}
 static void refresh(){account().refresh();}
 static String name(int id){return catalog[id].name;}
 static int price(int id){return catalog[id].price;}
 static String rarity(int id){
  return switch(price(id)){
   case 0 -> "Local";
   case 800 -> "Uncommon";
   case 1200 -> "Rare";
   case 1500 -> "Epic";
   case 2000 -> "Legendary";
   default -> throw new IllegalStateException();
  };
 }
 static int rarityColor(int id){
  return switch(price(id)){
   case 800 -> 0xffc7d7e5;
   case 1200 -> 0xff79beff;
   case 1500 -> 0xffdfa0ff;
   default -> 0xffffce64;
  };
 }
 static int color(int id){return catalog[id].color;}
 static int balance(){return account().balance();}
 static boolean owned(int id){return account().owned(id);}
 public static int equipped(int slot){return account().equipped(slot);}
 static void equip(int id){if(!account().equip(id))notice("Could not save your outfit.");}
 static boolean buy(int id){
  for(int offer:offers())if(offer==id)return account().buy(id,price(id));
  return false;
 }
 static void notice(String text){
  var m=Minecraft.getInstance();
  if(m.player!=null)m.gui.hud.getChat().addClientSystemMessage(Component.literal("NIC  ").withColor(0xffcb58).append(Component.literal(text).withColor(0xe5f5ff)));
 }
 static Bounties.Day day(){return account().day();}
 private static long nextCheck;
 static void loginTick(Minecraft m){
  if(m.player==null||m.level==null||m.getCurrentServer()==null)return;
  long now=System.nanoTime();
  if(now<nextCheck)return;
  nextCheck=now+5_000_000_000L;
  if((day().date!=Bounties.today()||!day().login)&&account().login())notice("Daily login  +50 N-Bucks");
 }
 static void payout(String key,int base,String reason,Bounties.Goal... goals){
  int total=account().payout(key,base,goals);
  if(total>0)notice(reason+"  +"+base+(total>base?"   Bounties +"+(total-base):"")+" N-Bucks");
 }
 public static void reward(String event,int amount){
  if(account().reward(event,amount))notice("+"+amount+" N-Bucks  /  "+balance()+" total");
 }
 static final int[][] LOCKER_ITEMS=new int[GROUPS.length][];
 static final int[][] DAILY_ITEMS=new int[GROUPS.length][];
 static {
  boolean[] bundled=new boolean[COUNT];
  for(int[] set:SETS)for(int id:set)bundled[id]=true;
  for(int slot=0;slot<GROUPS.length;slot++){
   int[] group=GROUPS[slot];
   DAILY_ITEMS[slot]=Arrays.stream(group).filter(id->!starter(id)&&!bundled[id]).toArray();
   LOCKER_ITEMS[slot]=java.util.stream.IntStream.concat(Arrays.stream(group).filter(Cosmetics::starter),Arrays.stream(DAILY_ITEMS[slot])).toArray();
  }
 }
 // Two different items per slot each day, cycling through all singles in six days.
 static int[] rotation(long day){
  int[] result=new int[6];
  for(int slot=0;slot<GROUPS.length;slot++){
   int[] group=DAILY_ITEMS[slot];
   int size=group.length;
   int start=Math.floorMod(day*2+slot*3,size);
   result[2*slot]=group[start];
   result[2*slot+1]=group[(start+1)%size];
  }
  return result;
 }
 static int[] offers(){return rotation(LocalDate.now(ZoneOffset.UTC).toEpochDay());}
 static String countdown(){
  int seconds=86400-LocalTime.now(ZoneOffset.UTC).toSecondOfDay();
  return String.format(Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);
 }
}
