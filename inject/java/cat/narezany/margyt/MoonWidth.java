package cat.narezany.margyt;

final class MoonWidth {
    static float side(float width,float density,int tabs,int percent){
        float margin=percent<=0?18*density:width*(100-percent)/200f;
        float minimum=(tabs*48+8)*density;
        return Math.max(0,Math.min(margin,(width-minimum)*.5f));
    }

    static float lens(float each,float density,int percent){
        return (each*.5f+10*density)*(percent==0?100:Math.max(65,Math.min(190,percent)))/100f;
    }
    static float centre(float x,float half,float width){
        return Math.max(half,Math.min(width-half,x));
    }
}
