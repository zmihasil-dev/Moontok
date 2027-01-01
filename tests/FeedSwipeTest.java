package cat.narezany.margyt;

public class FeedSwipeTest {
    public static void main(String[] args) {
        FeedSwipe s=new FeedSwipe();
        s.update(0,100,100,2,0);
        s.update(2,101,110,2,1);
        assert !s.hidden(2);
        s.update(2,150,103,2,3);
        s.update(2,150,290,2,4);
        assert !s.hidden(5);
        for(int end:new int[]{1,3}){
            s.update(0,100,200,2,100);
            s.update(2,101,160,2,110);
            assert s.hidden(111);
            assert !s.settle(112);
            s.update(end,101,140,2,120);
            assert s.hidden(300);
            assert s.settle(310);
            assert !s.hidden(551);
        }
        s.update(0,0,0,1,1000);
        s.update(2,0,15,1,1010);
        assert !s.hidden(3511);
        s.update(0,0,0,1,4000);
        s.update(2,0,30,1,4010);
        s.update(0,0,0,1,4020);
        assert !s.hidden(4021);
        System.out.println("FeedSwipe OK");
    }
}
