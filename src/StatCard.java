import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.util.Locale;

public class StatCard extends ModernCard {
    private final JLabel titleLabel = new JLabel();
    private final JLabel valueLabel = new JLabel("₱0.00");
    private final JLabel trendLabel = new JLabel(" ");
    private final JButton actionLink = new JButton();
    private final IconKind iconKind;
    private final Color accent;
    private final boolean currency;
    private final IconChip iconChip;
    private Animator valueAnimation;
    private double currentValue;
    private Color valueColor = Theme.NAVY;
    private boolean hero;
    private JComponent footerComponent;

    public StatCard(String title, String iconText, Color accent) {
        this(title, iconText, accent, true);
    }

    public StatCard(String title, String iconText, Color accent, boolean currency) {
        super(new BorderLayout(12, 8));
        this.iconKind = IconKind.from(iconText);
        this.accent = accent == null ? UITheme.TEAL : accent;
        this.currency = currency;
        setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        iconChip = new IconChip(this.iconKind, this.accent);
        header.add(iconChip, BorderLayout.WEST);
        titleLabel.setText(title == null ? "" : title);
        titleLabel.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        titleLabel.setForeground(UITheme.MUTED_TEXT);
        header.add(titleLabel, BorderLayout.CENTER);
        valueLabel.setFont(Theme.font(Font.BOLD, UITheme.KPI_SIZE));
        valueLabel.setForeground(Theme.NAVY);
        trendLabel.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        trendLabel.setForeground(UITheme.MUTED_TEXT);
        JPanel values = new JPanel();
        values.setLayout(new BoxLayout(values, BoxLayout.Y_AXIS));
        values.setOpaque(false);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        trendLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        Theme.styleLinkButton(actionLink);
        actionLink.setHorizontalAlignment(SwingConstants.LEFT);
        actionLink.setMargin(new Insets(0, 0, 0, 0));
        actionLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionLink.setVisible(false);
        values.add(valueLabel);
        values.add(Box.createVerticalStrut(4));
        values.add(trendLabel);
        values.add(actionLink);
        add(header, BorderLayout.NORTH);
        add(values, BorderLayout.CENTER);
    }

    public void setValue(double value, String trend) {
        if (!Double.isFinite(value)) value = 0;
        if (valueAnimation != null) valueAnimation.cancel();
        double start = currentValue;
        double target = value;
        valueAnimation = Animator.animate(500, progress -> {
            currentValue = start + (target - start) * progress;
            valueLabel.setText(format(currentValue));
            fitValueFont();
        }, () -> {
            currentValue = target;
            valueLabel.setText(format(target));
            fitValueFont();
        });
        setTrend(trend);
    }

    public void setDisplayValue(String value) {
        if (valueAnimation != null) valueAnimation.cancel();
        currentValue = 0;
        valueLabel.setText(value == null ? "—" : value);
        fitValueFont();
    }

    public void setTrend(String trend) {
        trendLabel.setText(trend == null || trend.isBlank() ? " " : trend);
        trendLabel.setVisible(!actionLink.isVisible());
    }

    public void setActionLink(String text, Runnable action) {
        for (ActionListener listener : actionLink.getActionListeners()) actionLink.removeActionListener(listener);
        boolean visible = text != null && !text.isBlank() && action != null;
        actionLink.setVisible(visible);
        trendLabel.setVisible(!visible);
        if (visible) {
            actionLink.setText(text);
            actionLink.getAccessibleContext().setAccessibleName(text);
            actionLink.addActionListener(event -> action.run());
        }
        revalidate();
        repaint();
    }

