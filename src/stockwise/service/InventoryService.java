package stockwise.service;

import stockwise.model.Action;
import stockwise.model.Product;
import stockwise.structures.ArrayStack;
import stockwise.structures.DynamicArray;
import stockwise.structures.HashTable;

/**
 * Contains StockWise rules. The GUI calls this class instead of changing data itself.
 * This separation keeps button code simple and makes the program easier to test.
 */
public class InventoryService {
    // The array preserves display order; hash tables provide quick ID/name lookups;
    // the two stacks hold completed actions and actions that can be redone.
    private final DynamicArray<Product> products;
    private final ArrayStack<Action> history;
    private final ArrayStack<Action> redoHistory;
    private final HashTable<String, Product> productsById;
    private final HashTable<String, Integer> productIndexes;
    private final HashTable<String, DynamicArray<Product>> productsByName;
    private int totalUnitsSold;

    public InventoryService() {
        products = new DynamicArray<Product>();
        history = new ArrayStack<Action>();
        redoHistory = new ArrayStack<Action>();
        productsById = new HashTable<String, Product>();
        productIndexes = new HashTable<String, Integer>();
        productsByName = new HashTable<String, DynamicArray<Product>>();
        totalUnitsSold = 0;
    }

    public void addProduct(String id, String name, String category, String priceText, String stockText) {
        // Validate input and uniqueness, create the product, add lookup entries, then save an undo snapshot.
        validateRequired(id, "Product ID");
        validateRequired(name, "Product name");
        validateRequired(category, "Category");
        if (findProductIndex(id) != -1) {
            throw new IllegalArgumentException("Product ID already exists.");
        }

        Product product = new Product(id.trim(), name.trim(), category.trim(),
                parsePrice(priceText), parseStock(stockText));
        products.add(product);
        indexProduct(product, products.size() - 1);
        // Save enough information to undo the Add action later.
        recordAction(new Action(Action.Type.ADD, null, product.copy(), products.size() - 1));
    }

    public void updateProduct(String id, String name, String category, String priceText, String stockText) {
        int index = getExistingProductIndex(id);
        validateRequired(name, "Product name");
        validateRequired(category, "Category");
        double price = parsePrice(priceText);
        int stock = parseStock(stockText);

        updateProductValues(index, name.trim(), category.trim(), price, stock);
    }

    /**
     * Updates only the nonblank fields. The Product ID identifies the record; blank fields keep their current values.
     */
    public void updateProductFields(String id, String name, String category, String priceText, String stockText) {
        int index = getExistingProductIndex(id);
        if (isBlank(name) && isBlank(category) && isBlank(priceText) && isBlank(stockText)) {
            throw new IllegalArgumentException("Enter at least one field to change; leave unchanged fields blank.");
        }

        Product product = products.get(index);
        String updatedName = isBlank(name) ? product.getName() : name.trim();
        String updatedCategory = isBlank(category) ? product.getCategory() : category.trim();
        double updatedPrice = isBlank(priceText) ? product.getPrice() : parsePrice(priceText);
        int updatedStock = isBlank(stockText) ? product.getStock() : parseStock(stockText);

        if (updatedName.equals(product.getName())
                && updatedCategory.equals(product.getCategory())
                && Double.compare(updatedPrice, product.getPrice()) == 0
                && updatedStock == product.getStock()) {
            throw new IllegalArgumentException("No changes detected. Enter a different value in at least one field.");
        }

        updateProductValues(index, updatedName, updatedCategory, updatedPrice, updatedStock);
    }

    private void updateProductValues(int index, String name, String category, double price, int stock) {
        // Capture old values, refresh lookup entries around the edit, and save before/after snapshots.
        Product product = products.get(index);
        Product beforeUpdate = product.copy();
        unindexProduct(product);
        product.setName(name);
        product.setCategory(category);
        product.setPrice(price);
        product.setStock(stock);
        indexProduct(product, index);
        recordAction(new Action(Action.Type.UPDATE, beforeUpdate, product.copy(), index));
    }

