package cat.narezany.margyt;

/** Position a row in its immediate parent, never past either clipping edge. */
final class MoonRow {
    static float offset(float middle,int left,int right,int start,int end){
        if(right<=left||end-start<right-left)return 0;
        return Math.max(start-left,Math.min(end-right,middle-(left+right)*.5f));
    }
}
