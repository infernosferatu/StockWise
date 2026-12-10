package stockwise.tests;

import stockwise.model.Product;
import stockwise.service.InventoryService;

/** Simple checks without JUnit. Run with `java -ea -cp out stockwise.tests.InventoryServiceTest`. */
public final class InventoryServiceTest {
    private InventoryServiceTest() { }
    public static void main(String[] args) {
        InventoryService service = new InventoryService();
        service.addProduct("P-100", "Canvas Tote", "Bags", "199.50", "12");
        assert service.getProductCount() == 1;
        service.recordSale("P-100", "2");
        assert service.getAllProducts()[0].getStock() == 10;
        service.undoLatestAction();
        assert service.getAllProducts()[0].getStock() == 12;
        service.addProduct("P-101", "Notebook", "Stationery", "45", "3");
        service.addProduct("P-102", "Pen", "Stationery", "15", "20");
        service.addProduct("P-103", "Sticker", "Accessories", "10", "5");
        assert service.getProductCapacity() == 6 : "Dynamic array should double from 3 to 6";
        Product[] matches = service.searchByName("Canvas Tote");
        assert matches.length == 1 && matches[0].getProductId().equals("P-100");
        boolean rejected = false;
        try {
            service.recordSale("P-100", "99");
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        assert rejected : "Excess sale must be rejected";
        System.out.println("StockWise smoke tests passed.");
    }
}
