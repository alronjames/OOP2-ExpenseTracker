import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

public class AdvisorPanel extends JPanel {
    private final FinancialAdvisor advisor;
    private final JComboBox<User> clientBox = new JComboBox<>();
    private final JLabel clientName = new JLabel("Choose a client to begin.");
    private final JLabel clientError = fieldError();
    private final JLabel messageError = fieldError();
    private final JLabel incomeValue = new JLabel("—");
    private final JLabel expenseValue = new JLabel("—");
    private final JLabel remainingValue = new JLabel("—");
    private final JTextArea messageField = new JTextArea(3, 30);
    private final JButton reviewButton = new JButton("Review spending");
    private final JButton sendButton = new JButton("Send recommendation");
    private final DefaultTableModel categoryModel = new DefaultTableModel(new String[]{"Category", "Spent this month"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    public AdvisorPanel(FinancialAdvisor advisor) {
        this.advisor = advisor;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        page.add(AppStyle.pageTitle("Advisor workspace", "Review client spending and share practical guidance."), BorderLayout.NORTH);

        JPanel clientCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 9));
        clientCard.setBackground(AppStyle.SURFACE);
        clientCard.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        AppStyle.styleInput(clientBox);
        clientBox.setPreferredSize(new Dimension(220, 38));
        JButton reloadButton = new JButton("Reload clients");
        AppStyle.secondary(reloadButton);
        AppStyle.secondary(reviewButton);
        JPanel clientSelection = new JPanel();
        clientSelection.setLayout(new BoxLayout(clientSelection, BoxLayout.Y_AXIS));
        clientSelection.setOpaque(false);
        clientSelection.add(clientBox);
        clientSelection.add(clientError);
        clientCard.add(new JLabel("Client"));
        clientCard.add(clientSelection);
        clientCard.add(reloadButton);
        clientCard.add(reviewButton);

        JTable categoryTable = new JTable(categoryModel);
        AppStyle.styleTable(categoryTable);
        JPanel reviewCard = new JPanel(new BorderLayout(0, 10));
        reviewCard.setBackground(AppStyle.SURFACE);
        reviewCard.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        clientName.setFont(clientName.getFont().deriveFont(Font.BOLD, 16f));
        reviewCard.add(clientName, BorderLayout.NORTH);
        reviewCard.add(new JScrollPane(categoryTable), BorderLayout.CENTER);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 12, 0));
        metrics.setOpaque(false);
        metrics.add(AppStyle.card("INCOME THIS MONTH", incomeValue, AppStyle.GREEN));
        metrics.add(AppStyle.card("SPENDING THIS MONTH", expenseValue, AppStyle.RED));
        metrics.add(AppStyle.card("BUDGET REMAINING", remainingValue, AppStyle.TEAL));

        JPanel composer = new JPanel(new BorderLayout(10, 8));
        composer.setBackground(AppStyle.SURFACE);
        composer.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel composerTitle = new JLabel("Recommendation for client");
        composerTitle.setFont(composerTitle.getFont().deriveFont(Font.BOLD, 16f));
        messageField.setLineWrap(true);
        messageField.setWrapStyleWord(true);
        AppStyle.styleInput(messageField);
        AppStyle.primary(sendButton);
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JPanel sendRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        sendRow.setOpaque(false);
        sendRow.add(sendButton);
        footer.add(messageError, BorderLayout.CENTER);
        footer.add(sendRow, BorderLayout.EAST);
        composer.add(composerTitle, BorderLayout.NORTH);
        composer.add(new JScrollPane(messageField), BorderLayout.CENTER);
        composer.add(footer, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 13));
        center.setOpaque(false);
        center.add(metrics, BorderLayout.NORTH);
        center.add(reviewCard, BorderLayout.CENTER);
        JPanel content = new JPanel(new BorderLayout(0, 13));
        content.setOpaque(false);
        content.add(clientCard, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);
        content.add(composer, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        reloadButton.addActionListener(e -> loadClients());
        reviewButton.addActionListener(e -> review());
        sendButton.addActionListener(e -> send());
        clientBox.addActionListener(e -> updateAvailability());
        loadClients();
    }

    private void loadClients() {
        clientBox.removeAllItems();
        for (User user : DataStore.users) {
            if (user.getClass() == User.class && advisor.hasAccessTo(user)) clientBox.addItem(user);
        }
        updateAvailability();
        if (clientBox.getSelectedItem() == null) {
            clientName.setText("No clients have authorized you yet.");
            clientError.setText("A user must authorize you in their Advisor Access page.");
            clearReview();
        }
    }

    private void updateAvailability() {
        boolean hasClient = clientBox.getSelectedItem() != null;
        reviewButton.setEnabled(hasClient);
        sendButton.setEnabled(hasClient);
        if (hasClient) {
            User client = (User) clientBox.getSelectedItem();
            clientName.setText("Selected client: " + client.getName());
            clientError.setText(" ");
            clearReview();
        } else {
            clientName.setText("Choose a client to begin.");
            clientError.setText("Select a client to continue.");
            clearReview();
        }
    }

    private void review() {
        User client = (User) clientBox.getSelectedItem();
        if (client == null) return;
        if (!advisor.hasAccessTo(client)) {
            clientError.setText("This user has not authorized you.");
            return;
        }
        YearMonth month = YearMonth.now();
        double income = 0;
        double expenses = 0;
        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Transaction transaction : client.getTransactions()) {
            if (!YearMonth.from(transaction.getDate()).equals(month)) continue;
            if (transaction instanceof Expense expense) {
                expenses += transaction.getAmount();
                byCategory.merge(expense.getCategory().getName(), transaction.getAmount(), Double::sum);
            } else {
                income += transaction.getAmount();
            }
        }
        double budgetLimit = client.getBudget(month).getLimitAmount();
        double remaining = budgetLimit - expenses;
        boolean limitReached = client.getBudget(month).isLimitReached(expenses);
        incomeValue.setText(AppStyle.currency(income));
        expenseValue.setText(AppStyle.currency(expenses));
        remainingValue.setText(budgetLimit <= 0 ? "Not set" : AppStyle.currency(remaining));
        remainingValue.setForeground(limitReached ? AppStyle.RED : AppStyle.GREEN);
        clientName.setText(client.getName() + " · Spending review for " + month);
        categoryModel.setRowCount(0);
        for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
            categoryModel.addRow(new Object[]{entry.getKey(), AppStyle.currency(entry.getValue())});
        }
        if (byCategory.isEmpty()) categoryModel.addRow(new Object[]{"No expenses recorded this month", "—"});
    }

    private void send() {
        User client = (User) clientBox.getSelectedItem();
        String message = messageField.getText().trim();
        if (client == null) {
            clientError.setText("Select a client to receive this recommendation.");
            return;
        }
        if (message.isEmpty()) {
            messageError.setText("Write a recommendation before sending.");
            messageField.requestFocusInWindow();
            return;
        }
        messageError.setText(" ");
        if (!advisor.hasAccessTo(client)) {
            clientError.setText("This user has not authorized you.");
            return;
        }
        if (!advisor.giveRecommendation(client, message)) {
            messageError.setText("Could not save this recommendation. Please try again.");
            return;
        }
        messageField.setText("");
        AnimatedDialog.showMessageDialog(this, "Recommendation sent to " + client.getName() + ".",
                "Recommendation sent", JOptionPane.INFORMATION_MESSAGE);
    }

    private void clearReview() {
        incomeValue.setText("—");
        expenseValue.setText("—");
        remainingValue.setText("—");
        categoryModel.setRowCount(0);
        categoryModel.addRow(new Object[]{"Select Review spending to see categories", "—"});
    }

    private static JLabel fieldError() {
        JLabel label = new JLabel(" ");
        label.setForeground(AppStyle.RED);
        label.setFont(Theme.font(Font.PLAIN, 12));
        return label;
    }
}