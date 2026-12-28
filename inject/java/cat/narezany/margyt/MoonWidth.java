package cat.narezany.margyt;

final class MoonWidth {
    static float side(float width,float density,int tabs,int percent){
        float margin=percent<=0?18*density:width*(100-percent)/200f;
        float minimum=(tabs*48+8)*density;
        return Math.max(0,Math.min(margin,(width-minimum)*.5f));
    }
}
