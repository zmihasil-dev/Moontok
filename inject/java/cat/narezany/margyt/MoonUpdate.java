package cat.narezany.margyt;

final class MoonUpdate {
    private MoonUpdate(){}
    static boolean valid(String tag){return tag!=null&&tag.matches("v[0-9]{1,6}[.][0-9]{1,6}[.][0-9]{1,6}");}
    static String url(String tag){
        if(!valid(tag))throw new IllegalArgumentException();
        return "https://github.com/zmihasil-dev/Moontok/releases/download/"+tag+"/Moontok-"+tag.substring(1)+".apk";
    }
    static boolean newer(String tag,String installed){
        if(!valid(tag)||!valid("v"+installed))return false;
        String[] a=tag.substring(1).split("[.]"),b=installed.split("[.]");
        for(int i=0;i<3;i++){
            int diff=Integer.parseInt(a[i])-Integer.parseInt(b[i]);
            if(diff!=0)return diff>0;
        }
        return false;
    }
}
