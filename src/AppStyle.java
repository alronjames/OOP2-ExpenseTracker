import javax.swing.*;
import java.awt.*;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Locale;

public final class AppStyle {
    public static final Color BACKGROUND = Theme.BACKGROUND;
    public static final Color SURFACE = Theme.SURFACE;
    public static final Color NAVY = Theme.NAVY;
    public static final Color MUTED = Theme.MUTED;
    public static final Color TEAL = Theme.TEAL;
    public static final Color GREEN = Theme.GREEN;
    public static final Color RED = Theme.RED;
    public static final Color BORDER = Theme.BORDER;

    private AppStyle() { }

    public static void apply() {
        Theme.apply();
    }

    public static JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(18, 18));
        panel.setBackground(BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(24, UITheme.PAGE_PADDING, 24, UITheme.PAGE_PADDING));
        return panel;
    }

    public static JPanel card(String title, JLabel value, Color accent) {
        JPanel panel = new ModernCard(new BorderLayout(6, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(14, UITheme.CARD_PADDING, 14, UITheme.CARD_PADDING));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(MUTED);
        titleLabel.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        value.setForeground(accent);
        value.setFont(Theme.font(Font.BOLD, UITheme.KPI_SIZE));
        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    public static JLabel pageTitle(String title, String subtitle) {
        return new JLabel("<html><div style='font-family:Segoe UI,sans-serif;font-size:" + UITheme.PAGE_TITLE_SIZE +
                "px;font-weight:bold;color:#12233a'>" + title + "</div><div style='font-family:Segoe UI,sans-serif;" +
                "font-size:10pt;color:#5b6b7f;margin-top:4px'>" +
                subtitle + "</div></html>");
    }

    public static void primary(JButton button) {
        Theme.styleButton(button, Theme.ButtonKind.PRIMARY);
    }

    public static void secondary(JButton button) {
        Theme.styleButton(button, Theme.ButtonKind.SECONDARY);
    }

    public static void destructive(JButton button) {
        Theme.styleButton(button, Theme.ButtonKind.DESTRUCTIVE);
    }

    public static void navigation(JButton button, boolean selected) {
        Theme.styleNavigationButton(button, selected);
    }

    public static void navigationSelected(JButton button, boolean selected) {
        Theme.setNavigationSelected(button, selected);
    }

    public static void styleInput(JComponent component) {
        Theme.styleInput(component);
    }

    public static void styleTable(JTable table) {
        ModernTable.applyStyle(table);
    }

    public static String currency(double amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-PH"));
        format.setCurrency(Currency.getInstance("PHP"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount);
    }

    public static String date(LocalDate date) {
        return Theme.date(date);
    }
}