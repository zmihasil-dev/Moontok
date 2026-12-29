package cat.narezany.margyt;

import android.graphics.Rect;
import android.text.Layout;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Align the visible content, keeping native click targets and inline spans together. */
final class MoonHeader {
    static Rect portrait(View host){
        Rect best=new Rect();
        if(host instanceof ViewGroup)photo((ViewGroup)host,host,best,0);
        int size=Math.min(host.getWidth(),host.getHeight());
        if(best.width()<size*.52f){
            int x=(host.getWidth()-size)/2,y=(host.getHeight()-size)/2;
            best.set(x,y,x+size,y+size);
        }
        return best;
    }
    private static void photo(ViewGroup host,View v,Rect best,int depth){
        if(depth>8||v.getVisibility()!=View.VISIBLE)return;
        int w=v.getWidth(),h=v.getHeight();
        if(v instanceof ImageView&&Math.min(w,h)>best.width()&&Math.abs(w-h)<.12f*w){
            Rect r=new Rect(0,0,w,h);
            host.offsetDescendantRectToMyCoords(v,r);
            int half=Math.min(w,h)/2;
            best.set(r.centerX()-half,r.centerY()-half,r.centerX()+half,r.centerY()+half);
        }
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++)photo(host,g.getChildAt(i),best,depth+1);
        }
    }

    private final Map<View,Float> shifts=new WeakHashMap<>();
    void reset(){
        for(Map.Entry<View,Float> item:shifts.entrySet()){
            View v=item.getKey();
            if(v!=null)v.setTranslationX(v.getTranslationX()-item.getValue());
        }
        shifts.clear();
    }
    private void shift(View v,float dx){
        if(Math.abs(dx)<.5f)return;
        shifts.put(v,dx);
        v.setTranslationX(v.getTranslationX()+dx);
    }
    void align(LinearLayout h,View avatar,View details,int mode){
        reset();
        if(mode<0||avatar.getWidth()==0||h.getWidth()==0)return;
        Rect face=portrait(avatar);
        float scale=avatar.getScaleX();
        float center=avatar.getLeft()+avatar.getPivotX()+(face.exactCenterX()-avatar.getPivotX())*scale;
        float dp=h.getResources().getDisplayMetrics().density;
        if(mode==1 && h.getParent() instanceof ViewGroup){
            // Balance the header itself, including its background and overlay.
            ViewGroup parent=(ViewGroup)h.getParent();
            float gap=parent.getWidth()-h.getWidth();
            if(gap>=0 && gap<=96*dp)shift(h,gap*.5f-h.getX());
        }
        float edge=face.width()*scale/2f+12*dp;
        float target=h.getWidth()*.5f;
        if(mode==0)target=Math.max(edge,avatar.getLeft()+avatar.getWidth()*.5f);
        if(mode==2)target=Math.min(h.getWidth()-edge,avatar.getRight()-avatar.getWidth()*.5f);
        shift(avatar,target-center);
        if(mode==1)centerRows(details,h.getWidth()*.5f-details.getLeft(),0);
    }
    // A name, badges and disclosure arrow form one row. Move the whole row.
    private void centerRows(View v,float middle,int depth){
        if(depth>6||v.getVisibility()!=View.VISIBLE||v.getWidth()==0)return;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            List<View> children=new ArrayList<>();
            for(int i=0;i<g.getChildCount();i++){
                View child=g.getChildAt(i);
                if(child.getVisibility()==View.VISIBLE&&child.getHeight()>0&&child.getWidth()>0)
                    children.add(child);
            }
            Collections.sort(children,(a,b)->Integer.compare(a.getTop(),b.getTop()));
            for(int i=0;i<children.size();){
                View first=children.get(i);
                int end=i+1,bottom=first.getBottom();
                while(end<children.size()&&children.get(end).getTop()<bottom){
                    bottom=Math.max(bottom,children.get(end).getBottom());
                    end++;
                }
                int startX=g.getClipToPadding()?g.getPaddingLeft():0;
                int endX=g.getWidth()-(g.getClipToPadding()?g.getPaddingRight():0);
                if(end==i+1&&first instanceof ViewGroup){
                    // Center a compact wrapper before aligning its children. The
                    // inner coordinate space moves with it, including touch bounds.
                    float dx=MoonRow.offset(middle,first.getLeft(),first.getRight(),startX,endX);
                    shift(first,dx);
                    centerRows(first,middle-first.getLeft()-dx,depth+1);
                }else{
                    Rect row=new Rect();
                    for(int k=i;k<end;k++){
                        View child=children.get(k);
                        ink(child,child.getLeft(),row,0);
                    }
                    if(!row.isEmpty()){
                        float dx=MoonRow.offset(middle,row.left,row.right,startX,endX);
                        for(int k=i;k<end;k++)shift(children.get(k),dx);
                    }
                }
                i=end;
            }
            return;
        }
        Rect bounds=new Rect();
        ink(v,0,bounds,0);
        if(!bounds.isEmpty())shift(v,MoonRow.offset(middle,bounds.left,bounds.right,0,v.getWidth()));
    }
    private void ink(View v,int x,Rect out,int depth){
        if(depth>8||v.getVisibility()!=View.VISIBLE||v.getAlpha()<.05f)return;
        if(v instanceof TextView){
            TextView t=(TextView)v;
            Layout layout=t.getLayout();
            if(layout==null||t.length()==0)return;
            x+=t.getCompoundPaddingLeft()-t.getScrollX();
            for(int i=0;i<layout.getLineCount();i++)
                out.union(x+(int)layout.getLineLeft(i),0,x+(int)Math.ceil(layout.getLineRight(i)),1);
        }else if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View child=g.getChildAt(i);
                ink(child,x+child.getLeft(),out,depth+1);
            }
        }else if(v.getWidth()>0&&v.getWidth()<=2*v.getHeight())out.union(x,0,x+v.getWidth(),1);
    }
}
