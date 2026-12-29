package cat.narezany.margyt;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.ImageView;
import java.util.Locale;

final class MoonVotes {
    static void bind(View root){
        boolean enabled=MoonExtras.on(MoonExtras.ARROWS);
        if(!enabled&&!Boolean.TRUE.equals(root.getTag(0x7e0c07a1)))return;
        root.setTag(0x7e0c07a1,enabled);
        root.post(()->{
            try{walk(root,0,enabled,0);}
            catch(RuntimeException ignored){}
        });
    }
    private static void walk(View v,int depth,boolean enabled,int inherited){
        if(depth>10)return;
        String label=String.valueOf(v.getContentDescription()).toLowerCase(Locale.ROOT);
        String id=String.valueOf(Names.of(v));
        int direction=inherited;
        if(label.contains("дизлайк")||label.contains("не нравится")||label.contains("dislike")||id.contains("dislike"))direction=-1;
        else if(label.contains("лайк")||label.contains("нравится")||label.equals("like")||LikeColors.isLikeView(v))direction=1;
        if(v instanceof ImageView){
            ImageView image=(ImageView)v;
            Drawable d=image.getDrawable();
            if(d instanceof Arrow){
                if(enabled&&direction==((Arrow)d).direction)return;
                image.setImageDrawable(((Arrow)d).original);
                d=image.getDrawable();
            }
            if(!enabled||direction==0||d==null||v.getWidth()>42*v.getResources().getDisplayMetrics().density)return;
            Arrow arrow=new Arrow(d,direction);
            image.setImageDrawable(arrow);
        }else if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)
                walk(group.getChildAt(i),depth+1,enabled,group.getChildCount()<=2?direction:0);
        }
    }
    private static final class Arrow extends Drawable {
        final Drawable original;
        final int direction;
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        Arrow(Drawable d,int sign){
            original=d;direction=sign;
            ink.setColor(0xff89898f);ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeCap(Paint.Cap.ROUND);ink.setStrokeJoin(Paint.Join.ROUND);
            ink.setColorFilter(d.getColorFilter());
        }
        public void draw(Canvas c){
            Rect r=getBounds();float u=Math.min(r.width(),r.height())*.30f;
            float x=r.exactCenterX(),y=r.exactCenterY(),h=u*.5f*direction;
            ink.setStrokeWidth(Math.max(1,u*.32f));
            path.reset();path.moveTo(x-u,y+h);path.lineTo(x,y-h);path.lineTo(x+u,y+h);
            c.drawPath(path,ink);
        }
        public int getIntrinsicWidth(){return original.getIntrinsicWidth();}
        public int getIntrinsicHeight(){return original.getIntrinsicHeight();}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        public void setAlpha(int a){ink.setAlpha(a);invalidateSelf();}
        public void setColorFilter(ColorFilter f){ink.setColorFilter(f);invalidateSelf();}
    }
}
