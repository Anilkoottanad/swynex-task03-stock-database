package warehouse;

/** A stock item. Its identifier (SKU) cannot change after creation. */
public final class Item {
    private final String sku;

    public Item(String sku) { this.sku = Text.require(sku, "sku"); }

    public String sku() { return sku; }

    @Override public boolean equals(Object o) {
        return this == o || (o instanceof Item other && sku.equals(other.sku));
    }

    @Override public int hashCode() { return sku.hashCode(); }

    @Override public String toString() { return "Item[" + sku + "]"; }
}
