package warehouse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Imports the CSV into the database, then exports what the database holds. */
public final class Main {
    public static void main(String[] args) {
        Path in = Path.of(args.length > 0 ? args[0] : "input/practice-data.csv");
        try (StockDatabase db = new StockDatabase("jdbc:h2:./data/warehouse")) {
            int[] counts = new int[StockDatabase.Status.values().length];
            for (StockMovement m : MovementCsvReader.read(in)) {
                counts[db.process(m).ordinal()]++;
            }
            System.out.println("Applied: " + counts[0] + ", rejected: " + counts[1]
                    + ", skipped (already saved): " + counts[2]);
            export(db, "output/balances.csv", "sku,warehouse,balance",
                    "SELECT sku, warehouse, balance FROM balances ORDER BY sku, warehouse");
            export(db, "output/movement-log.csv",
                    "movement_id,sku,direction,quantity,warehouse,status,balance_after,reason",
                    "SELECT movement_id, sku, direction, quantity, warehouse, status, balance_after, "
                    + "'\"' || reason || '\"' FROM movements ORDER BY movement_id");
            System.out.println("Database: data/warehouse.mv.db. Exports are in the output folder.");
        } catch (IllegalArgumentException | IOException | SQLException e) {
            System.err.println("Failed: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void export(StockDatabase db, String file, String header, String sql)
            throws IOException, SQLException {
        List<String> lines = new ArrayList<>();
        lines.add(header);
        lines.addAll(db.rows(sql));
        Files.createDirectories(Path.of("output"));
        Files.write(Path.of(file), lines);
    }
}
