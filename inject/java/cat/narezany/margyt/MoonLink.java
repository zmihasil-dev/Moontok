package cat.narezany.margyt;

import java.util.regex.*;

final class MoonLink {
    private static final String FILE="([A-Za-z0-9]{4,24}\\.(?:jpg|jpeg|png|webp))";
    private static final Pattern DIRECT=Pattern.compile("https://iili\\.io/"+FILE);
    private static final Pattern TAG=Pattern.compile("\\[mt:"+FILE+"\\]");
    static String file(String link) {
        Matcher match=DIRECT.matcher(link.trim());
        return match.matches()?match.group(1):"";
    }
    static String read(String bio) {
        if(bio==null||bio.length()>2048)return "";
        Matcher m=TAG.matcher(bio);
        if(!m.find())return "";
        String file=m.group(1);
        return m.find()?"":file;
    }
    static String code(String file){return "[mt:"+file+"]";}
    static String address(String file){
        String address="https://iili.io/"+file;
        if(file.isEmpty()||!file.equals(file(address)))throw new IllegalArgumentException();
        return address;
    }
}
