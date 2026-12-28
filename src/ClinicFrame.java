import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

// A page owns its table selection and form. Only a loaded row can be updated or deleted.
abstract class ClinicFrame extends JPanel {
    private final String item, table, query;
    private final String[] names;
    private final Map<String, JComponent> inputs = new LinkedHashMap<>();
    private final JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JLabel editorTitle = Theme.label("", 19, Theme.INK, true);
    private final JLabel count = Theme.label("", 14, Theme.MUTED, false);
    private final JLabel feedback = Theme.label(" ", 13, Theme.TEAL, true);
    private final JButton submit = Theme.primary("");
    private final JButton remove = new JButton("Delete");
    private final JTextField manualId = new JTextField();
    final JTextField search = new JTextField(18);
    final JTable grid = new JTable();
    int selected = -1;

    ClinicFrame(String title, String item, String table, String[] names, String query) {
        super(new BorderLayout(18, 20));
        this.item = item;
        this.table = table;
        this.names = names;
        this.query = query;
        setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        setBackground(Theme.CANVAS);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel titleLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titleLine.setOpaque(false);
        titleLine.add(Theme.label(title, 28, Theme.INK, true));
        titleLine.add(count);
        heading.add(titleLine);
        tools.setOpaque(false);
        heading.add(tools, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        add(listPanel());
        add(editor(), BorderLayout.EAST);
        reset();
    }

    private JPanel listPanel() {
        JPanel list = new JPanel(new BorderLayout());
        JPanel toolbar = Theme.panel(new BorderLayout(10, 0), 14, 16);
        search.putClientProperty("JTextField.placeholderText", "Search " + table + " by ID or keyword");
        search.putClientProperty("JTextField.showClearButton", true);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
        toolbar.add(search);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> reload());
        toolbar.add(refresh, BorderLayout.EAST);
        list.add(toolbar, BorderLayout.NORTH);
        grid.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        grid.setRowHeight(44);
        grid.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        grid.setFillsViewportHeight(true);
        grid.setAutoCreateRowSorter(true);
        grid.getTableHeader().setReorderingAllowed(false);
        grid.setForeground(Theme.INK);
        grid.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = grid.getSelectedRow();
            if (row < 0) reset();
            else run(() -> load((Integer) grid.getValueAt(row, 0)));
        });
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        list.add(scroll);
        feedback.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        list.add(feedback, BorderLayout.SOUTH);
        return list;
    }

    private JPanel editor() {
        JPanel editor = Theme.panel(new BorderLayout(0, 15), 18, 20);
        editor.setPreferredSize(new Dimension(324, 0));
        JPanel header = new JPanel(new BorderLayout());
        header.add(editorTitle);
        JButton clear = new JButton("New");
        clear.addActionListener(e -> {
            grid.clearSelection();
            reset();
            feedback.setText(" ");
        });
        header.add(clear, BorderLayout.EAST);
        editor.add(header, BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 7));
        if (table.equals("doctors")) form.add(field("Doctor ID", manualId));
        for (String name : names) {
            JComponent input = input(name);
            inputs.put(name, input);
            form.add(field(label(name), input));
        }
        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        editor.add(scroll);
        JPanel actions = new JPanel(new BorderLayout(10, 0));
        remove.setForeground(Theme.RED);
        remove.addActionListener(e -> run(this::delete));
        submit.addActionListener(e -> run(this::save));
        actions.add(remove, BorderLayout.WEST);
        actions.add(submit);
        editor.add(actions, BorderLayout.SOUTH);
        return editor;
    }

    private JPanel field(String name, JComponent input) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        JLabel label = Theme.label(name, 13, Theme.MUTED, true);
        label.setLabelFor(input);
        panel.add(label, BorderLayout.NORTH);
        panel.add(input);
        return panel;
    }

    private String label(String name) {
        return switch (name) {
            case "date", "invoice_date" -> "Date (YYYY-MM-DD)";
            case "time" -> "Time (HH:mm)";
            case "patient_id" -> "Patient";
            case "doctor_id" -> "Doctor";
            case "appointment_id" -> "Appointment";
            default -> Character.toUpperCase(name.charAt(0)) + name.substring(1).replace('_', ' ');
        };
    }

    private JComponent input(String name) {
        return switch (name) {
            case "gender" -> new JComboBox<>(new String[]{"Male", "Female"});
            case "payment_method" -> new JComboBox<>(new String[]{"Cash", "Card"});
            case "status" -> new JComboBox<>(new String[]{"Pending", "Done", "Cancelled"});
            case "insured", "first_visit", "paid", "full_time", "telemedicine" -> new JCheckBox("Yes");
            case "patient_id", "doctor_id", "appointment_id" -> new JComboBox<Choice>();
            case "specialty" -> {
                JComboBox<String> specialty = new JComboBox<>(new String[]{"General Medicine", "Pediatrics",
                        "Cardiology", "Dermatology", "Orthopedics", "Dentistry", "ENT", "Ophthalmology"});
                specialty.setEditable(true);
                yield specialty;
            }
            default -> new JTextField();
        };
    }

    record Choice(int id, String description) {
        public String toString() { return id + "   " + description; }
    }

    @SuppressWarnings("unchecked")
    void choices(String column, String sql) throws SQLException {
        JComboBox<Choice> combo = (JComboBox<Choice>) inputs.get(column);
        DefaultTableModel rows = DB.rows(sql);
        combo.removeAllItems();
        for (int i = 0; i < rows.getRowCount(); i++) {
            combo.addItem(new Choice((int) rows.getValueAt(i, 0), rows.getValueAt(i, 1).toString()));
        }
        combo.setSelectedIndex(-1);
        combo.putClientProperty("JComboBox.placeholderText", "Select " + label(column).toLowerCase());
    }

    void refreshChoices() throws SQLException { }
    boolean editable(int index) { return true; }
    void saved(String action, int number) { }
    abstract String validateFields();

    interface Task { void execute() throws SQLException; }

    void run(Task task) {
        try {
            task.execute();
        } catch (SQLException e) {
            message(DB.error(e));
        }
    }

    void action(String title, Task task) {
        JButton button = new JButton(title);
        button.addActionListener(e -> run(task));
        tools.add(button);
    }

    void message(String text) {
        JOptionPane.showMessageDialog(this, text, "Clinic", JOptionPane.INFORMATION_MESSAGE);
    }

    void reload() {
        grid.clearSelection();
        reset();
        feedback.setText(" ");
        run(() -> {
            DefaultTableModel data = DB.rows(query);
            grid.setModel(data);
            for (int i = 0; i < data.getColumnCount(); i++) {
                String header = data.getColumnName(i);
                TableColumn column = grid.getColumnModel().getColumn(i);
                if (i == 0) column.setMaxWidth(60);
                else if (header.equals("Doctor") || header.equals("Patient") || header.equals("Notes"))
                    column.setPreferredWidth(135);
                else if (header.equals("Time") || header.equals("Age")) column.setPreferredWidth(52);
                else if (header.equals("Date")) column.setPreferredWidth(96);
                if (header.equals("Status") || header.equals("Payment")) column.setCellRenderer(new StatusCell());
            }
            filter();
            refreshChoices();
        });
    }

    private void filter() {
        TableRowSorter<?> sorter = (TableRowSorter<?>) grid.getRowSorter();
        String keyword = search.getText().strip();
        sorter.setRowFilter(keyword.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + java.util.regex.Pattern.quote(keyword)));
        count.setText("   " + grid.getRowCount() + (grid.getRowCount() == 1 ? " record" : " records"));
        feedback.setText(grid.getRowCount() == 0 ? "No matching records." : " ");
    }

    private void reset() {
        selected = -1;
        manualId.setText("");
        manualId.setEditable(true);
        for (String name : names) {
            JComponent input = inputs.get(name);
            input.setEnabled(true);
            if (input instanceof JCheckBox check) check.setSelected(name.equals("first_visit"));
            else if (input instanceof JComboBox<?> combo) combo.setSelectedIndex(name.endsWith("_id") ? -1 : 0);
            else if (input instanceof JTextField field) {
                field.setText(switch (name) {
                    case "date", "invoice_date" -> LocalDate.now().toString();
                    case "time" -> "09:00";
                    default -> "";
                });
            }
        }
        editorTitle.setText("New " + item);
        submit.setText("Add " + item);
        remove.setEnabled(false);
    }

    private void load(int id) throws SQLException {
        reset();
        String[] values = DB.record("SELECT " + columns() + " FROM " + table + " WHERE id = ?", id);
        if (values == null) {
            reload();
            message("Record no longer exists.");
            return;
        }
        manualId.setText(String.valueOf(id));
        manualId.setEditable(false);
        for (int i = 0; i < names.length; i++) {
            JComponent input = inputs.get(names[i]);
            String value = values[i];
            if (input instanceof JCheckBox check) check.setSelected(value.equals("1") || Boolean.parseBoolean(value));
            else if (input instanceof JComboBox<?> combo) {
                if (names[i].endsWith("_id")) {
                    for (int j = 0; j < combo.getItemCount(); j++) {
                        if (((Choice) combo.getItemAt(j)).id() == Integer.parseInt(value)) combo.setSelectedIndex(j);
                    }
                } else combo.setSelectedItem(value);
            } else if (input instanceof JTextField field) {
                if (names[i].equals("time") && value.endsWith(":00") && value.length() == 8) value = value.substring(0, 5);
                field.setText(value);
            }
            input.setEnabled(editable(i));
        }
        selected = id;
        editorTitle.setText(label(item) + " #" + id);
        submit.setText("Save changes");
        remove.setEnabled(true);
        feedback.setText(" ");
    }

    String value(int index) {
        JComponent input = inputs.get(names[index]);
        if (input instanceof JCheckBox check) return check.isSelected() ? "1" : "0";
        if (input instanceof JComboBox<?> combo) {
            Object choice = combo.isEditable() ? combo.getEditor().getItem() : combo.getSelectedItem();
            if (choice instanceof Choice row) return Integer.toString(row.id());
            return Objects.toString(choice, "").strip();
        }
        return ((JTextField) input).getText().strip();
    }

    private String columns() {
        return "`" + String.join("`,`", names) + "`";
    }

    private void save() throws SQLException {
        if (table.equals("doctors") && !Validation.positiveId(manualId.getText().strip())) {
            message("Enter a positive doctor ID.");
            return;
        }
        String problem = validateFields();
        if (problem != null) {
            message(problem);
            return;
        }
        List<Object> parameters = new ArrayList<>();
        String sql;
        boolean adding = selected < 0;
        int id = selected;
        if (adding) {
            String columns = columns();
            if (table.equals("doctors")) {
                columns = "id," + columns;
                id = Integer.parseInt(manualId.getText().strip());
                parameters.add(id);
            }
            for (int i = 0; i < names.length; i++) parameters.add(value(i));
            String placeholders = String.join(",", Collections.nCopies(parameters.size(), "?"));
            sql = "INSERT INTO " + table + " (" + columns + ") VALUES (" + placeholders + ")";
        } else {
            StringJoiner changes = new StringJoiner(", ");
            for (int i = 0; i < names.length; i++) {
                if (editable(i)) {
                    changes.add("`" + names[i] + "` = ?");
                    parameters.add(value(i));
                }
            }
            sql = "UPDATE " + table + " SET " + changes + " WHERE id = ?";
            parameters.add(selected);
        }
        int affected = DB.change(sql, parameters.toArray());
        if (affected > 0) saved(adding ? "Save" : "Update", id);
        search.setText("");
        reload();
        feedback.setText(affected == 0 ? "No changes saved. Check the refreshed list."
                : label(item) + (adding ? " added." : " updated."));
    }

    boolean deleteRecord(int id) throws SQLException {
        if (!confirm("Delete " + item + " #" + id + "?")) return false;
        if (DB.change("DELETE FROM " + table + " WHERE id = ?", id) == 1) return true;
        reload();
        message("The record was already deleted.");
        return false;
    }

    boolean confirm(String text) {
        Object[] options = {"Cancel", "Delete"};
        return JOptionPane.showOptionDialog(this, text, "Confirm deletion", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[0]) == 1;
    }

    private void delete() throws SQLException {
        int id = selected;
        if (id < 0 || !deleteRecord(id)) return;
        saved("Delete", id);
        reload();
        feedback.setText(label(item) + " #" + id + " deleted.");
    }

    private static class StatusCell extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                        boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setFont(table.getFont().deriveFont(Font.BOLD, 13f));
            setForeground(switch (String.valueOf(value)) {
                case "Done", "Paid" -> Theme.TEAL;
                case "Cancelled" -> Theme.RED;
                default -> new Color(0x925409);
            });
            return this;
        }
    }
}
