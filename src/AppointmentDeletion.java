import java.sql.*;

final class AppointmentDeletion {
    record Invoice(int id, boolean paid, boolean cascade) { }

    static Invoice inspect(int appointmentId) throws SQLException {
        try (Connection connection = DB.open()) {
            return linkedInvoice(connection, appointmentId);
        }
    }

    private static Invoice linkedInvoice(Connection connection, int appointmentId) throws SQLException {
        String sql = "SELECT i.id, i.paid, r.DELETE_RULE FROM invoices i "
                + "LEFT JOIN information_schema.REFERENTIAL_CONSTRAINTS r "
                + "ON r.CONSTRAINT_SCHEMA = DATABASE() AND r.TABLE_NAME = 'invoices' "
                + "AND r.REFERENCED_TABLE_NAME = 'appointments' WHERE i.appointment_id = ?";
        try (PreparedStatement statement = DB.prepare(connection, sql, appointmentId);
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) return null;
            return new Invoice(result.getInt(1), result.getBoolean(2), "CASCADE".equals(result.getString(3)));
        }
    }

    static boolean delete(int id, Invoice confirmed) throws SQLException {
        // Lock the parent before checking billing again so a new invoice cannot be silently removed.
        try (Connection connection = DB.open()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = DB.prepare(connection,
                        "SELECT id FROM appointments WHERE id = ? FOR UPDATE", id);
                     ResultSet row = lock.executeQuery()) {
                    if (!row.next()) {
                        connection.rollback();
                        return false;
                    }
                }
                Invoice current = linkedInvoice(connection, id);
                if (!java.util.Objects.equals(current, confirmed) || (current != null && !current.cascade())) {
                    connection.rollback();
                    return false;
                }
                try (PreparedStatement statement = DB.prepare(connection, "DELETE FROM appointments WHERE id = ?", id)) {
                    int count = statement.executeUpdate();
                    connection.commit();
                    return count == 1;
                }
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
