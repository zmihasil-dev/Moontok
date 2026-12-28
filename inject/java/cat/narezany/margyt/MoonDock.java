package cat.narezany.margyt;

import android.app.*;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Three header arrangements, shared by the gesture and the studio selector. */
final class MoonDock {
    private static final String KEY="moon.avatar.dock";
    private static final int STATE=0x7e0c0756;
    private static final String[] choices={"Слева","По центру","Справа","Как в настройках профиля"};
    private static int selected=-2;
    private static int read(Context c){
        if(selected==-2)selected=AccountAppearance.prefs(c).getInt(KEY,-1);
        return selected;
    }
    static int mode(View v){return read(v.getContext());}
    static String description(Context c){
        int n=read(c);
        return (n<0?"Авто":choices[n])+" · удерживай аватар в профиле";
    }
    static void menu(Activity a,Runnable refresh){
        new AlertDialog.Builder(a).setTitle("Положение аватара")
            .setSingleChoiceItems(choices,read(a)<0?3:selected,(d,i)->{
                set(a,i==3?-1:i);d.dismiss();refresh.run();
            }).setNegativeButton("Отмена",null).show();
    }
    private static void set(Context c,int next){
        selected=next;
        AccountAppearance.prefs(c).edit().putInt(KEY,next).apply();
        MoonArrange.dockChanged(c);
    }
    private static final class Original{
        final int orientation,gravity,index,height;
        final LinearLayout.LayoutParams portrait,details;
        View other,avatar;
        final MoonHeader alignment=new MoonHeader();
        final View.OnLayoutChangeListener listener;
        int scale;
        int current=-1;
        Original(LinearLayout h,View v){
            avatar=v;
            listener=(view,l,t,r,b,ol,ot,or,ob)->{
                if(current>=0&&avatar.getParent()==h&&other.getParent()==h)
                    alignment.align(h,avatar,other,current);
            };
            h.addOnLayoutChangeListener(listener);
            orientation=h.getOrientation();gravity=h.getGravity();index=h.indexOfChild(v);
            height=h.getLayoutParams().height;
            other=h.getChildAt(1-index);
            portrait=(LinearLayout.LayoutParams)v.getLayoutParams();
            details=(LinearLayout.LayoutParams)other.getLayoutParams();
        }
    }
    static boolean layout(LinearLayout h,View v){
        int n=mode(h);
        Original o=(Original)h.getTag(STATE);
        if(h.getChildCount()!=2||v.getParent()!=h||h.getLayoutParams()==null)return false;
        if(o!=null&&(o.other.getParent()!=h||o.avatar!=v)){
            h.removeOnLayoutChangeListener(o.listener);o.alignment.reset();
            h.setTag(STATE,null);o=null;
        }
        if(o==null){
            if(n<0)return false;
            o=new Original(h,v);h.setTag(STATE,o);
        }
        int percent=MoonProfile.settings(h.getContext())[4];
        if(o.current==n&&o.scale==percent)return n>=0;
        o.scale=percent;
        o.alignment.reset();
        o.current=n;
        boolean center=n==1;
        h.setOrientation(n<0?o.orientation:center?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        h.setGravity(n<0?o.gravity:center?Gravity.CENTER_HORIZONTAL:Gravity.CENTER_VERTICAL);
        h.getLayoutParams().height=n<0?o.height:-2;
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(o.portrait);
        LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(o.details);
        if(n>=0){
            float dp=h.getResources().getDisplayMetrics().density;
            int gap=Math.round(12*dp);
            int extra=Math.round(Math.max(0,percent-100)*(a.width>0?a.width:96*dp)/200f);
            int left=extra+(center?0:gap),right=extra+(center?0:gap);
            a.setMargins(left,extra,right,extra);
            a.setMarginStart(left);a.setMarginEnd(right);
            b.setMarginStart(0);b.setMarginEnd(0);
            b.setMargins(0,0,0,0);
            a.gravity=Gravity.CENTER;a.weight=0;
            if(a.width<=0)a.width=a.height>0?a.height:Math.round(dp*96);
            if(a.height==-1)a.height=-2;
            b.width=center?-1:0;b.weight=center?0:1;b.gravity=Gravity.CENTER;
            if(center)b.height=-2;
        }
        int index=n<0?o.index:n==2?1:0;
        o.other.setLayoutParams(n<0?o.details:b);
        if(h.indexOfChild(v)!=index){h.removeView(v);h.addView(v,index,n<0?o.portrait:a);}
        else v.setLayoutParams(n<0?o.portrait:a);
        if(n<0){h.removeOnLayoutChangeListener(o.listener);h.setTag(STATE,null);}
        h.requestLayout();
        return n>=0;
    }

    private static Drag drag;
    static boolean touch(Activity a,Window.Callback base,MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            if(drag!=null)drag.close();
            View root=a.getWindow().getDecorView();
            View avatar=MoonArrange.avatarAt(root,(int)e.getRawX(),(int)e.getRawY());
            if(avatar!=null&&root instanceof ViewGroup){
                drag=new Drag((ViewGroup)root,avatar,base,e);
                root.postDelayed(drag,Math.min(360,ViewConfiguration.getLongPressTimeout()*3/4));
            }
            return false;
        }
        if(drag==null||drag.root!=a.getWindow().getDecorView())return false;
        Drag d=drag;
        boolean active=d.active;
        if(action==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1||!d.avatar.isShown()){
            d.close();return active;
        }
        if(!active){
            if(action==MotionEvent.ACTION_UP||Math.hypot(e.getRawX()-d.down.getRawX(),e.getRawY()-d.down.getRawY())>d.slop)d.close();
            return false;
        }
        d.move(e.getRawX(),e.getRawY());
        if(action==MotionEvent.ACTION_UP){
            d.close();
            if(d.slot>=0)set(a,d.slot);
        }
        return true;
    }
    private static final class Drag extends View implements Runnable,View.OnAttachStateChangeListener {
        final ViewGroup root;
        final View avatar;
        final Window.Callback base;
        final MotionEvent down;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int slop;
        final int[] loc=new int[2];
        final float dp;
        float radius,y,x,oldX;
        int slot=-1;
        boolean active;
        Drag(ViewGroup r,View v,Window.Callback cb,MotionEvent e){
            super(r.getContext());root=r;avatar=v;base=cb;down=MotionEvent.obtain(e);
            slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
            dp=getResources().getDisplayMetrics().density;
            v.addOnAttachStateChangeListener(this);
        }
        public void onViewAttachedToWindow(View v){}
        public void onViewDetachedFromWindow(View v){close();}
        public void run(){
            if(drag!=this||!avatar.isShown()||!avatar.hasWindowFocus()){close();return;}
            down.setAction(MotionEvent.ACTION_CANCEL);
            try{base.dispatchTouchEvent(down);}catch(RuntimeException failure){close();return;}
            if(drag!=this)return;
            active=true;
            oldX=avatar.getTranslationX();
            avatar.getLocationOnScreen(loc);
            Rect face=MoonHeader.portrait(avatar);
            x=loc[0]+face.exactCenterX()*avatar.getScaleX();
            y=loc[1]+face.exactCenterY()*avatar.getScaleY();
            root.getLocationOnScreen(loc);x-=loc[0];y-=loc[1];
            radius=Math.min(root.getWidth()*.143f,face.width()*avatar.getScaleX()*.54f);
            layout(0,0,root.getWidth(),root.getHeight());
            root.getOverlay().add(this);
            root.postDelayed(timeout,15000);
            avatar.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            move(down.getRawX(),down.getRawY());
        }
        void move(float rawX,float rawY){
            float pos=Math.max(radius,Math.min(getWidth()-radius,rawX-loc[0]));
            slot=Math.abs(rawY-loc[1]-y)>radius*2?-1:Math.min(2,(int)(3*pos/getWidth()));
            if(slot>=0){
                float target=getWidth()*(1+2*slot)/6f;
                if(Math.abs(target-pos)<radius*.55f)pos=target;
            }
            avatar.setTranslationX(oldX+pos-x);
            invalidate();
        }
        protected void onDraw(Canvas c){
            for(int i=0;i<3;i++){
                float cx=getWidth()*(1+2*i)/6f;
                paint.setStyle(Paint.Style.FILL);paint.setColor(i==slot?0x405eeace:0x225eeace);
                c.drawCircle(cx,y,radius,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2*dp);paint.setColor(0xff42bea6);
                if(i!=slot)paint.setPathEffect(new DashPathEffect(new float[]{5*dp,4*dp},0));
                c.drawCircle(cx,y,radius,paint);paint.setPathEffect(null);
            }
            String text=slot<0?"Отмена":"Аватар · "+choices[slot];
            paint.setTextSize(15*dp);paint.setStyle(Paint.Style.FILL);
            float w=paint.measureText(text)/2+14*dp,mid=getWidth()/2f,top=Math.max(24*dp,y-radius-48*dp);
            paint.setColor(0xed162221);c.drawRoundRect(mid-w,top,mid+w,top+36*dp,18*dp,18*dp,paint);
            paint.setColor(Color.WHITE);paint.setTextAlign(Paint.Align.CENTER);c.drawText(text,mid,top+23*dp,paint);
        }
        final Runnable timeout=this::close;
        void close(){
            if(drag!=this)return;
            drag=null;root.removeCallbacks(timeout);root.removeCallbacks(this);avatar.removeOnAttachStateChangeListener(this);
            if(active){avatar.setTranslationX(oldX);root.getOverlay().remove(this);}
            down.recycle();
        }
    }
}
