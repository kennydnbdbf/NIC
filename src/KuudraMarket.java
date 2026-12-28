package snowrain.ui;
import java.util.*;
import java.util.regex.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import com.google.gson.*;
import net.minecraft.nbt.*;

final class KuudraMarket {
 static final Path config=Path.of("config","necroniscool-market.properties");
 static volatile Map<String,Long> instant=Map.of(),offer=Map.of(),sales=Map.of();
 static volatile long updated,next;
 static volatile String status="Waiting for Kuudra";
 static boolean offers,online;
 static final Properties custom=new Properties();
 static final Pattern BOOK=Pattern.compile("Enchanted Book \\((.+) ([IVX]+)\\)");
 static String id(String name){
  var book=BOOK.matcher(name);
  if(book.matches()){
   int level=List.of("","I","II","III","IV","V","VI","VII","VIII","IX","X").indexOf(book.group(2));
   name="ENCHANTMENT_"+book.group(1)+"_"+level;
  }else if(name.endsWith(" Shard"))name="SHARD_"+name.substring(0,name.length()-6);
  return name.replace("✪","").strip().toUpperCase(Locale.ROOT).replace(' ','_');
 }
 static long custom(String key){
  try{long n=Long.parseLong(custom.getProperty(key,"-1"));return n>=0&&n<=100_000_000_000L?n:-1;}
  catch(NumberFormatException e){return -1;}
 }
 static void load(){
  custom.clear();
  try{
   if(!Files.exists(config)){
    Files.createDirectories(config.getParent());
    Files.writeString(config,"# Coins per paid claim, including the key. Use a tier suffix e.g. COST_T5=1000000 or COST for all tiers.\n# TAX_BPS is percent times 100. Override any unit price by item ID, e.g. SHARD_KRAKEN=180000\n# No value means unknown. Set 0 explicitly to exclude.\nTAX_BPS=0\n",StandardOpenOption.CREATE_NEW);
   }
   try(var in=Files.newInputStream(config)){custom.load(in);}
  }catch(Exception e){System.err.println("NIC market config: "+e);}
 }
 static long price(String item){
  String key=id(item);
  long override=custom(key);
  if(override>=0)return override;
  if(!online||System.currentTimeMillis()-updated>600000)return -1;
  return (offers?offer:instant).getOrDefault(key,sales.getOrDefault(key,-1L));
 }
 static RunBook.Claim estimate(Map<String,Integer> items,boolean paid,int tier){
  long cost=paid?custom("COST_T"+tier):0;
  if(cost<0)cost=custom("COST");
  if(cost<0&&tier>0)cost=new long[]{0,160000,320000,600000,1200000,2400000}[tier];
  Map<String,Long> prices=new TreeMap<>();
  long gross=0;
  for(var e:items.entrySet()){
   long p=price(e.getKey());
   if(p>=0){prices.put(e.getKey(),p);gross+=p*e.getValue();}
  }
  long tax=Math.round(gross*(Math.clamp(custom("TAX_BPS"),0L,10000L)/10000d));
  return new RunBook.Claim(System.currentTimeMillis(),paid,Map.copyOf(items),prices,Math.max(0,cost),tax,cost>=0);
 }
 static JsonObject fetch(String path)throws IOException{
  var conn=URI.create("https://api.hypixel.net/v2/skyblock/"+path).toURL().openConnection();
  conn.setConnectTimeout(5000);conn.setReadTimeout(8000);
  conn.setRequestProperty("User-Agent","NECRONISCOOL/2.0.0");
  try(var stream=conn.getInputStream()){
   var data=JsonParser.parseReader(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
   if(!data.get("success").getAsBoolean()||Math.abs(System.currentTimeMillis()-data.get("lastUpdated").getAsLong())>600000)
    throw new IOException("Stale market data");
   return data;
  }
 }
 static long first(JsonObject item,String side){
  var list=item.getAsJsonArray(side);
  return list.isEmpty()?0:Math.round(list.get(0).getAsJsonObject().get("pricePerUnit").getAsDouble());
 }
 static Map<String,Long> sold()throws IOException{
  Map<String,List<Long>> buckets=new HashMap<>();
  for(var element:fetch("auctions_ended").getAsJsonArray("auctions")){
   var row=element.getAsJsonObject();
   if(!row.get("bin").getAsBoolean())continue;
   try{
    byte[] data=Base64.getDecoder().decode(row.get("item_bytes").getAsString());
    var item=NbtIo.readCompressed(new ByteArrayInputStream(data),NbtAccounter.create(524288)).getListOrEmpty("i").getCompoundOrEmpty(0);
    var attr=item.getCompoundOrEmpty("tag").getCompoundOrEmpty("ExtraAttributes");
    String key=attr.getStringOr("id","");
    if(!key.matches("(CRIMSON|HOLLOW|AURORA|FERVOR|TERROR)_(HELMET|CHESTPLATE|LEGGINGS|BOOTS)|WHEEL_OF_FATE|KUUDRA_.*"))continue;
    long price=row.get("price").getAsLong()/Math.max(1,item.getIntOr("Count",1));
    if(price>0)buckets.computeIfAbsent(key,k->new ArrayList<>()).add(price);
   }catch(Exception ignored){}
  }
  Map<String,Long> result=new HashMap<>();
  buckets.forEach((key,values)->{values.sort(null);if(values.size()>=3)result.put(key,values.get(values.size()/2));});
  return result;
 }
 static void refresh(){
  long now=System.currentTimeMillis();
  if(!online||next>now)return;
  next=now+120000;
  status="Refreshing";
  Thread.startVirtualThread(()->{
   try{
    Map<String,Long> sell=new HashMap<>(),list=new HashMap<>();
    for(var e:fetch("bazaar").getAsJsonObject("products").entrySet()){
     var product=e.getValue().getAsJsonObject();
     long bid=first(product,"sell_summary"),ask=first(product,"buy_summary");
     if(bid>0)sell.put(e.getKey(),bid);
     if(ask>0)list.put(e.getKey(),ask);
    }
    instant=sell;offer=list;sales=Map.of();updated=System.currentTimeMillis();status="Bazaar";
    try{sales=sold();status="Bazaar + BIN";}catch(Exception ignored){}
   }catch(Exception e){status="Offline";}
  });
 }
}
