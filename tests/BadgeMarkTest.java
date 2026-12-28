package cat.narezany.margyt;

public class BadgeMarkTest {
    public static void main(String[] args) {
        char first=0xe000;
        while(first<0xf8ff&&!Badges.isMark(first))first++;
        int missing=0;
        for(int slot=41;slot<MoonSpecial.END;slot++){
            char token=Badges.catalogMark(slot);
            if(token!=first+66+slot)throw new AssertionError("slot mapping");
            if(!Badges.isMark(token)||Looks.isMark(token)||Badges.byMark(token)!=MoonCatalog.current.badges[slot]
                ||!Badges.byMark(token).id.equals("moon_custom"+slot))missing++;
        }
        if(missing!=0)throw new AssertionError(missing+" badges lost at nickname rendering");
        if(Badges.isMark(Badges.looksFirst())||!Looks.isMark(Badges.looksFirst()))throw new AssertionError("gradient overlap");
        System.out.println("Supporter and all special profile marks round-trip without gradient collisions");
    }
}
