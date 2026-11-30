package net.mehvahdjukaar.vista.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** A fixed-capacity buffer that keeps the newest entries and drops the oldest. */
public class RollingBuffer<T> implements Iterable<T> {

    private final Object[] items;
    private int count;
    private int next;

    public RollingBuffer(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.items = new Object[capacity];
    }

    public void push(T value) {
        items[next] = value;
        next = (next + 1) % items.length;
        if (count < items.length) count++;
    }

    public int size() {
        return count;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public int capacity() {
        return items.length;
    }

    /** The i-th newest-free entry in insertion order (oldest first). */
    @SuppressWarnings("unchecked")
    public T get(int index) {
        if (index < 0 || index >= count) throw new IndexOutOfBoundsException(index);
        int start = count == items.length ? next : 0;
        return (T) items[(start + index) % items.length];
    }

    public T getLast() {
        return get(count - 1);
    }

    public void clear() {
        java.util.Arrays.fill(items, null);
        count = 0;
        next = 0;
    }

    public List<T> toList() {
        List<T> list = new ArrayList<>(count);
        for (T value : this) list.add(value);
        return list;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int cursor;

            @Override
            public boolean hasNext() {
                return cursor < count;
            }

            @Override
            public T next() {
                return get(cursor++);
            }
        };
    }
}
