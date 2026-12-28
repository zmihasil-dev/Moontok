package cat.narezany.margyt;

/** AnalyticalSpring, underdamped case, adapted from Liquid Glass on Android Views.
 * Copyright (c) 2025-2026 pandadog. MIT, third_party/liquid-glass/ANDROID-VIEWS-LICENSE.md */
final class GlassSpring {
    private double value, velocity;
    private long last;
    float sample(long now, boolean pressed, boolean animate){
        double target=pressed?1:0;
        double dt=last==0?1.0/60:Math.min(.05,Math.max(0,now-last)*.001);
        last=now;
        if(!animate){
            value=target;
            velocity=0;
        }else{
            double omega=29, decay=.72*omega, freq=Math.sqrt(omega*omega-decay*decay);
            double a=value-target, b=(velocity+decay*a)/freq;
            double e=Math.exp(-decay*dt), c=Math.cos(freq*dt), s=Math.sin(freq*dt);
            value=target+e*(a*c+b*s);
            velocity=e*(freq*(b*c-a*s)-decay*(a*c+b*s));
            if(Math.abs(value-target)<.001&&Math.abs(velocity)<.03){
                value=target;velocity=0;
            }
        }
        return (float)value;
    }
    boolean moving(boolean pressed){return velocity!=0||value!=(pressed?1:0);}
}
