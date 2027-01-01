package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A separate modal window owns the entire gesture stream, even above a nested scrolling grid. */
final class MoonSoundScreen {
    private static final int PANEL=0x7e0c0b43;
    private static int dp(Activity a,int value){return TuneParts.dp(a,value);}
    private static TextView label(Activity a,String title,int size,int color){
        TextView t=new TextView(a);
        t.setGravity(Gravity.CENTER);
        t.setText(title);t.setTextColor(color);t.setTextSize(size);
        t.setPadding(dp(a,16),dp(a,6),dp(a,16),dp(a,6));
        return t;
    }
    static LinearLayout panel(Activity a,String id,Runnable unlock){
        LinearLayout body=new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER);
        body.setBackgroundColor(0xff08080a);
        body.setPadding(dp(a,16),dp(a,12),dp(a,16),dp(a,12));
        ImageView mark=new ImageView(a);
        mark.setImageDrawable(SettingsGlyph.make("block",0xffaaaab3));
        body.addView(mark,dp(a,54),dp(a,54));
        TextView title=label(a,MoonLang.ui("Звук заблокирован"),22,0xffffffff);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        body.addView(title);
        body.addView(label(a,MoonLang.ui("Видео с этим звуком скрыты"),16,0xffc7c7cf));
        TextView back=TuneViews.pill(a,MoonLang.ui("Разблокировать звук"),"music_note",0xffffffff,0xffc51a45,
            v->MoonSounds.confirm(a,id,null,unlock));
        back.setSingleLine(false);
        back.setMinHeight(dp(a,48));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
        lp.topMargin=dp(a,20);
        body.addView(back,lp);
        TextView exit=label(a,MoonLang.ui("Назад"),16,0xffeeeeff);
        exit.setMinHeight(dp(a,54));
        exit.setOnClickListener(v->a.finish());
        body.addView(exit);
        return body;
    }
    static void refresh(Activity a,String id,TextView button){
        if(a.isFinishing()||a.isDestroyed())return;
        if(button!=null){
            button.setText(MoonSounds.label(a,id));
            button.setContentDescription(button.getText());
        }
        View root=a.getWindow().getDecorView();
        Dialog old=(Dialog)root.getTag(PANEL);
        boolean blocked=MoonSounds.blocked(a,id);
        if(old!=null){
            if(blocked&&old.isShowing()&&id.equals(old.getWindow().getDecorView().getTag(PANEL)))return;
            old.dismiss();
        }
        if(!blocked)return;
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnCancelListener(d->a.finish());
        dialog.setOnDismissListener(d->{if(root.getTag(PANEL)==d)root.setTag(PANEL,null);});
        dialog.setContentView(panel(a,id,()->{
            dialog.dismiss();
            MusicDetail.resumed(a);
        }));
        Window w=dialog.getWindow();
        w.setWindowAnimations(0);
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff08080a));
        w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        w.getDecorView().setTag(PANEL,id);
        root.setTag(PANEL,dialog);
        dialog.show();
        w.setLayout(-1,-1);
        w.getDecorView().announceForAccessibility(MoonLang.ui("Звук заблокирован. Видео с этим звуком скрыты"));
    }
    static void close(Activity a){
        View root=a.getWindow().peekDecorView();
        Object dialog=root==null?null:root.getTag(PANEL);
        if(dialog instanceof Dialog)((Dialog)dialog).dismiss();
    }
}