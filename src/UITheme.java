import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.geom.Path2D;

public final class UITheme {
    public static final Color CANVAS = new Color(244, 246, 248);
    public static final Color SURFACE = Color.WHITE;
    public static final Color PRIMARY_TEXT = new Color(18, 35, 58);
    public static final Color BODY_TEXT = new Color(71, 85, 105);
    public static final Color MUTED_TEXT = new Color(91, 107, 127);
    public static final Color TEAL = new Color(15, 118, 110);
    public static final Color TEAL_HOVER = new Color(17, 94, 89);
    public static final Color MINT = new Color(230, 250, 247);
    public static final Color INCOME = new Color(21, 128, 61);
    public static final Color SPENDING = new Color(185, 28, 28);
    public static final Color WARNING = new Color(180, 83, 9);
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color SIDEBAR = new Color(241, 245, 249);

    public static final int PAGE_TITLE_SIZE = 28;
    public static final int SECTION_TITLE_SIZE = 18;
    public static final int BODY_SIZE = 14;
    public static final int HELPER_SIZE = 12;
    public static final int KPI_SIZE = 28;
    public static final int BUTTON_HEIGHT = 40;
    public static final int CARD_RADIUS = 16;
    public static final int PAGE_PADDING = 32;
    public static final int CARD_PADDING = 16;
    public static final int GRID_UNIT = 8;

    private UITheme() { }

    public static void apply() {
        Theme.apply();
    }

    public static Font font(int style, float size) {
        return Theme.font(style, size);
    }

    public static Border roundedBorder(Color color, int radius) {
        return Theme.roundedBorder(color, radius);
    }

    public static void styleInput(JComponent component) {
        Theme.styleInput(component);
    }

    public static void stylePrimaryButton(JButton button) {
        Theme.styleButton(button, Theme.ButtonKind.PRIMARY);
    }

    public static void styleSecondaryButton(JButton button) {
        Theme.styleButton(button, Theme.ButtonKind.SECONDARY);
    }

    public static void styleDangerButton(JButton button) {
        Theme.styleButton(button, Theme.ButtonKind.DESTRUCTIVE);
    }

    public static void applyRenderingHints(Graphics2D graphics) {
        Theme.applyRenderingHints(graphics);
    }

    public static final class BrandMark extends JComponent {
        private final Color markColor;

        public BrandMark(Color markColor, int size) {
            this.markColor = markColor;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D copy = (Graphics2D) graphics.create();
            applyRenderingHints(copy);
            float scale = Math.min(getWidth(), getHeight()) / 40f;
            copy.scale(scale, scale);
            copy.setColor(markColor);
            copy.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            copy.drawRoundRect(5, 9, 30, 22, 5, 5);
            copy.drawLine(6, 15, 34, 15);
            Path2D chart = new Path2D.Float();
            chart.moveTo(10, 26);
            chart.lineTo(15, 21);
            chart.lineTo(20, 24);
            chart.lineTo(25, 19);
            copy.draw(chart);
            copy.fillOval(28, 20, 3, 3);
            copy.dispose();
        }
    }

    public static final class AvatarBadge extends JComponent {
        private final String initial;

        public AvatarBadge(String name, int size) {
            initial = name == null || name.isBlank() ? "?" : name.substring(0, 1).toUpperCase();
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setOpaque(false);
            setToolTipText(name);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D copy = (Graphics2D) graphics.create();
            applyRenderingHints(copy);
            int diameter = Math.min(getWidth(), getHeight()) - 2;
            copy.setColor(TEAL);
            copy.fillOval((getWidth() - diameter) / 2, (getHeight() - diameter) / 2, diameter, diameter);
            copy.setColor(Color.WHITE);
            copy.setFont(font(Font.BOLD, Math.max(12, diameter * 0.48f)));
            FontMetrics metrics = copy.getFontMetrics();
            copy.drawString(initial, (getWidth() - metrics.stringWidth(initial)) / 2,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            copy.dispose();
        }
    }
}