package cat.narezany.margyt;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.net.*;
import java.io.*;

final class MoonWalls {
    static final int PROFILE=0x6d71, COMMENTS=0x6d72;
    private static final int TAG=0x7e0c0753;
    private static final Set<View> columns=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final android.util.LruCache<String,Bitmap> images=new android.util.LruCache<String,Bitmap>(16*1024*1024){
        protected int sizeOf(String key,Bitmap image){return image.getByteCount();}
    };
    private static final Set<String> loading=new HashSet<>();
    private static final LinkedHashMap<String,Long> failures=new LinkedHashMap<>();
    private static final int MAX=8*1024*1024;
    private static int revision;
    private static Bitmap comments;
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("moon_walls",0);}
    private static String own(){
        String id=Account.liveId();
        return id!=null&&id.matches("[0-9]{1,24}")?"profile_"+id:"";
    }
    private static File path(Context c,String key){return new File(c.getFilesDir(),"moon_"+key+".jpg");}
    private static byte[] bytes(InputStream in)throws IOException{
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[16384];
        for(int n;(n=in.read(chunk))!=-1;){
            if(data.size()+n>MAX)throw new IOException();
            data.write(chunk,0,n);
        }
        return data.toByteArray();
    }
    private static Bitmap decode(byte[] data)throws IOException{
        BitmapFactory.Options opt=new BitmapFactory.Options();
        opt.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,opt);
        int w=opt.outWidth,h=opt.outHeight;
        if(w<1||h<1||w>20000||h>20000||(long)w*h>80000000)throw new IOException();
        if(Build.VERSION.SDK_INT>=28)return Modern.read(data);
        opt.inJustDecodeBounds=false;
        opt.inSampleSize=1;
        while(Math.max(w,h)/opt.inSampleSize>1440)opt.inSampleSize*=2;
        Bitmap image=BitmapFactory.decodeByteArray(data,0,data.length,opt);
        if(image==null)throw new IOException();
        return image;
    }
    private static final class Modern {
        static Bitmap read(byte[] data)throws IOException{
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(data)),(d,info,src)->{
                int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                float scale=Math.min(1f,1440f/Math.max(w,h));
                d.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
        }
    }
    private static Bitmap download(String file)throws IOException{
        HttpURLConnection conn=(HttpURLConnection)new URL(MoonLink.address(file)).openConnection();
        try{
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(7000);conn.setReadTimeout(10000);
            if(conn.getResponseCode()!=200||conn.getContentLength()>MAX)throw new IOException();
            String mime=conn.getContentType();
            if(mime==null||!mime.startsWith("image/"))throw new IOException();
            try(InputStream in=conn.getInputStream()){return decode(bytes(in));}
        }finally{conn.disconnect();}
    }
    private static Bitmap load(Context c,String key){
        if(key.isEmpty())return null;
        Bitmap cached=images.get(key);
        if(cached!=null)return cached;
        if(loading.contains(key)||key.startsWith("public:")&&loading.size()>=4)return null;
        Long until=failures.get(key);
        if(until!=null&&until>SystemClock.elapsedRealtime())return null;
        loading.add(key);
        Context app=c.getApplicationContext();
        Net.away("wallpaper",()->{
            Bitmap result=null;
            try{
                if(key.startsWith("public:"))result=download(key.substring(7));
                else try(InputStream stream=new FileInputStream(path(app,key))){result=decode(bytes(stream));}
            }catch(Exception|OutOfMemoryError ignored){}
            Bitmap done=result;
            ui.post(()->{
                loading.remove(key);
                if(done!=null&&images.get(key)==null)images.put(key,done);
                else if(done==null){
                    if(failures.size()>=64)failures.remove(failures.keySet().iterator().next());
                    failures.put(key,SystemClock.elapsedRealtime()+120000);
                }
                refresh(app);
            });
        });
        return null;
    }
    static boolean hasComments(Context c){return prefs(c).getBoolean("comments",false);}
    static int revision(){return revision;}
    static void prepareComments(Context c){
        if(!hasComments(c)){comments=null;return;}
        comments=load(c,"comments");
    }
    private static final Paint photo=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private static final RectF dest=new RectF();
    private static void paint(Canvas canvas,Bitmap bitmap,float left,float top,float w,float h,int alpha){
        if(bitmap==null||w<1||h<1)return;
        float scale=Math.max(w/bitmap.getWidth(),h/bitmap.getHeight());
        float width=bitmap.getWidth()*scale,height=bitmap.getHeight()*scale;
        float x=left+(w-width)/2,y=top+(h-height)/2;
        dest.set(x,y,x+width,y+height);
        photo.setAlpha(alpha);
        canvas.save();canvas.clipRect(left,top,left+w,top+h);
        canvas.drawBitmap(bitmap,null,dest,photo);
        canvas.restore();
    }
    static void drawComments(Canvas canvas,View v,Path path){
        if(comments==null)return;
        canvas.save();canvas.clipPath(path);
        paint(canvas,comments,0,0,v.getWidth(),v.getHeight(),commentAlpha);
        canvas.restore();
    }
    private static int commentAlpha=90;
    private static final class Wall extends Drawable{
        final ViewGroup column;
        Drawable original;
        String uid="",file="",key="";
        Bitmap image;
        int opacity,headId;
        Wall(ViewGroup v){
            column=v;
            headId=v.getResources().getIdentifier("ti2","id",v.getContext().getPackageName());
        }
        void update(){
            Context c=column.getContext();
            SharedPreferences p=prefs(c);
            String mine=own();
            String next=!mine.isEmpty()&&mine.equals("profile_"+uid)&&p.getBoolean(mine,false)
                    ?mine:(!uid.isEmpty()&&!file.isEmpty()&&p.getBoolean("others",true)?"public:"+file:"");
            int strength=p.getInt("profileStrength",38)*255/100;
            Bitmap value=next.equals(key)&&image!=null?image:load(c,next);
            if(!next.equals(key)||image!=value||opacity!=strength){
                key=next;image=value;opacity=strength;column.invalidate();
            }
            Drawable background=column.getBackground();
            if(image!=null&&background!=this){
                original=background;
                setKeepingPadding(this);
            }else if(image==null&&background==this)setKeepingPadding(original);
        }
        void setKeepingPadding(Drawable d){
            int l=column.getPaddingLeft(),t=column.getPaddingTop(),r=column.getPaddingRight(),b=column.getPaddingBottom();
            column.setBackground(d);
            column.setPadding(l,t,r,b);
        }
        int start(){
            View header=headId==0?null:column.findViewById(headId);
            if(header==column)header=null;
            while(header!=null&&header.getParent()!=column)
                header=header.getParent() instanceof View?(View)header.getParent():null;
            if(header!=null&&header.getHeight()>0)return header.getBottom();
            for(int i=0;i<column.getChildCount();i++){
                View v=column.getChildAt(i);
                if(v.getVisibility()==View.VISIBLE&&v.getHeight()>0)return v.getBottom();
            }
            return column.getHeight();
        }
        @Override public void draw(Canvas canvas){
            Rect r=getBounds();
            if(original!=null){original.setBounds(r);original.draw(canvas);}
            if(image==null)return;
            int y=start();
            paint(canvas,image,0,y,r.width(),r.height()-y,opacity);
        }
        public void setAlpha(int a){}
        public void setColorFilter(ColorFilter f){}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static void bind(LinearLayout column,String uid,Object user){
        Wall wall=(Wall)column.getTag(TAG);
        if(wall==null){
            wall=new Wall(column);column.setTag(TAG,wall);columns.add(column);
            column.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
                public void onViewAttachedToWindow(View v){ProfileVerdict.apply(v);}
                public void onViewDetachedFromWindow(View v){
                    Wall state=(Wall)v.getTag(TAG);
                    state.image=null;
                    if(v.getBackground()==state)state.setKeepingPadding(state.original);
                }
            });
        }
        wall.uid=uid==null?"":uid;
        wall.file=MoonLink.read(NativeRead.string(NativeRead.get(user,"getSignature")));
        wall.update();
    }
    static boolean behind(View child){
        int y=0;
        for(int i=0;i<12&&child!=null;i++){
            Wall wall=(Wall)child.getTag(TAG);
            if(wall!=null)return wall.image!=null&&y>=wall.start();
            y+=child.getTop();
            child=child.getParent() instanceof View?(View)child.getParent():null;
        }
        return false;
    }
    private static void refresh(Context c){
        revision++;
        commentAlpha=prefs(c).getInt("commentStrength",32)*255/100;
        prepareComments(c);CommentStyle.refresh();
        for(View v:new ArrayList<>(columns)){
            if(v!=null&&v.isAttachedToWindow())((Wall)v.getTag(TAG)).update();
        }
    }

    private static void message(Activity a,String msg){Toast.makeText(a,msg,Toast.LENGTH_LONG).show();}
    private static boolean alive(Activity a){return !a.isFinishing()&&!a.isDestroyed();}
    private static String pending;
    private static void pick(Activity a,boolean profile){
        String key=profile?own():"comments";
        if(key.isEmpty()){message(a,"Сначала открой свой профиль TikTok");return;}
        pending=key;
        try{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            a.startActivityForResult(i,profile?PROFILE:COMMENTS);
        }catch(ActivityNotFoundException ex){message(a,"На устройстве нет выбора файлов");}
    }
    static void selected(Activity a,int request,Uri uri){
        String key=request==COMMENTS?"comments":pending;
        pending=null;
        if(key==null||(request==PROFILE&&!key.equals(own()))||!"content".equals(uri.getScheme())){
            message(a,"Выбери картинку ещё раз");return;
        }
        Net.away("wall import",()->{
            try(InputStream input=a.getContentResolver().openInputStream(uri)){
                Bitmap b=decode(bytes(input));
                ui.post(()->{if(alive(a))preview(a,b,key,null);});
            }catch(Exception|OutOfMemoryError ex){
                ui.post(()->message(a,"Не удалось открыть изображение. Выбери файл до 8 МБ"));
            }
        });
    }
    private static void save(Activity a,Bitmap b,String key){
        if(!"comments".equals(key)&&!key.equals(own()))return;
        Net.away("save wallpaper",()->{
            android.util.AtomicFile f=new android.util.AtomicFile(path(a,key));
            FileOutputStream out=null;
            try{
                out=f.startWrite();
                if(!b.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException();
                f.finishWrite(out);
            }catch(Exception ex){
                if(out!=null)f.failWrite(out);
                ui.post(()->message(a,"Не удалось сохранить картинку"));return;
            }
            ui.post(()->{
                images.put(key,b);failures.remove(key);
                prefs(a).edit().putBoolean(key,true).apply();
                for(View v:new ArrayList<>(columns)){
                    if(v!=null){Wall w=(Wall)v.getTag(TAG);if(key.equals(w.key))w.image=null;}
                }
                refresh(a);
                message(a,"Фон сохранён на устройстве");
            });
        });
    }
    private static int dp(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private static void preview(Activity a,Bitmap image,String key,String file){
        ImageView picture=new ImageView(a);
        picture.setImageBitmap(image);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout wrap=new LinearLayout(a);
        wrap.addView(picture,-1,dp(a,"comments".equals(key)?280:155));
        AlertDialog.Builder box=new AlertDialog.Builder(a).setView(wrap).setNegativeButton("Отмена",null);
        if(file==null){
            box.setTitle("comments".equals(key)?"Фон комментариев":"Фон моего профиля")
                .setPositiveButton("Установить у себя",(d,i)->save(a,image,key));
        }else{
            String code=MoonLink.code(file);
            box.setTitle("Общий фон профиля").setMessage("Добавь "+code+" в описание профиля TikTok. Метку увидят все, картинку — пользователи новой версии Moontok. Чтобы убрать фон, удали метку. Если установлен личный фон, он имеет приоритет на этом устройстве.")
                .setPositiveButton("Скопировать метку",(d,i)->{
                    ((ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Moontok",code));
                    message(a,"Метка скопирована. Вставь её в описание профиля TikTok");
                });
        }
        box.show();
    }
    private static void share(Activity a){
        EditText link=new EditText(a);
        link.setSingleLine(true);link.setHint("https://iili.io/…jpg");
        link.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Фон для всех в Moontok")
            .setMessage("1. Открой Freeimage.host и загрузи публичную картинку до 8 МБ. Сервис сторонний, не загружай личные фото. Сохрани свою ссылку удаления.\n\n2. Вставь сюда прямую ссылку iili.io (JPG, PNG или WebP).\n\n3. Проверь фон и добавь метку в описание TikTok. Само приложение описание не меняет.")
            .setView(link).setPositiveButton("Проверить",null).setNegativeButton("Назад",null)
            .setNeutralButton("Открыть сайт",null).show();
        dialog.getButton(-3).setOnClickListener(v->{
            try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://freeimage.host/")));}
            catch(ActivityNotFoundException ex){message(a,"Открой freeimage.host в браузере");}
        });
        dialog.getButton(-1).setOnClickListener(v->{
            String file=MoonLink.file(link.getText().toString());
            if(file.isEmpty()){link.setError("Нужна прямая ссылка https://iili.io/… с расширением");return;}
            v.setEnabled(false);
            Net.away("verify wallpaper",()->{
                try{
                    Bitmap b=download(file);
                    ui.post(()->{
                        if(!alive(a)||!dialog.isShowing())return;
                        images.put("public:"+file,b);dialog.dismiss();preview(a,b,"",file);
                    });
                }catch(Exception|OutOfMemoryError error){
                    ui.post(()->{v.setEnabled(true);link.setError("Не удалось открыть файл. Проверь размер и ссылку");});
                }
            });
        });
    }
    private static TextView item(LinearLayout parent,String text,boolean title,Runnable run){
        Context c=parent.getContext();
        TextView v=new TextView(c);
        v.setText(text);v.setTextSize(title?21:run==null?14:16);
        v.setTextColor(title?Color.WHITE:run==null?0xffb7bec4:0xffe7f2ef);
        v.setPadding(dp(c,15),dp(c,12),dp(c,15),dp(c,12));
        if(run!=null){
            GradientDrawable bg=new GradientDrawable();bg.setColor(0xff24282a);bg.setCornerRadius(dp(c,15));if(Design.glass())v.setBackground(new MoonGlass(v,null,0xff24282a,0xff111315,dp(c,18)));else v.setBackground(bg);
            v.setMinHeight(dp(c,48));v.setGravity(Gravity.CENTER_VERTICAL);v.setOnClickListener(x->run.run());
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(c,6);
        parent.addView(v,lp);return v;
    }
    private static void section(Activity a,LinearLayout list,boolean profile){
        String key=profile?own():"comments";
        String slider=profile?"profileStrength":"commentStrength";
        SharedPreferences p=prefs(a);
        item(list,profile?"Мой профиль":"Комментарии",true,null);
        item(list,profile?"Картинка под шапкой профиля. Баннер TikTok останется выше. Личный фон виден только тебе и перекрывает общий.":"Этот фон видишь только ты. Он применяется ко всем панелям комментариев и включает оформление панели.",false,null);
        item(list,"Выбрать из галереи   ›",false,()->pick(a,profile));
        if(profile)item(list,"Сделать фон общим   ›",false,()->share(a));
        int initial=p.getInt(slider,profile?38:32);
        TextView label=item(list,"Видимость картинки · "+initial+"%",false,null);
        SeekBar bar=new SeekBar(a);bar.setMax(65);bar.setProgress(initial-5);list.addView(bar,-1,dp(a,40));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){label.setText("Видимость картинки · "+(value+5)+"%");}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){p.edit().putInt(slider,s.getProgress()+5).apply();refresh(a);}
        });
        item(list,"Убрать личный фон",false,()->{
            if(key.isEmpty()||profile&&!key.equals(own())){message(a,"Сначала открой свой профиль");return;}
            p.edit().remove(key).apply();images.remove(key);
            new android.util.AtomicFile(path(a,key)).delete();
            refresh(a);message(a,"Личный фон убран");
        });
        if(profile){
            CheckBox toggle=new CheckBox(a);
            toggle.setText("Показывать общие фоны с iili.io");
            toggle.setTextColor(0xffe1e6e9);toggle.setChecked(p.getBoolean("others",true));
            toggle.setOnCheckedChangeListener((btn,on)->{p.edit().putBoolean("others",on).apply();refresh(a);});
            list.addView(toggle,-1,dp(a,56));
        }
    }
    static void open(Activity a){
        Dialog d=new Dialog(a,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ScrollView scroll=new ScrollView(a);if(Design.glass())scroll.setBackground(GlassBackdrop.page(0xff111315));else scroll.setBackgroundColor(0xff111315);
        LinearLayout list=new LinearLayout(a);list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(a,16),dp(a,34),dp(a,16),dp(a,32));
        scroll.addView(list);d.setContentView(scroll);
        item(list,"‹   MoonStudio",false,d::dismiss);
        section(a,list,true);section(a,list,false);
        d.show();
    }
}
