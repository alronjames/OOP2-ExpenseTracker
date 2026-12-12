import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class ModernCard extends JPanel {
    public ModernCard() {
        this(new BorderLayout());
    }

    public ModernCard(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBackground(UITheme.SURFACE);
        setBorder(new EmptyBorder(18, 18, 18, 18));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        int inset = 5;
        int width = Math.max(0, getWidth() - inset * 2 - 1);
        int height = Math.max(0, getHeight() - inset * 2 - 1);
        for (int offset = 5; offset >= 1; offset--) {
            g.setColor(new Color(15, 23, 42, 3));
            g.fill(new RoundRectangle2D.Float(inset, inset + offset, width, height,
                    UITheme.CARD_RADIUS, UITheme.CARD_RADIUS));
        }
        RoundRectangle2D surface = new RoundRectangle2D.Float(inset, inset, width, height,
                UITheme.CARD_RADIUS, UITheme.CARD_RADIUS);
        g.setColor(getBackground());
        g.fill(surface);
        g.setColor(UITheme.BORDER);
        g.setStroke(new BasicStroke(1f));
        g.draw(surface);
        g.dispose();
    }
}