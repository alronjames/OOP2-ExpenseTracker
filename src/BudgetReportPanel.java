import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

public class BudgetReportPanel extends JPanel {
    private final User user;
    private final JTextField monthField = new JTextField(YearMonth.now().toString(), 8);
    private final JTextField budgetField = new JTextField(10);
    private final JLabel monthError = fieldError();
    private final JLabel budgetError = fieldError();
    private final JLabel budgetValue = new JLabel();
    private final JLabel spentValue = new JLabel();
    private final JLabel remainingValue = new JLabel();
    private final JLabel progressLabel = new JLabel();
    private final JProgressBar progress = new JProgressBar(0, 100);
    private Animator progressAnimation;
    private final DefaultTableModel categoryModel = new DefaultTableModel(new String[]{"Category", "Spent"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    public BudgetReportPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        page.add(AppStyle.pageTitle("Budgets & Reports", "Set a monthly limit and track spending by category."), BorderLayout.NORTH);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        controls.setBackground(AppStyle.SURFACE);
        controls.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        AppStyle.styleInput(monthField);
        AppStyle.styleInput(budgetField);
        controls.add(fieldGroup("Month (YYYY-MM)", monthField, monthError));
        controls.add(fieldGroup("Budget limit", budgetField, budgetError));
        JButton setButton = new JButton("Save budget");
        AppStyle.primary(setButton);
        JButton refreshButton = new JButton("Refresh report");
        AppStyle.secondary(refreshButton);
        controls.add(setButton);
        controls.add(refreshButton);

        JTable categoryTable = new JTable(categoryModel);
        AppStyle.styleTable(categoryTable);
        JPanel categoryCard = new JPanel(new BorderLayout(0, 10));
        categoryCard.setBackground(AppStyle.SURFACE);
        categoryCard.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel categoryTitle = new JLabel("Expenses by category");
        categoryTitle.setFont(categoryTitle.getFont().deriveFont(Font.BOLD, 16f));
        categoryCard.add(categoryTitle, BorderLayout.NORTH);
        categoryCard.add(new JScrollPane(categoryTable), BorderLayout.CENTER);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 12, 0));
        metrics.setOpaque(false);
        metrics.add(AppStyle.card("MONTHLY BUDGET", budgetValue, AppStyle.TEAL));
        metrics.add(AppStyle.card("AMOUNT SPENT", spentValue, AppStyle.RED));
        metrics.add(AppStyle.card("AMOUNT REMAINING", remainingValue, AppStyle.GREEN));
        JPanel progressCard = new JPanel(new BorderLayout(0, 8));
        progressCard.setBackground(AppStyle.SURFACE);
        progressCard.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        progressCard.add(progressLabel, BorderLayout.NORTH);
        progress.setStringPainted(true);
        progress.setBorderPainted(false);
        progress.setForeground(AppStyle.TEAL);
        progressCard.add(progress, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(metrics, BorderLayout.NORTH);
        JPanel lower = new JPanel(new BorderLayout(0, 12));
        lower.setOpaque(false);
        lower.add(progressCard, BorderLayout.NORTH);
        lower.add(categoryCard, BorderLayout.CENTER);
        center.add(lower, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(controls, BorderLayout.NORTH);
        top.add(center, BorderLayout.CENTER);
        page.add(top, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        setButton.addActionListener(e -> setBudget());
        refreshButton.addActionListener(e -> generate());
        monthField.addActionListener(e -> generate());
        budgetField.addActionListener(e -> setBudget());
        generate();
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
        boolean reached = report.isLimitReached();
        budgetValue.setText(AppStyle.currency(limit));
        spentValue.setText(AppStyle.currency(spent));
        remainingValue.setText(AppStyle.currency(remaining));
        remainingValue.setForeground(reached || remaining < 0 ? AppStyle.RED : AppStyle.GREEN);
        Color normalText = UIManager.getColor("Label.foreground") != null
                ? UIManager.getColor("Label.foreground") : AppStyle.NAVY;
        progressLabel.setForeground(reached ? AppStyle.RED : normalText);
        if (limit <= 0) {
            animateProgress(0);
            progress.setForeground(AppStyle.TEAL);
            progress.setString("No budget set");
            progressLabel.setText("Set a budget to track your monthly spending.");
        } else {
            double usedPercent = spent / limit * 100;
            long percent = usedPercent >= Long.MAX_VALUE ? Long.MAX_VALUE : Math.round(usedPercent);
            animateProgress((int) Math.max(0, Math.min(100, percent)));
            progress.setString(percent + "% used");
            progress.setForeground(reached ? AppStyle.RED : AppStyle.TEAL);
            progressLabel.setText(remaining < -0.005 ? "Warning: budget exceeded by " + AppStyle.currency(-remaining) :
                    reached ? "Warning: you have reached your budget limit for this month." :
                    AppStyle.currency(remaining) + " remaining this month");
        }
        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Transaction transaction : user.getTransactions()) {
            if (transaction instanceof Expense expense && YearMonth.from(transaction.getDate()).equals(month)) {
                byCategory.merge(expense.getCategory().getName(), transaction.getAmount(), Double::sum);
            }
        }
        categoryModel.setRowCount(0);
        for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
            categoryModel.addRow(new Object[]{entry.getKey(), AppStyle.currency(entry.getValue())});
        }
        if (byCategory.isEmpty()) categoryModel.addRow(new Object[]{"No expenses this month", "—"});
        budgetField.setText(limit == 0 ? "" : String.valueOf(limit));
    }

    private void animateProgress(int target) {
        if (progressAnimation != null) progressAnimation.cancel();
        int start = progress.getValue();
        progressAnimation = Animator.animate(500, value ->
                progress.setValue((int) Math.round(start + (target - start) * value)),
                () -> progress.setValue(target));
    }

    private static JPanel fieldGroup(String title, JComponent field, JLabel error) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(Font.BOLD, 12));
        group.add(label);
        group.add(Box.createVerticalStrut(4));
        group.add(field);
        group.add(error);
        return group;
    }

    private static JLabel fieldError() {
        JLabel label = new JLabel(" ");
        label.setForeground(AppStyle.RED);
        label.setFont(Theme.font(Font.PLAIN, 12));
        return label;
    }
}