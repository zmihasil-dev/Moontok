package cat.narezany.margyt;

import android.content.Context;

final class GlassTint {
    private static final String KEY="glass_tint";
    private static final int DEFAULT=50;
    private static volatile int cached=-1;

    private static int clamp(int value){
        return Math.max(0,Math.min(100,value));
    }

    static int get(){
        int value=cached;
        if(value>=0)return value;
        Context context=Margy.context();
        if(context==null)return DEFAULT;
        value=clamp(context.getSharedPreferences(Margy.PREFS,0).getInt(KEY,DEFAULT));
        cached=value;
        return value;
    }

    static void reload(){cached=-1;}

    static void set(Context context,int value){
        int next=clamp(value);
        if(next==cached)return;
        cached=next;
        context.getSharedPreferences(Margy.PREFS,0).edit().putInt(KEY,next).apply();
    }

    static float amount(int level){
        return clamp(level)*.01f;
    }

    static float blur(int level){
        float t=amount(level);
        float over=Math.max(0f,t-.5f);
        return .5f+5.4f*Math.min(t,.5f)+51.2f*over*over;
    }

    static float keep(float t){
        return 1f-.68f*t;
    }

    static float saturation(float t){
        return (1f+.25f*(1f-t))*(1f-.4f*t);
    }

    static int fallback(boolean dark,int level){
        int shade=Math.round(110-92*amount(level));
        if(!dark)shade=255-shade;
        return 0x56000000|shade*0x010101;
    }

    static float[] matrix(int level,boolean dark){
        float t=amount(level);
        float keep=keep(t),sat=saturation(t);
        float delta=keep-sat;
        float r=.2126f*delta,g=.7152f*delta,b=.0722f*delta;
        float offset=255f*(dark?.13f:.93f)*(1f-keep);
        return new float[]{
            sat+r,g,b,0,offset,
            r,sat+g,b,0,offset,
            r,g,sat+b,0,offset,
            0,0,0,1,0
        };
    }
}
