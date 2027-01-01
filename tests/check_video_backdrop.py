from pathlib import Path
import tempfile,subprocess
src=Path(__file__).resolve().parents[1]/'inject/java/cat/narezany/margyt/LiveGlass.java'
s=src.read_text('utf8')
method=s[s.index('    private static final int[] playerAt'):s.index('    private static final int[] railAt')].replace('android.view.','')
with tempfile.TemporaryDirectory() as tmp:
 p=Path(tmp)/'Test.java'
 p.write_text("""
class Canvas{
 boolean isHardwareAccelerated(){return true;}
 int saved,drawn;float scale=1,dy,top,bottom;
 int save(){return ++saved;}void restoreToCount(int n){saved--;}
 void clipRect(float l,float t,float r,float b){top=t;bottom=b;}
 void translate(float x,float y){dy+=y;}
 void scale(float x,float y){scale*=y;}
 void draw(int height){
  float end=dy+scale*height;
  drawn+=(int)Math.max(0,Math.min(bottom,Math.max(dy,end))-Math.max(top,Math.min(dy,end)));
 }
}
class View{
 static View root=new View();int height=50;
 View getRootView(){return root;}boolean isShown(){return true;}
 int getWidth(){return 400;}int getHeight(){return height;}
 void getLocationInWindow(int[] pos){pos[0]=0;pos[1]=0;}
 void draw(Canvas c){c.draw(height);}
}
class TextureView extends View{}
class SurfaceView extends View{void draw(Canvas c){throw new AssertionError();}}
class VideoCopy{
 static VideoCopy of(SurfaceView v){return new VideoCopy(v);}
 SurfaceView v;VideoCopy(SurfaceView v){this.v=v;}
 void want(View v){}void draw(Canvas c){c.draw(v.height);}
}
class Test{
 static java.util.List<VideoCopy> recording;
"""+method+"""
 public static void main(String[] args){
  View bar=new View();
  for(View player:new View[]{new TextureView(),new SurfaceView()}){
   for(int end:new int[]{750,780,800,860}){
    player.height=end;Canvas canvas=new Canvas();
    assert videoArea(canvas,bar,player,0,750,400,800,true);
    assert canvas.drawn==50&&canvas.saved==0;
   }
   player.height=750;
   Canvas volume=new Canvas();
   assert videoArea(volume,bar,player,340,50,400,310,false);
   assert volume.drawn==260;
   assert !videoArea(new Canvas(),bar,player,0,750,400,800,false);
   player.height=250;
   assert !videoArea(new Canvas(),bar,player,0,750,400,800,true);
  }
  System.out.println("Video backdrop coverage OK");
 }
}
""",'utf8')
 subprocess.run(['javac','-encoding','UTF-8',str(p)],check=True)
 subprocess.run(['java','-ea','-cp',tmp,'Test'],check=True)
