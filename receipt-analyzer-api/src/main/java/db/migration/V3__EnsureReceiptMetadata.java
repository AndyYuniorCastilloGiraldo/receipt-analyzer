package db.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V3__EnsureReceiptMetadata extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        ensureColumn(connection, "receipts", "merchant_tax_id", "VARCHAR(32) NULL");
        ensureColumn(connection, "receipts", "merchant_address", "VARCHAR(300) NULL");
        ensureColumn(connection, "receipts", "purchase_time", "TIME(6) NULL");
        ensureColumn(connection, "receipts", "receipt_number", "VARCHAR(100) NULL");
        ensureColumn(connection, "receipts", "receipt_type", "VARCHAR(80) NULL");
        ensureColumn(connection, "receipts", "subtotal", "DECIMAL(12,2) NULL");
        ensureColumn(connection, "receipts", "tax_amount", "DECIMAL(12,2) NULL");
        ensureColumn(connection, "receipts", "discounts", "DECIMAL(12,2) NULL");
        ensureColumn(connection, "receipts", "tip", "DECIMAL(12,2) NULL");
        ensureColumn(connection, "receipts", "payment_method", "VARCHAR(100) NULL");
        ensureColumn(connection, "receipts", "observations", "VARCHAR(500) NULL");
        ensureColumn(connection, "receipts", "additional_data", "TEXT NULL");

        ensureColumn(connection, "products", "unit", "VARCHAR(40) NULL");
        ensureColumn(connection, "products", "discount", "DECIMAL(12,2) NULL");
        ensureColumn(connection, "products", "tax_amount", "DECIMAL(12,2) NULL");
        ensureColumn(connection, "products", "category", "VARCHAR(100) NULL");
        ensureColumn(connection, "products", "additional_data", "TEXT NULL");
    }

    private void ensureColumn(
            Connection connection,
            String table,
            String column,
            String definition) throws Exception {
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND column_name = ?
                """)) {
            query.setString(1, table);
            query.setString(2, column);
            try (ResultSet result = query.executeQuery()) {
                result.next();
                if (result.getInt(1) > 0) {
                    return;
                }
            }
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
        }
    }
}
