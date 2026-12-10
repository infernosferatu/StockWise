package stockwise.model;

/** One reversible change kept by the LIFO action-history stack. */
public class Action {
    // before/after are snapshots: one is null for ADD or DELETE; both are set for UPDATE or SALE.
    public enum Type {
        ADD, UPDATE, DELETE, SALE
    }
    private final Type type;
    private final Product before;
    private final Product after;
    private final int index;

    public Action(Type type, Product before, Product after, int index) {
        this.type = type;
        this.before = before;
        this.after = after;
        this.index = index;
    }

    public Type getType() { return type; }
    public Product getBefore() { return before; }
    public Product getAfter() { return after; }
    public int getIndex() { return index; }

    public String description() {
        // An ADD action has only an after snapshot. DELETE has only a before snapshot.
        String id;
        if (after != null) {
            id = after.getProductId();
        } else {
            id = before.getProductId();
        }
        return type + " - " + id;
    }

}
