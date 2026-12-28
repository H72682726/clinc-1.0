import java.sql.SQLException;

public class AppointmentsFrame extends ClinicFrame {
    AppointmentsFrame() {
        super("Appointments", "appointment", "appointments",
                new String[]{"patient_id","doctor_id","date","time","status","notes"},
                "SELECT a.id AS ID, p.name AS Patient, d.name AS Doctor, a.date AS Date, "
                + "TIME_FORMAT(a.time,'%H:%i') AS Time, a.status AS Status, a.notes AS Notes "
                + "FROM appointments a JOIN patients p ON a.patient_id=p.id "
                + "JOIN doctors d ON a.doctor_id=d.id ORDER BY a.date,a.time");
        action("Export report", () -> {
            String report = "Appointments by doctor\n"
                    + DB.read("SELECT d.name, COUNT(a.id) AS total FROM doctors d LEFT JOIN appointments a "
                    + "ON d.id=a.doctor_id GROUP BY d.id,d.name ORDER BY d.name")
                    + "\n\nAppointments by status\n"
                    + DB.read("SELECT status, COUNT(*) AS total FROM appointments GROUP BY status");
            DB.save(this, "appointments_report.txt", report);
        });
    }

    void refreshChoices() throws SQLException {
        choices("patient_id", "SELECT id, name FROM patients ORDER BY name");
        choices("doctor_id", "SELECT id, name FROM doctors ORDER BY name");
    }

    String validateFields() {
        if (value(0).isEmpty() || value(1).isEmpty()) return "Choose a patient and a doctor.";
        if (!Validation.date(value(2))) return "Enter a valid date in YYYY-MM-DD format.";
        if (!Validation.time(value(3))) return "Enter a valid 24-hour time such as 09:30.";
        return null;
    }

    boolean editable(int index) {
        return index >= 4;
    }

    boolean deleteRecord(int id) throws SQLException {
        AppointmentDeletion.Invoice invoice = AppointmentDeletion.inspect(id);
        String prompt = "Delete appointment #" + id + "?";
        if (invoice != null) {
            String description = (invoice.paid() ? "Paid invoice #" : "Unpaid invoice #") + invoice.id();
            if (!invoice.cascade()) {
                message(description + " is linked to appointment #" + id + ".\n"
                        + "The database blocks deletion. Set the status to Cancelled to keep the invoice.");
                return false;
            }
            prompt += "\n" + description + " will also be permanently deleted.\n"
                    + "To keep the invoice, change the appointment status to Cancelled instead.";
        }
        if (!confirm(prompt)) return false;
        if (AppointmentDeletion.delete(id, invoice)) return true;
        reload();
        message("The appointment or its billing details changed. Review the refreshed list.");
        return false;
    }
}