    public void deleteProduct(String id) {
        // Remove the product from both the ordered array and lookup tables; save its old position for Undo.
        int index = getExistingProductIndex(id);
        Product removedProduct = products.remove(index);
        unindexProduct(removedProduct);
        reindexFrom(index);
        // The original index lets Undo return the product to its old position.
        recordAction(new Action(Action.Type.DELETE, removedProduct.copy(), null, index));
    }

    public void recordSale(String id, String unitsText) {
        // Validate the quantity and available stock, reduce stock, update sales total, and save history.
        int index = getExistingProductIndex(id);
        int unitsSold = parsePositiveUnits(unitsText);
        Product product = products.get(index);
        if (unitsSold > product.getStock()) {
            throw new IllegalArgumentException("Insufficient stock. Available: " + product.getStock());
        }

        Product beforeSale = product.copy();
        product.setStock(product.getStock() - unitsSold);
        totalUnitsSold = totalUnitsSold + unitsSold;
        recordAction(new Action(Action.Type.SALE, beforeSale, product.copy(), index));
    }

    /** Looks up an exact, case-insensitive Product ID or product name in the hash table. */
    public Product[] searchProducts(String searchTerm) {
        // Normalize the query, try an ID lookup first, then return products with the exact matching name.
        validateRequired(searchTerm, "Search term");
        String key = normalize(searchTerm);
        Product byId = productsById.get(key);
        if (byId != null) return new Product[]{byId.copy()};
        DynamicArray<Product> byName = productsByName.get(key);
        return byName == null ? new Product[0] : convertToProductArray(byName);
    }

    /** Kept as a compatibility method; name lookup is now exact and hash-based. */
    public Product[] searchByName(String searchTerm) { return searchProducts(searchTerm); }

    /** Undoes only the newest action because a stack follows LIFO. */
    public String undoLatestAction() {
        // Pop the newest change, reverse it, and push it onto the redo stack.
        Action latestAction = history.pop();
        applyAction(latestAction, false);
        redoHistory.push(latestAction);
        return "Undone: " + latestAction.description();
    }

    /** Reapplies the most recently undone action. */
    public String redoLatestAction() {
        // Pop the newest undone change, reapply it, and return it to normal action history.
        Action action = redoHistory.pop();
        applyAction(action, true);
        history.push(action);
        return "Redone: " + action.description();
    }

    private void applyAction(Action action, boolean forward) {
        // ADD/DELETE insert or remove a product; UPDATE/SALE restore a before or after product snapshot.
        // The forward flag selects whether to apply the action or reverse it.
        Action.Type type = action.getType();
        if (type == Action.Type.ADD || type == Action.Type.DELETE) {
            boolean shouldExist = (type == Action.Type.ADD) == forward;
            Product snapshot = type == Action.Type.ADD ? action.getAfter() : action.getBefore();
            if (shouldExist) {
                int insertionIndex = Math.min(action.getIndex(), products.size());
                Product restored = snapshot.copy();
                products.insert(insertionIndex, restored);
                indexProduct(restored, insertionIndex);
                reindexFrom(insertionIndex + 1);
            } else {
                int index = findProductIndex(snapshot.getProductId());
                if (index >= 0) {
                    unindexProduct(products.get(index));
                    products.remove(index);
                    reindexFrom(index);
                }
            }
        } else {
            Product target = forward ? action.getAfter() : action.getBefore();
            int index = findProductIndex(target.getProductId());
            Product existing = products.get(index);
            unindexProduct(existing);
            products.set(index, target.copy());
            indexProduct(products.get(index), index);
            if (type == Action.Type.SALE) {
                int difference = action.getBefore().getStock() - action.getAfter().getStock();
                totalUnitsSold += forward ? difference : -difference;
            }
        }
    }

    private void recordAction(Action action) {
        // Any new change invalidates redo steps because the old future no longer follows current state.
        history.push(action);
        redoHistory.clear();
    }

