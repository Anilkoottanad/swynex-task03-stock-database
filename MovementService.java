package warehouse;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Applies stock movements and keeps a balance per item and warehouse. */
public final class MovementService {
    /** Outcome of one movement. The balance is the value after processing. */
    public record Result(StockMovement movement, boolean applied, int balance, String reason) { }

    private record Key(Item item, String warehouse) { }

    private final Map<Key, Integer> balances = new LinkedHashMap<>();
    private final Set<String> appliedIds = new HashSet<>();

    /** Loads a balance that was saved earlier. */
    void restore(Item item, String warehouse, int balance) {
        balances.put(new Key(item, warehouse), balance);
    }

    /** Applies one movement. A rejected movement leaves every balance unchanged. */
    public Result apply(StockMovement movement) {
        Objects.requireNonNull(movement, "movement is missing");
        Key key = new Key(movement.item(), movement.warehouse());
        int current = balances.getOrDefault(key, 0);

        if (appliedIds.contains(movement.movementId())) {
            return new Result(movement, false, current, "movement already applied");
        }
        int next;
        if (movement.direction() == Direction.IN) {
            if (movement.quantity() > Integer.MAX_VALUE - current) {
                return new Result(movement, false, current, "balance limit exceeded");
            }
            next = current + movement.quantity();
        } else {
            if (movement.quantity() > current) {
                return new Result(movement, false, current,
                        "insufficient stock: available " + current + ", requested " + movement.quantity());
            }
            next = current - movement.quantity();
        }
        balances.put(key, next);
        appliedIds.add(movement.movementId());
        return new Result(movement, true, next, "");
    }

    /** Current balance; 0 if nothing has been received. */
    public int balance(String sku, String warehouse) {
        return balances.getOrDefault(new Key(new Item(sku), warehouse), 0);
    }

    /** Read-only copy of all balances, keyed "sku,warehouse". */
    public Map<String, Integer> balances() {
        Map<String, Integer> copy = new java.util.TreeMap<>();
        balances.forEach((k, v) -> copy.put(k.item().sku() + "," + k.warehouse(), v));
        return java.util.Collections.unmodifiableMap(copy);
    }
}
