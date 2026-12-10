package stockwise.tests;

import java.util.Arrays;
import java.util.Comparator;
import stockwise.algorithms.MergeSort;
import stockwise.model.Product;
import stockwise.service.InventoryService;
import stockwise.structures.HashTable;

/** Dependency-free regression checks for rehashing and the integrated sorting algorithm. */
public final class FinalTermFeatureTest {
    private static int checks;

    private FinalTermFeatureTest() { }

    public static void main(String[] args) {
        testHashTableResizingAndCollisions();
        testInventoryIndexesAfterRehash();
        testMergeSortCoreCases();
        testProductSortKeysAndCopySafety();
        System.out.println("Final-term feature checks passed: " + checks);
    }

    private static void testHashTableResizingAndCollisions() {
        HashTable<String, Integer> table = new HashTable<String, Integer>();
        check(table.capacity() == 17, "default table capacity");
        check(table.size() == 0 && table.loadFactor() == 0.0d, "empty table metrics");

        table.put("Aa", Integer.valueOf(1));
        table.put("BB", Integer.valueOf(2));
        check("Aa".hashCode() == "BB".hashCode(), "collision pair has matching hashes");
        for (int i = 0; i < 10; i++) table.put("key-" + i, Integer.valueOf(i + 3));
        check(table.capacity() == 17 && table.size() == 12, "load remains within threshold at 12 entries");
        table.put("key-trigger", Integer.valueOf(13));
        check(table.capacity() == 35, "13/17 load triggers a 35-bucket rehash");
        check(table.size() == 13 && table.get("Aa").intValue() == 1 && table.get("BB").intValue() == 2,
                "colliding values survive rehash");

        int capacityBeforeUpdate = table.capacity();
        table.put("Aa", Integer.valueOf(99));
        check(table.size() == 13 && table.capacity() == capacityBeforeUpdate,
                "updating a key does not change size or capacity");
        check(table.get("Aa").intValue() == 99, "update replaces the old value");
        check(table.remove("BB").intValue() == 2 && table.get("Aa").intValue() == 99,
                "collision removal preserves the other chain entry");
        check(table.size() == 12 && table.remove("missing") == null, "remove updates size and tolerates misses");

        for (int i = 0; i < 100; i++) table.put("many-" + i, Integer.valueOf(i));
        check(table.capacity() > 35 && table.loadFactor() <= table.maximumLoadFactor(),
                "repeated inserts trigger later resizes and stay within threshold");
        for (int i = 0; i < 100; i++) {
            check(table.get("many-" + i).intValue() == i, "all entries remain reachable after repeated rehashes");
        }
        check(table.get(null) == null && table.remove(null) == null, "null lookup and removal are safe");
        expectIllegalArgument(new Runnable() {
            @Override public void run() { table.put(null, Integer.valueOf(1)); }
        }, "null keys are rejected");
        expectIllegalArgument(new Runnable() {
            @Override public void run() { new HashTable<String, Integer>(0); }
        }, "non-positive initial capacity is rejected");

        HashTable<Integer, Integer> small = new HashTable<Integer, Integer>(1);
        small.put(Integer.valueOf(Integer.MIN_VALUE), Integer.valueOf(7));
        check(small.get(Integer.valueOf(Integer.MIN_VALUE)).intValue() == 7 && small.capacity() == 3,
                "negative hash codes work after a small table grows");
    }

    private static void testInventoryIndexesAfterRehash() {
        InventoryService service = new InventoryService();
        for (int i = 0; i < 80; i++) {
            service.addProduct("ID-" + i, "Item " + (i % 16), "Category " + (i % 4),
                    String.valueOf(i + 0.25d), String.valueOf(i));
        }
        check(service.getProductCount() == 80, "service retains all inserted products");
        check(service.getProductIdIndexCapacity() > 17 && service.getProductNameIndexCapacity() == 35,
                "service ID and name indexes resize independently");
        check(service.getProductIdIndexSize() == 80 && service.getProductNameIndexSize() == 16,
                "service index entry counts match distinct keys");
        for (int i = 0; i < 80; i++) {
            Product[] found = service.searchProducts(" id-" + i + " ");
            check(found.length == 1 && found[0].getProductId().equals("ID-" + i),
                    "ID lookup succeeds after rehash");
        }
        Product[] duplicateNames = service.searchProducts("ITEM 1");
        check(duplicateNames.length == 5, "exact-name index returns all duplicate-name products after rehash");

        service.deleteProduct("ID-40");
        check(service.searchProducts("ID-40").length == 0 && service.searchProducts("ID-41").length == 1,
                "deletion preserves shifted ID indexes");
        service.undoLatestAction();
        check(service.searchProducts("ID-40").length == 1, "Undo restores a deleted key after rehash");
        service.redoLatestAction();
        check(service.searchProducts("ID-40").length == 0, "Redo removes the restored key after rehash");

        service.updateProduct("ID-41", "Renamed Item", "Updated Category", "2.50", "5");
        check(service.searchProducts("Renamed Item").length == 1 && service.searchProducts("Item 9").length == 4,
                "rename updates exact-name indexes after rehash");
        service.undoLatestAction();
        check(service.searchProducts("Renamed Item").length == 0 && service.searchProducts("Item 9").length == 5,
                "Undo restores name indexes after rehash");
    }

