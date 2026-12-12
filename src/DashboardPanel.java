import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardPanel extends JPanel {
    private static final DateTimeFormatter MONTH_DISPLAY = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_DISPLAY = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH);
    private final User user;
    private final JLabel overviewTitle;
    private final JLabel greetingLabel = new JLabel();
    private final JLabel todayLabel = new JLabel();
    private final JLabel monthLabel = new JLabel();
    private final JLabel insightLabel = new JLabel(" ");
    private final StatCard balanceCard = new StatCard("Net balance", "↗", UITheme.TEAL);
    private final StatCard incomeCard = new StatCard("Income", "↑", UITheme.INCOME);
    private final StatCard expenseCard = new StatCard("Spending", "↓", UITheme.SPENDING);
    private final StatCard remainingCard = new StatCard("Budget left", "₱", UITheme.TEAL);
    private final ProgressBudgetBar budgetUsageBar = new ProgressBudgetBar();
    private final DefaultTableModel transactionModel = new DefaultTableModel(
            new String[]{"Date", "Description", "Type", "Category", "Amount"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int column) {
            if (column == 0) return LocalDate.class;
            if (column == 4) return Double.class;
            return String.class;
        }
    };
    private final ModernTable recentTable = new ModernTable(transactionModel);
    private final DonutChart categoryChart = new DonutChart();
    private final BarChart monthChart = new BarChart();
    private final JPanel recentContent = new JPanel(new CardLayout());
    private final JPanel categoryContent = new JPanel(new CardLayout());
    private final JPanel monthContent = new JPanel(new CardLayout());
    private Runnable addTransactionAction = () -> { };
    private Runnable addIncomeAction = () -> { };
    private Runnable setBudgetAction = () -> { };
    private Runnable viewAllTransactionsAction = () -> { };
    private final EmptyState noTransactionsState = new EmptyState("No transactions yet",
            "Your recent activity will appear here.", "Add your first transaction",
            () -> addTransactionAction.run(), EmptyState.IconKind.TRANSACTIONS);
    private final EmptyState noSpendingState = new EmptyState("No spending yet",
            "Record an expense to see your category breakdown.", "Add your first transaction",
            () -> addTransactionAction.run(), EmptyState.IconKind.SPENDING);
    private final EmptyState noTrendState = new EmptyState("No income or spending data",
            "Add transactions to see your six-month trend.", "Add your first transaction",
            () -> addTransactionAction.run(), EmptyState.IconKind.TREND);
    private final JPanel analyticsRow = new JPanel(new GridBagLayout());
    private ModernCard recentCard;
    private ModernCard categoryCard;
    private boolean analyticsStacked;
    private YearMonth selectedMonth = YearMonth.now();

    public DashboardPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);

        JPanel content = AppStyle.page();
        overviewTitle = AppStyle.pageTitle("Overview", "Your finances at a glance");
        overviewTitle.setHorizontalAlignment(SwingConstants.LEFT);
        overviewTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);

        JPanel greetingRow = new JPanel(new BorderLayout());
        greetingRow.setOpaque(false);
        greetingLabel.setText(greetingFor(user.getName()));
        greetingLabel.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
        greetingLabel.setForeground(Theme.NAVY);
        greetingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        todayLabel.setText(DATE_DISPLAY.format(LocalDate.now()));
        todayLabel.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        todayLabel.setForeground(UITheme.MUTED_TEXT);
        todayLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        greetingRow.add(greetingLabel, BorderLayout.WEST);
        greetingRow.add(todayLabel, BorderLayout.EAST);
        greetingRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(greetingRow);
        stack.add(Box.createVerticalStrut(6));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.add(overviewTitle, BorderLayout.WEST);
        monthLabel.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
        monthLabel.setForeground(Theme.NAVY);
        JButton previousMonth = ModernButton.iconOnly("Previous month", new ChevronIcon(SwingConstants.LEFT),
                event -> changeMonth(-1));
        JButton nextMonth = ModernButton.iconOnly("Next month", new ChevronIcon(SwingConstants.RIGHT),
                event -> changeMonth(1));
        JPanel monthNavigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        monthNavigation.setOpaque(false);
        monthNavigation.add(previousMonth);
        monthNavigation.add(monthLabel);
        monthNavigation.add(nextMonth);
        titleRow.add(monthNavigation, BorderLayout.EAST);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(titleRow);
        stack.add(Box.createVerticalStrut(8));

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        quickActions.setOpaque(false);
        ModernButton addExpenseButton = new ModernButton("+ Expense");
        ModernButton addIncomeButton = new ModernButton("+ Income", Theme.ButtonKind.SECONDARY);
        ModernButton setBudgetButton = new ModernButton("Set budget", Theme.ButtonKind.SECONDARY);
        addExpenseButton.addActionListener(event -> addTransactionAction.run());
        addIncomeButton.addActionListener(event -> addIncomeAction.run());
        setBudgetButton.addActionListener(event -> setBudgetAction.run());
        quickActions.add(addExpenseButton);
        quickActions.add(addIncomeButton);
        quickActions.add(setBudgetButton);
        quickActions.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(quickActions);
        stack.add(Box.createVerticalStrut(16));

        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        balanceCard.setHero(true);
        balanceCard.setTrend("Monthly net cash flow");
        incomeCard.setValueColor(UITheme.INCOME);
        expenseCard.setValueColor(UITheme.SPENDING);
        remainingCard.setValueColor(UITheme.INCOME);
        budgetUsageBar.setCompactMode(true);
        budgetUsageBar.setVisible(false);
        remainingCard.setFooterComponent(budgetUsageBar);
        cards.add(balanceCard);
        cards.add(incomeCard);
        cards.add(expenseCard);
        cards.add(remainingCard);
        cards.setPreferredSize(new Dimension(900, 172));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 172));
        stack.add(cards);
        stack.add(Box.createVerticalStrut(16));

        insightLabel.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        insightLabel.setForeground(UITheme.BODY_TEXT);
        insightLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        ModernCard insightTip = new ModernCard(new BorderLayout(10, 0));
        insightTip.setBackground(UITheme.MINT);
        insightTip.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        insightTip.add(new TipIcon(), BorderLayout.WEST);
        insightTip.add(insightLabel, BorderLayout.CENTER);
        insightTip.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(insightTip);
        stack.add(Box.createVerticalStrut(16));

        recentTable.setAutoCreateRowSorter(true);
        recentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        recentTable.setEmptyState("No transactions yet", "Your recent activity will appear here.");
        recentTable.setRowHeight(30);
        int[] columnWidths = {82, 116, 68, 80, 96};
        for (int column = 0; column < columnWidths.length; column++) {
            recentTable.getColumnModel().getColumn(column).setPreferredWidth(columnWidths[column]);
        }
        JTableHeader recentHeader = recentTable.getTableHeader();
        recentHeader.setPreferredSize(new Dimension(recentHeader.getPreferredSize().width, 32));
        recentHeader.setBackground(UITheme.SURFACE);
        recentHeader.setOpaque(true);
        JPanel recentData = new JPanel(new BorderLayout());
        recentData.setOpaque(false);
        recentData.add(recentHeader, BorderLayout.NORTH);
        recentData.add(recentTable, BorderLayout.CENTER);
        recentContent.setOpaque(false);
        recentContent.add(recentData, "data");
        recentContent.add(noTransactionsState, "empty");
        categoryContent.setOpaque(false);
        categoryContent.add(categoryChart, "data");
        categoryContent.add(noSpendingState, "empty");
        monthContent.setOpaque(false);
        monthContent.add(monthChart, "data");
        monthContent.add(noTrendState, "empty");
        recentCard = section("Recent transactions", recentContent,
                () -> viewAllTransactionsAction.run());
        categoryCard = section("Spending by category", categoryContent);
        recentCard.setPreferredSize(new Dimension(540, 270));
        categoryCard.setPreferredSize(new Dimension(340, 270));
        analyticsRow.setOpaque(false);
        updateAnalyticsLayout(0);
        stack.add(analyticsRow);
        stack.add(Box.createVerticalStrut(16));

        JPanel trend = section("Income and spending · last 6 months", monthContent);
        trend.setPreferredSize(new Dimension(900, 250));
        trend.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        stack.add(trend);

        content.add(stack, BorderLayout.CENTER);
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getViewport().setBackground(AppStyle.BACKGROUND);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        pageScroll.getVerticalScrollBar().setBlockIncrement(48);
        pageScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                updateAnalyticsLayout(event.getComponent().getWidth());
            }
        });
        add(pageScroll, BorderLayout.CENTER);
        monthLabel.setText(MONTH_DISPLAY.format(selectedMonth));
        refresh();
    }

    public void setAddTransactionAction(Runnable action) {
        addTransactionAction = action == null ? () -> { } : action;
    }

    public void setQuickActions(Runnable addExpense, Runnable addIncome, Runnable setBudget) {
        addTransactionAction = addExpense == null ? () -> { } : addExpense;
        addIncomeAction = addIncome == null ? () -> { } : addIncome;
        setBudgetAction = setBudget == null ? () -> { } : setBudget;
    }

    public void setViewAllTransactionsAction(Runnable action) {
        viewAllTransactionsAction = action == null ? () -> { } : action;
    }

    public YearMonth getSelectedMonth() {
        return selectedMonth;
    }

    private void changeMonth(int offset) {
        selectedMonth = selectedMonth.plusMonths(offset);
        refresh();
    }

    public void refresh() {
        YearMonth month = selectedMonth;
        monthLabel.setText(MONTH_DISPLAY.format(month));
        todayLabel.setText(DATE_DISPLAY.format(LocalDate.now()));
        overviewTitle.setText(AppStyle.pageTitle("Overview", "Your finances at a glance").getText());
        double income = 0;
        double expenses = 0;
        double previousIncome = 0;
        double previousExpenses = 0;
        Map<String, Double> byCategory = new LinkedHashMap<>();
        Map<YearMonth, double[]> monthlyTotals = new LinkedHashMap<>();
        for (int offset = 5; offset >= 0; offset--) monthlyTotals.put(month.minusMonths(offset), new double[2]);
        List<Transaction> recent = new ArrayList<>();
        for (Transaction transaction : user.getTransactions()) {
            YearMonth transactionMonth = YearMonth.from(transaction.getDate());
            double[] totals = monthlyTotals.get(transactionMonth);
            if (transaction instanceof Expense expense) {
                if (totals != null) totals[1] += transaction.getAmount();
                if (transactionMonth.equals(month)) {
                    expenses += transaction.getAmount();
                    recent.add(transaction);
                    String category = expense.getCategory() == null ? "Uncategorized" : expense.getCategory().getName();
                    byCategory.merge(category, transaction.getAmount(), Double::sum);
                }
                if (transactionMonth.equals(month.minusMonths(1))) previousExpenses += transaction.getAmount();
            } else {
                if (totals != null) totals[0] += transaction.getAmount();
                if (transactionMonth.equals(month)) {
                    income += transaction.getAmount();
                    recent.add(transaction);
                }
                if (transactionMonth.equals(month.minusMonths(1))) previousIncome += transaction.getAmount();
            }
        }
        double budgetLimit = user.getBudget(month).getLimitAmount();
        double remaining = budgetLimit - expenses;
        incomeCard.setValue(income, trendText(income, previousIncome));
        expenseCard.setValue(expenses, trendText(expenses, previousExpenses));
        if (budgetLimit <= 0) {
            remainingCard.setDisplayValue("Not set");
            remainingCard.setTrend(" ");
            remainingCard.setActionLink("Set budget", () -> setBudgetAction.run());
            remainingCard.setValueColor(UITheme.MUTED_TEXT);
            budgetUsageBar.setBudget(0, 0);
            budgetUsageBar.setVisible(false);
        } else {
            remainingCard.setActionLink(null, null);
            remainingCard.setValueColor(remaining < 0 ? UITheme.SPENDING : UITheme.INCOME);
            remainingCard.setValue(remaining, remaining < 0 ? "Over budget" : "Available this month");
            budgetUsageBar.setVisible(true);
            budgetUsageBar.setBudget(expenses, budgetLimit);
        }
        balanceCard.setValue(income - expenses, "Income minus spending");

        recent.sort(Comparator.comparing(Transaction::getDate).reversed());
        transactionModel.setRowCount(0);
        for (int i = 0; i < Math.min(5, recent.size()); i++) {
            Transaction transaction = recent.get(i);
            String type = transaction instanceof Expense ? "Expense" : "Income";
            String category = transaction instanceof Expense expense
                    ? expense.getCategory() == null ? "Uncategorized" : expense.getCategory().getName() : "";
            transactionModel.addRow(new Object[]{transaction.getDate(), transaction.getDescription(), type,
                    category, transaction.getAmount()});
        }
        ((CardLayout) recentContent.getLayout()).show(recentContent,
                transactionModel.getRowCount() == 0 ? "empty" : "data");
        categoryChart.setData(byCategory);
        ((CardLayout) categoryContent.getLayout()).show(categoryContent,
                byCategory.isEmpty() ? "empty" : "data");
        updateInsight(byCategory, expenses, month);
        List<BarChart.MonthData> monthData = new ArrayList<>();
        boolean hasMonthlyActivity = false;
        for (Map.Entry<YearMonth, double[]> entry : monthlyTotals.entrySet()) {
            monthData.add(new BarChart.MonthData(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
            hasMonthlyActivity |= entry.getValue()[0] > 0 || entry.getValue()[1] > 0;
        }
        monthChart.setData(monthData);
        ((CardLayout) monthContent.getLayout()).show(monthContent, hasMonthlyActivity ? "data" : "empty");
    }

    private void updateInsight(Map<String, Double> byCategory, double totalExpenses, YearMonth month) {
        if (byCategory.isEmpty() || totalExpenses <= 0) {
            insightLabel.setText("Track an expense to reveal your biggest category.");
            return;
        }
        Map.Entry<String, Double> largest = byCategory.entrySet().stream()
                .max(Map.Entry.comparingByValue()).orElseThrow();
        int share = (int) Math.round(largest.getValue() / totalExpenses * 100);
        insightLabel.setText("Your biggest category in " + MONTH_DISPLAY.format(month) + " is "
                + largest.getKey() + " (" + share + "%).");
    }

    private static String trendText(double current, double previous) {
        if (previous <= 0) return current <= 0 ? "No activity this month" : "New this month";
        double change = (current - previous) / previous * 100;
        String arrow = change > 0 ? "↑" : change < 0 ? "↓" : "→";
        return arrow + " " + Math.round(Math.abs(change)) + "% vs last month";
    }

    private static String greetingFor(String name) {
        int hour = LocalTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        return greeting + ", " + name;
    }

    private ModernCard section(String title, JComponent content) {
        return section(title, content, null);
    }

    private ModernCard section(String title, JComponent content, Runnable headerAction) {
        ModernCard panel = new ModernCard(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
        heading.setForeground(Theme.NAVY);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(heading, BorderLayout.WEST);
        if (headerAction != null) {
            JButton viewAll = new JButton("View all  →");
            viewAll.getAccessibleContext().setAccessibleName("View all transactions");
            Theme.styleLinkButton(viewAll);
            viewAll.addActionListener(event -> headerAction.run());
            header.add(viewAll, BorderLayout.EAST);
        }
        panel.add(header, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void updateAnalyticsLayout(int availableWidth) {
        boolean stackCards = availableWidth < 920;
        if (analyticsRow.getComponentCount() > 0 && analyticsStacked == stackCards) return;
        analyticsStacked = stackCards;
        analyticsRow.removeAll();
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = stackCards ? GridBagConstraints.HORIZONTAL : GridBagConstraints.BOTH;
        constraints.weightx = stackCards ? 1 : 0.62;
        constraints.weighty = stackCards ? 0 : 1;
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, stackCards ? 8 : 0, stackCards ? 0 : 8);
        analyticsRow.add(recentCard, constraints);
        constraints.gridx = stackCards ? 0 : 1;
        constraints.gridy = stackCards ? 1 : 0;
        constraints.weightx = stackCards ? 1 : 0.38;
        constraints.insets = stackCards ? new Insets(0, 0, 0, 0) : new Insets(0, 0, 0, 0);
        if (!stackCards) {
            constraints.gridx = 1;
            constraints.weightx = 0.38;
        }
        analyticsRow.add(categoryCard, constraints);
        analyticsRow.setPreferredSize(new Dimension(900, stackCards ? 548 : 270));
        analyticsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, stackCards ? 548 : 270));
        analyticsRow.revalidate();
        analyticsRow.repaint();
    }

    private static final class ChevronIcon implements Icon {
        private final int direction;

        private ChevronIcon(int direction) {
            this.direction = direction;
        }

        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setColor(component.isEnabled() ? UITheme.TEAL : UITheme.MUTED_TEXT);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int middleX = x + 8;
            int middleY = y + 8;
            Path2D path = new Path2D.Double();
            if (direction == SwingConstants.LEFT) {
                path.moveTo(middleX + 3, middleY - 5);
                path.lineTo(middleX - 2, middleY);
                path.lineTo(middleX + 3, middleY + 5);
            } else {
                path.moveTo(middleX - 3, middleY - 5);
                path.lineTo(middleX + 2, middleY);
                path.lineTo(middleX - 3, middleY + 5);
            }
            g.draw(path);
            g.dispose();
        }
    }

    private static final class TipIcon extends JComponent {
        private TipIcon() {
            setPreferredSize(new Dimension(24, 28));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setColor(UITheme.TEAL);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawOval(5, 2, 14, 15);
            g.drawLine(9, 17, 15, 17);
            g.drawLine(9, 20, 15, 20);
            g.drawLine(10, 23, 14, 23);
            g.drawLine(12, 0, 12, 2);
            g.drawLine(2, 7, 4, 8);
            g.drawLine(20, 8, 22, 7);
            g.dispose();
        }
    }
}