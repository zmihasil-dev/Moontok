package cat.narezany.margyt;

// Observes the window gesture without taking touch ownership from the player.
final class FeedSwipe {
    private float x,y;
    private boolean tracking,vertical;
    private long until;
    boolean hidden(long now){return now<until;}
    boolean settle(long now){
        if(!hidden(now)||tracking)return false;
        until=now+240;
        return true;
    }
    long update(int action,float px,float py,float density,long now){
        if(action==0){
            x=px;y=py;tracking=true;vertical=false;until=0;
            return 0;
        }
        if(!tracking)return -1;
        if(action==2&&!vertical){
            float dx=Math.abs(px-x),dy=Math.abs(py-y);
            if(dx>9*density&&dx>=dy)tracking=false;
            if(dy>9*density&&dy>dx*1.25f){
                vertical=true;until=now+2500;return 2500;
            }
        }
        if(action==1||action==3||action==5){
            tracking=false;
            if(vertical){until=now+300;return 300;}
        }
        return -1;
    }
}
