package cat.narezany.margyt;
import java.util.Arrays;
class MoonTests {
 public static void main(String[] args) {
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
  System.out.println("Badge positions, hiding and revoked badges OK");
  System.out.println("7 palette round trips, 14 contrast checks, 4 invalid inputs OK");
 }
}
