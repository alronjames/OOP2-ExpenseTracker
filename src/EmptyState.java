import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class EmptyState extends JPanel {
    public enum IconKind { TRANSACTIONS, SPENDING, BUDGET, TREND }

    public EmptyState(String title, String helper) {
        this(title, helper, null, null);
    }

    public EmptyState(String title, String helper, String actionLabel, Runnable action) {
        this(title, helper, actionLabel, action, IconKind.TRANSACTIONS);
    }

    public EmptyState(String title, String helper, String actionLabel, Runnable action, IconKind iconKind) {
        super(new GridBagLayout());
        setOpaque(false);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        Illustration illustration = new Illustration(iconKind);
        illustration.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(illustration);
        content.add(Box.createVerticalStrut(12));
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        heading.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
        heading.setForeground(Theme.NAVY);
        content.add(heading);
        content.add(Box.createVerticalStrut(5));
        JTextArea description = new JTextArea(helper);
        description.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        description.setForeground(UITheme.MUTED_TEXT);
        description.setOpaque(false);
        description.setEditable(false);
        description.setFocusable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setAlignmentX(Component.CENTER_ALIGNMENT);
        description.setMaximumSize(new Dimension(360, 48));
        description.setPreferredSize(new Dimension(340, 42));
        content.add(description);
        if (actionLabel != null && !actionLabel.isBlank() && action != null) {
            content.add(Box.createVerticalStrut(12));
            ModernButton button = new ModernButton(actionLabel, Theme.ButtonKind.SECONDARY);
            button.setAlignmentX(Component.CENTER_ALIGNMENT);
            button.addActionListener(event -> action.run());
            content.add(button);
        }
        add(content);
    }

    static void paintIllustration(Graphics2D graphics, int centerX, int topY) {
        paintIllustration(graphics, centerX, topY, IconKind.TRANSACTIONS);
    }

    static void paintIllustration(Graphics2D graphics, int centerX, int topY, IconKind iconKind) {
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        g.setColor(UITheme.MINT);
        g.fillOval(centerX - 25, topY, 50, 50);
        g.setColor(UITheme.TEAL);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (iconKind == null ? IconKind.TRANSACTIONS : iconKind) {
            case TRANSACTIONS -> {
                g.draw(new RoundRectangle2D.Float(centerX - 11, topY + 10, 22, 30, 4, 4));
                g.drawLine(centerX - 6, topY + 18, centerX + 6, topY + 18);
                g.drawLine(centerX - 6, topY + 24, centerX + 6, topY + 24);
                g.drawLine(centerX - 6, topY + 30, centerX + 1, topY + 30);
                g.drawLine(centerX + 5, topY + 31, centerX + 11, topY + 31);
                g.drawLine(centerX + 8, topY + 28, centerX + 8, topY + 34);
            }
            case SPENDING -> {
                g.draw(new java.awt.geom.Arc2D.Float(centerX - 12, topY + 12, 24, 24, 45, 270,
                        java.awt.geom.Arc2D.OPEN));
                g.draw(new java.awt.geom.Arc2D.Float(centerX - 12, topY + 12, 24, 24, 330, 45,
                        java.awt.geom.Arc2D.OPEN));
                g.drawLine(centerX, topY + 24, centerX + 8, topY + 17);
                g.fillOval(centerX - 2, topY + 22, 4, 4);
            }
            case BUDGET -> {
                g.draw(new RoundRectangle2D.Float(centerX - 14, topY + 15, 28, 21, 4, 4));
                g.drawLine(centerX - 9, topY + 28, centerX - 3, topY + 22);
                g.drawLine(centerX - 3, topY + 22, centerX + 2, topY + 27);
                g.drawLine(centerX + 2, topY + 27, centerX + 9, topY + 19);
                g.drawLine(centerX - 10, topY + 39, centerX + 10, topY + 39);
            }
            case TREND -> {
                g.drawLine(centerX - 13, topY + 37, centerX - 13, topY + 13);
                g.drawLine(centerX - 13, topY + 37, centerX + 14, topY + 37);
                g.drawLine(centerX - 9, topY + 31, centerX - 2, topY + 25);
                g.drawLine(centerX - 2, topY + 25, centerX + 4, topY + 29);
                g.drawLine(centerX + 4, topY + 29, centerX + 12, topY + 18);
                g.drawLine(centerX + 7, topY + 18, centerX + 12, topY + 18);
                g.drawLine(centerX + 12, topY + 18, centerX + 12, topY + 23);
            }
        }
        g.dispose();
    }

    private static final class Illustration extends JComponent {
        private final IconKind iconKind;

        private Illustration(IconKind iconKind) {
            this.iconKind = iconKind;
            setPreferredSize(new Dimension(60, 56));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            paintIllustration((Graphics2D) graphics, getWidth() / 2, 2, iconKind);
        }
    }
}