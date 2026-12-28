import java.sql.SQLException;

public class BillingFrame extends ClinicFrame {
    BillingFrame() {
        super("Billing", "invoice", "invoices",
                new String[]{"appointment_id","amount","payment_method","paid","invoice_date","notes"},
                "SELECT i.id AS ID, i.appointment_id AS Visit, p.name AS Patient, d.name AS Doctor, "
                + "i.amount AS Amount, i.payment_method AS Method, IF(i.paid,'Paid','Unpaid') AS Payment, "
                + "i.invoice_date AS Date, i.notes AS Notes FROM invoices i "
                + "JOIN appointments a ON i.appointment_id=a.id JOIN patients p ON a.patient_id=p.id "
                + "JOIN doctors d ON a.doctor_id=d.id ORDER BY i.id");
        action("Export invoice", this::exportInvoice);
    }

    void refreshChoices() throws SQLException {
        choices("appointment_id", "SELECT a.id, CONCAT(p.name,'  /  ',a.date,' ',TIME_FORMAT(a.time,'%H:%i')) "
                + "FROM appointments a JOIN patients p ON p.id=a.patient_id ORDER BY a.date DESC,a.time");
    }

    String validateFields() {
        if (value(0).isEmpty()) return "Choose an appointment.";
        if (!Validation.money(value(1), true)) return "Enter a positive amount with up to two decimal places.";
        if (!Validation.date(value(4))) return "Enter a valid date in YYYY-MM-DD format.";
        return null;
    }

    boolean editable(int index) {
        return index != 0 && index != 4;
    }

    private void exportInvoice() throws SQLException {
        if (selected < 0) {
            message("Select an invoice first.");
            return;
        }
        String[] record = DB.record("SELECT i.id,i.invoice_date,p.name,d.name,a.date,a.time,"
                + "i.payment_method,i.amount,IF(i.paid,'Yes','No'),i.notes FROM invoices i "
                + "JOIN appointments a ON i.appointment_id=a.id JOIN patients p ON a.patient_id=p.id "
                + "JOIN doctors d ON a.doctor_id=d.id WHERE i.id = ?", selected);
        if (record == null) {
            message("Invoice not found.");
            return;
        }
        StringBuilder text = new StringBuilder("CLINIC INVOICE\n");
        String[] labels = {"Invoice","Date","Patient","Doctor","Appointment date",
                "Appointment time","Method","Amount","Paid","Notes"};
        for (int i = 0; i < labels.length; i++) text.append(labels[i]).append(": ").append(record[i]).append("\n");
        DB.save(this, "invoice_" + selected + ".txt", text.toString());
    }
}
