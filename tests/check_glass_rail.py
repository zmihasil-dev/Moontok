from pathlib import Path
import tempfile,subprocess,re
src=Path(__file__).resolve().parents[1]/'inject/java/cat/narezany/margyt'
with tempfile.TemporaryDirectory() as tmp:
 d=Path(tmp)
 s=(src/'GlassRail.java').read_text('utf8')
 s=re.sub(r'^import android.*;$','',s,flags=re.M).replace('android.widget.LinearLayout','LinearLayout').replace('android.graphics.drawable.ColorDrawable','ColorDrawable')
 (d/'GlassRail.java').write_text(s,'utf8')
 (d/'Test.java').write_text("""
package cat.narezany.margyt;
class Drawable{}
class ColorDrawable extends Drawable{int getColor(){return 0xff000000;}}
class ViewTreeObserver{
 interface OnGlobalLayoutListener{void onGlobalLayout();}
 boolean isAlive(){return true;}
 void addOnGlobalLayoutListener(Object o){}
 void removeOnGlobalLayoutListener(Object o){}
}
class View{
 interface OnAttachStateChangeListener{void onViewAttachedToWindow(View v);void onViewDetachedFromWindow(View v);}
 static final int VISIBLE=0;
 int y,h;ViewGroup parent;Drawable bg;boolean click;
 ViewGroup.LayoutParams lp=new ViewGroup.MarginLayoutParams();
 int getWidth(){return 400;}int getHeight(){return h;}int getId(){return -1;}
 int getVisibility(){return VISIBLE;}float getAlpha(){return 1;}
 boolean isAttachedToWindow(){return true;}boolean isShown(){return true;}
 boolean isClickable(){return click;}boolean isLongClickable(){return false;}
 void getLocationInWindow(int[] xy){xy[0]=0;xy[1]=y;}
 View getRootView(){return parent==null?this:parent.getRootView();}
 ViewGroup getParent(){return parent;}
 Drawable getBackground(){return bg;}void setBackground(Drawable d){bg=d;}
 ViewGroup.LayoutParams getLayoutParams(){return lp;}void setLayoutParams(ViewGroup.LayoutParams p){lp=p;}
 ViewTreeObserver getViewTreeObserver(){return new ViewTreeObserver();}
 void addOnAttachStateChangeListener(Object o){}void removeOnAttachStateChangeListener(Object o){}
}
class ViewGroup extends View{
 static class LayoutParams{int height=-1;}
 static class MarginLayoutParams extends LayoutParams{int bottomMargin;}
 java.util.List<View> children=new java.util.ArrayList<>();
 int getChildCount(){return children.size();}
 View getChildAt(int i){return children.get(i);}
 <T extends View>T add(T v,int y,int h){v.parent=this;v.y=y;v.h=h;children.add(v);return v;}
}
class LinearLayout extends ViewGroup{static int VERTICAL=1;int getOrientation(){return VERTICAL;}}
class VerticalViewPager extends ViewGroup{}
class GlassVideo{static View video;static View current(View root){return video;}}
class Test{
 public static void main(String[] args){
  for(int mode=0;mode<3;mode++){
   ViewGroup root=new ViewGroup();root.h=840;
   LinearLayout column=root.add(new LinearLayout(),0,800);
   VerticalViewPager pager=column.add(new VerticalViewPager(),0,750);
   GlassVideo.video=pager.add(new View(),0,750);
   ViewGroup.MarginLayoutParams m=(ViewGroup.MarginLayoutParams)pager.lp;
   View spacer=column.add(new View(),750,50);spacer.lp.height=50;
   spacer.click=mode==2;if(mode==1)m.bottomMargin=50;
   ViewGroup bar=root.add(new ViewGroup(),750,50);
   View filler=root.add(new View(),800,40);filler.bg=new ColorDrawable();
   GlassRail rail=new GlassRail();rail.sync(bar,1,0,1000,true);
   assert filler.bg==null;
   assert spacer.lp.height==50;
   if(mode==1)assert m.bottomMargin==50;
   if(mode==2)assert spacer.lp.height==50;
   rail.sync(bar,1,1,1400,false);
   assert filler.bg!=null&&spacer.lp.height==50&&m.bottomMargin==(mode==1?50:0);
  }
  System.out.println("GlassRail layout and restore OK");
 }
}
""",'utf8')
 subprocess.run(['javac','-encoding','UTF-8','-d',tmp,*map(str,d.glob('*.java'))],check=True)
 subprocess.run(['java','-ea','-cp',tmp,'cat.narezany.margyt.Test'],check=True)
