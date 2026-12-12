import javax.swing.*;
import java.awt.*;

public class ModernTextField extends JTextField {
    private String placeholder = "";

    public ModernTextField() {
        this(0, "");
    }

    public ModernTextField(int columns) {
        this(columns, "");
    }

    public ModernTextField(int columns, String placeholder) {
        super(columns);
        this.placeholder = placeholder == null ? "" : placeholder;
        AppStyle.styleInput(this);
        setPreferredSize(new Dimension(Math.max(0, getPreferredSize().width), UITheme.BUTTON_HEIGHT));
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
        repaint();
    }

    public String getPlaceholder() {
        return placeholder;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (!getText().isEmpty() || placeholder.isEmpty() || isFocusOwner()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        Insets insets = getInsets();
        g.setFont(getFont());
        g.setColor(UITheme.MUTED_TEXT);
        FontMetrics metrics = g.getFontMetrics();
        int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(placeholder, insets.left, y);
        g.dispose();
    }
}