    private static void testMergeSortCoreCases() {
        Integer[] empty = new Integer[0];
        MergeSort.sort(empty, Comparator.<Integer>naturalOrder());
        check(empty.length == 0, "empty array sorts safely");

        Integer[] single = new Integer[]{4};
        MergeSort.sort(single, Comparator.<Integer>naturalOrder());
        check(Arrays.equals(single, new Integer[]{4}), "single element stays in place");

        Integer[] sorted = new Integer[]{1, 2, 3, 4, 5};
        MergeSort.sort(sorted, Comparator.<Integer>naturalOrder());
        check(Arrays.equals(sorted, new Integer[]{1, 2, 3, 4, 5}), "already sorted input stays sorted");

        Integer[] reversed = new Integer[]{9, 7, 5, 3, 1};
        MergeSort.sort(reversed, Comparator.<Integer>naturalOrder());
        check(Arrays.equals(reversed, new Integer[]{1, 3, 5, 7, 9}), "reverse order sorts ascending");

        StableRecord[] duplicateKeys = new StableRecord[]{
                new StableRecord(2, "a"), new StableRecord(1, "b"), new StableRecord(2, "c"),
                new StableRecord(1, "d"), new StableRecord(2, "e")};
        MergeSort.sort(duplicateKeys, Comparator.comparingInt((StableRecord record) -> record.key));
        check("b,d,a,c,e".equals(joinRecordIds(duplicateKeys)), "duplicate keys preserve their original order");

        expectIllegalArgument(new Runnable() {
            @Override public void run() { MergeSort.sort(null, Comparator.<Integer>naturalOrder()); }
        }, "null arrays are rejected");
        expectIllegalArgument(new Runnable() {
            @Override public void run() { MergeSort.sort(new Integer[]{1}, null); }
        }, "null comparators are rejected");
    }

    private static void testProductSortKeysAndCopySafety() {
        Product[] products = new Product[]{
                new Product("p-3", "Zipper", "Tools", 3.00d, 8),
                new Product("p-1", "Button", "Sewing", 1.00d, 2),
                new Product("p-2", "Button", "Tools", 2.00d, 5)};
        Product[] byId = products.clone();
        MergeSort.sort(byId, Comparator.comparing(Product::getProductId, String.CASE_INSENSITIVE_ORDER));
        check("p-1".equals(byId[0].getProductId()), "Product ID comparator");

        Product[] byName = products.clone();
        MergeSort.sort(byName, Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
        check("p-1".equals(byName[0].getProductId()) && "p-2".equals(byName[1].getProductId()),
                "name comparator preserves stable order for duplicate names");

        Product[] byCategory = products.clone();
        MergeSort.sort(byCategory, Comparator.comparing(Product::getCategory, String.CASE_INSENSITIVE_ORDER));
        check("p-1".equals(byCategory[0].getProductId()), "category comparator");

        Product[] byPrice = products.clone();
        MergeSort.sort(byPrice, Comparator.comparingDouble(Product::getPrice));
        check("p-1".equals(byPrice[0].getProductId()) && byPrice[2].getPrice() == 3.00d,
                "unit-price comparator sorts complete records");

        Product[] byStock = products.clone();
        MergeSort.sort(byStock, Comparator.comparingInt(Product::getStock));
        check("p-1".equals(byStock[0].getProductId()) && byStock[2].getStock() == 8,
                "stock comparator sorts complete records");

        InventoryService service = new InventoryService();
        service.addProduct("P-3", "Zipper", "Tools", "3.00", "8");
        service.addProduct("P-1", "Button", "Sewing", "1.00", "2");
        service.addProduct("P-2", "Button", "Tools", "2.00", "5");
        Product[] view = service.getAllProducts();
        MergeSort.sort(view, Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
        check("P-1".equals(view[0].getProductId()) && "P-2".equals(view[1].getProductId()),
                "sorted GUI view is correct");
        check("P-3".equals(service.getAllProducts()[0].getProductId()),
                "sorting a display copy does not change stored order or undo positions");
    }

    private static String joinRecordIds(StableRecord[] records) {
        StringBuilder joined = new StringBuilder();
        for (StableRecord record : records) {
            if (joined.length() > 0) joined.append(',');
            joined.append(record.id);
        }
        return joined.toString();
    }

    private static void expectIllegalArgument(Runnable operation, String description) {
        boolean thrown = false;
        try {
            operation.run();
        } catch (IllegalArgumentException expected) {
            thrown = true;
        }
        check(thrown, description);
    }

    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
        checks++;
    }

    private static final class StableRecord {
        private final int key;
        private final String id;
        private StableRecord(int key, String id) { this.key = key; this.id = id; }
    }
}
