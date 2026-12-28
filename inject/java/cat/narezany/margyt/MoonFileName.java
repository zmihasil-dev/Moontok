package cat.narezany.margyt;

import java.io.File;
import java.io.IOException;

final class MoonFileName {
    static String media(String aid,String suffix,String extension){
        String id=aid!=null&&aid.matches("[0-9]+")?aid:Long.toString(System.currentTimeMillis());
        return "moontok_"+id+suffix+"."+extension;
    }
    static File reserve(File dir,String name)throws IOException{
        int dot=name.lastIndexOf('.');
        File target=new File(dir,name);
        for(int i=2;!target.createNewFile();i++){
            if(i>10000)throw new IOException("Too many duplicates");
            target=new File(dir,name.substring(0,dot)+"_"+i+name.substring(dot));
        }
        return target;
    }
}
