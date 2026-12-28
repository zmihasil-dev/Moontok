package cat.narezany.margyt;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class MoonProfile {
    static final int HEADER=0, AVATAR=1, NUMBER=2;
    private static final int TAG=0x7e0c0752;
    private static final String[] KEYS={"accent","tint","radius","stroke","avatar","ring","style","number","bold","colour","spacing"};
    static final int[] DEFAULT={0xff5eb9a3,0,20,0,100,0,0,100,0,0,0};
    private static int[] current;
    private static final Set<View> tracked=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
    static int[] settings(Context c){
        if(current==null){
            SharedPreferences p=AccountAppearance.prefs(c);
            current=DEFAULT.clone();
            for(int i=0;i<KEYS.length;i++)current[i]=p.getInt("moon.profile."+KEYS[i],DEFAULT[i]);
            current[10]=ProfileLayout.mode();
        }
        return current;
    }
    static void save(Context c,int[] values){
        SharedPreferences.Editor e=AccountAppearance.prefs(c).edit();
        for(int i=0;i<KEYS.length;i++)e.putInt("moon.profile."+KEYS[i],values[i]);
        e.apply();
        current=values.clone();
        ProfileLayout.setMode(values[10]);
        for(View v:new ArrayList<>(tracked)){
            if(v!=null&&v.getTag(TAG) instanceof Original){
                Original before=(Original)v.getTag(TAG);
                apply(v,before);
            }
        }
    }
    private static final class Original{
        final int role;
        final float sx,sy;
        final android.content.res.ColorStateList colours;
        final Typeface face;
        int[] last;
        Drawable overlay;
        int width,height;
        Original(View v,int type){
            role=type;sx=v.getScaleX();sy=v.getScaleY();
            TextView t=v instanceof TextView?(TextView)v:null;
            colours=t==null?null:t.getTextColors();
            face=t==null?null:t.getTypeface();
        }
    }
    static void bind(View v,int role){
        if(v==null)return;
        Original before=(Original)v.getTag(TAG);
        if(before==null){
            before=new Original(v,role);v.setTag(TAG,before);tracked.add(v);
            Original state=before;
            v.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->apply(view,state));
        }
        apply(v,before);
    }
    static GradientDrawable surface(int[] p,int role,float dp){
        GradientDrawable g=new GradientDrawable();
        int rgb=p[0]&0xffffff;
        if(role==AVATAR){
            g.setShape(GradientDrawable.OVAL);g.setColor(Color.TRANSPARENT);
            int px=Math.round(p[5]*dp);
            if(p[6]==1)g.setStroke(px,p[0],5*dp,3*dp);
            else g.setStroke(px,p[0]);
        }else{
            g.setCornerRadius(dp*p[2]);g.setColor(rgb|(p[1]*255/100<<24));
            if(p[3]>0)g.setStroke(Math.round(dp*p[3]),rgb|0x99000000);
        }
        return g;
    }
    private static void apply(View v,Original state){
        int[] p=settings(v.getContext());
        int w=v.getWidth(),h=v.getHeight();
        if(state.last==p&&w==state.width&&h==state.height)return;
        int[] last=state.last;
        state.last=p;state.width=w;state.height=h;
        int role=state.role;
        if(role==NUMBER||role==AVATAR){
            int i=role==NUMBER?7:4;
            if(p[i]!=100||last!=null&&last[i]!=100){
                v.setScaleX(state.sx*p[i]/100f);v.setScaleY(state.sy*p[i]/100f);
            }
        }
        if(role==NUMBER){
            if(v instanceof TextView){
                TextView text=(TextView)v;
                if(p[8]!=0)text.setTypeface(state.face,Typeface.BOLD);
                else if(last!=null&&last[8]!=0)text.setTypeface(state.face);
                if(p[9]!=0)text.setTextColor(p[0]);
                else if(last!=null&&last[9]!=0)text.setTextColor(state.colours);
            }
            return;
        }
        if(state.overlay!=null){v.getOverlay().remove(state.overlay);state.overlay=null;}
        if(w<=0||h<=0||(role==HEADER?p[1]==0&&p[3]==0:p[5]==0))return;
        float dp=v.getResources().getDisplayMetrics().density;
        GradientDrawable g=surface(p,role,dp);
        if(role==HEADER)g.setBounds(0,0,w,h);
        else{
            int size=Math.min(w,h);
            g.setBounds((w-size)/2,(h-size)/2,(w+size)/2,(h+size)/2);
        }
        v.getOverlay().add(g);state.overlay=g;
    }
}
