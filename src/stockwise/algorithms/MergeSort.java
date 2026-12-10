package stockwise.algorithms;

import java.util.Comparator;

/** Stable recursive Merge Sort for complete records ordered by a caller-selected key. */
public final class MergeSort {
    private MergeSort() { }

    /** Sorts the supplied array in place, keeping the left record first when keys compare equal. */
    public static <T> void sort(T[] items, Comparator<? super T> comparator) {
        if (items == null) throw new IllegalArgumentException("Items cannot be null.");
        if (comparator == null) throw new IllegalArgumentException("Comparator cannot be null.");
        if (items.length < 2) return;

        T[] auxiliary = items.clone();
        sort(items, auxiliary, 0, items.length - 1, comparator);
    }

    private static <T> void sort(T[] items, T[] auxiliary, int left, int right,
                                 Comparator<? super T> comparator) {
        if (left >= right) return;
        int middle = left + (right - left) / 2;
        sort(items, auxiliary, left, middle, comparator);
        sort(items, auxiliary, middle + 1, right, comparator);
        merge(items, auxiliary, left, middle, right, comparator);
    }

    private static <T> void merge(T[] items, T[] auxiliary, int left, int middle, int right,
                                  Comparator<? super T> comparator) {
        System.arraycopy(items, left, auxiliary, left, right - left + 1);
        int leftIndex = left;
        int rightIndex = middle + 1;
        int outputIndex = left;

        while (leftIndex <= middle && rightIndex <= right) {
            if (comparator.compare(auxiliary[leftIndex], auxiliary[rightIndex]) <= 0) {
                items[outputIndex++] = auxiliary[leftIndex++];
            } else {
                items[outputIndex++] = auxiliary[rightIndex++];
            }
        }
        while (leftIndex <= middle) items[outputIndex++] = auxiliary[leftIndex++];
        while (rightIndex <= right) items[outputIndex++] = auxiliary[rightIndex++];
    }
}
