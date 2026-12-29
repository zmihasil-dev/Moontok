package cat.narezany.margyt;

final class GlassMotion {
    private static final class Spring {
        float value,velocity;

        void snap(float target){
            value=target;
            velocity=0;
        }

        boolean update(float target,float dt,float stiffness,float ratio,float threshold){
            float delta=value-target;
            if(Math.abs(delta)<threshold&&Math.abs(velocity)<threshold*2){
                snap(target);
                return false;
            }
            double frequency=Math.sqrt(stiffness);
            double decay=ratio*frequency;
            double power=Math.exp(-decay*dt);
            double initial=velocity+decay*delta;
            if(ratio==1){
                double sample=delta+initial*dt;
                value=target+(float)(sample*power);
                velocity=(float)((initial-decay*sample)*power);
            }else{
                double damped=frequency*Math.sqrt(1-ratio*ratio);
                double cosine=Math.cos(damped*dt),sine=Math.sin(damped*dt);
                double sample=delta*cosine+initial/damped*sine;
                value=target+(float)(power*sample);
                velocity=(float)(power*(initial*cosine-damped*delta*sine-decay*sample));
            }
            return true;
        }
    }

    private final Spring position=new Spring(),press=new Spring(),squash=new Spring(),speed=new Spring();
    float x=Float.NaN,lift,stretch,direction,rise;
    private long at;

    void reset(){
        x=Float.NaN;
        lift=stretch=direction=rise=0;
        at=0;
    }

    boolean advance(long now,float target,boolean held,boolean animate,float unit){
        float goal=held?1:0;
        if(Float.isNaN(target)){reset();return false;}
        if(Float.isNaN(x)||!animate){
            position.snap(target);
            press.snap(goal);
            squash.snap(goal);
            speed.snap(0);
            x=target;
            lift=rise=goal;
            direction=stretch=0;
            at=now;
            return false;
        }
        float dt=Math.max(.001f,Math.min(.033f,(now-at)*.001f));
        at=now;
        boolean moving=position.update(target,dt,held?2400:560,held?1f:.68f,.18f*unit);
        moving|=press.update(goal,dt,1000,1,.001f);
        moving|=squash.update(goal,dt,420,.59f,.001f);
        moving|=speed.update(Math.max(-1,Math.min(1,position.velocity/(1200*unit))),dt,1650,.72f,.002f);
        x=position.value;
        lift=press.value;
        rise=squash.value;
        direction=Math.max(-1,Math.min(1,speed.value));
        float deform=Math.min(.2f,Math.abs(direction)*.22f);
        stretch=1f/(1f-deform)-1;
        return moving;
    }

    float lensHalfWidth(float cell,float unit){
        return (cell*.5f-3*unit)*(1+.50f*rise)*(1+.64f*stretch);
    }

    float lensHalfHeight(float radius,float unit){
        return (radius-3*unit+12.5f*rise*unit)*(1-.20f*stretch);
    }

    static float center(float x,float left,float right,int count){
        float half=(right-left)/(2*Math.max(count,1));
        return Math.max(left+half,Math.min(right-half,x));
    }
}
