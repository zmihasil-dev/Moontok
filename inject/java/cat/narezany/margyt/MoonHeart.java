package cat.narezany.margyt;

import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.view.*;
import android.widget.*;

/** TikTok 47.9.3 passes its transient double-tap image here just before adding it. */
public final class MoonHeart implements View.OnAttachStateChangeListener, View.OnLayoutChangeListener {
    private static final int TAG=0x7e0c0758;
    private static final int ID=MoonIcons.DOUBLE_TAP;
    final BitmapDrawable photo;
    final int original;
    private MoonHeart(ImageView image,Bitmap bitmap){
        original=image.getImageAlpha();
        photo=new BitmapDrawable(image.getResources(),bitmap);
        photo.setFilterBitmap(true);
    }
    public static void bind(ImageView image){
        if(image==null)return;
        try{
            if(image.getTag(TAG) instanceof MoonHeart)((MoonHeart)image.getTag(TAG)).restore(image);
            Bitmap bitmap=MoonIcons.get(ID);
            if(bitmap==null)return;
            MoonHeart heart=new MoonHeart(image,bitmap);
            image.setTag(TAG,heart);
            image.addOnAttachStateChangeListener(heart);
            image.addOnLayoutChangeListener(heart);
            if(image.isAttachedToWindow())heart.onViewAttachedToWindow(image);
        }catch(RuntimeException ignored){}
    }
    private void size(View v){
        int w=v.getWidth(),h=v.getHeight(),s=Math.min(w,h);
        photo.setBounds((w-s)/2,(h-s)/2,(w+s)/2,(h+s)/2);
    }
    public void onViewAttachedToWindow(View v){
        size(v);v.getOverlay().add(photo);((ImageView)v).setImageAlpha(0);
    }
    public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){size(v);}
    public void onViewDetachedFromWindow(View v){restore((ImageView)v);}
    private void restore(ImageView v){
        v.getOverlay().remove(photo);v.setImageAlpha(original);
        v.removeOnAttachStateChangeListener(this);v.removeOnLayoutChangeListener(this);v.setTag(TAG,null);
    }
    static void choose(SettingsActivity a,Runnable refresh){
        Bitmap current=MoonIcons.get(ID);
        ImageView sample=new ImageView(a);
        float dp=a.getResources().getDisplayMetrics().density;
        int pad=Math.round(dp*18);
        sample.setPadding(pad,pad,pad,pad);
        sample.setScaleType(ImageView.ScaleType.FIT_CENTER);
        sample.setContentDescription(MoonLang.ui("Картинка двойного лайка"));
        sample.setAdjustViewBounds(true);sample.setMaxHeight(Math.round(164*dp));
        if(current!=null)sample.setImageBitmap(current);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(MoonLang.ui("Лайк двойным тапом"))
            .setMessage(MoonLang.ui("Эта картинка появляется на видео. Иконка в боковой панели настраивается отдельно в «Кнопках ленты»."))
            .setPositiveButton(MoonLang.ui("Выбрать фото"),(d,i)->MoonIcons.pick(a,ID,()->{refresh.run();choose(a,refresh);}))
            .setNegativeButton(MoonLang.ui("Закрыть"),null);
        if(current!=null)b.setView(sample).setNeutralButton(MoonLang.ui("Вернуть сердце"),(d,i)->{MoonIcons.clear(a,ID);refresh.run();});
        b.show();
    }
}
