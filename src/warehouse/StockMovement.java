package warehouse;

import java.util.Objects;

/** One movement of an item into or out of a warehouse. All fields are final. */
public final class StockMovement {
    private final String movementId;
    private final Item item;
    private final Direction direction;
    private final int quantity;
    private final String warehouse;

    public StockMovement(String movementId, Item item, Direction direction,
                         int quantity, String warehouse) {
        this.movementId = Text.require(movementId, "movement_id");
        this.item = Objects.requireNonNull(item, "item is missing");
        this.direction = Objects.requireNonNull(direction, "direction is missing");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be greater than 0, got " + quantity);
        }
        this.quantity = quantity;
        this.warehouse = Text.require(warehouse, "warehouse");
    }

    public String movementId() { return movementId; }
    public Item item() { return item; }
    public Direction direction() { return direction; }
    public int quantity() { return quantity; }
    public String warehouse() { return warehouse; }

    /** Movements are identified by movement_id only. */
    @Override public boolean equals(Object o) {
        return this == o || (o instanceof StockMovement other && movementId.equals(other.movementId));
    }

    @Override public int hashCode() { return movementId.hashCode(); }

    @Override public String toString() {
        return movementId + " " + item.sku() + " " + direction.code() + " " + quantity + " " + warehouse;
    }
}
