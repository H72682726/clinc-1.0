import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.sql.*;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.swing.*;

public final class ClinicTest {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            check(Validation.money("12.50", true) && !Validation.money("0", true), "invoice amount");
            check(!Validation.money("1.123", false) && !Validation.money("-1", false), "decimal format");
            check(Validation.date("2024-02-29") && !Validation.date("2025-02-29"), "calendar date");
            check(Validation.time("23:59") && !Validation.time("25:30"), "24-hour time");
            isolatedRun();
            return;
        }
        String db = args[0];
        if (!db.matches("clinic_test_[0-9a-f]{32}") || !db.equals(DB.record("SELECT DATABASE()")[0]))
            throw new IllegalStateException("Test database mismatch");
        script("db_clinic", db);
        script("demo", db);
        script("db_clinic", db);
        check(DB.rows("SELECT * FROM patients").getRowCount() == 4, "schema rerun preserves patients");
        check(LoginAccounts.registrationAvailable(), "first launch");
        check(LoginAccounts.register(42, "example-password".toCharArray()), "registration");
        check(!LoginAccounts.register(43, "another-password".toCharArray()), "single admin");
        check(LoginAccounts.authenticate(42, "wrong-password".toCharArray()) == null, "invalid login");
        check(LoginAccounts.authenticate(42, "example-password".toCharArray()).id() == 42, "login");
        SwingUtilities.invokeAndWait(ClinicTest::checkPages);
        check(DB.change("UPDATE patients SET name = ? WHERE id = ?", "نور O'Neil", 2) == 1, "update");
        check(DB.record("SELECT name FROM patients WHERE id = ?", 2)[0].equals("نور O'Neil"), "UTF-8 text");
        try {
            DB.change("INSERT INTO appointments(patient_id, doctor_id, date, time) "
                    + "SELECT patient_id,doctor_id,date,time FROM appointments WHERE id=1");
            throw new AssertionError("Allowed duplicate appointment");
        } catch (SQLException expected) {
            check(DB.error(expected).contains("doctor"), "duplicate slot feedback");
        }
        AppointmentDeletion.Invoice invoice = AppointmentDeletion.inspect(1);
        check(invoice != null && invoice.paid() && invoice.cascade(), "paid invoice detected");
        check(!AppointmentDeletion.delete(1, null), "unconfirmed cascade prevented");
        DB.change("UPDATE invoices SET paid = FALSE WHERE appointment_id = 1");
        check(!AppointmentDeletion.delete(1, invoice), "concurrent payment change protected");
        check(AppointmentDeletion.delete(1, AppointmentDeletion.inspect(1)), "confirmed cascade");
        check(DB.record("SELECT id FROM invoices WHERE appointment_id = 1") == null, "invoice removed");
        DB.change("ALTER TABLE invoices DROP FOREIGN KEY fk_inv_appointment, "
                + "ADD CONSTRAINT fk_test_restrict FOREIGN KEY (appointment_id) REFERENCES appointments(id)");
        AppointmentDeletion.Invoice blocked = AppointmentDeletion.inspect(3);
        check(blocked != null && !blocked.cascade() && !AppointmentDeletion.delete(3, blocked), "restricted deletion");
        check(AppointmentDeletion.delete(2, null), "delete without invoice");
        System.out.println("Clinic tests passed.");
    }

    private static void isolatedRun() throws Exception {
        String name = "clinic_test_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection server = DB.open(); Statement statement = server.createStatement()) {
            String url = server.getMetaData().getURL();
            int options = url.indexOf('?');
            String base = options < 0 ? url : url.substring(0, options);
            String target = base.substring(0, base.lastIndexOf('/') + 1) + name
                    + (options < 0 ? "" : url.substring(options));
            ProcessBuilder child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-cp", System.getProperty("java.class.path"), "ClinicTest", name);
            child.environment().put("CLINIC_DB_URL", target);
            statement.execute("CREATE DATABASE " + name + " CHARACTER SET utf8mb4");
            try {
                if (child.inheritIO().start().waitFor() != 0) throw new AssertionError("Integration tests failed");
            } finally {
                statement.execute("DROP DATABASE " + name);
            }
        }
    }

    private static void script(String name, String db) throws Exception {
        String sql = Files.readString(Path.of("sql", name + ".sql")).replace("db_clinic", db);
        try (Connection connection = DB.open(); Statement statement = connection.createStatement()) {
            for (String part : sql.split(";")) {
                if (!part.isBlank()) statement.execute(part);
            }
        }
    }

    private static void checkPages() {
        Theme.install();
        MainFrame window = new MainFrame(new LoginAccounts.Session(42));
        try {
            window.setSize(1280, 860);
            window.addNotify();
            for (String name : new String[]{"Doctors", "Patients", "Appointments", "Billing"}) {
                for (Component component : descendants(window.getContentPane())) {
                    if (component instanceof JToggleButton toggle && name.equals(toggle.getText())) toggle.doClick();
                }
                window.validate();
                ClinicFrame page = (ClinicFrame) descendants(window.getContentPane()).stream()
                        .filter(ClinicFrame.class::isInstance).findFirst().orElseThrow();
                check(page.grid.getRowCount() > 0, name + " table");
                check(page.grid.getColumnName(1).equals(switch (name) {
                    case "Doctors" -> "Doctor";
                    case "Billing" -> "Visit";
                    default -> "Patient";
                }), name + " navigation");
                page.grid.setRowSelectionInterval(0, 0);
                check(page.selected > 0 && page.validateFields() == null, name + " form");
                if (name.equals("Appointments")) {
                    check(page.value(4).equals("Done"), "status loaded");
                    if (System.getenv("CLINIC_CAPTURE") != null) capture(window);
                    JComboBox<?> status = (JComboBox<?>) descendants(page).stream()
                            .filter(c -> c instanceof JComboBox<?> box && "Done".equals(box.getSelectedItem()))
                            .findFirst().orElseThrow();
                    status.setSelectedItem("Cancelled");
                    JButton save = (JButton) descendants(page).stream()
                            .filter(c -> c instanceof JButton b && b.getText().equals("Save changes"))
                            .findFirst().orElseThrow();
                    save.doClick();
                    page.grid.setRowSelectionInterval(0, 0);
                    check(page.value(4).equals("Cancelled"), "save status through form");
                    check(page.value(0).equals("1") && page.value(1).equals("101"), "visit links retained");
                }
                page.search.setText("[no-match]");
                check(page.grid.getRowCount() == 0 && page.selected < 0, "clear stale selection");
                page.search.setText("");
                page.grid.getRowSorter().toggleSortOrder(0);
                page.grid.getRowSorter().toggleSortOrder(0);
                page.grid.setRowSelectionInterval(0, 0);
                check(page.selected == (Integer) page.grid.getValueAt(0, 0), "sorted selection");
            }
        } finally {
            window.dispose();
        }
    }

    private static java.util.List<Component> descendants(Container parent) {
        java.util.List<Component> result = new java.util.ArrayList<>();
        for (Component child : parent.getComponents()) {
            result.add(child);
            if (child instanceof Container container) result.addAll(descendants(container));
        }
        return result;
    }

    private static void capture(JFrame frame) {
        Container content = frame.getContentPane();
        BufferedImage image = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            content.paint(graphics);
            ImageIO.write(image, "png", Path.of("docs", "screenshots", "appointments.png").toFile());
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        } finally {
            graphics.dispose();
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
