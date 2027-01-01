from pathlib import Path
import tempfile,subprocess,re,shutil
src=Path(__file__).resolve().parents[1]/'inject/java/cat/narezany/margyt'
with tempfile.TemporaryDirectory() as tmp:
 d=Path(tmp)
 s=(src/'GlassOptics.java').read_text('utf8')
 (d/'GlassOptics.java').write_text(re.sub(r'^import android.*;$','',s,flags=re.M),'utf8')
 for name in ['KyantLens.java','GlassShader.java']:shutil.copy(src/name,d)
 (d/'Test.java').write_text("""
package cat.narezany.margyt;
class Build{static class VERSION{static int SDK_INT=33;}}
class android{static class os{static class SystemClock{static long uptimeMillis(){return 1000;}}}
static class util{static class Log{static void e(Object...a){}}}}
class Matrix{void reset(){}void setScale(float a,float b){}void postTranslate(float a,float b){}}
class Paint{static int ANTI_ALIAS_FLAG=1,FILTER_BITMAP_FLAG=2;enum Style{FILL,STROKE}
Shader shader;Paint(int f){}void setShader(Shader s){shader=s;}void setStyle(Style t){}void setColor(int c){}void setStrokeWidth(float w){}}
class RectF{float left,top,w,h;void set(float a,float b,float c,float d){w=c;h=d;}float width(){return w;}float height(){return h;}void inset(float a,float b){}}
class Shader{enum TileMode{CLAMP}void setLocalMatrix(Matrix m){}}
class LinearGradient extends Shader{LinearGradient(Object...o){}}
class BitmapShader extends Shader{static int FILTER_MODE_LINEAR=1;BitmapShader(Object...o){}void setFilterMode(int i){}}
class Bitmap{boolean isRecycled(){return false;}int getWidth(){return 100;}int getHeight(){return 100;}}
class Color{static int WHITE=-1;static int red(int c){return 1;}static int green(int c){return 1;}static int blue(int c){return 1;}static int alpha(int c){return 255;}static int rgb(int...a){return 0;}static int argb(int...a){return 0;}static void colorToHSV(int c,float[] h){}}
class Path{enum Direction{CW}void reset(){}void addRoundRect(Object...o){}}
class View{int density=2,widthPixels=1080;View getResources(){return this;}View getDisplayMetrics(){return this;}Object getContext(){return new SettingsActivity();}}
class SettingsActivity{}
class RuntimeShader extends Shader{
 String code;Shader source;float px;
 RuntimeShader(String s){code=s;}
 void setInputShader(String k,Shader s){source=s;}
 void setFloatUniform(String k,float...v){assert code.contains(" "+k+";"):k;if(k.equals("refractPx"))px=v[0];}
}
class Canvas{int calls;Shader source;boolean isHardwareAccelerated(){return true;}
 int save(){return 1;}void translate(float x,float y){}void restoreToCount(int n){}
 void drawRect(float a,float b,float c,float d,Paint p){RuntimeShader r=(RuntimeShader)p.shader;assert r.px>0;source=r.source;calls++;}
 void drawRoundRect(Object...o){}void drawPath(Object...o){}}
class GlassField{static GlassField f=new GlassField();Bitmap image;int opacity=200,photoTop;static GlassField behind(View v){return f;}void locate(Object...o){}RectF getBounds(){RectF b=new RectF();b.set(0,0,500,700);return b;}}
class Expressive{static int mix(int a,int b,float f){return a;}}
class NavBar{static boolean wears(View v){return false;}static float bright(int c){return 0;}}
class Design{float card=8,refraction=1,dispersion=.05f;static boolean glass(){return true;}static boolean fluent(){return false;}static Design style(){return new Design();}static int pageColour(Object c){return 0;}}
class GlassBackdrop{static boolean capturing;}
class GlassTint{static int get(){return 0;}static float amount(int a){return 0;}static float power(){return 1;}static int fallback(boolean b,int i){return 0;}}
class Themes{static boolean isDark(){return true;}}
class Skin{int card;static Skin remembered(Object c){return new Skin();}}
class Diary{static void note(String s){throw new AssertionError(s);}}
class LiveGlass{static boolean available(){return false;}static boolean worthIt(Object...o){return false;}boolean draw(Object...o){return false;}}
class Test{
 public static void main(String[] args){
  GlassOptics g=new GlassOptics();View v=new View();RectF r=new RectF();r.set(0,0,400,120);Canvas c=new Canvas();
  g.draw(c,v,r,36,36,-1,0);assert c.calls==1&&c.source instanceof LinearGradient;
  GlassField.f.image=new Bitmap();g.draw(c,v,r,36,36,-1,0);assert c.calls==2&&c.source instanceof BitmapShader;
  GlassField.f=null;g.draw(c,v,r,36,36,-1,0);assert c.calls==3;
  Build.VERSION.SDK_INT=31;g.draw(c,v,r,36,36,-1,0);assert c.calls==3;
  System.out.println("GlassOptics draw paths OK");
 }
}
""",'utf8')
 subprocess.run(['javac','-encoding','UTF-8','-d',tmp,*map(str,d.glob('*.java'))],check=True)
 subprocess.run(['java','-ea','-cp',tmp,'cat.narezany.margyt.Test'],check=True)
