import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

public class AdvisorPanel extends JPanel {
    private final FinancialAdvisor advisor;
    private final ModernComboBox<User> clientBox = new ModernComboBox<>(new DefaultComboBoxModel<>());
    private final JLabel clientName = new JLabel("Choose a client to begin.");
    private final JLabel clientError = fieldError();
    private final JLabel messageError = fieldError();
    private final JLabel characterCount = new JLabel("0 / 500 characters");
    private final StatCard incomeValue = new StatCard("INCOME THIS MONTH", "↑", UITheme.INCOME);
    private final StatCard expenseValue = new StatCard("SPENDING THIS MONTH", "↓", UITheme.SPENDING);
    private final StatCard remainingValue = new StatCard("BUDGET REMAINING", "₱", UITheme.TEAL);
    private final JTextArea messageField = new JTextArea(3, 30);
    private final ModernButton reviewButton = new ModernButton("Review spending", Theme.ButtonKind.SECONDARY);
    private final ModernButton sendButton = new ModernButton("Send recommendation");
    private final DefaultTableModel categoryModel = new DefaultTableModel(
            new String[]{"Category", "Spent this month", "Comment"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int column) { return column == 1 ? Double.class : String.class; }
    };
    private final ModernTable categoryTable = new ModernTable(categoryModel);

