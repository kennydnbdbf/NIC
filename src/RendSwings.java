package snowrain.ui;

import java.util.*;

final class RendSwings {
 private final Set<UUID> announced=new HashSet<>();
 void reset(){announced.clear();}
 boolean first(UUID id,String weapon,double at,long landed){
  return landed>0&&at>=landed&&RendTracker.pulls(weapon)&&announced.add(id);
 }
 static String message(String name,double ms,String helmet){
  return String.format(Locale.ROOT,"%s swung at %.2fs wearing %s",name,ms/1000d,helmet);
 }
}
