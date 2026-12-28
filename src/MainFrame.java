import javax.swing.*;
import java.awt.*;
import java.nio.file.*;
import java.io.IOException;

public class MainFrame extends JFrame {
    private final JPanel workspace = new JPanel(new BorderLayout());
    private final ButtonGroup sections = new ButtonGroup();

    MainFrame(LoginAccounts.Session session) {
        super("Clinic Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel bar = Theme.panel(new BorderLayout(26, 0), 14, 24);
        bar.add(Theme.brand(), BorderLayout.WEST);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        for (String name : new String[]{"Doctors", "Patients", "Appointments", "Billing"}) {
            JToggleButton button = new JToggleButton(name);
            button.putClientProperty("FlatLaf.style",
                    "arc: 10; borderWidth: 0; selectedBackground: #D9F2EE; selectedForeground: #006E65");
            button.addActionListener(e -> showSection(name));
            sections.add(button);
            navigation.add(button);
        }
        bar.add(navigation);
        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        account.add(Theme.label("Admin " + session.id(), 13, Theme.MUTED, false));
        JButton logout = new JButton("Log out");
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        account.add(logout);
        bar.add(account, BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);
        add(workspace);
        sections.getElements().nextElement().setSelected(true);
        showSection("Doctors");
        setMinimumSize(new Dimension(940, 650));
        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1280, bounds.width), Math.min(860, bounds.height));
        setLocationRelativeTo(null);
    }

    void showSection(String name) {
        ClinicFrame page = switch (name) {
            case "Patients" -> new PatientsFrame();
            case "Appointments" -> new AppointmentsFrame();
            case "Billing" -> new BillingFrame();
            default -> new DoctorsFrame();
        };
        workspace.removeAll();
        workspace.add(page);
        workspace.revalidate();
        workspace.repaint();
        page.reload();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new LoginFrame().setVisible(true);
        });
    }
}

class DoctorsFrame extends ClinicFrame {
    DoctorsFrame() {
        super("Doctors", "doctor", "doctors",
                new String[]{"name","specialty","salary","full_time","telemedicine"},
                "SELECT id AS ID, name AS Doctor, specialty AS Specialty, salary AS Salary, "
                + "full_time AS 'Full time', telemedicine AS Telemedicine FROM doctors ORDER BY id");
        action("View log", () -> {
            try {
                Path path = Path.of("log.txt");
                JTextArea text = new JTextArea(Files.exists(path) ? Files.readString(path) : "No entries yet.", 15, 45);
                text.setEditable(false);
                JOptionPane.showMessageDialog(this, new JScrollPane(text), "Doctor activity", JOptionPane.PLAIN_MESSAGE);
            } catch (IOException e) {
                message("Cannot read log.");
            }
        });
    }

    String validateFields() {
        if (value(0).isEmpty() || value(1).isEmpty()) return "Enter a name and specialty.";
        if (!Validation.money(value(2), false)) return "Enter a non-negative salary with up to two decimal places.";
        return null;
    }

    void saved(String action, int id) {
        DB.log(action + " doctor ID " + id);
    }
}
