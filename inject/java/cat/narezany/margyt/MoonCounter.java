package cat.narezany.margyt;

import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

/** Align measured text after TikTok has finished binding its native stat cells. */
final class MoonCounter implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
    private static final int KEY=0x7e0c0b42;
    private final View number;
    private final int labelId;
    private final int[] xy=new int[2];
    private float applied;
    private View growth;
    private float shiftedX,shiftedY;
    private final float gap;
    private ViewTreeObserver observer;

    static void bind(View v){
        if(v.getTag(KEY)!=null)return;
        MoonCounter c=new MoonCounter(v);
        v.setTag(KEY,c);
        v.addOnAttachStateChangeListener(c);
        if(v.isAttachedToWindow())c.onViewAttachedToWindow(v);
    }

    private MoonCounter(View v){
        number=v;
        gap=3*v.getResources().getDisplayMetrics().density;
        labelId=v.getResources().getIdentifier("tl5","id",v.getContext().getPackageName());
    }
    public void onViewAttachedToWindow(View v){
        if(observer!=null&&observer.isAlive())return;
        observer=v.getViewTreeObserver();
        observer.addOnPreDrawListener(this);
    }
    public void onViewDetachedFromWindow(View v){
        if(observer!=null&&observer.isAlive())observer.removeOnPreDrawListener(this);
        observer=null;
        releaseGrowth();
        if(applied!=0)v.setTranslationX(v.getTranslationX()-applied);
        applied=0;
    }
    private TextView text(View v){
        if(v==null||v.getVisibility()!=View.VISIBLE)return null;
        if(v instanceof TextView&&((TextView)v).length()>0)return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                TextView t=text(g.getChildAt(i));
                if(t!=null)return t;
            }
        }
        return null;
    }
    private float mid(TextView v){
        Layout l=v.getLayout();
        float center=v.getWidth()/2f;
        if(l!=null&&l.getLineCount()>0)center=v.getCompoundPaddingLeft()-v.getScrollX()+(l.getLineLeft(0)+l.getLineRight(0))*.5f;
        v.getLocationInWindow(xy);
        return xy[0]+center*v.getScaleX();
    }
    private void releaseGrowth(){
        if(growth!=null){
            growth.setTranslationX(growth.getTranslationX()-shiftedX);
            growth.setTranslationY(growth.getTranslationY()-shiftedY);
        }
        growth=null;
        shiftedX=shiftedY=0;
    }
    private boolean increment(View v){
        if(v.getVisibility()!=View.VISIBLE)return false;
        if(v instanceof TextView){
            CharSequence s=((TextView)v).getText();
            boolean digit=false;
            for(int i=0;i<s.length();i++){
                char ch=s.charAt(i);
                if(ch=='+'||ch=='＋')return true;
                if(Character.isDigit(ch))digit=true;
                else if(!Character.isWhitespace(ch)&&ch!=','&&ch!='.')return false;
            }
            return digit;
        }
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)if(increment(group.getChildAt(i)))return true;
        }
        return false;
    }
    private void alignGrowth(ViewGroup cell,TextView value,TextView label){
        View badge=null;
        for(int i=0;i<cell.getChildCount();i++){
            View child=cell.getChildAt(i);
            if(child==number||child==label||(labelId!=0&&child.findViewById(labelId)==label)||
                    child.getWidth()==0||child.getHeight()==0||child.getTop()>=number.getBottom())continue;
            if(increment(child)){badge=child;break;}
        }
        if(growth!=badge)releaseGrowth();
        if(badge==null)return;
        growth=badge;
        Layout line=value.getLayout();
        if(line==null||line.getLineCount()==0)return;
        float center=mid(value);
        float right=center+(line.getLineRight(0)-line.getLineLeft(0))*.5f*value.getScaleX();
        float numberTop=xy[1]+(value.getTotalPaddingTop()-value.getScrollY())*value.getScaleY();
        cell.getLocationInWindow(xy);
        float limit=xy[0]+cell.getWidth();
        badge.getLocationInWindow(xy);
        float w=badge.getWidth()*badge.getScaleX(),h=badge.getHeight()*badge.getScaleY();
        // Keep the native vertical offset unless the chip must sit above a wide value.
        float x=Math.min(right+gap,limit-w);
        if(x>=right&&x<right+gap*.5f)x=right+gap*.5f;
        float y=xy[1]-shiftedY;
        if(x<right+gap*.5f)y=Math.min(y,numberTop-h-gap);
        float dx=x-xy[0],dy=y-xy[1];
        if(Math.abs(dx)>.75f){badge.setTranslationX(badge.getTranslationX()+dx);shiftedX+=dx;}
        if(Math.abs(dy)>.75f){badge.setTranslationY(badge.getTranslationY()+dy);shiftedY+=dy;}
    }
    public boolean onPreDraw(){
        if(!number.isShown()||!(number.getParent() instanceof ViewGroup))return true;
        ViewGroup cell=(ViewGroup)number.getParent();
        TextView value=text(number);
        if(value==null||value.getWidth()==0)return true;
        TextView label=labelId==0?null:text(cell.findViewById(labelId));
        if(label==null){
            for(int i=0;i<cell.getChildCount();i++){
                View child=cell.getChildAt(i);
                if(child==number||child.getTop()<number.getTop()||increment(child))continue;
                label=text(child);
                if(label!=null)break;
            }
        }
        if(label==null||label==value||label.getWidth()==0)return true;
        float dx=mid(label)-mid(value);
        if(Math.abs(dx)>.75f&&Math.abs(applied+dx)<=cell.getWidth()*.5f){
            number.setTranslationX(number.getTranslationX()+dx);
            applied+=dx;
        }
        alignGrowth(cell,value,label);
        return true;
    }
}
