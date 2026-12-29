package cat.narezany.margyt;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.lang.ref.WeakReference;

/** Observe completed taps without replacing the feed's click or long-press handlers. */
final class MoonBurst extends View {
    static final String[] NAMES={"Без эффекта","Конфетти","Брызги","Искры","Волна"};
    private static final int[] DEFAULTS={0xffff496b,0xff85e9d8,0xffffc633,0xff89bdff};
    private static final int[] modes=new int[4], colours=new int[4];
    private static boolean ready,enabled;
    private static WeakReference<View> candidate;
    private static float downX,downY;
    private static int slop;
    private static void read(Context c){
        if(ready)return;
        SharedPreferences p=AccountAppearance.prefs(c);
        enabled=false;
        for(int i=0;i<4;i++){
            int m=p.getInt(MoonShapes.key(i)+".fx",0);
            modes[i]=m>=0&&m<NAMES.length?m:0;
            colours[i]=p.getInt(MoonShapes.key(i)+".ink",DEFAULTS[i]);
            enabled|=modes[i]!=0;
        }
        ready=true;
    }
    static int mode(Context c,int i){read(c);return modes[i];}
    static int ink(Context c,int i){read(c);return colours[i];}
    static void reset(Context c,int i){set(c,i,0,DEFAULTS[i]);}
    static void set(Context c,int i,int mode,int colour){
        AccountAppearance.prefs(c).edit().putInt(MoonShapes.key(i)+".fx",mode)
            .putInt(MoonShapes.key(i)+".ink",colour|0xff000000).apply();
        ready=false;read(c);
    }
    static void touch(Activity a,MotionEvent e){
        read(a);
        if(!enabled)return;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            candidate=null;
            downX=e.getRawX();downY=e.getRawY();
            View decor=a.getWindow().getDecorView();
            Rect r=new Rect();
            int[] pos=new int[2];decor.getLocationOnScreen(pos);
            for(View v:FeedRail.views()){
                if(v==null||v.getRootView()!=decor||!v.isShown()||!v.isEnabled()||v.getAlpha()<.1f)continue;
                int kind=FeedRail.kind(v);
                if(kind<0||modes[kind]==0||!v.getGlobalVisibleRect(r))continue;
                if(r.contains((int)downX-pos[0],(int)downY-pos[1])){
                    slop=ViewConfiguration.get(a).getScaledTouchSlop();
                    candidate=new WeakReference<>(v);break;
                }
            }
        }else if(candidate!=null){
            View v=candidate.get();
            if(v==null||action==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1||
               Math.hypot(e.getRawX()-downX,e.getRawY()-downY)>slop||
               e.getEventTime()-e.getDownTime()>=ViewConfiguration.getLongPressTimeout()){
                candidate=null;return;
            }
            if(action==MotionEvent.ACTION_UP){
                candidate=null;
                int k=FeedRail.kind(v);
                if(k>=0&&v.isAttachedToWindow()&&v.isShown())show(v,k);
            }
        }
    }
    static void show(View anchor,int k){
        read(anchor.getContext());
        if(!anchor.isAttachedToWindow()||modes[k]==0||!(anchor.getRootView() instanceof ViewGroup))return;
        if(android.os.Build.VERSION.SDK_INT>=26&&!android.animation.ValueAnimator.areAnimatorsEnabled())return;
        ViewGroup root=(ViewGroup)anchor.getRootView();
        int[] p=new int[2],r=new int[2];anchor.getLocationOnScreen(p);root.getLocationOnScreen(r);
        float x=p[0]-r[0]+anchor.getWidth()/2f,y=p[1]-r[1]+Math.min(anchor.getWidth(),anchor.getHeight())/2f;
        MoonBurst b=new MoonBurst(root,x,y,modes[k],colours[k]);
        b.layout(0,0,root.getWidth(),root.getHeight());
        root.getOverlay().add(b);
        root.postDelayed(()->root.getOverlay().remove(b),710);
    }
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float cx,cy,dp,phase;
    private final long start=SystemClock.uptimeMillis();
    private final int type;
    private MoonBurst(View root,float x,float y,int kind,int colour){
        super(root.getContext());
        dp=getResources().getDisplayMetrics().density;
        cx=x;cy=y;type=kind;phase=(float)Math.random()*6.28f;
        pen.setColor(colour);pen.setStrokeCap(Paint.Cap.ROUND);
    }
    protected void onDraw(Canvas c){
        float t=Math.min(1,(SystemClock.uptimeMillis()-start)/670f),u=1-(1-t)*(1-t);
        if(t>=1)return;
        pen.setAlpha((int)(255*Math.min(1,2*(1-t))));
        c.translate(cx,cy);c.scale(dp,dp);
        if(type==4){
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3*(1-t)+.4f);
            c.drawCircle(0,0,12+46*u,pen);
            if(t>.12f)c.drawCircle(0,0,8+38*u,pen);
        }else for(int i=0;i<20;i++){
            double angle=phase+i*2.39996;
            float radius=10+u*(34+i*17%43);
            float x=radius*(float)Math.cos(angle),y=radius*(float)Math.sin(angle);
            if(type!=3)y+=52*t*t-26*t;
            c.save();c.translate(x,y);
            if(type==1){
                c.rotate(i*47+t*(i%2==0?410:-360));
                c.drawRoundRect(-1.6f,-3.6f,1.6f,3.6f,.7f,.7f,pen);
            }else if(type==2)c.drawCircle(0,0,(1.8f+i%3)*(1-t*.7f),pen);
            else{
                c.rotate(45*t);pen.setStrokeWidth(1.7f);
                float s=(2+i%4)*(1-t);
                c.drawLine(-s,0,s,0,pen);c.drawLine(0,-s,0,s,pen);
            }
            c.restore();
        }
        postInvalidateOnAnimation();
    }
}
