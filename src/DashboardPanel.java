import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardPanel extends JPanel {
    private final User user;
    private final JLabel incomeValue = new JLabel();
    private final JLabel expenseValue = new JLabel();
    private final JLabel remainingValue = new JLabel();
    private final JLabel balanceValue = new JLabel();
    private final DefaultTableModel transactionModel = new DefaultTableModel(
            new String[]{"Date", "Description", "Type", "Category", "Amount"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JPanel categoryList = new JPanel();

    public DashboardPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);

        JPanel content = AppStyle.page();
        content.add(AppStyle.pageTitle("Overview", "Your finances at a glance for " + YearMonth.now()), BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.add(AppStyle.card("INCOME THIS MONTH", incomeValue, AppStyle.GREEN));
        cards.add(AppStyle.card("SPENDING THIS MONTH", expenseValue, AppStyle.RED));
        cards.add(AppStyle.card("BUDGET REMAINING", remainingValue, AppStyle.TEAL));
        cards.add(AppStyle.card("NET BALANCE", balanceValue, AppStyle.NAVY));

        JTable recentTable = new JTable(transactionModel);
        AppStyle.styleTable(recentTable);
        recentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        recentTable.setIntercellSpacing(new Dimension(0, 1));
        for (int column = 0; column < recentTable.getColumnCount(); column++) {
            recentTable.getColumnModel().getColumn(column).setCellRenderer(new DashboardCellRenderer(column == 4));
        }
        JScrollPane recentScroll = new JScrollPane(recentTable);
        recentScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        JPanel recent = section("Recent transactions", recentScroll);
        categoryList.setLayout(new BoxLayout(categoryList, BoxLayout.Y_AXIS));
        categoryList.setBackground(AppStyle.SURFACE);
        JScrollPane categoriesScroll = new JScrollPane(categoryList);
        categoriesScroll.setBorder(BorderFactory.createEmptyBorder());
        JPanel categories = section("Spending by category", categoriesScroll);

        JPanel lower = new JPanel(new GridBagLayout());
        lower.setOpaque(false);
        GridBagConstraints lowerConstraints = new GridBagConstraints();
        lowerConstraints.gridy = 0;
        lowerConstraints.fill = GridBagConstraints.BOTH;
        lowerConstraints.weighty = 1;
        lowerConstraints.gridx = 0;
        lowerConstraints.weightx = 0.69;
        lowerConstraints.insets = new Insets(0, 0, 0, 7);
        lower.add(recent, lowerConstraints);
        lowerConstraints.gridx = 1;
        lowerConstraints.weightx = 0.31;
        lowerConstraints.insets = new Insets(0, 7, 0, 0);
        lower.add(categories, lowerConstraints);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);
        center.add(lower, BorderLayout.CENTER);
        content.add(center, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        YearMonth month = YearMonth.now();
        double income = 0;
        double expenses = 0;
        Map<String, Double> byCategory = new LinkedHashMap<>();
        List<Transaction> recent = new ArrayList<>();
        for (Transaction transaction : user.getTransactions()) {
            if (!YearMonth.from(transaction.getDate()).equals(month)) continue;
            recent.add(transaction);
            if (transaction instanceof Expense expense) {
                expenses += transaction.getAmount();
                byCategory.merge(expense.getCategory().getName(), transaction.getAmount(), Double::sum);
            } else {
                income += transaction.getAmount();
            }
        }
        double budgetLimit = user.getBudget(month).getLimitAmount();
        double remaining = budgetLimit - expenses;
        incomeValue.setText(AppStyle.currency(income));
        expenseValue.setText(AppStyle.currency(expenses));
        remainingValue.setText(budgetLimit <= 0 ? "Not set" : AppStyle.currency(remaining));
        balanceValue.setText(AppStyle.currency(income - expenses));
        remainingValue.setForeground(budgetLimit <= 0 ? AppStyle.MUTED
                : user.getBudget(month).isLimitReached(expenses) ? AppStyle.RED : AppStyle.GREEN);
        balanceValue.setForeground(income - expenses < 0 ? AppStyle.RED : AppStyle.GREEN);

        recent.sort(Comparator.comparing(Transaction::getDate).reversed());
        transactionModel.setRowCount(0);
        for (int i = 0; i < Math.min(8, recent.size()); i++) {
            Transaction transaction = recent.get(i);
            String type = transaction instanceof Expense ? "Expense" : "Income";
            String category = transaction instanceof Expense expense ? expense.getCategory().getName() : "—";
            transactionModel.addRow(new Object[]{AppStyle.date(transaction.getDate()), transaction.getDescription(), type,
                    category, AppStyle.currency(transaction.getAmount())});
        }
        if (recent.isEmpty()) transactionModel.addRow(new Object[]{"—", "No transactions this month", "—", "—", "—"});

        categoryList.removeAll();
        if (byCategory.isEmpty()) {
            JPanel emptyState = new JPanel(new GridBagLayout());
            emptyState.setOpaque(false);
            JLabel empty = new JLabel("No spending recorded this month.");
            empty.setForeground(UITheme.MUTED_TEXT);
            empty.setFont(UITheme.font(Font.PLAIN, UITheme.BODY_SIZE));
            emptyState.add(empty);
            categoryList.add(emptyState);
        } else {
            CategoryDonutChart chart = new CategoryDonutChart(byCategory, expenses);
            chart.setAlignmentX(Component.CENTER_ALIGNMENT);
            categoryList.add(chart);
            categoryList.add(Box.createVerticalStrut(4));
            for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
                categoryList.add(categoryRow(entry.getKey(), entry.getValue(), expenses));
            }
        }
        categoryList.revalidate();
        categoryList.repaint();
    }

    private JPanel categoryRow(String name, double amount, double total) {
        JPanel row = new JPanel(new BorderLayout(4, 5));
        row.setBackground(AppStyle.SURFACE);
        row.setBorder(BorderFactory.createEmptyBorder(8, 8, 7, 8));
        JPanel labels = new JPanel(new BorderLayout());
        labels.setOpaque(false);
        labels.add(new JLabel(name), BorderLayout.WEST);
        JLabel amountLabel = new JLabel(AppStyle.currency(amount));
        amountLabel.setForeground(AppStyle.MUTED);
        labels.add(amountLabel, BorderLayout.EAST);
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(total == 0 ? 0 : (int) Math.round(amount / total * 100));
        bar.setForeground(AppStyle.TEAL);
        bar.setBackground(UITheme.SIDEBAR);
        bar.setBorderPainted(false);
        row.add(labels, BorderLayout.NORTH);
        row.add(bar, BorderLayout.CENTER);
        return row;
    }

    private JPanel section(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(AppStyle.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, UITheme.CARD_RADIUS),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 16f));
        heading.setForeground(AppStyle.NAVY);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private static final class DashboardCellRenderer extends DefaultTableCellRenderer {
        private final boolean rightAligned;

        private DashboardCellRenderer(boolean rightAligned) {
            this.rightAligned = rightAligned;
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setHorizontalAlignment(rightAligned ? SwingConstants.RIGHT : SwingConstants.LEFT);
            setForeground(UITheme.BODY_TEXT);
            setBackground(selected ? table.getSelectionBackground() : row % 2 == 0 ? Color.WHITE : UITheme.CANVAS);
            return this;
        }
    }

    private static final class CategoryDonutChart extends JPanel {
        private static final Color[] SEGMENT_COLORS = {
                UITheme.TEAL, new Color(20, 148, 137), new Color(45, 177, 164), new Color(129, 210, 198),
                new Color(175, 226, 218)
        };
        private final List<Double> values;
        private final double total;

        private CategoryDonutChart(Map<String, Double> categories, double total) {
            this.values = new ArrayList<>(categories.values());
            this.total = total;
            setOpaque(false);
            setPreferredSize(new Dimension(210, 180));
            setMinimumSize(new Dimension(140, 160));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D copy = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(copy);
            int diameter = Math.min(140, Math.min(getWidth() - 12, getHeight() - 24));
            int x = (getWidth() - diameter) / 2;
            int y = Math.max(4, (getHeight() - diameter) / 2 - 4);
            double start = 90;
            for (int i = 0; i < values.size(); i++) {
                double extent = total <= 0 ? 0 : -360 * values.get(i) / total;
                copy.setColor(SEGMENT_COLORS[i % SEGMENT_COLORS.length]);
                copy.fill(new Arc2D.Double(x, y, diameter, diameter, start, extent, Arc2D.PIE));
                start += extent;
            }
            int inner = (int) (diameter * 0.62);
            copy.setColor(UITheme.SURFACE);
            copy.fillOval(x + (diameter - inner) / 2, y + (diameter - inner) / 2, inner, inner);
            copy.setColor(UITheme.MUTED_TEXT);
            copy.setFont(UITheme.font(Font.PLAIN, 11));
            FontMetrics labelMetrics = copy.getFontMetrics();
            String label = "Spent";
            copy.drawString(label, getWidth() / 2 - labelMetrics.stringWidth(label) / 2, y + diameter / 2 - 2);
            copy.setColor(UITheme.PRIMARY_TEXT);
            copy.setFont(UITheme.font(Font.BOLD, 12));
            FontMetrics valueMetrics = copy.getFontMetrics();
            String value = AppStyle.currency(total);
            copy.drawString(value, getWidth() / 2 - valueMetrics.stringWidth(value) / 2, y + diameter / 2 + 15);
            copy.dispose();
        }
    }
}