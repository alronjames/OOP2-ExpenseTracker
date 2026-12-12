import javax.swing.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;

public class ModernComboBox<E> extends JComboBox<E> {
    public ModernComboBox(E[] items) {
        super(items);
        configure();
    }

    public ModernComboBox(ComboBoxModel<E> model) {
        super(model);
        configure();
    }

    private void configure() {
        AppStyle.styleInput(this);
        setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                           boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                label.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
                label.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
                label.setForeground(selected ? Theme.NAVY : Theme.NAVY);
                label.setBackground(selected ? UITheme.MINT : UITheme.SURFACE);
                return label;
            }
        });
        setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                return new ChevronButton();
            }
        });
        setBorder(Theme.inputBorder(UITheme.BORDER));
        setBackground(UITheme.SURFACE);
        setForeground(Theme.NAVY);
        setOpaque(true);
        setMinimumSize(new Dimension(0, UITheme.BUTTON_HEIGHT));
        setPreferredSize(new Dimension(Math.max(110, getPreferredSize().width), UITheme.BUTTON_HEIGHT));
    }

    private static final class ChevronButton extends JButton {
        private ChevronButton() {
            setFocusable(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setPreferredSize(new Dimension(32, UITheme.BUTTON_HEIGHT));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            int x = getWidth() / 2;
            int y = getHeight() / 2 - 2;
            g.setColor(UITheme.MUTED_TEXT);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x - 4, y, x, y + 4);
            g.drawLine(x, y + 4, x + 4, y);
            g.dispose();
        }
    }
}