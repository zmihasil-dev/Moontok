package cat.narezany.margyt;
import java.util.Arrays;
class MoonTests {
 public static void main(String[] args) throws Exception {
  // Narrow name wrapper under the centered avatar, as on a 1280 px display.
  float wrapper=MoonRow.offset(613,0,452,0,1226);
  float inside=MoonRow.offset(613-wrapper,0,446,0,452);
  if(wrapper!=387||inside!=3||inside+446>452)throw new Error("nickname clipped");
  for(int width:new int[]{280,320,360,412,640,1226}){
   for(int w=1;w<=width-24;w++){
    for(int x:new int[]{0,12,width-w}){
     float dx=MoonRow.offset(width*.5f,x,x+w,12,width-12);
     if(x+dx<12||x+dx+w>width-12||Math.abs(x+dx+w*.5f-width*.5f)>.01f)
       throw new Error("row outside parent");
    }
   }
  }
  if(MoonRow.offset(100,0,400,0,300)!=0)throw new Error("oversize moved");
  System.out.println("Nested profile name, inline badges and row bounds OK");
  String name=MoonFileName.media("7710279225101552914","","mp4");
  if(!name.equals("moontok_7710279225101552914.mp4") ||
     !MoonFileName.media("../","","mp4").matches("moontok_[0-9]+[.]mp4") ||
     !MoonFileName.media("99","_3","jpg").equals("moontok_99_3.jpg"))throw new Error("media name");
  java.io.File dir=java.nio.file.Files.createTempDirectory("moonfile").toFile();
  dir.deleteOnExit();
  java.io.File first=MoonFileName.reserve(dir,name), second=MoonFileName.reserve(dir,name);
  first.deleteOnExit();second.deleteOnExit();
  if(!first.getName().equals(name)||!second.getName().equals("moontok_7710279225101552914_2.mp4"))throw new Error("duplicate");
  System.out.println("Download ID, fallback, photo index and duplicate OK");
  String link="https://iili.io/A4Bk9r2.jpg";
  String file=MoonLink.file(link);
  String tag=MoonLink.code(file);
  if(!MoonLink.address(file).equals(link)||!file.equals(MoonLink.read("Ирбис "+tag+" ☾")))throw new Error("link");
  for(String bad:new String[]{"http://iili.io/A4Bk9r2.jpg",link+"?a=b",link+"/more",link+".exe","https://iili.io@other.org/file.png","https://iili.io/../file.png","https://iili.io/e.svg"})
      if(!MoonLink.file(bad).isEmpty())throw new Error("unexpected URL");
  for(String bad:new String[]{tag+tag,"[mt:../../abc.jpg]","[mt:short.gif]","",null})
      if(!MoonLink.read(bad).isEmpty())throw new Error("unexpected marker");
  System.out.println("Wallpaper URLs and bio markers OK");
  for(int interval:new int[]{8,16,33}){
   GlassSpring spring=new GlassSpring();
   long t=1000;
   spring.sample(t,false,false);
   for(int step=0;step<150;step++){
    float width=spring.sample(t+=interval,step<17,true);
    if(!Float.isFinite(width)||width<-.09f||width>1.09f)throw new Error("unstable spring");
   }
   if(spring.moving(false)||spring.sample(t,true,false)!=1f||spring.moving(true))throw new Error("spring rest");
  }
  System.out.println("Glass spring: 30/60/120 Hz, reversal and no motion OK");
  for(int n=3;n<=9;n++) {
   int[] a=new int[6];
   for(int i=0;i<5;i++) a[i]=MoonPalette.color(n,i);
   a[5]=0xff000000;
   if(!Arrays.equals(a,MoonCode.decode(MoonCode.encode(a)))) throw new Error();
   if(MoonCode.contrast(a[1],a[3])<4.5||MoonCode.contrast(a[2],a[4])<4.5) throw new Error();
  }
  for(String s:new String[]{"","MOON1-333333","MOON1-ABCDEF-123456-000000-00FF00-FF00FF-99999G","https://example.com"})
   if(MoonCode.decode(s)!=null)throw new Error();
  java.util.List<String> granted=Arrays.asList("star","crown","shield");
  java.util.List<String> base=Arrays.asList("first","second");
  java.util.Map<String,Integer> layout=new java.util.HashMap<>();
  layout.put("star",2);layout.put("crown",107);layout.put("shield",0);
  if(!MoonOrder.merge(granted,base,layout,x->x).equals(Arrays.asList("first","star","second","crown")))throw new Error("placement");
  if(!MoonOrder.merge(Arrays.asList("shield"),base,layout,x->x).equals(base))throw new Error("revoked");
  if(MoonWidth.lens(60,1,100)!=40 || MoonWidth.lens(60,1,190)!=76 || MoonWidth.lens(60,1,65)!=26 ||
      MoonWidth.centre(30,75,400)!=75 || MoonWidth.centre(390,75,400)!=325)throw new Error("lens");
  if(MoonWidth.side(400,1,5,80)!=40 || MoonWidth.side(400,1,5,100)!=0
      || MoonWidth.side(300,1,5,60)!=26) throw new Error("width");
  layout.clear();layout.put("base:first",2);layout.put("star",1);layout.put("base:second",0);
  if(!MoonOrder.merge(Arrays.asList("base:first","base:second","star"),java.util.Collections.<String>emptyList(),layout,x->x)
      .equals(Arrays.asList("star","base:first"))) throw new Error("mixed");
  System.out.println("Badge positions, hiding and revoked badges OK");
  System.out.println("7 palette round trips, 14 contrast checks, 4 invalid inputs OK");
 }
}
