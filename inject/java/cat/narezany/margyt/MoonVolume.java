package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.media.AudioManager;
import android.view.*;
import android.widget.FrameLayout;
import java.lang.ref.WeakReference;

/** Media keys only while the host window is focused. No overlay permission. */
final class MoonVolume extends View {
    private static final String KEY="moon.volume.glass";
    private static WeakReference<MoonVolume> last=new WeakReference<>(null);
    private static int held;
    static boolean enabled(Context c){return AccountAppearance.prefs(c).getBoolean(KEY,true);}
    static void enable(Context c,boolean on){
        AccountAppearance.prefs(c).edit().putBoolean(KEY,on).apply();
        if(!on&&last.get()!=null)last.get().remove();
    }
    static boolean key(Activity a,KeyEvent e){
        int code=e.getKeyCode();
        if(code!=KeyEvent.KEYCODE_VOLUME_UP&&code!=KeyEvent.KEYCODE_VOLUME_DOWN)return false;
        int bit=code==KeyEvent.KEYCODE_VOLUME_UP?1:2;
        if(e.getAction()==KeyEvent.ACTION_UP){
            boolean ours=(held&bit)!=0;held&=~bit;return ours;
        }
        if(e.getRepeatCount()==0)held&=~bit;
        if(e.getAction()!=KeyEvent.ACTION_DOWN||!a.hasWindowFocus()||a.isFinishing()||!enabled(a))return false;
        AudioManager audio=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
        if(audio==null||audio.isVolumeFixed()||audio.getMode()!=AudioManager.MODE_NORMAL)return false;
        View root=a.getWindow().getDecorView();
        if(!(root instanceof FrameLayout)||root.getWidth()<1||root.getHeight()<1)return false;
        MoonVolume v=attach(a,(FrameLayout)root);
        try{
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,bit==1?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_LOWER,0);
        }catch(RuntimeException failure){v.remove();return false;}
        held|=bit;
        try{v.refresh(audio);}catch(RuntimeException ignored){v.remove();}
        return true;
    }
    static int position(Context c){
        return Math.max(10,Math.min(90,AccountAppearance.prefs(c).getInt(KEY+".position",28)));
    }
    static int top(int height,int size,int upper,int lower,int percent){
        int target=Math.round(height*(percent/100f))-size/2;
        return Math.max(upper,Math.min(height-lower-size,target));
    }
    static void preview(Activity a,Window window,int percent){
        AccountAppearance.prefs(a).edit().putInt(KEY+".position",percent).apply();
        if(window==null||!(window.getDecorView() instanceof FrameLayout))return;
        FrameLayout root=(FrameLayout)window.getDecorView();
        AudioManager audio=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
        if(root.getHeight()>0&&audio!=null)attach(a,root).refresh(audio);
    }
    private static MoonVolume attach(Activity a,FrameLayout root){
        MoonVolume v=last.get();
        boolean fresh=v==null||v.getParent()!=root;
        if(fresh){
            if(v!=null)v.remove();
            v=new MoonVolume(a);
            last=new WeakReference<>(v);
        }
        WindowInsets insets=root.getRootWindowInsets();
        int upper=insets==null?0:insets.getSystemWindowInsetTop();
        int lower=insets==null?0:insets.getSystemWindowInsetBottom();
        int height=root.getHeight();
        int size=Math.min(Math.round(246*v.dp),Math.max(1,height-upper-lower)*2/3);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.round(74*v.dp),size,Gravity.RIGHT|Gravity.TOP);
        lp.topMargin=top(height,size,upper,lower,position(a))-root.getPaddingTop();
        if(fresh){
            root.addView(v,lp);
            if(Motion.enabled(a)){
                v.setTranslationX(lp.width);v.animate().translationX(0).setDuration(155)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            }
        }else v.setLayoutParams(lp);
        return v;
    }
    final float dp;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path shell=new Path(),speaker=new Path();
    final RectF arc=new RectF();
    private final android.animation.ValueAnimator progress=new android.animation.ValueAnimator();
    private float displayed;
    private final Path water=new Path(),rail=new Path();
    private final PathMeasure measure=new PathMeasure();
    private final float[] tip=new float[2];
    private final android.animation.ValueAnimator waves=android.animation.ValueAnimator.ofFloat(0f,1f);
    private float slope,crest,initialSlope,initialCrest,impulse;
    private int level;
    private String label="";
    private final Runnable expire=()->{
        if(!Motion.enabled(getContext()))remove();
        else animate().translationX(getWidth()).setDuration(180).withEndAction(this::remove).start();
    };
    MoonVolume(Context c){
        super(c);dp=getResources().getDisplayMetrics().density;
        progress.setInterpolator(new android.view.animation.DecelerateInterpolator());
        progress.addUpdateListener(anim->{
            displayed=(Float)anim.getAnimatedValue();
            invalidate();
        });
        waves.setDuration(860);
        waves.setInterpolator(new android.view.animation.LinearInterpolator());
        waves.addUpdateListener(anim->{
            float t=anim.getAnimatedFraction();
            float fade=(1-t)*(1-t);
            double phase=t*4.5*Math.PI;
            slope=fade*(initialSlope*(float)Math.cos(phase)+impulse*(float)Math.sin(phase));
            crest=fade*(initialCrest*(float)Math.cos(phase*1.6)+.48f*impulse*(float)Math.sin(phase*1.6));
            invalidate();
        });
        setClickable(true);setFocusable(false);setElevation(16*dp);
    }
    private void refresh(AudioManager a){
        int max=a.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int min=android.os.Build.VERSION.SDK_INT>=28?a.getStreamMinVolume(AudioManager.STREAM_MUSIC):0;
        level=Math.max(0,Math.min(100,Math.round(100f*(a.getStreamVolume(AudioManager.STREAM_MUSIC)-min)/Math.max(1,max-min))));
        if(label.isEmpty()||!label.equals(String.valueOf(level))){
            progress.cancel();
            waves.cancel();
            if(Motion.enabled(getContext())){
                float delta=level-displayed;
                initialSlope=slope;
                initialCrest=crest;
                impulse=Math.copySign(Math.min(5.5f,2.4f+Math.abs(delta)*.23f),delta);
                if(delta!=0)waves.start();
                else slope=crest=0;
                progress.setFloatValues(displayed,level);
                progress.setDuration(dragging?70:label.isEmpty()?320:190);
                progress.start();
            }else {displayed=level;slope=crest=0;}
            label=String.valueOf(level);setContentDescription(MoonLang.ui("Громкость ")+label+"%");
        }
        if(getWidth()>0&&getTranslationX()>0)animate().translationX(0).setDuration(90).withEndAction(null).start();
        removeCallbacks(expire);if(!dragging)postDelayed(expire,1350);invalidate();
    }
    private void remove(){
        removeCallbacks(expire);animate().cancel();
        if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);
    }
    protected void onDetachedFromWindow(){removeCallbacks(expire);progress.cancel();waves.cancel();super.onDetachedFromWindow();}
    private boolean dragging;
    @Override public boolean onTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            dragging=true;
            animate().cancel();setTranslationX(0);
            removeCallbacks(expire);
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if(!dragging)return false;
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
            try{
                AudioManager audio=(AudioManager)getContext().getSystemService(Context.AUDIO_SERVICE);
                int stream=AudioManager.STREAM_MUSIC;
                int min=android.os.Build.VERSION.SDK_INT>=28?audio.getStreamMinVolume(stream):0;
                int max=audio.getStreamMaxVolume(stream);
                float fraction=Math.max(0,Math.min(1,(getHeight()-8*dp-event.getY())/Math.max(1,getHeight()-16*dp)));
                int wanted=min+Math.round(fraction*(max-min));
                if(audio.getStreamVolume(stream)!=wanted)audio.setStreamVolume(stream,wanted,0);
                refresh(audio);
            }catch(RuntimeException ignored){}
        }
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            dragging=false;
            if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
            postDelayed(expire,1500);
        }
        return true;
    }
    protected void onSizeChanged(int w,int h,int ow,int oh){
        float x=5*dp, k=h*.23f;
        shell.reset();shell.moveTo(w,0);shell.cubicTo(w,k*.34f,x,k*.25f,x,k*1.35f);
        shell.lineTo(x,h-k*1.35f);shell.cubicTo(x,h-k*.25f,w,h-k*.34f,w,h);shell.lineTo(w+12*dp,h);shell.lineTo(w+12*dp,0);shell.close();
        // Open path with room for a full round cap at both ends.
        float inset=3*dp,side=w-inset,inner=x+2*dp;
        rail.rewind();rail.moveTo(side,h-inset);
        rail.cubicTo(side,h-k*.34f,inner,h-k*.25f,inner,h-k*1.35f);
        rail.lineTo(inner,k*1.35f);
        rail.cubicTo(inner,k*.25f,side,k*.34f,side,inset);
        measure.setPath(rail,false);
        speaker.reset();speaker.moveTo(-9,-4);speaker.lineTo(-5,-4);speaker.lineTo(1,-9);
        speaker.lineTo(1,9);speaker.lineTo(-5,4);speaker.lineTo(-9,4);speaker.close();
    }
    private LiveGlass backdrop;
    private boolean plain;
    private boolean glass(Canvas c,float w,float h){
        if(plain||android.os.Build.VERSION.SDK_INT<31||!c.isHardwareAccelerated()||
                GlassBackdrop.capturing||!LiveGlass.available())return false;
        try{
            if(backdrop==null)backdrop=new LiveGlass(true);
            return backdrop.draw(c,this,0,0,w,h,0,0,0xff14151a,true);
        }catch(RuntimeException|LinkageError failure){
            plain=true;backdrop=null;Diary.note("Volume glass: "+failure.getClass().getSimpleName());return false;
        }
    }
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),mid=h*.5f;
        int save=c.save();c.clipPath(shell);
        paint.setStyle(Paint.Style.FILL);paint.setColor(glass(c,w,h)?0x38000000:0x60000000);c.drawPath(shell,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp);paint.setColor(0x52ffffff);c.drawPath(shell,paint);
        c.restoreToCount(save);
        if(displayed>0){
            float length=measure.getLength();
            float strength=Math.max(0,Math.min(1,Math.min(displayed,100-displayed)/5f));
            float end=Math.max(0,Math.min(length,length*displayed*.01f+dp*strength*(slope+.4f*crest)));
            water.rewind();
            paint.setStrokeWidth(4*dp);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);paint.setColor(Color.WHITE);
            if(measure.getSegment(0,end,water,true))c.drawPath(water,paint);
            if(measure.getPosTan(end,tip,null)){
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(tip[0],tip[1],dp*(2+.1f*Math.min(5,Math.abs(slope))*strength),paint);
            }
        }
        c.save();c.translate(w*.57f,mid-3*dp);c.scale(dp,dp);
        paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(21);paint.setTypeface(Typeface.DEFAULT_BOLD);c.drawText(label,0,0,paint);
        c.translate(0,22);c.drawPath(speaker,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.7f);paint.setStrokeCap(Paint.Cap.ROUND);
        if(level==0){c.drawLine(5,-3,11,3,paint);c.drawLine(5,3,11,-3,paint);}
        else for(int i=0;i<(level>50?2:1);i++){
            float r=6+4*i;arc.set(-r,-r,r,r);c.drawArc(arc,-43,86,false,paint);
        }
        c.restore();
    }
}
