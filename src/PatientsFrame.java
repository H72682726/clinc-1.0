public class PatientsFrame extends ClinicFrame {
    PatientsFrame() {
        super("Patients", "patient", "patients",
                new String[]{"name","phone","age","gender","insured","first_visit","notes"},
                "SELECT id AS ID, name AS Patient, phone AS Phone, age AS Age, gender AS Gender, "
                + "insured AS Insured, first_visit AS 'First visit', notes AS Notes FROM patients ORDER BY id");
        action("Export patients", () -> DB.save(this, "patients.txt", DB.read("SELECT * FROM patients ORDER BY id")));
    }

    String validateFields() {
        if (value(0).isEmpty()) return "Enter a patient name.";
        if (!value(1).matches("[0-9]{9,15}")) return "Enter a phone number with 9 to 15 digits.";
        if (!value(2).matches("[0-9]{1,2}") || Integer.parseInt(value(2)) < 5 || Integer.parseInt(value(2)) > 80)
            return "Enter an age between 5 and 80.";
        return null;
    }
}