    public Product[] getAllProducts() { return convertToProductArray(products); }
    public int getProductCount() { return products.size(); }
    public int getProductCapacity() { return products.capacity(); }
    public int getTotalUnitsSold() { return totalUnitsSold; }
    public int getHistorySize() { return history.size(); }
    public int getRedoSize() { return redoHistory.size(); }
    public int getProductIdIndexCapacity() { return productsById.capacity(); }
    public int getProductIdIndexSize() { return productsById.size(); }
    public double getProductIdIndexLoadFactor() { return productsById.loadFactor(); }
    public int getProductNameIndexCapacity() { return productsByName.capacity(); }
    public int getProductNameIndexSize() { return productsByName.size(); }

    /** Adds each product's available quantity for the dashboard's Total Stock card. */
    public int getTotalStock() {
        int totalStock = 0;
        for (int i = 0; i < products.size(); i++) {
            totalStock = totalStock + products.get(i).getStock();
        }
        return totalStock;
    }

    public String getLatestHistoryDescription() {
        if (history.isEmpty()) {
            return "No recorded action";
        }
        return history.peek().description();
    }

    public int getLowStockCount() {
        int count = 0;
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getStock() <= 5) {
                count++;
            }
        }
        return count;
    }

    private int getExistingProductIndex(String id) {
        validateRequired(id, "Product ID");
        int index = findProductIndex(id);
        if (index == -1) {
            throw new IllegalArgumentException("Product ID was not found.");
        }
        return index;
    }

    private int findProductIndex(String id) {
        if (id == null) return -1;
        Integer index = productIndexes.get(normalize(id));
        return index == null ? -1 : index.intValue();
    }

    private void indexProduct(Product product, int index) {
        // Keep ID, normalized name, and array-position indexes synchronized for lookup and updates.
        productsById.put(normalize(product.getProductId()), product);
        productIndexes.put(normalize(product.getProductId()), Integer.valueOf(index));
        String key = normalize(product.getName());
        DynamicArray<Product> named = productsByName.get(key);
        if (named == null) { named = new DynamicArray<Product>(); productsByName.put(key, named); }
        named.add(product);
    }

    private void unindexProduct(Product product) {
        // Remove the product from every lookup table, including its shared name list if applicable.
        productsById.remove(normalize(product.getProductId()));
        productIndexes.remove(normalize(product.getProductId()));
        String key = normalize(product.getName());
        DynamicArray<Product> named = productsByName.get(key);
        if (named == null) return;
        for (int i = 0; i < named.size(); i++) if (named.get(i) == product) { named.remove(i); break; }
        if (named.isEmpty()) productsByName.remove(key);
    }

    private void reindexFrom(int start) {
        // Deletion shifts later array positions, so refresh their ID-to-position mappings.
        for (int i = start; i < products.size(); i++) {
            Product product = products.get(i);
            productIndexes.put(normalize(product.getProductId()), Integer.valueOf(i));
        }
    }

    private String normalize(String key) { return key.trim().toLowerCase(java.util.Locale.ENGLISH); }

    private Product[] convertToProductArray(DynamicArray<Product> source) {
        Product[] productArray = new Product[source.size()];
        for (int i = 0; i < source.size(); i++) {
            productArray[i] = source.get(i).copy();
        }
        return productArray;
    }

    private void validateRequired(String value, String fieldName) {
        // Shared check used before trimming, parsing, or using user-entered values.
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private double parsePrice(String value) {
        try {
            double price = Double.parseDouble(value.trim());
            if (price < 0) throw new NumberFormatException();
            return price;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Price must be zero or a positive number.");
        }
    }

    private int parseStock(String value) {
        try {
            int stock = Integer.parseInt(value.trim());
            if (stock < 0) throw new NumberFormatException();
            return stock;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Stock must be a whole number of zero or more.");
        }
    }

    private int parsePositiveUnits(String value) {
        try {
            int units = Integer.parseInt(value.trim());
            if (units < 1) throw new NumberFormatException();
            return units;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Units sold must be a whole number of at least 1.");
        }
    }
}