    public AdvisorPanel(FinancialAdvisor advisor) {
        this.advisor = advisor;
        InputFilters.maxLength(messageField, 500);
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        page.add(AppStyle.pageTitle("Advisor workspace", "Review client spending and share practical guidance."), BorderLayout.NORTH);

        ModernCard clientCard = new ModernCard(new BorderLayout(0, 10));
        clientCard.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        clientCard.add(stepTitle("1", "Choose a client"), BorderLayout.NORTH);
        JPanel clientControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        clientControls.setOpaque(false);
        clientBox.setPreferredSize(new Dimension(240, UITheme.BUTTON_HEIGHT));
        ModernButton reloadButton = new ModernButton("Reload clients", Theme.ButtonKind.SECONDARY);
        clientControls.add(clientBox);
        clientControls.add(reloadButton);
        clientControls.add(reviewButton);
        JPanel clientContent = new JPanel(new BorderLayout(0, 4));
        clientContent.setOpaque(false);
        clientContent.add(clientControls, BorderLayout.NORTH);
        clientContent.add(clientError, BorderLayout.SOUTH);
        clientCard.add(clientContent, BorderLayout.CENTER);

        categoryTable.setEmptyState("No spending data to show", "Choose a client and review spending for this month.");
        categoryTable.getColumnModel().getColumn(0).setPreferredWidth(240);
        categoryTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        categoryTable.getColumnModel().getColumn(2).setPreferredWidth(132);
        categoryTable.setRowActionsColumn("Comment");
        categoryTable.setRowActions(new ModernTable.RowAction("Comment", this::commentOnCategory));
        JScrollPane categoryScroll = new JScrollPane(categoryTable);
        categoryScroll.setBorder(BorderFactory.createEmptyBorder());
        categoryScroll.getViewport().setBackground(UITheme.SURFACE);
        ModernCard reviewCard = new ModernCard(new BorderLayout(0, 10));
        reviewCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        clientName.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
        clientName.setForeground(Theme.NAVY);
        reviewCard.add(clientName, BorderLayout.NORTH);
        reviewCard.add(categoryScroll, BorderLayout.CENTER);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 12, 0));
        metrics.setOpaque(false);
        incomeValue.setValueColor(UITheme.INCOME);
        expenseValue.setValueColor(UITheme.SPENDING);
        remainingValue.setValueColor(UITheme.INCOME);
        metrics.add(incomeValue);
        metrics.add(expenseValue);
        metrics.add(remainingValue);

        ModernCard composer = new ModernCard(new BorderLayout(10, 8));
        composer.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel composerHeading = new JPanel(new BorderLayout(8, 0));
        composerHeading.setOpaque(false);
        composerHeading.add(stepTitle("3", "Write a recommendation"), BorderLayout.CENTER);
        characterCount.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        characterCount.setForeground(UITheme.MUTED_TEXT);
        composerHeading.add(characterCount, BorderLayout.EAST);
        messageField.setLineWrap(true);
        messageField.setWrapStyleWord(true);
        AppStyle.styleInput(messageField);
        messageField.setToolTipText("Write clear, practical guidance for the selected client");
        messageField.setBorder(BorderFactory.createCompoundBorder(Theme.inputBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JPanel sendRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sendRow.setOpaque(false);
        sendRow.add(sendButton);
        footer.add(messageError, BorderLayout.CENTER);
        footer.add(sendRow, BorderLayout.EAST);
        JPanel messageInput = new JPanel(new BorderLayout(0, 3));
        messageInput.setOpaque(false);
        messageInput.add(new JScrollPane(messageField), BorderLayout.CENTER);
        messageInput.add(helperHint("Up to 500 characters"), BorderLayout.SOUTH);
        composer.add(composerHeading, BorderLayout.NORTH);
        composer.add(messageInput, BorderLayout.CENTER);
        composer.add(footer, BorderLayout.SOUTH);

        ModernCard stepTwo = new ModernCard(new BorderLayout(0, 12));
        stepTwo.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        stepTwo.add(stepTitle("2", "Review spending"), BorderLayout.NORTH);
        JPanel reviewContent = new JPanel(new BorderLayout(0, 12));
        reviewContent.setOpaque(false);
        reviewContent.add(metrics, BorderLayout.NORTH);
        reviewContent.add(reviewCard, BorderLayout.CENTER);
        stepTwo.add(reviewContent, BorderLayout.CENTER);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.add(clientCard);
        content.add(Box.createVerticalStrut(14));
        content.add(stepTwo);
        content.add(Box.createVerticalStrut(14));
        content.add(composer);
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getViewport().setBackground(AppStyle.BACKGROUND);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        page.add(pageScroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        reloadButton.addActionListener(e -> loadClients());
        reviewButton.addActionListener(e -> review());
        sendButton.addActionListener(e -> send());
        clientBox.addActionListener(e -> updateAvailability());
        messageField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateCharacterCount(); }
            @Override public void removeUpdate(DocumentEvent event) { updateCharacterCount(); }
            @Override public void changedUpdate(DocumentEvent event) { updateCharacterCount(); }
        });
        loadClients();
    }

    private void loadClients() {
        clientBox.removeAllItems();
        for (User user : DataStore.users) {
            if (user.getClass() == User.class) clientBox.addItem(user);
        }
        updateAvailability();
        if (clientBox.getSelectedItem() == null) {
            clientName.setText("No clients are available yet.");
            clientError.setText("Create a personal account before reviewing clients.");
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
        YearMonth month = YearMonth.now();
        double income = 0;
        double expenses = 0;
        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Transaction transaction : client.getTransactions()) {
            if (!YearMonth.from(transaction.getDate()).equals(month)) continue;
            if (transaction instanceof Expense expense) {
                expenses += transaction.getAmount();
                String category = expense.getCategory() == null ? "Uncategorized" : expense.getCategory().getName();
                byCategory.merge(category, transaction.getAmount(), Double::sum);
            } else {
                income += transaction.getAmount();
            }
        }
        double budgetLimit = client.getBudget(month).getLimitAmount();
        double remaining = budgetLimit - expenses;
        incomeValue.setValue(income, "For " + month);
        expenseValue.setValue(expenses, "For " + month);
        if (budgetLimit <= 0) {
            remainingValue.setDisplayValue("Not set");
            remainingValue.setTrend("No budget set");
            remainingValue.setValueColor(UITheme.MUTED_TEXT);
        } else {
            remainingValue.setValueColor(remaining < 0 ? UITheme.SPENDING : UITheme.INCOME);
            remainingValue.setValue(remaining, remaining < 0 ? "Over budget" : "Available this month");
        }
        clientName.setText(client.getName() + " · Spending review for " + month);
        categoryModel.setRowCount(0);
        for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
            categoryModel.addRow(new Object[]{entry.getKey(), entry.getValue(), ""});
        }
        categoryTable.setEmptyState("No expenses recorded this month", "This client has no spending to break down yet.");
    }

    private void commentOnCategory(int modelRow) {
        User client = (User) clientBox.getSelectedItem();
        if (client == null || modelRow < 0 || modelRow >= categoryModel.getRowCount()) return;
        String category = String.valueOf(categoryModel.getValueAt(modelRow, 0));
        JTextArea commentField = new JTextArea(5, 34);
        InputFilters.maxLength(commentField, 500);
        commentField.setLineWrap(true);
        commentField.setWrapStyleWord(true);
        commentField.setToolTipText("Write practical guidance about " + category);
        AppStyle.styleInput(commentField);
        commentField.setBorder(BorderFactory.createCompoundBorder(Theme.inputBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        JLabel commentError = fieldError();
        JLabel commentCount = new JLabel("0 / 500 characters");
        commentCount.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        commentCount.setForeground(UITheme.MUTED_TEXT);
        Runnable updateCommentCount = () -> commentCount.setText(commentField.getText().length() + " / 500 characters");
        commentField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateCommentCount.run(); }
            @Override public void removeUpdate(DocumentEvent event) { updateCommentCount.run(); }
            @Override public void changedUpdate(DocumentEvent event) { updateCommentCount.run(); }
        });
        JLabel prompt = new JLabel("Share practical guidance for " + category + ".");
        prompt.setForeground(Theme.NAVY);
        prompt.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        JScrollPane commentScroll = new JScrollPane(commentField);
        commentScroll.setPreferredSize(new Dimension(420, 132));
        commentScroll.setBorder(Theme.inputBorder(UITheme.BORDER));
        JPanel form = new JPanel(new BorderLayout(0, 8));
        form.setOpaque(false);
        form.add(prompt, BorderLayout.NORTH);
        form.add(commentScroll, BorderLayout.CENTER);
        JPanel hintRow = new JPanel(new BorderLayout(8, 0));
        hintRow.setOpaque(false);
        hintRow.add(helperHint("Up to 500 characters"), BorderLayout.WEST);
        hintRow.add(commentCount, BorderLayout.EAST);
        JPanel notes = new JPanel();
        notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
        notes.setOpaque(false);
        notes.add(hintRow);
        notes.add(commentError);
        form.add(notes, BorderLayout.SOUTH);
        int result = AnimatedDialog.showValidatedConfirmDialog(this, form, "Comment on " + category,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, () -> {
                    if (commentField.getText().trim().isEmpty()) {
                        commentError.setText("Write a comment before sending.");
                        commentField.requestFocusInWindow();
                        return false;
                    }
                    commentError.setText(" ");
                    return true;
                });
        if (result != JOptionPane.OK_OPTION) return;
        String message = "Category: " + category + "\n\n" + commentField.getText().trim();
        if (!advisor.giveRecommendation(client, message)) {
            Toast.showError(this, "Could not save the category comment. Please try again.");
            return;
        }
        Toast.showSuccess(this, "Comment sent to " + client.getName());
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
        if (!advisor.giveRecommendation(client, message)) {
            messageError.setText("Could not save this recommendation. Please try again.");
            return;
        }
        messageField.setText("");
        Toast.showSuccess(this, "Recommendation sent to " + client.getName());
    }

    private void clearReview() {
        incomeValue.setDisplayValue("—");
        incomeValue.setTrend(" ");
        expenseValue.setDisplayValue("—");
        expenseValue.setTrend(" ");
        remainingValue.setDisplayValue("—");
        remainingValue.setTrend(" ");
        categoryModel.setRowCount(0);
        categoryTable.setEmptyState("Ready to review", "Choose a client and select Review spending to see categories.");
    }

    private void updateCharacterCount() {
        int characters = messageField.getText().length();
        characterCount.setText(characters + " / 500 characters");
    }

    private static JPanel stepTitle(String number, String title) {
        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        heading.setOpaque(false);
        JLabel badge = new JLabel(number, SwingConstants.CENTER);
        badge.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        badge.setForeground(UITheme.TEAL);
        badge.setBackground(UITheme.MINT);
        badge.setOpaque(true);
        badge.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(UITheme.MINT, 14),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
        label.setForeground(Theme.NAVY);
        heading.add(badge);
        heading.add(label);
        return heading;
    }

    private static JLabel fieldError() {
        JLabel label = new JLabel(" ");
        label.setForeground(AppStyle.RED);
        label.setFont(Theme.font(Font.PLAIN, 12));
        return label;
    }

    private static JLabel helperHint(String text) {
        JLabel hint = new JLabel(text);
        hint.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        hint.setForeground(UITheme.MUTED_TEXT);
        return hint;
    }
}