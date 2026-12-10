package stockwise.model;

/** A Product is one item that the online seller can manage and sell. */
public class Product {
    private final String productId;
    private String name;
    private String category;
    private double price;
    private int stock;

    public Product(String productId, String name, String category, double price, int stock) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
    }
    public String getProductId() { return productId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }

    public void setName(String name) { this.name = name; }
    public void setCategory(String category) { this.category = category; }
    public void setPrice(double price) { this.price = price; }
    public void setStock(int stock) { this.stock = stock; }

    /** Makes an independent copy so Undo can restore the old values. */
    public Product copy() {
        // Copy each field into a separate object so later edits do not change saved history.
        return new Product(productId, name, category, price, stock);
    }
}