    public void setFooterComponent(JComponent component) {
        if (footerComponent != null) remove(footerComponent);
        footerComponent = component;
        if (footerComponent != null) add(footerComponent, BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    @Override
    public void doLayout() {
        super.doLayout();
        fitValueFont();
    }

    private void fitValueFont() {
        int availableWidth = getWidth() > 0 ? getWidth() - 34 : 0;
        int size = UITheme.KPI_SIZE;
        if (availableWidth > 0) {
            Font font = Theme.font(Font.BOLD, size);
            while (size > 14 && getFontMetrics(font).stringWidth(valueLabel.getText()) > availableWidth) {
                font = Theme.font(Font.BOLD, --size);
            }
            valueLabel.setFont(font);
        }
    }

    public void setValueColor(Color color) {
        valueColor = color == null ? Theme.NAVY : color;
        if (!hero) valueLabel.setForeground(valueColor);
    }

    public void setHero(boolean hero) {
        this.hero = hero;
        Color foreground = hero ? Color.WHITE : valueColor;
        titleLabel.setForeground(hero ? new Color(229, 248, 245) : UITheme.MUTED_TEXT);
        valueLabel.setForeground(foreground);
        trendLabel.setForeground(hero ? new Color(229, 248, 245) : UITheme.MUTED_TEXT);
        iconChip.setHero(hero);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (!hero) return;
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        int inset = 5;
        Shape card = new RoundRectangle2D.Float(inset, inset, getWidth() - inset * 2 - 1,
                getHeight() - inset * 2 - 1, UITheme.CARD_RADIUS, UITheme.CARD_RADIUS);
        g.setPaint(new GradientPaint(inset, inset, UITheme.TEAL, getWidth() - inset, getHeight(), UITheme.TEAL_HOVER));
        g.fill(card);
        g.setColor(new Color(255, 255, 255, 75));
        g.draw(card);
        g.dispose();
    }

    private String format(double value) {
        if (currency) return AppStyle.currency(value);
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }

    private static final class IconChip extends JComponent {
        private final IconKind iconKind;
        private final Color accent;
        private boolean hero;

        private IconChip(IconKind iconKind, Color accent) {
            this.iconKind = iconKind;
            this.accent = accent;
            setPreferredSize(new Dimension(38, 38));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
            setOpaque(false);
        }

        private void setHero(boolean hero) {
            this.hero = hero;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setColor(hero ? new Color(255, 255, 255, 42)
                    : new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 28));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.setColor(hero ? Color.WHITE : accent);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int centerX = getWidth() / 2;
            int centerY = getHeight() / 2;
            switch (iconKind) {
                case BALANCE -> {
                    g.drawOval(centerX - 10, centerY - 10, 20, 20);
                    g.drawLine(centerX - 6, centerY + 4, centerX - 1, centerY - 1);
                    g.drawLine(centerX - 1, centerY - 1, centerX + 3, centerY + 2);
                    g.drawLine(centerX + 3, centerY + 2, centerX + 7, centerY - 5);
                }
                case INCOME -> {
                    g.drawLine(centerX, centerY + 8, centerX, centerY - 8);
                    g.drawLine(centerX, centerY - 8, centerX - 6, centerY - 2);
                    g.drawLine(centerX, centerY - 8, centerX + 6, centerY - 2);
                    g.drawLine(centerX - 8, centerY + 8, centerX + 8, centerY + 8);
                }
                case SPENDING -> {
                    g.drawLine(centerX, centerY - 8, centerX, centerY + 8);
                    g.drawLine(centerX, centerY + 8, centerX - 6, centerY + 2);
                    g.drawLine(centerX, centerY + 8, centerX + 6, centerY + 2);
                    g.drawLine(centerX - 8, centerY - 8, centerX + 8, centerY - 8);
                }
                case BUDGET -> {
                    g.drawRoundRect(centerX - 10, centerY - 7, 20, 15, 4, 4);
                    g.drawLine(centerX - 7, centerY - 2, centerX + 7, centerY - 2);
                    g.drawOval(centerX + 3, centerY + 1, 3, 3);
                }
            }
            g.dispose();
        }
    }

    private enum IconKind {
        BALANCE, INCOME, SPENDING, BUDGET;

        private static IconKind from(String legacyIcon) {
            if ("↗".equals(legacyIcon)) return BALANCE;
            if ("↑".equals(legacyIcon)) return INCOME;
            if ("↓".equals(legacyIcon)) return SPENDING;
            return BUDGET;
        }
    }
}