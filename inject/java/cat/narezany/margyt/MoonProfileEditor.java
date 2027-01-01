package cat.narezany.margyt;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

final class MoonProfileEditor {
    private final Activity host;
    private final MoonStudio.Picker picker;
    private final Dialog dialog;
    private final LinearLayout body;
    private final int[] p;
    private final float dp;
    private Preview preview;
    private int px(float n){return Math.round(n*dp);}

    MoonProfileEditor(Activity a,MoonStudio.Picker colour){
        host=a;picker=colour;dp=a.getResources().getDisplayMetrics().density;
        p=MoonProfile.settings(a).clone();
        dialog=new Dialog(a,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout root=new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);if(Design.glass())root.setBackground(GlassBackdrop.page(0xff121415));else root.setBackgroundColor(0xff121415);
        root.setPadding(px(18),px(38),px(18),px(26));
        dialog.setContentView(root);
        LinearLayout title=new LinearLayout(a);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(text(MoonLang.ui("Профиль"),25),new LinearLayout.LayoutParams(0,-2,1));
        title.addView(button(MoonLang.ui("Закрыть"),dialog::dismiss));root.addView(title);
        preview=new Preview(a);
        root.addView(preview,new LinearLayout.LayoutParams(-1,px(122)));
        ScrollView scroll=new ScrollView(a);
        body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout actions=new LinearLayout(a);
        actions.addView(button(MoonLang.ui("Сбросить"),()->preset(MoonProfile.DEFAULT)),new LinearLayout.LayoutParams(0,-2,1));
        TextView save=button(MoonLang.ui("Применить"),()->{
            MoonProfile.save(host,p);dialog.dismiss();
            Toast.makeText(host,MoonLang.ui("Стиль профилей сохранён"),Toast.LENGTH_SHORT).show();
        });
        save.setTextColor(Color.BLACK);if(Design.glass())save.setBackground(new MoonGlass(save,null,0xffeeeeee,0xff121415,px(22)));else save.setBackgroundColor(0xffeeeeee);
        actions.addView(save,new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
        render();dialog.show();
    }
    private TextView text(String title,int size){
        TextView t=new TextView(host);t.setText(title);t.setTextColor(0xfff1f3f4);t.setTextSize(size);
        t.setPadding(px(6),px(10),px(6),px(8));return t;
    }
    private TextView button(String title,Runnable run){
        TextView t=text(title,15);t.setMinHeight(px(48));t.setGravity(Gravity.CENTER);
        if(Design.glass())t.setBackground(new MoonGlass(t,null,0xff232627,0xff121415,px(20)));
        t.setOnClickListener(v->run.run());return t;
    }
    private void preset(int[] preset){
        System.arraycopy(preset,0,p,0,p.length);render();
    }
    private void render(){
        body.removeAllViews();preview.invalidate();
        body.addView(button(MoonLang.ui("Переместить элементы пальцем   ›"),()->MoonArrange.menu(host)));
        body.addView(button(MoonLang.ui("Выбрать фон профиля   ›"),()->MoonWalls.open(host)));
        TextView note=text(MoonLang.ui("Предпросмотр. Изменения видны только тебе во всех профилях на этом телефоне."),14);
        note.setTextColor(0xffb5babd);body.addView(note);
        LinearLayout presets=new LinearLayout(host);
        String[] names={MoonLang.ui("Графит"),MoonLang.ui("Мята"),MoonLang.ui("Океан")};
        int[][] styles={{0xff98a6b0,7,10,1,90,1,0,105,1,0,1},
            {0xff36b68e,12,22,0,95,3,1,106,1,1,0},{0xff4b9de0,10,26,2,100,3,0,110,1,1,2}};
        for(int i=0;i<names.length;i++){
            int n=i;
            TextView t=button(names[i],()->preset(styles[n]));
            t.setTextColor(styles[i][0]);
            presets.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        }
        body.addView(presets);
        TextView accent=button(MoonLang.ui("Выбрать цвет оформления"),()->picker.edit(MoonLang.ui("Цвет профиля"),p[0],value->{
            p[0]=value|0xff000000;render();
        }));
        GradientDrawable swatch=new GradientDrawable();swatch.setShape(GradientDrawable.OVAL);
        swatch.setColor(p[0]);swatch.setSize(px(26),px(26));
        accent.setCompoundDrawablesWithIntrinsicBounds(swatch,null,null,null);
        body.addView(accent);
        body.addView(text(MoonLang.ui("Шапка"),20));
        slider(MoonLang.ui("Тонировка"),1,0,18,"%");
        slider(MoonLang.ui("Скругление"),2,0,36," dp");
        slider(MoonLang.ui("Обводка"),3,0,3," dp");
        options(MoonLang.ui("Отступы"),10,MoonLang.ui("Обычные"),MoonLang.ui("Плотные"),MoonLang.ui("Широкие"));
        body.addView(text(MoonLang.ui("Аватар"),20));
        slider(MoonLang.ui("Размер"),4,75,110,"%");
        slider(MoonLang.ui("Толщина кольца"),5,0,5," dp");
        options(MoonLang.ui("Кольцо"),6,MoonLang.ui("Сплошное"),MoonLang.ui("Пунктир"));
        body.addView(text(MoonLang.ui("Статистика"),20));
        slider(MoonLang.ui("Размер чисел"),7,85,115,"%");
        options(MoonLang.ui("Шрифт"),8,MoonLang.ui("Исходный"),MoonLang.ui("Жирный"));
        options(MoonLang.ui("Цвет чисел"),9,MoonLang.ui("Исходный"),MoonLang.ui("Акцент"));
    }
    private void slider(String title,int i,int min,int max,String suffix){
        TextView t=text(title+"   "+p[i]+suffix,15);body.addView(t);
        SeekBar seek=new SeekBar(host);
        seek.setMax(max-min);seek.setProgress(p[i]-min);
        seek.setContentDescription(title);
        change(seek,v->{p[i]=min+v;t.setText(title+"   "+p[i]+suffix);preview.invalidate();});
        body.addView(seek,new LinearLayout.LayoutParams(-1,px(42)));
    }
    private static void change(SeekBar s,IntConsumer action){
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int v,boolean user){action.accept(v);}
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
        });
    }
    private void options(String label,int index,String... names){
        body.addView(text(label,15));
        LinearLayout group=new LinearLayout(host);body.addView(group);
        for(int i=0;i<names.length;i++){
            final int k=i;
            TextView option=button(names[i],()->{
                p[index]=k;for(int n=0;n<group.getChildCount();n++)select((TextView)group.getChildAt(n),n==k);
                preview.invalidate();
            });
            option.setTextSize(13);select(option,i==p[index]);group.addView(option,new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    private void select(TextView t,boolean on){
        t.setSelected(on);if(Design.glass())t.setBackground(new MoonGlass(t,null,on?0xffe6e9eb:0xff232627,0xff121415,px(18)));else t.setBackgroundColor(on?0xffe6e9eb:0xff232627);t.setTextColor(on?0xff101213:0xffced2d5);
    }
    private final class Preview extends View {
        private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
        Preview(Activity a){super(a);setContentDescription(MoonLang.ui("Предпросмотр профиля"));}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),mid=getHeight()/2f;
            float radius=px(31)*p[4]/100f,x=px(46);
            brush.setColor(0xff34383a);c.drawCircle(x,mid,radius,brush);
            brush.setTextAlign(Paint.Align.CENTER);brush.setColor(Color.WHITE);
            brush.setTypeface(Typeface.DEFAULT_BOLD);brush.setTextSize(radius*.85f);
            c.drawText("M",x,mid+radius*.30f,brush);
            GradientDrawable ring=MoonProfile.surface(p,MoonProfile.AVATAR,dp);
            ring.setBounds((int)(x-radius),(int)(mid-radius),(int)(x+radius),(int)(mid+radius));ring.draw(c);
            float left=px(86),space=(w-left-px(4))/3;
            float gap=px(p[10]==0?17:p[10]==1?12:22);
            brush.setTextSize(px(16));c.drawText("@Mihasil_rbx",left+space*1.5f,mid-gap,brush);
            String[] titles={MoonLang.ui("Подписки"),MoonLang.ui("Подписчики"),MoonLang.ui("Лайки")},counts={"42","1 280","32K"};
            for(int i=0;i<3;i++){
                float center=left+space*(i+.5f);
                brush.setColor(p[9]==1?p[0]:Color.WHITE);
                brush.setTypeface(p[8]==1?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
                brush.setTextSize(px(14)*p[7]/100f);c.drawText(counts[i],center,mid+px(8),brush);
                brush.setColor(0xffb4bdc1);brush.setTypeface(Typeface.DEFAULT);
                brush.setTextSize(Math.min(px(10),space/6.6f));c.drawText(titles[i],center,mid+px(9)+gap,brush);
            }
            GradientDrawable header=MoonProfile.surface(p,MoonProfile.HEADER,dp);
            header.setBounds(0,px(4),getWidth(),getHeight()-px(4));header.draw(c);
        }
    }

    static void navigation(Activity host){
        float dp=host.getResources().getDisplayMetrics().density;
        LinearLayout panel=new LinearLayout(host);panel.setOrientation(LinearLayout.VERTICAL);
        int padding=Math.round(20*dp);panel.setPadding(padding,padding,padding,padding);
        int[] percent={NavBar.lengthPercent()};
        TextView value=new TextView(host);panel.addView(value);
        View preview=new View(host){
            final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                float side=8*dp,h=getHeight()/2f;
                paint.setColor(0xff51565a);c.drawRoundRect(side,h-17*dp,getWidth()-side,h+17*dp,17*dp,17*dp,paint);
                float lens=MoonWidth.lens((getWidth()-2*side)/5,dp*.55f,percent[0]);
                float x=getWidth()*.5f;
                paint.setColor(0x756ed7c2);c.drawRoundRect(x-lens,h-22*dp,x+lens,h+22*dp,22*dp,22*dp,paint);
                paint.setColor(0xffeeeeee);
                for(int i=0;i<5;i++)c.drawCircle(side+(getWidth()-2*side)*(i+.5f)/5,h,dp*(i==0?5:3),paint);
            }
        };
        panel.addView(preview,new LinearLayout.LayoutParams(-1,Math.round(dp*62)));
        SeekBar seek=new SeekBar(host);seek.setMax(125);
        seek.setContentDescription(MoonLang.ui("Длина линзы при удержании"));
        seek.setProgress((percent[0]==0?100:percent[0])-65);
        Runnable show=()->{value.setText(percent[0]==0?MoonLang.ui("Линза · 100%"):MoonLang.ui("Линза · ")+percent[0]+"%");preview.invalidate();};
        change(seek,v->{percent[0]=65+v;show.run();});show.run();
        panel.addView(seek,new LinearLayout.LayoutParams(-1,Math.round(dp*48)));
        TextView help=new TextView(host);
        help.setText(MoonLang.ui("Зажми вкладку и веди пальцем по панели. Меняется только длина стеклянной линзы под пальцем. Для этого включи «Жидкое стекло» и нижнюю панель мода."));
        panel.addView(help);
        new AlertDialog.Builder(host).setTitle(MoonLang.ui("Длина линзы при удержании")).setView(panel)
          .setPositiveButton(MoonLang.ui("Применить"),(d,i)->NavBar.lengthPercent(percent[0]))
          .setNeutralButton(MoonLang.ui("Сбросить"),(d,i)->NavBar.lengthPercent(0))
          .setNegativeButton(MoonLang.ui("Отмена"),null).show();
    }
}
