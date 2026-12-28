import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

public class LoginFrame extends JFrame {
    private final JTextField id = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JPasswordField confirmation = new JPasswordField();
    private final JButton submit = Theme.primary("Sign in");
    private final JButton alternate = new JButton("Register administrator");
    private final JLabel notice = Theme.label(" ", 13, Theme.RED, false);
    private final boolean registration;
    private boolean retry;

    public LoginFrame() {
        this(false);
    }

    LoginFrame(boolean registration) {
        super("Clinic Management");
        this.registration = registration;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel card = Theme.panel(new BorderLayout(0, 24), 34, 40);
        card.add(Theme.brand(), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(Theme.label(registration ? "Create administrator" : "Sign in", 24, Theme.INK, true));
        form.add(Theme.label("Admin ID", 14, Theme.MUTED, true));
        form.add(id);
        form.add(Theme.label(registration ? "Password (8+ characters)" : "Password", 14, Theme.MUTED, true));
        password.putClientProperty("JPasswordField.showRevealButton", true);
        form.add(password);
        if (registration) {
            form.add(Theme.label("Confirm password", 14, Theme.MUTED, true));
            form.add(confirmation);
            submit.setText("Create account");
            alternate.setText("Back to sign in");
        }
        form.add(notice);
        card.add(form);
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 10));
        actions.add(submit);
        actions.add(alternate);
        card.add(actions, BorderLayout.SOUTH);
        setContentPane(card);
        submit.addActionListener(e -> authenticate());
        alternate.addActionListener(e -> {
            dispose();
            if (retry) {
                new LoginFrame().setVisible(true);
                return;
            }
            LoginFrame next = registration ? new LoginFrame() : new RegisterFrame();
            next.setVisible(true);
        });
        getRootPane().setDefaultButton(submit);
        setSize(460, registration ? 605 : 520);
        setLocationRelativeTo(null);
        if (!registration) checkSetup();
    }

    private void checkSetup() {
        alternate.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            protected Boolean doInBackground() throws SQLException {
                return LoginAccounts.registrationAvailable();
            }

            protected void done() {
                try {
                    alternate.setVisible(get());
                    alternate.setEnabled(true);
                } catch (Exception e) {
                    alternate.setText("Retry connection");
                    alternate.setEnabled(true);
                    retry = true;
                    notice.setText("Check MySQL and your local connection settings.");
                }
            }
        }.execute();
    }

    private void authenticate() {
        if (!Validation.positiveId(id.getText().strip())) {
            notice.setText("Enter a positive numeric ID.");
            return;
        }
        int number = Integer.parseInt(id.getText().strip());
        char[] entered = password.getPassword();
        char[] repeated = confirmation.getPassword();
        boolean valid = registration ? entered.length >= 8 && Arrays.equals(entered, repeated) : entered.length > 0;
        Arrays.fill(repeated, '\0');
        if (!valid) {
            Arrays.fill(entered, '\0');
            notice.setText(registration ? "Confirm the same password of at least 8 characters." : "Enter your password.");
            return;
        }
        submit.setEnabled(false);
        alternate.setEnabled(false);
        password.setText("");
        confirmation.setText("");
        notice.setText(registration ? "Creating account…" : "Signing in…");
        new SwingWorker<LoginAccounts.Session, Void>() {
            protected LoginAccounts.Session doInBackground() throws Exception {
                try {
                    if (registration && !LoginAccounts.register(number, entered)) return null;
                    return LoginAccounts.authenticate(number, entered);
                } finally {
                    Arrays.fill(entered, '\0');
                }
            }

            protected void done() {
                if (!isDisplayable()) return;
                try {
                    LoginAccounts.Session session = get();
                    if (session == null) {
                        notice.setText(registration ? "Admin already exists. Return to sign in." : "Incorrect ID or password.");
                        return;
                    }
                    new MainFrame(session).setVisible(true);
                    dispose();
                } catch (ExecutionException e) {
                    notice.setText("Check MySQL and your local connection settings.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    submit.setEnabled(true);
                    alternate.setEnabled(true);
                }
            }
        }.execute();
    }
}
