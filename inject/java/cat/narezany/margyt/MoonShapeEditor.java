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
    private final Activity host;
    private final Skin skin;
    private final SharedPreferences prefs;
    private final int[] choice=new int[3];
    private final String[] art=new String[3];
    private final LinearLayout list;

    MoonShapeEditor(Activity host,SharedPreferences prefs,LinearLayout body){
        this.host=host;
        skin=((SettingsActivity)host).studioSkin();
        this.prefs=prefs;
        list=column();
        body.addView(list,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<3;i++){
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
        bg.setColor(colour);bg.setCornerRadius(dp(10));v.setBackground(bg);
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
        list.addView(text("Формы кнопок в ленте",19,skin.text));
        for(int i=0;i<3;i++){
            final int k=i;
            LinearLayout row=new LinearLayout(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12),dp(4),dp(4),dp(4));
            row.addView(sample(i,choice[i]),dp(34),dp(34));
            LinearLayout labels=column();
            labels.addView(text(MoonShapes.BUTTONS[i],16,skin.text));
            TextView detail=text(MoonShapes.NAMES[choice[i]],13,skin.muted());
            detail.setPadding(dp(10),0,0,dp(8));labels.addView(detail);
            row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(text("›",24,skin.muted()));
            if(Design.glass())row.setBackground(new MoonGlass(row,null,skin.card,skin.page,dp(16)));
            else surface(row,skin.card);
            row.setOnClickListener(v->choose(k));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin=dp(4);
            list.addView(row,params);
        }
        TextView save=text("Применить формы",16,skin.page);
        surface(save,skin.text);save.setGravity(Gravity.CENTER);save.setMinHeight(dp(48));
        save.setOnClickListener(v->apply());
        list.addView(save,new LinearLayout.LayoutParams(-1,-2));
        list.addView(text("Выбор сохраняется сразу. Чтобы убрать форму, выбери «По умолчанию».",13,skin.muted()));
    }
    void apply(){
        MoonShapes.apply(prefs,choice,art);
        Toast.makeText(host,"Формы кнопок сохранены",Toast.LENGTH_SHORT).show();
    }
    private void choose(int index){
        ScrollView scroll=new ScrollView(host);
        LinearLayout items=column();
        items.setPadding(dp(12),dp(10),dp(12),dp(10));
        items.setBackgroundColor(skin.page);scroll.addView(items);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(MoonShapes.BUTTONS[index])
            .setView(scroll).setNegativeButton("Отмена",null).create();
        for(int n=0;n<=MoonShapes.CUSTOM;n++){
            final int id=n;
            if(id==MoonShapes.CUSTOM&&art[index].isEmpty())continue;
            LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12),dp(8),dp(8),dp(8));
            row.addView(sample(index,id),dp(30),dp(30));
            row.addView(text(MoonShapes.NAMES[id],16,skin.text),new LinearLayout.LayoutParams(0,-2,1));
            if(choice[index]==id){surface(row,skin.card);row.addView(text("✓",18,skin.text));}
            row.setOnClickListener(v->{choice[index]=id;MoonShapes.apply(prefs,choice,art);render();dialog.dismiss();});
            items.addView(row);
        }
        TextView draw=text(art[index].isEmpty()?"Нарисовать свою форму":"Изменить свой рисунок",16,skin.page);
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
        TextView eraser=text("Ластик",14,Color.WHITE);
        TextView undo=text("Назад",14,Color.WHITE);
        TextView clear=text("Очистить",14,Color.WHITE);
        for(TextView t:new TextView[]{eraser,undo,clear}){
            t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));
            controls.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        }
        eraser.setOnClickListener(v->{board.erase=!board.erase;eraser.setText(board.erase?"Кисть":"Ластик");});
        undo.setOnClickListener(v->board.undo());
        clear.setOnClickListener(v->board.clear());
        SeekBar brush=new SeekBar(host);brush.setMax(5);brush.setProgress(2);
        brush.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean user){board.radius=value;}
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        body.addView(text("Толщина линии",14,0xffc7c9cb));
        body.addView(brush,new LinearLayout.LayoutParams(-1,dp(44)));
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(MoonShapes.BUTTONS[index]+" · Своя форма")
            .setView(scroll).setNegativeButton("Отмена",null).setPositiveButton("Готово",null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            String mask=new String(board.cells);
            if(mask.indexOf('1')<0){
                Toast.makeText(host,"Сначала нарисуй форму",Toast.LENGTH_SHORT).show();return;
            }
            art[index]=mask;choice[index]=MoonShapes.CUSTOM;MoonShapes.apply(prefs,choice,art);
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
            setContentDescription("Поле для рисования формы");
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
