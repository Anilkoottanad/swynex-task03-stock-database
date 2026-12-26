package warehouse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads the movement CSV. Any invalid row rejects the whole file. */
public final class MovementCsvReader {
    static final String HEADER = "movement_id,sku,direction,quantity,warehouse";

    private MovementCsvReader() { }

    public static List<StockMovement> read(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty()) throw new IllegalArgumentException("input file is empty");
        if (!lines.get(0).replace("\uFEFF", "").equals(HEADER)) {
            throw new IllegalArgumentException("line 1: header must be " + HEADER);
        }
        List<StockMovement> movements = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Map<String, Item> items = new HashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            try {
                String[] f = line.split(",", -1);
                if (f.length != 5) throw new IllegalArgumentException("expected 5 fields, got " + f.length);
                Item item = items.computeIfAbsent(f[1], Item::new);
                StockMovement m = new StockMovement(
                        f[0], item, Direction.fromCode(f[2]), parseQuantity(f[3]), f[4]);
                if (!seenIds.add(m.movementId())) {
                    throw new IllegalArgumentException("duplicate movement_id " + m.movementId());
                }
                movements.add(m);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("line " + (i + 1) + ": " + e.getMessage());
            }
        }
        if (movements.isEmpty()) throw new IllegalArgumentException("input file has no data rows");
        return List.copyOf(movements);
    }

    private static int parseQuantity(String value) {
        if (value.isBlank()) throw new IllegalArgumentException("quantity is missing");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("quantity must be a whole number, got '" + value + "'");
        }
    }
}
