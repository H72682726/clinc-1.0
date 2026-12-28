import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class Theme {
    static final Color INK = new Color(0x162F40);
    static final Color MUTED = new Color(0x526879);
    static final Color TEAL = new Color(0x006E65);
    static final Color CANVAS = new Color(0xF2F6F8);
    static final Color LINE = new Color(0xDDE6EA);
    static final Color RED = new Color(0xAD3542);

    static void install() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Component.accentColor", TEAL);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("Button.margin", new Insets(7, 13, 7, 13));
        UIManager.put("TextField.margin", new Insets(7, 10, 7, 10));
        UIManager.put("ComboBox.padding", new Insets(6, 9, 6, 9));
        UIManager.put("TableHeader.background", new Color(0xF5F8FA));
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.font", new Font("Segoe UI", Font.BOLD, 13));
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Table.selectionBackground", new Color(0xD9F2EE));
        UIManager.put("Table.selectionInactiveBackground", new Color(0xD9F2EE));
        UIManager.put("Table.selectionForeground", INK);
        UIManager.put("Table.selectionInactiveForeground", INK);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", new Color(0xEAF0F3));
        UIManager.put("Label.foreground", INK);
        UIManager.put("Panel.background", Color.WHITE);
    }

    static JPanel panel(LayoutManager layout, int vertical, int horizontal) {
        JPanel panel = new JPanel(layout);
        panel.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
        return panel;
    }

    static JLabel label(String text, int size, Color color, boolean bold) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        label.setForeground(color);
        return label;
    }

    static JButton primary(String text) {
        JButton button = new JButton(text);
        button.setBackground(TEAL);
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD));
        return button;
    }

    static JPanel brand() {
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        brand.setOpaque(false);
        JLabel mark = label("+", 25, Color.WHITE, true);
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        mark.setPreferredSize(new Dimension(34, 34));
        mark.setOpaque(true);
        mark.setBackground(TEAL);
        brand.add(mark);
        brand.add(label("  Clinic", 22, INK, true));
        return brand;
    }
}
