import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.util.LinkedHashMap;
import java.util.Map;

public class DonutChart extends JPanel {
    private static final Color[] COLORS = {
            new Color(15, 118, 110), new Color(79, 70, 229), new Color(180, 83, 9),
            new Color(8, 145, 178), new Color(220, 38, 38), new Color(71, 85, 105)
    };
    private final Map<String, Double> values = new LinkedHashMap<>();
    private final ChartView chart = new ChartView();
    private final JPanel legend = new JPanel();
    private Animator animation;
    private double total;
    private double progress = 1;

    public DonutChart() {
        super(new BorderLayout(16, 0));
        setOpaque(false);
        chart.setPreferredSize(new Dimension(145, 180));
        chart.setMinimumSize(new Dimension(130, 130));
        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        add(chart, BorderLayout.WEST);
        JScrollPane legendScroll = new JScrollPane(legend);
        legendScroll.setBorder(BorderFactory.createEmptyBorder());
        legendScroll.setOpaque(false);
        legendScroll.getViewport().setOpaque(false);
        legendScroll.getVerticalScrollBar().setUnitIncrement(12);
        add(legendScroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(330, 190));
        getAccessibleContext().setAccessibleName("Spending by category chart");
    }

    public void setData(Map<String, Double> data) {
        if (animation != null) animation.cancel();
        values.clear();
        total = 0;
        if (data != null) {
            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double value = entry.getValue() == null ? 0 : entry.getValue();
                if (!Double.isFinite(value) || value <= 0) continue;
                String category = entry.getKey() == null || entry.getKey().isBlank() ? "Uncategorized" : entry.getKey();
                values.put(category, value);
                total += value;
            }
        }
        rebuildLegend();
        progress = values.isEmpty() ? 1 : 0;
        if (values.isEmpty()) {
            chart.repaint();
            getAccessibleContext().setAccessibleDescription("No category spending has been recorded.");
            return;
        }
        animation = Animator.animate(500, value -> {
            progress = value;
            chart.repaint();
        }, () -> {
            progress = 1;
            chart.repaint();
        });
        getAccessibleContext().setAccessibleDescription(values.isEmpty()
                ? "No category spending has been recorded." : "Total spending: " + AppStyle.currency(total));
    }

    public double getTotal() { return total; }

    private void rebuildLegend() {
        legend.removeAll();
        int index = 0;
        for (Map.Entry<String, Double> entry : values.entrySet()) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(4, 2, 4, 2));
            JComponent swatch = new ColorDot(COLORS[index % COLORS.length]);
            JLabel name = new JLabel(entry.getKey());
            name.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
            name.setForeground(Theme.NAVY);
            int percentage = total <= 0 ? 0 : (int) Math.round(entry.getValue() / total * 100);
            JLabel amount = new JLabel(AppStyle.currency(entry.getValue()) + " · " + percentage + "%");
            amount.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
            amount.setForeground(UITheme.MUTED_TEXT);
            row.add(swatch, BorderLayout.WEST);
            row.add(name, BorderLayout.CENTER);
            row.add(amount, BorderLayout.EAST);
            row.setToolTipText(entry.getKey() + ": " + AppStyle.currency(entry.getValue()));
            legend.add(row);
            index++;
        }
        legend.revalidate();
        legend.repaint();
    }

    private final class ChartView extends JComponent {
        private ChartView() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            int diameter = Math.max(20, Math.min(getWidth(), getHeight()) - 18);
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;
            if (total <= 0) {
                g.dispose();
                return;
            }
            double start = 90;
            int index = 0;
            for (double value : values.values()) {
                double extent = -360 * value / total * progress;
                g.setColor(COLORS[index++ % COLORS.length]);
                g.fill(new Arc2D.Double(x, y, diameter, diameter, start, extent, Arc2D.PIE));
                start += extent;
            }
            int hole = (int) (diameter * 0.60);
            g.setColor(UITheme.SURFACE);
            g.fill(new Ellipse2D.Double(x + (diameter - hole) / 2.0, y + (diameter - hole) / 2.0, hole, hole));
            g.setColor(Theme.NAVY);
            g.setFont(Theme.font(Font.BOLD, 14));
            String amount = AppStyle.currency(total);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(amount, getWidth() / 2 - metrics.stringWidth(amount) / 2, getHeight() / 2 + metrics.getAscent() / 2);
            g.dispose();
        }
    }

    private static final class ColorDot extends JComponent {
        private final Color color;

        private ColorDot(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(10, 10));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setColor(color);
            int diameter = Math.min(getWidth(), getHeight()) - 1;
            g.fillOval((getWidth() - diameter) / 2, (getHeight() - diameter) / 2, diameter, diameter);
            g.dispose();
        }
    }
}