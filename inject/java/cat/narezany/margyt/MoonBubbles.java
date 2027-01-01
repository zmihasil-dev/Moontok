package cat.narezany.margyt;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

public final class MoonBubbles {
    private static final String KEY="moon.chat.bubbles";
    private static final int[] defaults={0xff373843,0xff484fb4};
    private static int dp(Context c,int v){return Math.round(c.getResources().getDisplayMetrics().density*v);}
    private static int colour(SharedPreferences p,int side){return p.getInt(KEY+side,defaults[side]);}
    private static Drawable face(Context context,int side,int color,int style,String id){
        float r=dp(context,style==0?18:style==1?10:24);
        float tip=style==2?r:dp(context,3);
        float l=side==0?tip:r,h=side==1?tip:r;
        GradientDrawable bg=new GradientDrawable();bg.setColor(color|0xff000000);
        float[] radii={r,r,r,r,h,h,l,l};
        android.graphics.Bitmap image=MoonBubblePhoto.get(context,id);
        if(image!=null){
            return new MoonBubblePhoto(image,radii);
        }
        bg.setCornerRadii(radii);
        return bg;
    }
    static int ink(SharedPreferences p,int side){
        return MoonBubblePhoto.id(p,side).isEmpty()?Md3.ink(colour(p,side)|0xff000000):Color.WHITE;
    }
    static Drawable saved(Context c,int side){
        SharedPreferences p=AccountAppearance.prefs(c);
        return face(c,side,colour(p,side),p.getInt(KEY+".style",0),MoonBubblePhoto.id(p,side));
    }
    static Drawable thumbnail(Context c){
        Drawable base=saved(c,1);
        return new Drawable(){
            public int getIntrinsicWidth(){return dp(c,72);}
            public int getIntrinsicHeight(){return dp(c,38);}
            public void draw(android.graphics.Canvas canvas){
                android.graphics.Rect b=getBounds();
                base.setBounds(b);base.draw(canvas);
                android.graphics.Paint pen=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                float x=b.exactCenterX(),y=b.exactCenterY(),r=b.height()*.32f;
                pen.setColor(0x99000000);
                canvas.drawCircle(x,y,r,pen);
                pen.setColor(Color.WHITE);pen.setStrokeWidth(r*.18f);
                canvas.drawLine(x-r*.55f,y,x+r*.55f,y,pen);
                canvas.drawLine(x,y-r*.55f,x,y+r*.55f,pen);
            }
            public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
            public void setAlpha(int alpha){base.setAlpha(alpha);}
            public void setColorFilter(android.graphics.ColorFilter f){base.setColorFilter(f);}
        };
    }
    private static final int PHOTO_TILE=0x7e0c039b;
    static void prepareTile(ImageView tile,boolean photo){
        if(android.os.Looper.myLooper()!=android.os.Looper.getMainLooper()){
            tile.post(()->prepareTile(tile,photo));return;
        }
        if(photo){
            tile.setTag(PHOTO_TILE,Boolean.TRUE);
            tile.setOnClickListener(v->editor());
        }else if(tile.getTag(PHOTO_TILE)!=null){
            tile.setTag(PHOTO_TILE,null);
            tile.setOnClickListener(null);
            tile.setClickable(false);
        }
    }
    static void editor(){
        android.app.Activity a=Watch.here();
        if(a==null||a.isFinishing()||a.isDestroyed())return;
        a.startActivity(new android.content.Intent(a,SettingsActivity.class).putExtra("moon_bubble_editor",true));
    }
    static void open(SettingsActivity a,MoonStudio.Picker picker){open(a,picker,false);}
    static void open(SettingsActivity a,MoonStudio.Picker picker,boolean standalone){
        SharedPreferences p=AccountAppearance.prefs(a);
        LinearLayout form=new LinearLayout(a);form.setOrientation(LinearLayout.VERTICAL);
        int u=dp(a,16);form.setPadding(u,u,u,0);
        Switch enabled=new Switch(a);enabled.setText(MoonLang.ui("Свои пузыри"));enabled.setChecked(standalone||p.getBoolean(KEY,false));form.addView(enabled);
        int[] preset={standalone?-1:p.getInt(MoonChat.PRESET,-1)};
        if(!standalone){
            TextView title=new TextView(a);
            title.setText(Text.pick("Готовые стили для исходящих","Стилі для вихідних","Outgoing styles"));
            title.setPadding(0,u,0,u/2);form.addView(title);
            RadioGroup choices=new RadioGroup(a);
            for(int i=0;i<6;i++){
                RadioButton item=new RadioButton(a);item.setId(View.generateViewId());
                item.setText(MoonChat.style(i).title);
                Drawable preview=new SpeechArt(i,a.getResources().getDisplayMetrics().density,true);
                item.setCompoundDrawablesWithIntrinsicBounds(null,null,preview,null);
                choices.addView(item);
                if(preset[0]==i)item.setChecked(true);
            }
            choices.setOnCheckedChangeListener((group,id)->{
                if(id!=View.NO_ID){preset[0]=group.indexOfChild(group.findViewById(id));enabled.setChecked(false);}
            });
            enabled.setOnCheckedChangeListener((v,on)->{if(on){preset[0]=-1;choices.clearCheck();}});
            form.addView(choices);
        }
        String[] sides={MoonLang.ui("Входящие"),MoonLang.ui("Исходящие")};
        int[] colors={colour(p,0),colour(p,1)};
        SeekBar shape=new SeekBar(a);shape.setMax(2);shape.setProgress(p.getInt(KEY+".style",0));
        TextView[] samples={new TextView(a),new TextView(a)};
        String[] old={MoonBubblePhoto.id(p,0),MoonBubblePhoto.id(p,1)};
        String[] photos=old.clone();
        boolean[] closed={false};
        Button[] clear=new Button[2];
        Runnable update=()->{
            for(int i=0;i<2;i++){
                samples[i].setBackground(face(a,i,colors[i],shape.getProgress(),photos[i]));
                samples[i].setTextColor(photos[i].isEmpty()?Md3.ink(colors[i]|0xff000000):Color.WHITE);
                clear[i].setVisibility(photos[i].isEmpty()?View.GONE:View.VISIBLE);
            }
        };
        for(int i=0;i<2;i++){
            int side=i;TextView v=samples[i];v.setText(sides[i]+"  ✎");v.setTextSize(17);
            v.setPadding(u,u*3/4,u,u*3/4);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
            lp.gravity=i==0?Gravity.LEFT:Gravity.RIGHT;lp.topMargin=u;form.addView(v,lp);
            LinearLayout actions=new LinearLayout(a);
            actions.setGravity(lp.gravity);
            Button choose=new Button(a);choose.setText(MoonLang.ui("Выбрать фото"));
            clear[i]=new Button(a);clear[i].setText(MoonLang.ui("Убрать фото"));
            actions.addView(choose);actions.addView(clear[i]);form.addView(actions);
            choose.setOnClickListener(t->MoonBubblePhoto.choose(a,id->{
                if(closed[0]){MoonBubblePhoto.discard(a,id);return;}
                if(!photos[side].equals(old[side]))MoonBubblePhoto.discard(a,photos[side]);
                photos[side]=id;enabled.setChecked(true);update.run();
            }));
            clear[i].setOnClickListener(t->{
                if(!photos[side].equals(old[side]))MoonBubblePhoto.discard(a,photos[side]);
                photos[side]="";update.run();
            });
            v.setOnClickListener(t->picker.edit(sides[side],colors[side],c->{colors[side]=c;enabled.setChecked(true);update.run();}));
        }
        TextView tip=new TextView(a);tip.setPadding(0,u,0,u);tip.setText(MoonLang.ui("Нажми на пузырь, чтобы выбрать цвет. Ползунок меняет форму."));
        form.addView(tip);form.addView(shape);update.run();
        shape.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){if(user)enabled.setChecked(true);update.run();}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        ScrollView scroll=new ScrollView(a);scroll.addView(form);
        boolean[] saved={false};
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(MoonLang.ui("Пузыри сообщений")).setView(scroll)
            .setPositiveButton(MoonLang.ui("Сохранить"),(d,w)->{
                p.edit().putInt(MoonChat.PRESET,preset[0]).putBoolean(KEY,enabled.isChecked())
                    .putString(MoonBubblePhoto.key(0),photos[0]).putString(MoonBubblePhoto.key(1),photos[1])
                    .putInt(KEY+0,colors[0]).putInt(KEY+1,colors[1]).putInt(KEY+".style",shape.getProgress()).apply();
                saved[0]=true;
            }).setNegativeButton(android.R.string.cancel,null).create();
        dialog.setOnDismissListener(d->{
            closed[0]=true;
            if(standalone)a.finish();
            for(int i=0;i<2;i++)if(!old[i].equals(photos[i]))MoonBubblePhoto.discard(a,saved[0]?old[i]:photos[i]);
        });
        dialog.show();
    }
}
