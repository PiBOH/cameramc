package net.mehvahdjukaar.vista.util;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.WeakHashMap;

/**
 * A set that does not keep its elements alive: an entry disappears once nothing
 * else references it. Used for per-frame render state that must not leak the
 * level renderer.
 */
public class WeakHashSet<T> extends AbstractSet<T> {

    private final WeakHashMap<T, Boolean> map = new WeakHashMap<>();

    @Override
    public boolean add(T element) {
        return map.put(element, Boolean.TRUE) == null;
    }

    @Override
    public boolean contains(Object element) {
        return map.containsKey(element);
    }

    @Override
    public boolean remove(Object element) {
        return map.remove(element) != null;
    }

    @Override
    public Iterator<T> iterator() {
        return map.keySet().iterator();
    }

    @Override
    public int size() {
        return map.size();
    }

    @Override
    public void clear() {
        map.clear();
    }
}
