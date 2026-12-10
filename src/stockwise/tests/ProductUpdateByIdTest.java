package stockwise.tests;

import stockwise.model.Product;
import stockwise.service.InventoryService;

/** Focused checks for updating a product by ID while leaving unchanged fields blank. */
public final class ProductUpdateByIdTest {
    private static int checks;

    private ProductUpdateByIdTest() { }

    public static void main(String[] args) {
        InventoryService service = new InventoryService();
        service.addProduct("P-1", "Tea", "Drinks", "10.50", "12");

        service.updateProductFields(" p-1 ", "Green Tea", "", "", "");
        Product product = service.searchProducts("P-1")[0];
        check("Green Tea".equals(product.getName()), "ID plus changed name updates the product");
        check("Drinks".equals(product.getCategory()) && product.getPrice() == 10.50d && product.getStock() == 12,
                "blank fields retain their current values");
        check(service.searchProducts("Tea").length == 0 && service.searchProducts("Green Tea").length == 1,
                "name index follows a partial rename");

        service.undoLatestAction();
        check("Tea".equals(service.searchProducts("P-1")[0].getName())
                && service.searchProducts("Tea").length == 1,
                "Undo restores the prior product values and name index");
        service.redoLatestAction();
        check("Green Tea".equals(service.searchProducts("P-1")[0].getName()),
                "Redo reapplies the partial update");

        service.updateProductFields("P-1", "", "", "12.75", "8");
        product = service.searchProducts("P-1")[0];
        check(product.getPrice() == 12.75d && product.getStock() == 8,
                "price and stock can be changed without re-entering the name or category");
        check("Green Tea".equals(product.getName()) && "Drinks".equals(product.getCategory()),
                "blank name and category remain unchanged");

        int historySize = service.getHistorySize();
        expectIllegalArgument(new Runnable() {
            @Override public void run() { service.updateProductFields("P-1", "", "", "", ""); }
        }, "an ID alone with no changed fields is rejected clearly");
        check(service.getHistorySize() == historySize, "rejected empty update does not create history");
        expectIllegalArgument(new Runnable() {
            @Override public void run() { service.updateProductFields("missing", "New Name", "", "", ""); }
        }, "unknown Product ID is rejected");
        expectIllegalArgument(new Runnable() {
            @Override public void run() { service.updateProductFields("P-1", "", "", "bad-price", ""); }
        }, "invalid entered replacement values are rejected");
        product = service.searchProducts("P-1")[0];
        check(product.getPrice() == 12.75d && "Green Tea".equals(product.getName()),
                "invalid partial update leaves the product unchanged");

        System.out.println("Product update-by-ID checks passed: " + checks);
    }

    private static void expectIllegalArgument(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            check(true, message);
            return;
        }
        throw new AssertionError(message);
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        checks++;
    }
}
