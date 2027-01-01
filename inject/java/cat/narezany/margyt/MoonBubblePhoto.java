package cat.narezany.margyt;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.LruCache;
import android.widget.Toast;
import java.io.*;
import java.util.UUID;

/** Local, sampled images. The gallery URI never leaves the picker callback. */
final class MoonBubblePhoto extends Drawable {
    static final int REQUEST=17159;
    interface Result { void accept(String id); }
    private static final LruCache<String,Bitmap> cache=new LruCache<>(6);
    static String key(int side){return "moon.chat.bubble.image."+side;}
    static String id(SharedPreferences p,int side){return p.getString(key(side),"");}
    private static File file(Context c,String id){return new File(c.getFilesDir(),"bubble-"+id+".png");}
    static void discard(Context c,String id){
        if(!id.matches("[0-9a-f-]{36}"))return;
        cache.remove(id);
        file(c,id).delete();
    }
    static void choose(SettingsActivity a,Result done){
        a.bubbleResult=done;
        try{
            a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),REQUEST);
        }catch(ActivityNotFoundException failure){
            a.bubbleResult=null;
            Toast.makeText(a,MoonLang.ui("Не удалось открыть галерею"),Toast.LENGTH_SHORT).show();
        }
    }
    static void read(SettingsActivity a,Uri uri,Result done){
        if(!"content".equals(uri.getScheme()))return;
        Net.away("bubble-image",()->{
            String id=UUID.randomUUID().toString();
            try(InputStream in=a.getContentResolver().openInputStream(uri)){
                Bitmap src=MoonWalls.bubbleImage(in);
                float scale=Math.min(1f,768f/Math.max(src.getWidth(),src.getHeight()));
                Bitmap picture=Bitmap.createScaledBitmap(src,Math.max(1,Math.round(src.getWidth()*scale)),
                    Math.max(1,Math.round(src.getHeight()*scale)),true);
                try(FileOutputStream out=new FileOutputStream(file(a,id))){
                    if(!picture.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                }
                cache.put(id,picture);
                a.runOnUiThread(()->{
                    if(a.isDestroyed()||a.isFinishing())discard(a,id);
                    else done.accept(id);
                });
            }catch(Exception|OutOfMemoryError error){
                discard(a,id);
                a.runOnUiThread(()->Toast.makeText(a,MoonLang.ui("Не удалось открыть изображение. Выбери файл до 8 МБ"),Toast.LENGTH_LONG).show());
            }
        });
    }
    static Bitmap get(Context c,String id){
        if(id.isEmpty())return null;
        Bitmap image=cache.get(id);
        if(image!=null)return image;
        if(!id.matches("[0-9a-f-]{36}"))return null;
        try{
            image=BitmapFactory.decodeFile(file(c,id).getPath());
            if(image!=null)cache.put(id,image);
        }catch(RuntimeException|OutOfMemoryError ignored){}
        return image;
    }
    private final Paint image=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint shade=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip=new Path();
    private final float[] corners;
    private final Bitmap src;
    MoonBubblePhoto(Bitmap src,float[] corners){
        this.src=src;this.corners=corners;
        shade.setColor(0x70000000);
        image.setShader(new BitmapShader(src,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));
    }
    @Override public int getIntrinsicWidth(){return 216;}
    @Override public int getIntrinsicHeight(){return 112;}
    protected void onBoundsChange(Rect b){
        clip.rewind();
        clip.addRoundRect(new RectF(b),corners,Path.Direction.CW);
        float s=Math.max(b.width()/(float)src.getWidth(),b.height()/(float)src.getHeight());
        Matrix m=new Matrix();m.setScale(s,s);
        m.postTranslate(b.exactCenterX()-src.getWidth()*s/2,b.exactCenterY()-src.getHeight()*s/2);
        image.getShader().setLocalMatrix(m);
    }
    public void draw(Canvas c){c.drawPath(clip,image);c.drawPath(clip,shade);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setAlpha(int a){image.setAlpha(a);shade.setAlpha(a*112/255);invalidateSelf();}
    public void setColorFilter(ColorFilter f){image.setColorFilter(f);invalidateSelf();}
}
