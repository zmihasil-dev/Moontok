from pathlib import Path
import tempfile,subprocess
src=Path(__file__).resolve().parents[1]/'inject/java/cat/narezany/margyt/LiveGlass.java'
s=src.read_text('utf8')
crop=s[s.index('        private int cropTop('):s.index('        private boolean visibleOwner()')].replace('android.view.SurfaceView','View')
events=s[s.index('        final WeakHashMap<View, Boolean> glass'):s.index('        private final Media media = new Media();')]+s[s.index('        @Override public void onGlobalLayout() { changed(); }'):s.rindex('    }')]
events=events.replace('@Override','').replace('android.view.Choreographer','Choreographer')
assert 'if(inFlight!=null){later(16);return;}' in s
assert 'inFlight=this;' in s and 'if(inFlight==this)inFlight=null;' in s
assert 'if(recordingFeed||volume&&NavBar.glassOverFeed()){' in s and '}else behind(root,view,under);' in s
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)/'Test.java'
 p.write_text("""
import java.util.WeakHashMap;
class View{
 static View root=new View();int y,h,redraws;float density=2;
 boolean isAttachedToWindow(){return true;}boolean isShown(){return true;}
 View getResources(){return this;}View getDisplayMetrics(){return this;}
 int getHeight(){return h;}View getRootView(){return root;}
 void getLocationInWindow(int[] xy){xy[1]=y;}
 void invalidate(){redraws++;}
}
class MoonVolume extends View{}
class NavBar{static View rail;static boolean overFeed(View v){return rail==v;}}
class Design{static boolean frosted(){return true;}}
class Choreographer{
 interface FrameCallback{void frame(long t);}
 static Choreographer c=new Choreographer();static Choreographer getInstance(){return c;}
 int count;FrameCallback callback;
 void postFrameCallback(FrameCallback f){callback=f;count++;}
}
class Test{
 final int[] location=new int[2];
 final WeakHashMap<View,Long> owners=new WeakHashMap<>();
"""+crop+events+"""
 public static void main(String[] args){
  Test test=new Test();
  View rail=NavBar.rail=new View(),video=new View(),volume=new MoonVolume(),other=new View();
  video.h=2200;rail.y=2200;rail.h=120;volume.y=450;volume.h=400;
  test.owners.put(rail,100L);
  int y=test.cropTop(video,100);
  assert y>1900&&y<2080;
  test.owners.put(volume,100L);
  assert test.cropTop(video,100)<=450;
  test.owners.put(rail,800L);
  assert test.cropTop(video,800)==y;
  test.owners.put(other,800L);
  assert test.cropTop(video,800)==0;
  test.glass.put(volume,true);test.glass.put(rail,true);test.glass.put(other,true);
  Choreographer c=Choreographer.c;
  test.refreshVideo();test.refreshVideo();test.onScrollChanged();test.onGlobalLayout();
  assert c.count==1;
  c.callback.frame(1);
  assert rail.redraws==1&&volume.redraws==1&&other.redraws==1;
  test.refreshVideo();test.refreshVideo();assert c.count==2;c.callback.frame(2);
  assert rail.redraws==2&&volume.redraws==2&&other.redraws==1;
  System.out.println("Crop and frame scheduling OK");
 }
}
""",'utf8')
 subprocess.run(['javac','-encoding','UTF-8',str(p)],check=True)
 subprocess.run(['java','-ea','-cp',tmp,'Test'],check=True)
