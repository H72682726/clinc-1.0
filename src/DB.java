import java.io.IOException;
import java.io.Reader;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class DB {
    private static final Properties config = loadConfig();

    private static Properties loadConfig() {
        Properties settings = new Properties();
        Path file = Path.of(System.getProperty("user.home"), ".clinic-system.properties");
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                settings.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("Cannot read " + file);
            }
        }
        return settings;
    }

    static Connection open() throws SQLException {
        String url = System.getenv().getOrDefault("CLINIC_DB_URL",
                config.getProperty("url", "jdbc:mysql://localhost:3306/db_clinic"));
        String user = System.getenv().getOrDefault("CLINIC_DB_USER", config.getProperty("user", "clinic"));
        String password = System.getenv().getOrDefault("CLINIC_DB_PASSWORD", config.getProperty("password", ""));
        return DriverManager.getConnection(url, user, password);
    }

    static PreparedStatement prepare(Connection connection, String sql, Object... params) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            for (int i = 0; i < params.length; i++) statement.setObject(i + 1, params[i]);
            return statement;
        } catch (SQLException e) {
            statement.close();
            throw e;
        }
    }

    static int change(String sql, Object... params) throws SQLException {
        try (Connection connection = open();
             PreparedStatement statement = prepare(connection, sql, params)) {
            return statement.executeUpdate();
        }
    }

    static String[] record(String sql, Object... params) throws SQLException {
        try (Connection connection = open();
             PreparedStatement statement = prepare(connection, sql, params);
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) return null;
            String[] values = new String[result.getMetaData().getColumnCount()];
            for (int i = 0; i < values.length; i++) {
                values[i] = result.getString(i + 1);
                if (values[i] == null) values[i] = "";
            }
            return values;
        }
    }

    static DefaultTableModel rows(String sql) throws SQLException {
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            ResultSetMetaData meta = result.getMetaData();
            int size = meta.getColumnCount();
            Class<?>[] types = new Class<?>[size];
            DefaultTableModel model = new DefaultTableModel() {
                public boolean isCellEditable(int row, int column) { return false; }
                public Class<?> getColumnClass(int column) { return types[column]; }
            };
            for (int i = 0; i < size; i++) {
                model.addColumn(meta.getColumnLabel(i + 1));
                types[i] = switch (meta.getColumnType(i + 1)) {
                    case Types.INTEGER -> Integer.class;
                    case Types.DECIMAL -> java.math.BigDecimal.class;
                    case Types.BIT, Types.BOOLEAN -> Boolean.class;
                    default -> String.class;
                };
            }
            while (result.next()) {
                Object[] row = new Object[size];
                for (int i = 0; i < size; i++) {
                    row[i] = types[i] == String.class ? result.getString(i + 1) : result.getObject(i + 1);
                }
                model.addRow(row);
            }
            return model;
        }
    }

    static String read(String sql) throws SQLException {
        DefaultTableModel data = rows(sql);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < data.getColumnCount(); i++) {
            if (i > 0) text.append('\t');
            text.append(data.getColumnName(i));
        }
        for (int row = 0; row < data.getRowCount(); row++) {
            text.append('\n');
            for (int i = 0; i < data.getColumnCount(); i++) {
                if (i > 0) text.append('\t');
                Object value = data.getValueAt(row, i);
                if (value != null) text.append(value);
            }
        }
        return text.toString();
    }

    static void save(java.awt.Component parent, String filename, String text) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File(filename));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        Path path = chooser.getSelectedFile().toPath();
        if (Files.exists(path) && JOptionPane.showConfirmDialog(parent,
                "Replace " + path.getFileName() + "?", "Confirm", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) return;
        try {
            Files.writeString(path, text);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Cannot write file. Choose another location.");
        }
    }

    static void log(String text) {
        try {
            Files.writeString(Path.of("log.txt"), java.time.LocalDateTime.now().withNano(0) + "  " + text + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Cannot write doctor log.");
        }
    }

    static String error(SQLException error) {
        return switch (error.getErrorCode()) {
            case 1062 -> {
                String message = String.valueOf(error.getMessage());
                if (message.contains("uq_doctor_slot")) yield "This doctor already has an appointment at that time.";
                if (message.contains("uq_invoice_appointment")) yield "This appointment already has an invoice.";
                yield "That ID is already in use.";
            }
            case 1451 -> "A related record prevents deletion. Check linked appointments and invoices.";
            case 1452 -> "The selected record no longer exists. Refresh and try again.";
            case 1045 -> "Check the MySQL user and password in your local settings.";
            case 1049, 1146 -> "Check the database name and run sql/db_clinic.sql to create missing tables.";
            case 1406 -> "One of the values is too long for this field.";
            default -> "Database operation failed. Check MySQL and your connection settings. Code " + error.getErrorCode();
        };
    }
}
