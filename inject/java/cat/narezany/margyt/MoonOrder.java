package cat.narezany.margyt;

import java.util.*;

final class MoonOrder {
    // Only move entries that were already granted. Base badges retain their relative order.
    static <T> List<T> merge(List<T> granted,List<T> base,Map<String,Integer> places,
                              java.util.function.Function<T,String> key){
        List<T> result=new ArrayList<>();
        TreeMap<Integer,T> pinned=new TreeMap<>();
        for(T item:granted){
            Integer place=places.get(key.apply(item));
            if(place==null)result.add(item);
            else if(place>0)pinned.put(place,item);
        }
        result.addAll(base);
        for(Map.Entry<Integer,T> e:pinned.entrySet())
            result.add(Math.min(e.getKey()-1,result.size()),e.getValue());
        return result;
    }
}
