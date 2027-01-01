package cat.narezany.margyt;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.widget.Toast;
import java.io.*;

/** Only normalized, local previews are kept. No URI permissions retained. */
final class MoonIcons {
    static final int DOUBLE_TAP=4,NAV=5,COUNT=12;
    static final int REQUEST=17140;
    private static final Bitmap[] cache=new Bitmap[COUNT];
    private static final boolean[] read=new boolean[COUNT];
    private static String key(int i){return i>=NAV?"moon.tab."+i+".photo":MoonShapes.key(i)+".photo";}
    private static File file(Context c,int i){return new File(c.getFilesDir(),"moon-button-"+i+".png");}
    static boolean any(){
        for(int i=0;i<4;i++)if(get(i)!=null)return true;
        return false;
    }
    static Bitmap get(int i){
        if(i<0||i>=COUNT)return null;
        if(!read[i]){
            Context c=Margy.context();if(c==null)return null;
            if(AccountAppearance.prefs(c).getBoolean(key(i),false))
                cache[i]=BitmapFactory.decodeFile(file(c,i).getAbsolutePath());
            read[i]=true;
        }
        return cache[i];
    }
    static void clear(Context c,int i){
        cache[i]=null;read[i]=true;
        AccountAppearance.prefs(c).edit().remove(key(i)).apply();
        file(c,i).delete();
        if(i>=NAV)MoonTabs.changed();else FeedRail.reloadSettings();
    }
    static void pick(SettingsActivity a,int i,Runnable refresh){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        a.moonIconChanged=refresh;
        try{a.startActivityForResult(intent,REQUEST+i);}
        catch(ActivityNotFoundException e){a.moonIconChanged=null;Toast.makeText(a,MoonLang.ui("Не удалось открыть галерею"),Toast.LENGTH_SHORT).show();}
    }
    static void load(SettingsActivity a,int i,Uri uri,Runnable refresh){
        if(!"content".equals(uri.getScheme()))return;
        Net.away("moon-icon",()->{
            try{
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                try(InputStream in=a.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}
                int side=Math.max(opts.outWidth,opts.outHeight);
                if(side<1||side>65536)throw new IOException();
                opts.inJustDecodeBounds=false;opts.inSampleSize=1;
                while(side/opts.inSampleSize>512)opts.inSampleSize*=2;
                Bitmap src;
                try(InputStream in=a.getContentResolver().openInputStream(uri)){src=BitmapFactory.decodeStream(in,null,opts);}
                if(src==null)throw new IOException();
                int size=i==DOUBLE_TAP?384:192;
                Bitmap square=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
                Canvas canvas=new Canvas(square);
                canvas.scale(size/192f,size/192f);
                if(android.os.Build.VERSION.SDK_INT>=24){
                    try(InputStream in=a.getContentResolver().openInputStream(uri)){
                        android.media.ExifInterface exif=new android.media.ExifInterface(in);
                        int orientation=exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);
                        if(orientation==3||orientation==4)canvas.rotate(180,96,96);
                        if(orientation==6||orientation==7)canvas.rotate(90,96,96);
                        if(orientation==8||orientation==5)canvas.rotate(-90,96,96);
                        if(orientation==2||orientation==4||orientation==5||orientation==7)canvas.scale(-1,1,96,96);
                    }catch(Exception ignored){}
                }
                float s=192f/Math.max(src.getWidth(),src.getHeight());
                float w=src.getWidth()*s/2,h=src.getHeight()*s/2;
                canvas.drawBitmap(src,null,new RectF(96-w,96-h,96+w,96+h),new Paint(Paint.FILTER_BITMAP_FLAG));
                File temp=File.createTempFile("icon",".tmp",a.getFilesDir());
                try{
                    try(FileOutputStream out=new FileOutputStream(temp)){
                        if(!square.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                    }
                    if(!temp.renameTo(file(a,i)))throw new IOException();
                }finally{temp.delete();}
                a.runOnUiThread(()->{
                    cache[i]=square;read[i]=true;
                    AccountAppearance.prefs(a).edit().putBoolean(key(i),true).apply();
                    if(i>=NAV)MoonTabs.changed();else FeedRail.reloadSettings();
                    if(refresh!=null&&!a.isDestroyed())refresh.run();
                });
            }catch(Exception|OutOfMemoryError error){
                a.runOnUiThread(()->Toast.makeText(a,MoonLang.ui("Не удалось открыть картинку. Выбери PNG или JPEG"),Toast.LENGTH_LONG).show());
            }
        });
    }
}
