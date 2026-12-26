package warehouse;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Stores movements and balances in an H2 database. One movement is one transaction. */
public final class StockDatabase implements AutoCloseable {
    public enum Status { APPLIED, REJECTED, SKIPPED }

    private final Connection connection;

    public StockDatabase(String url) throws SQLException {
        connection = DriverManager.getConnection(url, "sa", "");
        try (Statement s = connection.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS balances ("
                    + "sku VARCHAR NOT NULL, warehouse VARCHAR NOT NULL, "
                    + "balance INT NOT NULL CHECK (balance >= 0), "
                    + "PRIMARY KEY (sku, warehouse))");
            s.execute("CREATE TABLE IF NOT EXISTS movements ("
                    + "movement_id VARCHAR PRIMARY KEY, sku VARCHAR NOT NULL, "
                    + "direction VARCHAR NOT NULL CHECK (direction IN ('in', 'out')), "
                    + "quantity INT NOT NULL CHECK (quantity > 0), warehouse VARCHAR NOT NULL, "
                    + "status VARCHAR NOT NULL, balance_after INT NOT NULL, reason VARCHAR NOT NULL)");
        }
        connection.setAutoCommit(false);
    }

    /**
     * Processes one movement. The balance change and the movement record are
     * committed together, or rolled back together if anything fails.
     */
    public Status process(StockMovement m) throws SQLException {
        try {
            if (exists(m.movementId())) {
                connection.commit();
                return Status.SKIPPED;
            }
            MovementService service = new MovementService();
            service.restore(m.item(), m.warehouse(), balance(m.item().sku(), m.warehouse()));
            MovementService.Result result = service.apply(m);
            if (result.applied()) saveBalance(m, result.balance());
            saveMovement(m, result);
            connection.commit();
            return result.applied() ? Status.APPLIED : Status.REJECTED;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        }
    }

    private boolean exists(String movementId) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT 1 FROM movements WHERE movement_id = ?")) {
            p.setString(1, movementId);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    public int balance(String sku, String warehouse) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT balance FROM balances WHERE sku = ? AND warehouse = ?")) {
            p.setString(1, sku);
            p.setString(2, warehouse);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getInt(1) : 0;
            }
        }
    }

    private void saveBalance(StockMovement m, int balance) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "MERGE INTO balances (sku, warehouse, balance) KEY (sku, warehouse) VALUES (?, ?, ?)")) {
            p.setString(1, m.item().sku());
            p.setString(2, m.warehouse());
            p.setInt(3, balance);
            p.executeUpdate();
        }
    }

    private void saveMovement(StockMovement m, MovementService.Result result) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "INSERT INTO movements VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            p.setString(1, m.movementId());
            p.setString(2, m.item().sku());
            p.setString(3, m.direction().code());
            p.setInt(4, m.quantity());
            p.setString(5, m.warehouse());
            p.setString(6, result.applied() ? "APPLIED" : "REJECTED");
            p.setInt(7, result.balance());
            p.setString(8, result.reason());
            p.executeUpdate();
        }
    }

    /** Runs a fixed query and returns each row as comma-separated text. */
    public List<String> rows(String sql) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            int columns = r.getMetaData().getColumnCount();
            while (r.next()) {
                List<String> values = new ArrayList<>();
                for (int i = 1; i <= columns; i++) values.add(r.getString(i));
                rows.add(String.join(",", values));
            }
        }
        connection.commit();
        return rows;
    }

    @Override public void close() throws SQLException { connection.close(); }
}
