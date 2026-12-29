package cat.narezany.margyt;

final class GlassStrip {
    static boolean pager(int id){
        return id==0x7f0a4922||id==0x7f0a7f3e||id==0x7f0a0f6d;
    }

    static boolean intersects(float left,float top,float right,float bottom,float x,float y,float width,float height){
        return right>left&&bottom>top&&width>0&&height>0&&left<x+width&&right>x&&top<y+height&&bottom>y;
    }

    static boolean crossing(float pageTop,float pageBottom,float railTop){
        return pageTop<railTop-1&&pageBottom>railTop;
    }
}
