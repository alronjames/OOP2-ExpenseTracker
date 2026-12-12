import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BarChart extends JPanel {
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM", Locale.US);
    private final List<MonthData> months = new ArrayList<>();
    private Animator animation;
    private double progress = 1;
    private double maxValue;

    public BarChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(520, 230));
        setMinimumSize(new Dimension(280, 170));
        getAccessibleContext().setAccessibleName("Six month income and expense comparison");
    }

    public void setData(List<MonthData> data) {
        if (animation != null) animation.cancel();
        months.clear();
        if (data != null) {
            int start = Math.max(0, data.size() - 6);
            for (int i = start; i < data.size(); i++) months.add(data.get(i));
        }
        maxValue = 0;
        for (MonthData month : months) maxValue = Math.max(maxValue, Math.max(month.income, month.expenses));
        progress = months.isEmpty() || maxValue <= 0 ? 1 : 0;
        if (months.isEmpty() || maxValue <= 0) {
            repaint();
            getAccessibleContext().setAccessibleDescription("No income or spending data has been recorded.");
            return;
        }
        animation = Animator.animate(500, value -> {
            progress = value;
            repaint();
        }, () -> {
            progress = 1;
            repaint();
        });
        StringBuilder description = new StringBuilder("Income and expenses over the last six months.");
        for (MonthData month : months) {
            description.append(' ').append(month.month).append(": income ")
                    .append(AppStyle.currency(month.income)).append(", expenses ")
                    .append(AppStyle.currency(month.expenses)).append('.');
        }
        getAccessibleContext().setAccessibleDescription(description.toString());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        UITheme.applyRenderingHints(g);
        if (months.isEmpty() || maxValue <= 0) {
            EmptyState.paintIllustration(g, getWidth() / 2, Math.max(8, getHeight() / 2 - 64));
            g.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
            g.setColor(Theme.NAVY);
            drawCentered(g, "No income or spending data", getWidth() / 2, getHeight() / 2 + 8);
            g.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
            g.setColor(UITheme.MUTED_TEXT);
            drawCentered(g, "Add transactions to see your six-month trend.", getWidth() / 2, getHeight() / 2 + 32);
            g.dispose();
            return;
        }

        int left = 56;
        int right = 18;
        int top = 36;
        int bottom = 38;
        int chartWidth = Math.max(1, getWidth() - left - right);
        int chartHeight = Math.max(1, getHeight() - top - bottom);
        double scaleMax = maxValue * 1.15;
        g.setFont(Theme.font(Font.PLAIN, 10));
        FontMetrics axisMetrics = g.getFontMetrics();
        for (int line = 0; line <= 4; line++) {
            int y = top + chartHeight - (chartHeight * line / 4);
            g.setColor(UITheme.BORDER);
            g.drawLine(left, y, left + chartWidth, y);
            String label = compactCurrency(scaleMax * line / 4);
            g.setColor(UITheme.MUTED_TEXT);
            g.drawString(label, left - axisMetrics.stringWidth(label) - 8, y + axisMetrics.getAscent() / 2);
        }
        g.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        g.setColor(UITheme.INCOME);
        g.fillRoundRect(left + 4, 8, 10, 10, 3, 3);
        g.drawString("Income", left + 20, 17);
        g.setColor(UITheme.SPENDING);
        g.fillRoundRect(left + 84, 8, 10, 10, 3, 3);
        g.drawString("Expenses", left + 100, 17);

        double groupWidth = chartWidth / (double) months.size();
        int barWidth = Math.max(4, Math.min(22, (int) (groupWidth * 0.27)));
        for (int index = 0; index < months.size(); index++) {
            MonthData month = months.get(index);
            int center = left + (int) Math.round((index + 0.5) * groupWidth);
            int incomeHeight = (int) Math.round(chartHeight * month.income / scaleMax * progress);
            int expenseHeight = (int) Math.round(chartHeight * month.expenses / scaleMax * progress);
            int baseY = top + chartHeight;
            g.setColor(UITheme.INCOME);
            g.fill(new RoundRectangle2D.Float(center - barWidth - 2, baseY - incomeHeight, barWidth,
                    Math.max(0, incomeHeight), 5, 5));
            g.setColor(UITheme.SPENDING);
            g.fill(new RoundRectangle2D.Float(center + 2, baseY - expenseHeight, barWidth,
                    Math.max(0, expenseHeight), 5, 5));
            g.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
            g.setColor(UITheme.MUTED_TEXT);
            String monthLabel = MONTH_FORMAT.format(month.month);
            g.drawString(monthLabel, center - g.getFontMetrics().stringWidth(monthLabel) / 2, baseY + 22);
        }
        g.dispose();
    }

    private static String compactCurrency(double value) {
        if (value >= 1_000_000) return String.format(Locale.US, "₱%.1fM", value / 1_000_000);
        if (value >= 1_000) return String.format(Locale.US, "₱%.0fk", value / 1_000);
        return String.format(Locale.US, "₱%.0f", value);
    }

    private static void drawCentered(Graphics2D graphics, String text, int centerX, int y) {
        graphics.drawString(text, centerX - graphics.getFontMetrics().stringWidth(text) / 2, y);
    }

    public static final class MonthData {
        private final YearMonth month;
        private final double income;
        private final double expenses;

        public MonthData(YearMonth month, double income, double expenses) {
            this.month = month == null ? YearMonth.now() : month;
            this.income = Double.isFinite(income) ? Math.max(0, income) : 0;
            this.expenses = Double.isFinite(expenses) ? Math.max(0, expenses) : 0;
        }

        public YearMonth getMonth() { return month; }
        public double getIncome() { return income; }
        public double getExpenses() { return expenses; }
    }
}