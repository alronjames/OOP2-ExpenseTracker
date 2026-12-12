import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

public class BudgetReportPanel extends JPanel {
    private final User user;
    private final ModernTextField monthField = new ModernTextField(8, "YYYY-MM");
    private final ModernTextField budgetField = new ModernTextField(10, "Budget limit");
    private final JLabel monthError = fieldError();
    private final JLabel budgetError = fieldError();
    private final StatCard budgetCard = new StatCard("MONTHLY BUDGET", "₱", UITheme.TEAL);
    private final StatCard spentCard = new StatCard("AMOUNT SPENT", "↓", UITheme.SPENDING);
    private final StatCard remainingCard = new StatCard("AMOUNT REMAINING", "₱", UITheme.INCOME);
    private final ProgressBudgetBar progress = new ProgressBudgetBar();
    private final DefaultTableModel categoryModel = new DefaultTableModel(new String[]{"Category", "Spent", "Share"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int column) {
            if (column == 1) return Double.class;
            if (column == 2) return Integer.class;
            return String.class;
        }
    };
    private final ModernTable categoryTable = new ModernTable(categoryModel);

    public BudgetReportPanel(User user) {
        this.user = user;
        InputFilters.monthOnly(monthField);
        InputFilters.amountOnly(budgetField);
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        page.add(AppStyle.pageTitle("Budgets & Reports", "Set a monthly limit and track spending by category."), BorderLayout.NORTH);
        monthField.setText(YearMonth.now().toString());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        controls.setOpaque(false);
        controls.add(fieldGroup("Month (YYYY-MM)", monthField, monthError, "Enter a real month in YYYY-MM format"));
        controls.add(fieldGroup("Budget limit", budgetField, budgetError, "Numbers only, up to 2 decimals"));
        ModernButton setButton = new ModernButton("Save budget");
        controls.add(setButton);
        ModernCard controlsCard = new ModernCard(new BorderLayout());
        controlsCard.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        controlsCard.add(controls, BorderLayout.CENTER);

        categoryTable.setEmptyState("No spending for this month", "Recorded expenses will appear by category here.");
        categoryTable.getColumnModel().getColumn(0).setPreferredWidth(240);
        categoryTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        categoryTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        categoryTable.getColumnModel().getColumn(2).setCellRenderer(new MiniBarRenderer());
        JScrollPane categoryScroll = new JScrollPane(categoryTable);
        categoryScroll.setBorder(BorderFactory.createEmptyBorder());
        categoryScroll.getViewport().setBackground(UITheme.SURFACE);
        ModernCard categoryCard = new ModernCard(new BorderLayout(0, 10));
        categoryCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel categoryTitle = new JLabel("Expenses by category");
        categoryTitle.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
        categoryTitle.setForeground(Theme.NAVY);
        categoryCard.add(categoryTitle, BorderLayout.NORTH);
        categoryCard.add(categoryScroll, BorderLayout.CENTER);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 12, 0));
        metrics.setOpaque(false);
        budgetCard.setValueColor(UITheme.TEAL);
        spentCard.setValueColor(UITheme.SPENDING);
        remainingCard.setValueColor(UITheme.INCOME);
        metrics.add(budgetCard);
        metrics.add(spentCard);
        metrics.add(remainingCard);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 136));

        ModernCard progressCard = new ModernCard(new BorderLayout());
        progressCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
        progressCard.add(progress, BorderLayout.CENTER);

        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);
        stack.add(controlsCard);
        stack.add(Box.createVerticalStrut(16));
        stack.add(metrics);
        stack.add(Box.createVerticalStrut(16));
        stack.add(progressCard);
        stack.add(Box.createVerticalStrut(16));
        stack.add(categoryCard);
        JScrollPane pageScroll = new JScrollPane(stack);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getViewport().setBackground(AppStyle.BACKGROUND);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        page.add(pageScroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        setButton.addActionListener(e -> setBudget());
        monthField.addActionListener(e -> generate());
        budgetField.addActionListener(e -> setBudget());
        generate();
    }

    public void refreshOnOpen() {
        generate();
    }

    public void focusBudgetLimit(YearMonth month) {
        monthField.setText((month == null ? YearMonth.now() : month).toString());
        generate();
        budgetField.requestFocusInWindow();
        budgetField.selectAll();
    }

    private YearMonth readMonth() {
        try {
            YearMonth month = YearMonth.parse(monthField.getText().trim());
            monthError.setText(" ");
            return month;
        } catch (DateTimeParseException ex) {
            monthError.setText("Enter a month as YYYY-MM.");
            return null;
        }
    }

    private void setBudget() {
        YearMonth month = readMonth();
        if (month == null) return;
        try {
            double amount = Double.parseDouble(budgetField.getText().trim());
            if (!Double.isFinite(amount) || amount < 0) throw new NumberFormatException();
            budgetError.setText(" ");
            user.getBudget(month).setBudget(amount);
            generate();
            Toast.showSuccess(this, "Budget updated for " + month);
        } catch (NumberFormatException ex) {
            budgetError.setText("Enter a valid amount of 0 or more.");
        }
    }

    private void generate() {
        YearMonth month = readMonth();
        if (month == null) return;
        Report report = new Report();
        report.generateReport(user, month);
        double limit = user.getBudget(month).getLimitAmount();
        double spent = report.getTotalExpenses();
        double remaining = report.getRemainingBalance();
        if (limit <= 0) {
            budgetCard.setDisplayValue("Not set");
            budgetCard.setTrend("Set a limit for " + month);
        } else {
            budgetCard.setValue(limit, "Limit for " + month);
        }
        spentCard.setValue(spent, "Spent in " + month);
        remainingCard.setValueColor(remaining < 0 ? UITheme.SPENDING : UITheme.INCOME);
        if (limit <= 0) remainingCard.setDisplayValue("Not set");
        else remainingCard.setValue(remaining, remaining < 0 ? "Over budget" : "Available this month");
        progress.setBudget(spent, limit);
        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Transaction transaction : user.getTransactions()) {
            if (transaction instanceof Expense expense && YearMonth.from(transaction.getDate()).equals(month)) {
                String category = expense.getCategory() == null ? "Uncategorized" : expense.getCategory().getName();
                byCategory.merge(category, transaction.getAmount(), Double::sum);
            }
        }
        categoryModel.setRowCount(0);
        double totalSpent = byCategory.values().stream().mapToDouble(Double::doubleValue).sum();
        for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
            int share = totalSpent <= 0 ? 0 : (int) Math.round(entry.getValue() / totalSpent * 100);
            categoryModel.addRow(new Object[]{entry.getKey(), entry.getValue(), share});
        }
        budgetField.setText(limit == 0 ? "" : String.format(java.util.Locale.ROOT, "%.2f", limit));
    }

    private static JPanel fieldGroup(String title, JComponent field, JLabel error, String hint) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(Font.BOLD, 12));
        group.add(label);
        group.add(Box.createVerticalStrut(4));
        group.add(field);
        JLabel helper = new JLabel(hint);
        helper.setForeground(UITheme.MUTED_TEXT);
        helper.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        group.add(helper);
        group.add(error);
        return group;
    }

    private static JLabel fieldError() {
        JLabel label = new JLabel(" ");
        label.setForeground(AppStyle.RED);
        label.setFont(Theme.font(Font.PLAIN, 12));
        return label;
    }

    private static final class MiniBarRenderer extends JComponent implements javax.swing.table.TableCellRenderer {
        private int value;
        private boolean selected;

        private MiniBarRenderer() {
            setOpaque(true);
            setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            this.value = value instanceof Number number ? Math.max(0, Math.min(100, number.intValue())) : 0;
            this.selected = selected;
            setBackground(selected ? UITheme.MINT : UITheme.SURFACE);
            setToolTipText(this.value + "% of monthly spending");
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            int y = (getHeight() - 8) / 2;
            int trackWidth = Math.max(12, getWidth() - 52);
            g.setColor(UITheme.BORDER);
            g.fillRoundRect(8, y, trackWidth, 8, 8, 8);
            g.setColor(UITheme.TEAL);
            g.fillRoundRect(8, y, trackWidth * value / 100, 8, 8, 8);
            g.setColor(UITheme.BODY_TEXT);
            g.setFont(getFont());
            String label = value + "%";
            g.drawString(label, getWidth() - g.getFontMetrics().stringWidth(label) - 8,
                    (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
            g.dispose();
        }
    }
}