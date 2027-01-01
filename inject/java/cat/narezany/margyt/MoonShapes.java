package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Path;


/** Paths use the same 24 unit coordinate space as Md3.Glyph. */
final class MoonShapes {
    static final String[] BUTTONS={MoonLang.ui("Лайк"),MoonLang.ui("Комментарии"),MoonLang.ui("Сохранить"),MoonLang.ui("Поделиться")};
    static final String[] NAMES={MoonLang.ui("По умолчанию"),MoonLang.ui("Сердце"),MoonLang.ui("Облачко"),MoonLang.ui("Закладка"),MoonLang.ui("Звезда"),MoonLang.ui("Луна"),MoonLang.ui("Молния"),MoonLang.ui("Ромб"),MoonLang.ui("Цветок"),MoonLang.ui("Корона"),MoonLang.ui("Своя форма")};
    static final int CUSTOM=NAMES.length-1, SIZE=32;
    private static volatile Path[] active;
    static String key(int i){return "moon.button."+i;}
    static int choice(SharedPreferences prefs,int i){
        int value=prefs.getInt(key(i),0);
        return value>=0&&value<=CUSTOM?value:0;
    }
    static String drawing(SharedPreferences prefs,int i){
        String data=prefs.getString(key(i)+".art","");
        return data.length()==SIZE*SIZE && data.matches("[01]+")?data:"";
    }
    static void apply(SharedPreferences prefs,int[] chosen,String[] art){
        SharedPreferences.Editor editor=prefs.edit();
        for(int i=0;i<BUTTONS.length;i++){
            editor.putInt(key(i),chosen[i]);
            editor.putString(key(i)+".art",art[i]);
        }
        editor.apply();
        active=null;
        FeedRail.reloadSettings();
    }
    private static Path[] read(){
        Path[] known=active;
        if(known!=null)return known;
        Context c=Margy.context();
        if(c==null)return null;
        SharedPreferences prefs=AccountAppearance.prefs(c);
        Path[] next=new Path[BUTTONS.length];
        for(int i=0;i<BUTTONS.length;i++){
            int id=choice(prefs,i);
            if(id!=0)next[i]=make(id,drawing(prefs,i));
        }
        active=next;
        return next;
    }
    static Path forButton(int i){
        if(i<0||i>=BUTTONS.length)return null;
        Path[] paths=read();
        return paths==null?null:paths[i];
    }
    static boolean any(){
        Path[] paths=read();
        if(paths!=null)for(Path p:paths)if(p!=null)return true;
        return MoonIcons.any();
    }
    static Path make(int id,String data){
        if(id>=1&&id<=3)return Md3.glyph(id-1);
        Path p=new Path();
        switch(id){
            case 4:
                for(int i=0;i<10;i++){
                    double a=i*Math.PI/5-Math.PI/2;
                    float r=i%2==0?10.4f:5.3f;
                    float x=12+r*(float)Math.cos(a),y=12+r*(float)Math.sin(a);
                    if(i==0)p.moveTo(x,y);else p.lineTo(x,y);
                }
                p.close();break;
            case 5:
                p.addCircle(12,12,10,Path.Direction.CW);
                Path cut=new Path();
                cut.addCircle(16,8,8.5f,Path.Direction.CW);
                p.op(cut,Path.Op.DIFFERENCE);break;
            case 6:
                polygon(p,14,2,4,14,11,14,9,22,20,9,13,9);break;
            case 7:
                polygon(p,2,9,7,3,17,3,22,9,12,22);break;
            case 8:
                for(int i=0;i<6;i++){
                    double a=i*Math.PI/3;
                    p.addCircle(12+6*(float)Math.cos(a),12+6*(float)Math.sin(a),4.3f,Path.Direction.CW);
                }
                p.addCircle(12,12,5,Path.Direction.CW);break;
            case 9:
                polygon(p,2,6,8,11,12,3,16,11,22,6,20,20,4,20);break;
            case 10:
                if(data.length()!=SIZE*SIZE)return null;
                float step=20f/SIZE;
                for(int y=0;y<SIZE;y++){
                    for(int x=0;x<SIZE;){
                        if(data.charAt(y*SIZE+x)!='1'){x++;continue;}
                        int start=x;
                        while(x<SIZE&&data.charAt(y*SIZE+x)=='1')x++;
                        p.addRect(2+start*step,2+y*step,2+x*step,2+(y+1)*step,Path.Direction.CW);
                    }
                }
                if(p.isEmpty())return null;
                break;
            default:return null;
        }
        return p;
    }
    private static void polygon(Path p,float... points){
        p.moveTo(points[0],points[1]);
        for(int n=2;n<points.length;n+=2)p.lineTo(points[n],points[n+1]);
        p.close();
    }
}
