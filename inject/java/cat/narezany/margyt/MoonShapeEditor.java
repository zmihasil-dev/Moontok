package cat.narezany.margyt;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.ArrayDeque;
import java.util.Arrays;

final class MoonShapeEditor {
    private final SettingsActivity host;
    private final MoonStudio.Picker picker;
    private final Skin skin;
    private final SharedPreferences prefs;
    private final int[] choice=new int[4];
    private final String[] art=new String[4];
    private final LinearLayout list;

    MoonShapeEditor(SettingsActivity host,SharedPreferences prefs,LinearLayout body,MoonStudio.Picker picker){
        this.picker=picker;
        this.host=host;
        skin=host.studioSkin();
        this.prefs=prefs;
        list=column();
        body.addView(list,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<4;i++){
            choice[i]=MoonShapes.choice(prefs,i);
            art[i]=MoonShapes.drawing(prefs,i);
        }
        render();
    }
    private int dp(int value){return Math.round(value*host.getResources().getDisplayMetrics().density);}
    private LinearLayout column(){
        LinearLayout l=new LinearLayout(host);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private TextView text(String title,int size,int colour){
        TextView t=new TextView(host);
        t.setText(title);t.setTextColor(colour);t.setTextSize(size);
        t.setPadding(dp(10),dp(8),dp(10),dp(8));
        return t;
    }
    private void surface(View v,int colour){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(colour);bg.setCornerRadius(dp(10));if(Design.glass())v.setBackground(new MoonGlass(v,null,colour,skin.page,dp(16)));else v.setBackground(bg);
    }
    private View sample(int index,int selected){
        Path path=MoonShapes.make(selected,art[index]);
        final Path icon=path==null?Md3.glyph(index):path;
        return new View(host){
            final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                float scale=Math.min(getWidth(),getHeight())/24f;
                c.scale(scale,scale);
                paint.setColor(skin.text);
                c.drawPath(icon,paint);
            }
        };
    }
    private void render(){
        list.removeAllViews();
        list.addView(text(MoonLang.ui("Выбери кнопку для настройки"),15,skin.muted()));
        for(int i=0;i<4;i++){
            final int k=i;
            LinearLayout row=new LinearLayout(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12),dp(4),dp(4),dp(4));
            row.addView(preview(i),dp(34),dp(34));
            LinearLayout labels=column();
            labels.addView(text(MoonShapes.BUTTONS[i],16,skin.text));
            TextView detail=text((MoonIcons.get(i)!=null?MoonLang.ui("Своя картинка"):MoonShapes.NAMES[choice[i]])+" · "+MoonBurst.NAMES[MoonBurst.mode(host,i)],13,skin.muted());
            detail.setPadding(dp(10),0,0,dp(8));labels.addView(detail);
            row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(text("›",24,skin.muted()));
            if(Design.glass())row.setBackground(new MoonGlass(row,null,skin.card,skin.page,dp(16)));
            else surface(row,skin.card);
            row.setOnClickListener(v->options(k));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin=dp(4);
            list.addView(row,params);
        }
        option(list,MoonLang.ui("Лайк двойным тапом"),()->MoonHeart.choose(host,this::render));
        list.addView(text(MoonLang.ui("Настройки сохраняются сразу. Для прозрачных иконок выбирай PNG."),13,skin.muted()));
    }
    private View preview(int index){
        Bitmap photo=MoonIcons.get(index);
        if(photo==null)return sample(index,choice[index]);
        ImageView image=new ImageView(host);image.setImageBitmap(photo);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);return image;
    }
    private TextView option(LinearLayout column,String title,Runnable run){
        TextView v=text(title,16,skin.text);
        v.setMinHeight(dp(50));v.setGravity(Gravity.CENTER_VERTICAL);
        if(Design.glass())MoonGlass.row(v,dp(18));
        v.setOnClickListener(t->run.run());
        column.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;
    }
    private void options(int i){
        ScrollView scroll=new ScrollView(host);
        LinearLayout items=column();
        items.setPadding(dp(16),dp(10),dp(16),dp(8));items.setBackgroundColor(skin.page);
        scroll.addView(items);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(MoonShapes.BUTTONS[i])
                .setView(scroll).setPositiveButton(MoonLang.ui("Готово"),null).create();
        FrameLayout stage=new FrameLayout(host);
        surface(stage,skin.card);
        stage.addView(preview(i),new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.CENTER));
        items.addView(stage,new LinearLayout.LayoutParams(-1,dp(112)));
        stage.setContentDescription(MoonLang.ui("Предпросмотр эффекта"));
        stage.setOnClickListener(v->{
            if(MoonBurst.mode(host,i)==0)Toast.makeText(host,MoonLang.ui("Сначала выбери эффект"),Toast.LENGTH_SHORT).show();
            else MoonBurst.show(v,i);
        });
        items.addView(text(MoonLang.ui("Нажми на иконку для проверки эффекта"),13,skin.muted()));
        option(items,MoonIcons.get(i)==null?MoonLang.ui("Выбрать картинку"):MoonLang.ui("Заменить картинку"),()->{
            dialog.dismiss();MoonIcons.pick(host,i,()->{render();options(i);});
        });
        if(MoonIcons.get(i)!=null)option(items,MoonLang.ui("Убрать картинку"),()->{
            MoonIcons.clear(host,i);dialog.dismiss();render();options(i);
        });
        option(items,MoonLang.ui("Выбрать форму или нарисовать"),()->{dialog.dismiss();choose(i);});
        int mode=MoonBurst.mode(host,i);
        TextView fx=option(items,MoonLang.ui("Эффект · ")+MoonBurst.NAMES[mode],()->{});
        fx.setOnClickListener(v->new AlertDialog.Builder(host).setTitle(MoonLang.ui("Эффект нажатия"))
            .setSingleChoiceItems(MoonBurst.NAMES,MoonBurst.mode(host,i),(d,n)->{
                MoonBurst.set(host,i,n,MoonBurst.ink(host,i));
                d.dismiss();fx.setText(MoonLang.ui("Эффект · ")+MoonBurst.NAMES[n]);render();
                stage.postDelayed(()->MoonBurst.show(stage,i),180);
            }).show());
        TextView colour=option(items,MoonLang.ui("Цвет эффекта"),()->{});
        swatch(colour,i);
        colour.setOnClickListener(v->picker.edit(MoonLang.ui("Цвет эффекта"),MoonBurst.ink(host,i),value->{
            MoonBurst.set(host,i,MoonBurst.mode(host,i),value);swatch(colour,i);
            stage.postDelayed(()->MoonBurst.show(stage,i),180);
        }));
        option(items,MoonLang.ui("Сбросить эту кнопку"),()->{
            choice[i]=0;MoonIcons.clear(host,i);MoonBurst.reset(host,i);
            MoonShapes.apply(prefs,choice,art);dialog.dismiss();render();
        });
        dialog.show();
    }
    private void swatch(TextView row,int i){
        GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);
        dot.setColor(MoonBurst.ink(host,i));dot.setStroke(dp(1),skin.muted());
        dot.setBounds(0,0,dp(24),dp(24));row.setCompoundDrawables(null,null,dot,null);
    }
    private void choose(int index){
        ScrollView scroll=new ScrollView(host);
        LinearLayout items=column();
        items.setPadding(dp(12),dp(10),dp(12),dp(10));
        items.setBackgroundColor(skin.page);scroll.addView(items);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(MoonShapes.BUTTONS[index])
            .setView(scroll).setNegativeButton(MoonLang.ui("Отмена"),null).create();
        for(int n=0;n<=MoonShapes.CUSTOM;n++){
            final int id=n;
            if(id==MoonShapes.CUSTOM&&art[index].isEmpty())continue;
            LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12),dp(8),dp(8),dp(8));
            row.addView(sample(index,id),dp(30),dp(30));
            row.addView(text(MoonShapes.NAMES[id],16,skin.text),new LinearLayout.LayoutParams(0,-2,1));
            if(MoonIcons.get(index)==null&&choice[index]==id){surface(row,skin.card);row.addView(text("✓",18,skin.text));}
            row.setOnClickListener(v->{MoonIcons.clear(host,index);choice[index]=id;MoonShapes.apply(prefs,choice,art);render();dialog.dismiss();});
            items.addView(row);
        }
        TextView draw=text(art[index].isEmpty()?MoonLang.ui("Нарисовать свою форму"):MoonLang.ui("Изменить свой рисунок"),16,skin.page);
        surface(draw,skin.text);draw.setMinHeight(dp(48));draw.setGravity(Gravity.CENTER);
        draw.setOnClickListener(v->{dialog.dismiss();draw(index);});
        items.addView(draw,0,new LinearLayout.LayoutParams(-1,-2));
        dialog.show();
    }
    private void draw(int index){
        ScrollView scroll=new ScrollView(host);
        LinearLayout body=column();body.setPadding(dp(12),dp(10),dp(12),dp(8));
        body.setBackgroundColor(0xff171819);scroll.addView(body);
        Board board=new Board(host,art[index]);
        body.addView(board,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout controls=new LinearLayout(host);
        body.addView(controls);
        TextView eraser=text(MoonLang.ui("Ластик"),14,Color.WHITE);
        TextView undo=text(MoonLang.ui("Назад"),14,Color.WHITE);
        TextView clear=text(MoonLang.ui("Очистить"),14,Color.WHITE);
        for(TextView t:new TextView[]{eraser,undo,clear}){
            t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));
            controls.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        }
        eraser.setOnClickListener(v->{board.erase=!board.erase;eraser.setText(board.erase?MoonLang.ui("Кисть"):MoonLang.ui("Ластик"));});
        undo.setOnClickListener(v->board.undo());
        clear.setOnClickListener(v->board.clear());
        SeekBar brush=new SeekBar(host);brush.setMax(5);brush.setProgress(2);
        brush.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean user){board.radius=value;}
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        body.addView(text(MoonLang.ui("Толщина линии"),14,0xffc7c9cb));
        body.addView(brush,new LinearLayout.LayoutParams(-1,dp(44)));
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(MoonShapes.BUTTONS[index]+MoonLang.ui(" · Своя форма"))
            .setView(scroll).setNegativeButton(MoonLang.ui("Отмена"),null).setPositiveButton(MoonLang.ui("Готово"),null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            String mask=new String(board.cells);
            if(mask.indexOf('1')<0){
                Toast.makeText(host,MoonLang.ui("Сначала нарисуй форму"),Toast.LENGTH_SHORT).show();return;
            }
            MoonIcons.clear(host,index);art[index]=mask;choice[index]=MoonShapes.CUSTOM;MoonShapes.apply(prefs,choice,art);
            render();dialog.dismiss();
        });
    }

    private static final class Board extends View {
        static final int N=MoonShapes.SIZE;
        char[] cells=new char[N*N];
        final ArrayDeque<char[]> history=new ArrayDeque<>();
        final Paint paint=new Paint();
        int lastX,lastY,radius=2;
        boolean erase;
        Board(Context context,String initial){
            super(context);
            if(initial.length()==cells.length)cells=initial.toCharArray();else Arrays.fill(cells,'0');
            setContentDescription(MoonLang.ui("Поле для рисования формы"));
        }
        void remember(){
            if(history.size()>=32)history.removeFirst();
            history.addLast(cells.clone());
        }
        void undo(){if(!history.isEmpty()){cells=history.removeLast();invalidate();}}
        void clear(){remember();Arrays.fill(cells,'0');invalidate();}
        @Override protected void onMeasure(int w,int h){
            int size=MeasureSpec.getSize(w);
            setMeasuredDimension(size,size);
        }
        @Override protected void onDraw(Canvas c){
            c.drawColor(0xff292b2e);
            float step=getWidth()/(float)N;
            paint.setColor(0xff383a3d);
            for(int i=1;i<N;i++){
                c.drawLine(i*step,0,i*step,getHeight(),paint);
                c.drawLine(0,i*step,getWidth(),i*step,paint);
            }
            paint.setColor(Color.WHITE);
            for(int i=0;i<cells.length;i++)if(cells[i]=='1'){
                float x=(i%N)*step,y=(i/N)*step;
                c.drawRect(x,y,x+step,y+step,paint);
            }
        }
        private void stamp(int x,int y){
            for(int j=Math.max(0,y-radius);j<=Math.min(N-1,y+radius);j++)
                for(int i=Math.max(0,x-radius);i<=Math.min(N-1,x+radius);i++)
                    if((i-x)*(i-x)+(j-y)*(j-y)<=radius*radius)cells[j*N+i]=erase?'0':'1';
        }
        @Override public boolean onTouchEvent(MotionEvent event){
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_CANCEL){getParent().requestDisallowInterceptTouchEvent(false);return true;}
            int x=Math.min(N-1,Math.max(0,(int)(event.getX()*N/getWidth())));
            int y=Math.min(N-1,Math.max(0,(int)(event.getY()*N/getHeight())));
            if(action==MotionEvent.ACTION_DOWN){
                getParent().requestDisallowInterceptTouchEvent(true);
                remember();lastX=x;lastY=y;
            }
            int steps=Math.max(1,Math.max(Math.abs(x-lastX),Math.abs(y-lastY)));
            for(int i=1;i<=steps;i++)stamp(lastX+(x-lastX)*i/steps,lastY+(y-lastY)*i/steps);
            lastX=x;lastY=y;invalidate();
            if(action==MotionEvent.ACTION_UP)getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
    }
}
