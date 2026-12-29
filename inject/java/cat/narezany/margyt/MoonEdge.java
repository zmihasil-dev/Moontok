package cat.narezany.margyt;

import android.graphics.*;
import android.view.View;

/** Sample video for the rounded lens only. Never paint the navigation gutter. */
final class MoonEdge {
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect visible=new Rect(),crop=new Rect();
    private final RectF dest=new RectF();
    private final int[] location=new int[2];
    private Bitmap strip;
    private Canvas sampler;
    private int version=-1,player=-1;
    private boolean failed;
    private final Path lens=new Path();
    void lens(Canvas c,RectF body,float radius){
        if(strip==null)return;
        int n=c.save();
        lens.rewind();lens.addRoundRect(body,radius,radius,Path.Direction.CW);
        c.clipPath(lens);
        float pad=body.height()*.15f;
        dest.set(body.left-pad,body.top-pad,body.right+pad,body.bottom+pad);
        c.translate(0,body.top+body.bottom);c.scale(1,-1);
        c.drawBitmap(strip,null,dest,brush);
        c.restoreToCount(n);
    }
    boolean sample(View bar,int width,int height){
        if(failed||DevicePerformance.light()||bar==null||height<=0||width<=0||!bar.isShown()||CommentStyle.anyOpen())return false;
        try{
            View root=bar.getRootView();
            View video=GlassVideo.render(root);
            if(video==null||!video.getGlobalVisibleRect(visible)||visible.width()<width*.62f
                    ||visible.height()<root.getHeight()*.19f||!GlassVideo.frameReady(video))return false;
            root.getLocationOnScreen(location);visible.offset(location[0],location[1]);
            bar.getLocationOnScreen(location);
            if(visible.bottom<location[1]-root.getHeight()*.4f||visible.top>=location[1])return false;
            GlassBackdrop.Frame frame=GlassBackdrop.frame(bar);
            if(!frame.ready||frame.bitmap==null)return false;
            int generation=GlassVideo.generation();
            if(strip==null){
                strip=Bitmap.createBitmap(32,6,Bitmap.Config.ARGB_8888);
                sampler=new Canvas(strip);
            }
            if(version!=frame.version||generation!=player){
                int y=Math.min(visible.bottom,location[1]);
                crop.set(Math.round((visible.left-frame.x)*frame.scale),
                    Math.round((y-height-frame.y)*frame.scale),
                    Math.round((visible.right-frame.x)*frame.scale),
                    Math.round((y-frame.y)*frame.scale)-1);
                if(!crop.intersect(0,0,frame.bitmap.getWidth(),frame.bitmap.getHeight()))return false;
                strip.eraseColor(Color.TRANSPARENT);dest.set(0,0,32,6);
                sampler.drawBitmap(frame.bitmap,crop,dest,brush);
                version=frame.version;player=generation;
            }
            return true;
        }catch(RuntimeException|LinkageError problem){failed=true;return false;}
    }
}
