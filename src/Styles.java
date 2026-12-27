package snowrain.ui;

import static snowrain.ui.Prefs.theme;

final class Styles {
 static final String[] names={"Orchid","Glacier","Iris","Mint","Christmas","Midnight",
  "Peach","Sakura","Ember","Cobalt","Honey","Graphite",
  "Lagoon","Moss","Amethyst","Rosewood","Arctic","Bubblegum",
  "Espresso","Vapor","Lime","Coral","Carbon","Aurora","Custom"};
 static final int CUSTOM=names.length-1;
 static final Hd.Theme[] presets=new Hd.Theme[CUSTOM];
 static {
  int[] base={0x171121,0x0b1925,0x13182c,0x0b1c19,0x091f1c,0x0b1020,
    0x251919,0x211522,0x211412,0x0b1429,0x201c15,0x161719,
    0x061d25,0x121e17,0x180f29,0x240e1a,0x142230,0x1e0e25,
    0x201714,0x14102a,0x131b10,0x20141b,0x08090c,0x0a1823};
  int[] accents={0xda99ff,0x60dcff,0xaaaaff,0x59e8b3,0xffd37d,0x93aaff,
    0xffb987,0xffaaca,0xff8054,0x68a3ff,0xffcf53,0xe3e6ee,
    0x41ebed,0xa7d287,0xbf86ff,0xff7796,0xc3eeff,0xff6cd6,
    0xe7bc91,0x8be4ff,0xbbfa55,0xff9187,0xf5f6ff,0x53efc7};
  for(int i=0;i<CUSTOM;i++){
   int a=accents[i]|0xff000000,b=base[i]|0xff000000;
   presets[i]=make(b,mix(b,0xff000000,.22),i==4?0xff69182d:mix(b,i==19?0xffaa52ff:a,.08),a);
  }
 }
 static int mix(int a,int b,double t){
  int result=0xff000000;
  for(int i=0;i<=16;i+=8)result|=(int)Math.round(((a>>>i)&255)*(1-t)+((b>>>i)&255)*t)<<i;
  return result;
 }
 static boolean light(int c){return .299*(c>>16&255)+.587*(c>>8&255)+.114*(c&255)>144;}
 static int ink(int c){return light(c)?0xff0a1020:0xfff5f7ff;}
 static int visible(int c,int bg){
  int d=Math.abs(299*((c>>16&255)-(bg>>16&255))+587*((c>>8&255)-(bg>>8&255))+114*((c&255)-(bg&255)));
  return d<90000?mix(c,ink(bg),.70):c;
 }
 static Hd.Theme make(int page,int side,int bar,int color){
  int text=ink(page),a=visible(color,page);
  return new Hd.Theme(page,side,bar,mix(page,text,.17),a,ink(a),text,mix(page,text,.68),mix(page,a,.15));
 }
 static Hd.Theme current(){
  return theme==CUSTOM?make(Palette.PAGE.rgb,Palette.SIDE.rgb,Palette.BAR.rgb,Palette.ACCENT.rgb):presets[theme];
 }
 static void rows(Menu m){
  m.add(3,"Theme","Pick a palette. Custom colors are kept when switching presets.",names[theme],()->Prefs.theme=(theme+1)%names.length);
  m.add(3,"Christmas","Pine, cranberry and warm gold",theme==4,()->Prefs.theme=theme==4?0:4);
  m.add(3,"Custom colors","Copy the current palette into Custom, then tune the colors below.","Copy & edit",()->{
   var t=current();Palette.ACCENT.rgb=t.accent();Palette.PAGE.rgb=t.page();Palette.SIDE.rgb=t.side();Palette.BAR.rgb=t.bar();Prefs.theme=CUSTOM;
  });
  for(var c:new Palette[]{Palette.ACCENT,Palette.PAGE,Palette.SIDE,Palette.BAR})
   m.add(3,c.label+" color","Use the wheel or paste a hex code. Contrast adjusts automatically.",c.hex(),()->{Prefs.theme=CUSTOM;c.open(m);});
 }
}
