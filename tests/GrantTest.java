package cat.narezany.margyt;
import java.nio.file.*;
import java.util.*;
public class GrantTest {
 public static void main(String[] args) throws Exception {
   List<String> data=Files.readAllLines(Paths.get(args[0]));
   byte[] key=Base64.getDecoder().decode(data.get(0));
   long rev=0;
   for(String line:data.subList(1,3)){
    byte[] sig=Base64.getUrlDecoder().decode(line.substring(line.lastIndexOf('.')+1));
    MoonGrant g=new MoonGrant(line,key,sig);
    if(!g.id.equals(MoonGrant.ref(MoonGrant.id("123456789")))||g.revision<=rev||!g.valid()||g.badges!=(rev==0?5:0)||g.frame!=(rev==0?2:0))throw new Error();
    rev=g.revision;
    try{new MoonGrant(line.replace(".5.2.",".7.1.").replace(".0.0.",".1.2."),key,sig);throw new Error();}
    catch(java.security.SignatureException expected){}
   }
   List<String> times=Files.readAllLines(Paths.get(args[0]+".time"));
   key=Base64.getDecoder().decode(times.get(0));
   for(int i=1;i<times.size();i++){
    String code=times.get(i);
    MoonGrant grant=new MoonGrant(code,key,Base64.getUrlDecoder().decode(code.substring(code.lastIndexOf('.')+1)));
    if(grant.valid()!=(i>1)||grant.permanent()!=(i==4))throw new Error("duration");
   }
   System.out.println("OK: Java + Node Moon ID, issuance and revocation");
 }
}
