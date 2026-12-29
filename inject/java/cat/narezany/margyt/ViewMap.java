package cat.narezany.margyt;

import android.os.SystemClock;
import android.view.View;

import java.lang.ref.WeakReference;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

final class ViewMap<K extends View, V> extends AbstractMap<K, V> implements View.OnAttachStateChangeListener {
    static final long SELDOM = 4000L;
    private static final Object NOTHING = new Object();
    private static int ids = 0x7e0d0000;

    private final int id;
    private final LinkedHashSet<View> live = new LinkedHashSet<>();
    private final ArrayList<WeakReference<View>> away = new ArrayList<>();
    private long asked;

    ViewMap() { synchronized (ViewMap.class) { id = ++ids; } }

    @Override public synchronized void onViewAttachedToWindow(View view) { if (view.getTag(id) != null) live.add(view); }

    @Override public synchronized void onViewDetachedFromWindow(View view) {
        if (!live.remove(view)) return;
        if (view.getTag(id) != null) away.add(new WeakReference<>(view));
    }

    @SuppressWarnings("unchecked") private V value(View view) {
        Object held = view.getTag(id);
        return held == NOTHING ? null : (V) held;
    }

    @Override public synchronized V get(Object key) { return key instanceof View ? value((View) key) : null; }

    @Override public synchronized boolean containsKey(Object key) { return key instanceof View && ((View) key).getTag(id) != null; }

    @Override public synchronized V put(K view, V value) {
        if (view == null) return null;
        boolean fresh = view.getTag(id) == null;
        V had = value(view);
        view.setTag(id, value == null ? NOTHING : value);
        if (!fresh) return had;
        view.addOnAttachStateChangeListener(this);
        if (view.isAttachedToWindow()) live.add(view);
        else away.add(new WeakReference<>(view));
        return null;
    }

    @Override public synchronized V remove(Object key) {
        if (!(key instanceof View)) return null;
        View view = (View) key;
        V had = value(view);
        view.setTag(id, null);
        view.removeOnAttachStateChangeListener(this);
        live.remove(view);
        return had;
    }

    @Override public synchronized void clear() {
        for (View view : everyone()) remove(view);
        live.clear();
        away.clear();
    }

    @Override public synchronized boolean isEmpty() { return live.isEmpty() && away.isEmpty(); }

    @Override public synchronized int size() { return live.size() + away.size(); }

    private ArrayList<View> everyone() {
        ArrayList<View> out = new ArrayList<>(live);
        for (int i = away.size() - 1; i >= 0; i--) {
            View view = away.get(i).get();
            if (view == null || view.getTag(id) == null || live.contains(view)) { away.remove(i); continue; }
            if (!out.contains(view)) out.add(view);
        }
        return out;
    }

    private synchronized ArrayList<View> here() {
        long now = SystemClock.uptimeMillis();
        if (away.isEmpty() || asked != 0L && now - asked < SELDOM) return new ArrayList<>(live);
        asked = now;
        return everyone();
    }

    @Override public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            @Override public int size() { return ViewMap.this.size(); }

            @Override public Iterator<Map.Entry<K, V>> iterator() {
                Iterator<View> from = here().iterator();
                return new Iterator<Map.Entry<K, V>>() {
                    private View at;

                    @Override public boolean hasNext() { return from.hasNext(); }

                    @SuppressWarnings("unchecked") @Override public Map.Entry<K, V> next() {
                        at = from.next();
                        return new SimpleEntry<K, V>((K) at, ViewMap.this.get(at)) {
                            @Override public V setValue(V value) { ViewMap.this.put(getKey(), value); return super.setValue(value); }
                        };
                    }

                    @Override public void remove() { ViewMap.this.remove(at); }
                };
            }
        };
    }
}
