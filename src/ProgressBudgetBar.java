import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class ProgressBudgetBar extends JPanel {
    private final JLabel amountLabel = new JLabel("No spending data");
    private final JLabel statusLabel = new JLabel("Set a budget to track monthly spending.");
    private final BudgetTrack track = new BudgetTrack();
    private Animator animation;
    private double spent;
    private double limit;
    private double animatedFraction;
    private boolean compactMode;

    public ProgressBudgetBar() {
        super(new BorderLayout(0, 9));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 0, 4, 0));
        amountLabel.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
        amountLabel.setForeground(Theme.NAVY);
        statusLabel.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        statusLabel.setForeground(UITheme.MUTED_TEXT);
        add(amountLabel, BorderLayout.NORTH);
        add(track, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(240, 66));
        getAccessibleContext().setAccessibleName("Monthly budget progress");
    }

    public void setBudget(double spent, double limit) {
        this.spent = Double.isFinite(spent) ? Math.max(0, spent) : 0;
        this.limit = Double.isFinite(limit) ? Math.max(0, limit) : 0;
        updateAmountLabel();
        if (this.limit <= 0) {
            if (animation != null) animation.cancel();
            animatedFraction = 0;
            statusLabel.setText("Set a budget to track monthly spending.");
            track.repaint();
            return;
        }
        double fraction = this.spent / this.limit;
        if (fraction < 0.8) statusLabel.setText("On track · " + AppStyle.currency(this.limit - this.spent) + " remaining");
        else if (fraction < 1) statusLabel.setText("Almost at your limit · " + AppStyle.currency(this.limit - this.spent) + " remaining");
        else statusLabel.setText("Over budget by " + AppStyle.currency(this.spent - this.limit));
        if (animation != null) animation.cancel();
        double start = animatedFraction;
        double target = Math.min(1, fraction);
        animation = Animator.animate(500, progress -> {
            animatedFraction = start + (target - start) * progress;
            track.repaint();
        }, () -> {
            animatedFraction = target;
            track.repaint();
        });
    }

    public double getSpent() { return spent; }
    public double getLimit() { return limit; }
    public double getProgressFraction() { return animatedFraction; }

    public void setCompactMode(boolean compactMode) {
        this.compactMode = compactMode;
        setLayout(new BorderLayout(0, compactMode ? 3 : 9));
        setBorder(new EmptyBorder(compactMode ? 0 : 4, 0, compactMode ? 0 : 4, 0));
        statusLabel.setVisible(!compactMode);
        setPreferredSize(new Dimension(240, compactMode ? 50 : 66));
        updateAmountLabel();
        revalidate();
    }

    private void updateAmountLabel() {
        if (limit <= 0) {
            amountLabel.setText("No budget set");
        } else if (compactMode) {
            amountLabel.setText("<html>" + AppStyle.currency(spent) + " of<br>"
                    + AppStyle.currency(limit) + " used</html>");
        } else {
            amountLabel.setText(AppStyle.currency(spent) + " of " + AppStyle.currency(limit) + " used");
        }
    }

    private Color progressColor() {
        double ratio = limit <= 0 ? 0 : spent / limit;
        if (ratio >= 1) return UITheme.SPENDING;
        if (ratio >= 0.8) return UITheme.WARNING;
        return UITheme.TEAL;
    }

    private final class BudgetTrack extends JComponent {
        private BudgetTrack() {
            setPreferredSize(new Dimension(220, 14));
            setMinimumSize(new Dimension(60, 14));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            int barHeight = compactMode ? 6 : 10;
            float y = (getHeight() - barHeight) / 2f;
            float width = Math.max(0, getWidth() - 2);
            g.setColor(new Color(226, 232, 240));
            g.fill(new RoundRectangle2D.Float(1, y, width, barHeight, barHeight, barHeight));
            g.setColor(progressColor());
            g.fill(new RoundRectangle2D.Float(1, y,
                    Math.max(0, width * (float) animatedFraction), barHeight, barHeight, barHeight));
            g.dispose();
        }
    }
}