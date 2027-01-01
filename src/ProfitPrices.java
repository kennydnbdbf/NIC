package snowrain.ui;

import java.util.*;
import java.util.regex.Pattern;
import java.net.URI;
import java.io.*;
import java.nio.charset.StandardCharsets;
import com.google.gson.*;

final class ProfitPrices {
 static final String BAZAAR="https://api.hypixel.net/v2/skyblock/bazaar";
 static final String AUCTIONS="https://api.eliteskyblock.com/resources/auctions/neu";
 record Prices(Map<String,Double> values,long at){
  double get(String id){return System.currentTimeMillis()-at<600000?values.getOrDefault(id,-1d):-1;}
 }
 static volatile Prices baz=new Prices(Map.of(),0),bin=baz;
 static volatile boolean busy;
 static long next;
 static final Pattern BOOK=Pattern.compile("Enchanted Book \\((.+) ([IVX]+)\\)");
 static String id(String name){
  name=switch(name){
   case "Aurora Staff"->"RUNIC_STAFF";
   case "Dusty Travel Scroll to the Kuudra Skull"->"NETHER_FORTRESS_BOSS_TRAVEL_SCROLL";
   case "Wither Spectre Shard"->"SHARD_WITHER_SPECTER";
   case "Cinderbat Shard"->"SHARD_CINDER_BAT";
   case "Crimson Essence"->"ESSENCE_CRIMSON";
   default->name;
  };
  var b=BOOK.matcher(name);
  if(b.matches()){
   var title=switch(b.group(1)){
    case "Vivacious Vitality"->"Ferocious Mana";
    case "Vampiric Vitality"->"Mana Vampire";
    case "Hardened Vitality"->"Hardened Mana";
    case "Strong Vitality"->"Strong Mana";
    case "Inferno"->"Ultimate Inferno";
    default->b.group(1);
   };
   name="ENCHANTMENT_"+title+"_"+List.of("","I","II","III","IV","V","VI","VII","VIII","IX","X").indexOf(b.group(2));
  }else if(name.endsWith(" Shard"))name="SHARD_"+name.substring(0,name.length()-6);
  else if(name.equals("Hellstorm Wand"))name="HELLSTORM_STAFF";
  return name.replace("✪","").strip().toUpperCase(Locale.ROOT).replace(' ','_');
 }
 static JsonObject read(String url)throws IOException{
  var conn=URI.create(url).toURL().openConnection();
  conn.setConnectTimeout(5000);conn.setReadTimeout(8000);
  conn.setRequestProperty("User-Agent","NECRONISCOOL/2.2.0");
  try(var stream=conn.getInputStream()){
   byte[] data=stream.readNBytes(16000001);
   if(data.length>16000000)throw new IOException("Oversized response");
   return JsonParser.parseString(new String(data,StandardCharsets.UTF_8)).getAsJsonObject();
  }
 }
 static Prices parse(JsonObject root,boolean market,long stamp){
  var values=new HashMap<String,Double>();
  for(var e:(market?root.getAsJsonObject("products"):root).entrySet()){
   try{
    double value;
    if(market){
     var list=e.getValue().getAsJsonObject().getAsJsonArray("sell_summary");
     if(list.isEmpty())continue;
     value=list.get(0).getAsJsonObject().get("pricePerUnit").getAsDouble();
    }else value=e.getValue().getAsDouble();
    if(value>0&&value<1e12)values.put(e.getKey(),value);
   }catch(RuntimeException ignored){}
  }
  if(values.isEmpty())throw new IllegalArgumentException("Empty prices");
  return new Prices(values,stamp);
 }
 static double price(String id){
  double v=baz.get(id);
  return v>0?v:bin.get(id);
 }
 static void refresh(){
  long now=System.currentTimeMillis();
  if(busy||now<next)return;
  busy=true;next=now+90000;
  Thread.startVirtualThread(()->{
   try{
    try{
     var root=read(BAZAAR);
     long at=root.get("lastUpdated").getAsLong();
     if(Math.abs(System.currentTimeMillis()-at)>600000)throw new IOException("Stale Bazaar");
     baz=parse(root,true,at);
    }catch(Exception e){System.err.println("NIC Bazaar: "+e);}
    try{bin=parse(read(AUCTIONS),false,System.currentTimeMillis());}
    catch(Exception e){System.err.println("NIC auctions: "+e);}
   }finally{busy=false;}
  });
 }
}
