package snowrain.ui;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;

// One wallet per local Minecraft profile, shared by launchers and instances.
final class CosmeticWallet {
 private final Path path;
 private final boolean developer;
 private volatile State current=new State();
 static final class State {
  int balance;
  Bounties.Day daily=new Bounties.Day(Bounties.today());
  java.math.BigInteger owned=java.math.BigInteger.ZERO;
  final int[] slots={-1,-1,-1};
  final LinkedHashSet<String> claims=new LinkedHashSet<>();

 }
 CosmeticWallet(Path path){this(path,false);}
 CosmeticWallet(Path path,boolean developer){this.path=path;this.developer=developer;refresh();}
 int balance(){return current.balance;}
 private boolean owns(State s,int id){return id>=0&&id<Cosmetics.COUNT&&(developer||Cosmetics.starter(id)||s.owned.testBit(id));}
 boolean owned(int id){return owns(current,id);}
 int equipped(int slot){return current.slots[slot];}
 int[] outfit(){return current.slots;}

 private State read()throws IOException{
  State state=new State();
  if(Files.notExists(path))return state;
  Properties p=new Properties();
  try(var in=Files.newInputStream(path)){p.load(in);}
  if(Long.toString(state.daily.date).equals(p.getProperty("daily.date"))){
   state.daily.login=Boolean.parseBoolean(p.getProperty("daily.login"));
   for(int i=0;i<3;i++)state.daily.progress[i]=Integer.parseInt(p.getProperty("daily."+i,"0"));
  }
  state.balance=Integer.parseInt(p.getProperty("balance"));
  state.owned=new java.math.BigInteger(p.getProperty("items"));
  if(state.balance<0||state.owned.signum()<0)throw new IOException("Invalid wallet");
  for(int slot=0;slot<3;slot++){
   int id=Integer.parseInt(p.getProperty("slot."+slot,"-1"));
   if(owns(state,id)&&Cosmetics.slot(id)==slot)state.slots[slot]=id;
  }
  String claims=p.getProperty("claims","");
  if(!claims.isBlank())Collections.addAll(state.claims,claims.split(","));
  return state;
 }
 synchronized void refresh(){
  try{current=read();}catch(IOException|IllegalArgumentException ex){error(ex);}
 }
 private static void error(Exception ex){
  System.getLogger("NIC").log(System.Logger.Level.WARNING,"Cosmetics storage unavailable",ex);
 }
 private synchronized boolean change(Predicate<State> edit){
  try{
   Files.createDirectories(path.getParent());
   try(var channel=FileChannel.open(path.resolveSibling(path.getFileName()+".lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
       var lock=channel.lock()){
    State s=read();
    if(!edit.test(s)){current=s;return false;}
    Properties p=new Properties();
    p.setProperty("daily.date",""+s.daily.date);
    p.setProperty("daily.login",""+s.daily.login);
    for(int i=0;i<3;i++)p.setProperty("daily."+i,""+s.daily.progress[i]);
    p.setProperty("balance",""+s.balance);
    p.setProperty("items",""+s.owned);
    for(int i=0;i<3;i++)p.setProperty("slot."+i,""+s.slots[i]);
    p.setProperty("claims",String.join(",",s.claims));
    Path temp=Files.createTempFile(path.getParent(),"wallet-",".tmp");
    try{
     try(var out=Files.newOutputStream(temp)){p.store(out,"NIC Cosmetics");}
     try{Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
     catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
    }finally{Files.deleteIfExists(temp);}
    current=s;
    return true;
   }
  }catch(IOException|RuntimeException ex){error(ex);return false;}
 }
 Bounties.Day day(){return current.daily;}
 boolean login(){
  return change(s->{
   if(s.daily.login)return false;
   s.daily.login=true;
   s.balance=Math.addExact(s.balance,Bounties.LOGIN);
   return true;
  });
 }
 int payout(String event,int amount,Bounties.Goal... events){
  int[] paid={0};
  boolean success=change(s->{
   if(!s.claims.add(event))return false;
   if(s.claims.size()>512)s.claims.removeFirst();
   paid[0]=amount+s.daily.advance(events);
   s.balance=Math.addExact(s.balance,paid[0]);
   return true;
  });
  return success?paid[0]:0;
 }
 boolean reward(String event,int amount){
  if(amount<=0||event==null||event.isBlank()||event.contains(","))return false;
  return payout(event,amount)>0;
 }
 boolean buy(int id,int price){
  if(id<0||id>=Cosmetics.COUNT||price<=0)return false;
  return change(s->{
   if(owns(s,id)||s.balance<price)return false;
   s.balance-=price;s.owned=s.owned.setBit(id);return true;
  });
 }
 boolean bundle(int set,boolean purchase){
  return change(s->{
   if(purchase){
    if(s.balance<Cosmetics.BUNDLE_PRICE)return false;
    for(int id:Cosmetics.SETS[set])if(owns(s,id))return false;
    s.balance-=Cosmetics.BUNDLE_PRICE;
    for(int id:Cosmetics.SETS[set])s.owned=s.owned.setBit(id);
   }else{
    boolean wearing=true;
    for(int id:Cosmetics.SETS[set]){
     if(!owns(s,id))return false;
     wearing&=s.slots[Cosmetics.slot(id)]==id;
    }
    for(int id:Cosmetics.SETS[set])s.slots[Cosmetics.slot(id)]=wearing?-1:id;
   }
   return true;
  });
 }
 boolean equip(int id){
  return change(s->{
   if(!owns(s,id))return false;
   s.slots[Cosmetics.slot(id)]=s.slots[Cosmetics.slot(id)]==id?-1:id;
   return true;
  });
 }
}
