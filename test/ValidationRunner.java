import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import warehouse.*;

/** Runs the validation cases against a separate test database. */
public final class ValidationRunner {
    private static final String URL = "jdbc:h2:./data/test";
    private static final String HEADER = "movement_id,sku,direction,quantity,warehouse\n";
    private static final StringBuilder csv =
            new StringBuilder("test_id,test_case,expected,observed,pass_fail,evidence\n");
    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        Files.deleteIfExists(Path.of("data/test.mv.db"));
        Path practice = Path.of("input/practice-data.csv");

        try (StockDatabase db = new StockDatabase(URL)) {
            record("T01", "Normal import", "applied=17; rejected=7; skipped=0; rows=24; total=85",
                    load(db, practice), "input/practice-data.csv");
        }
        try (StockDatabase db = new StockDatabase(URL)) {
            record("T02", "Data is still there after reopening", "rows=24; total=85",
                    state(db), "database closed and opened again");
            record("T03", "Same file imported twice", "applied=0; rejected=0; skipped=24; rows=24; total=85",
                    load(db, practice), "input/practice-data.csv");

            record("T04", "Empty file", "failed: input file is empty; rows=24; total=85",
                    load(db, synthetic("T04", "")), "input/synthetic-T04.csv");
            record("T05", "Missing quantity", "failed: line 2: quantity is missing; rows=24; total=85",
                    load(db, synthetic("T05", HEADER + "MOVEMENT-9001,SKU-001,in,,WH-A\n")),
                    "input/synthetic-T05.csv");

            StockDatabase.Status status = db.process(move("MOVEMENT-9002", Direction.OUT, 1000, "WH-A"));
            record("T06", "Constraint violation: out more than balance", "REJECTED; balance=4",
                    status + "; balance=" + db.balance("SKU-001", "WH-A"), "synthetic, in code");

            // Make the second write of a transaction fail, to prove the first one is undone.
            sql("ALTER TABLE movements ADD CONSTRAINT test_block CHECK (movement_id <> 'MOVEMENT-9003')");
            String outcome = "no error";
            try {
                db.process(move("MOVEMENT-9003", Direction.IN, 50, "WH-A"));
            } catch (SQLException e) {
                outcome = "error";
            }
            record("T07", "Transaction rollback", "error; balance=4; saved rows=0",
                    outcome + "; balance=" + db.balance("SKU-001", "WH-A") + "; saved rows="
                    + db.rows("SELECT 1 FROM movements WHERE movement_id = 'MOVEMENT-9003'").size(),
                    "synthetic, temporary database constraint");

            String hostile = "WH-A'); DROP TABLE balances;--";
            status = db.process(move("MOVEMENT-9004", Direction.IN, 2, hostile));
            record("T08", "SQL in a text value is stored as plain text", "APPLIED; balance=2",
                    status + "; balance=" + db.balance("SKU-001", hostile), "synthetic, in code");

            String refused = "accepted";
            try {
                sql("UPDATE balances SET balance = -1");
            } catch (SQLException e) {
                refused = "refused";
            }
            record("T09", "Database refuses a negative balance", "refused", refused, "CHECK constraint");
        }

        Files.writeString(Path.of("evidence/validation-results.csv"), csv);
        System.out.println(failures == 0 ? "All cases passed." : failures + " case(s) FAILED.");
        if (failures > 0) System.exit(1);
    }

    private static StockMovement move(String id, Direction d, int quantity, String warehouse) {
        return new StockMovement(id, new Item("SKU-001"), d, quantity, warehouse);
    }

    private static void sql(String statement) throws SQLException {
        try (Connection c = DriverManager.getConnection(URL, "sa", ""); Statement s = c.createStatement()) {
            s.execute(statement);
        }
    }

    private static Path synthetic(String id, String content) throws IOException {
        Path p = Path.of("input/synthetic-" + id + ".csv");
        Files.writeString(p, content);
        return p;
    }

    private static String load(StockDatabase db, Path file) throws IOException, SQLException {
        int[] counts = new int[3];
        try {
            for (StockMovement m : MovementCsvReader.read(file)) counts[db.process(m).ordinal()]++;
        } catch (IllegalArgumentException e) {
            return "failed: " + e.getMessage() + "; " + state(db);
        }
        return "applied=" + counts[0] + "; rejected=" + counts[1] + "; skipped=" + counts[2] + "; " + state(db);
    }

    private static String state(StockDatabase db) throws SQLException {
        return "rows=" + db.rows("SELECT 1 FROM movements").size()
                + "; total=" + db.rows("SELECT SUM(balance) FROM balances").get(0).replace("null", "0");
    }

    private static void record(String id, String name, String expected, String observed, String evidence) {
        String result = expected.equals(observed) ? "PASS" : "FAIL";
        if (result.equals("FAIL")) failures++;
        csv.append(String.join(",", id, quote(name), quote(expected), quote(observed), result, quote(evidence)))
           .append('\n');
        System.out.println(id + " " + result + " | " + name + "\n    expected: " + expected
                + "\n    observed: " + observed);
    }

    private static String quote(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }
}
