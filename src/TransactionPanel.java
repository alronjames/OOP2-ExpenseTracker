import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;

public class TransactionPanel extends JPanel {
    private final User user;
    private final ModernTextField searchField = new ModernTextField(12, "Search transactions");
    private final ModernTextField monthField = new ModernTextField(7, "YYYY-MM");
    private final ModernComboBox<String> typeFilter = new ModernComboBox<>(new String[]{"All types", "Expense", "Income"});
    private final ModernComboBox<Object> categoryFilter = new ModernComboBox<>(new DefaultComboBoxModel<>());
    private final JLabel filterMessage = new JLabel(" ");
    private final StatCard incomeSummary = new StatCard("TOTAL INCOME", "↑", UITheme.INCOME);
    private final StatCard expenseSummary = new StatCard("TOTAL EXPENSES", "↓", UITheme.SPENDING);
    private final StatCard balanceSummary = new StatCard("NET BALANCE", "↗", UITheme.TEAL);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Date", "Description", "Type", "Category", "Actions", "Amount", "Transaction"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int column) {
            if (column == 0) return LocalDate.class;
            if (column == 5) return Double.class;
            if (column == 6) return Transaction.class;
            return String.class;
        }
    };
    private final ModernTable table = new ModernTable(model);

    public TransactionPanel(User user) {
        this.user = user;
        InputFilters.maxLength(searchField, 50);
        InputFilters.monthOnly(monthField);
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        JLabel title = AppStyle.pageTitle("Transactions", "Search, review, and manage your income and spending.");

        searchField.setToolTipText("Search descriptions and categories");
        monthField.setToolTipText("Optional month filter, YYYY-MM");
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filters.setOpaque(false);
        searchField.setPreferredSize(new Dimension(150, UITheme.BUTTON_HEIGHT));
        typeFilter.setPreferredSize(new Dimension(105, UITheme.BUTTON_HEIGHT));
        categoryFilter.setPreferredSize(new Dimension(140, UITheme.BUTTON_HEIGHT));
        monthField.setPreferredSize(new Dimension(90, UITheme.BUTTON_HEIGHT));
        ModernButton addButton = new ModernButton("Add transaction");
        addButton.setPreferredSize(new Dimension(160, UITheme.BUTTON_HEIGHT));
        filters.add(fieldWithHint(searchField, "Up to 50 characters"));
        filters.add(typeFilter);
        filters.add(categoryFilter);
        filters.add(fieldWithHint(monthField, "YYYY-MM format"));
        ModernCard filterCard = new ModernCard(new BorderLayout());
        filterCard.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        filterCard.add(filters, BorderLayout.CENTER);

        JPanel addActionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        addActionRow.setOpaque(false);
        addActionRow.add(addButton);
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.add(addActionRow, BorderLayout.NORTH);
        header.add(filterCard, BorderLayout.CENTER);
        filterMessage.setForeground(AppStyle.MUTED);
        header.add(filterMessage, BorderLayout.SOUTH);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(header, BorderLayout.CENTER);
        page.add(top, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.removeColumn(table.getColumnModel().getColumn(6));
        table.setEmptyState("No transactions match these filters", "Adjust your search or filters to see matching records.");
        int[] widths = {84, 150, 78, 112, 130, 135};
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        table.setRowActionsColumn("Actions");
        table.setRowActions(
                new ModernTable.RowAction("Edit", row -> editTransaction((Transaction) model.getValueAt(row, 6))),
                new ModernTable.RowAction("Delete", row -> deleteTransaction((Transaction) model.getValueAt(row, 6))));
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(UITheme.SURFACE);
        ModernCard tableCard = new ModernCard(new BorderLayout(0, 8));
        tableCard.setBorder(BorderFactory.createEmptyBorder(10, 10, 8, 10));
        tableCard.add(tableScroll, BorderLayout.CENTER);

        page.add(tableCard, BorderLayout.CENTER);

        JPanel summary = new JPanel(new GridLayout(1, 3, 12, 0));
        summary.setOpaque(false);
        incomeSummary.setValueColor(UITheme.INCOME);
        expenseSummary.setValueColor(UITheme.SPENDING);
        summary.add(incomeSummary);
        summary.add(expenseSummary);
        summary.add(balanceSummary);
        page.add(summary, BorderLayout.SOUTH);
        add(page, BorderLayout.CENTER);

        addButton.addActionListener(e -> editTransaction(null));
        categoryFilter.addItem("All categories");
        for (Category category : DataStore.categories) categoryFilter.addItem(category);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        monthField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        typeFilter.addActionListener(e -> refresh());
        categoryFilter.addActionListener(e -> refresh());
        refresh();
    }

    public void openAddDialog() {
        openAddDialog("Expense");
    }

    public void openAddDialog(String type) {
        editTransaction(null, type);
    }

    private void editTransaction(Transaction transaction) {
        editTransaction(transaction, null);
    }

    private void editTransaction(Transaction transaction, String initialType) {
        boolean editing = transaction != null;
        ModernComboBox<String> typeBox = new ModernComboBox<>(new String[]{"Expense", "Income"});
        if (!editing && ("Expense".equals(initialType) || "Income".equals(initialType))) {
            typeBox.setSelectedItem(initialType);
        }
        ModernTextField nameField = new ModernTextField(20);
        InputFilters.maxLength(nameField, 100);
        nameField.setText(editing ? transaction.getDescription() : "");
        ModernTextField amountField = new ModernTextField(12);
        InputFilters.amountOnly(amountField);
        amountField.setText(editing ? String.format(Locale.ROOT, "%.2f", transaction.getAmount()) : "");
        ModernComboBox<Category> categoryBox = new ModernComboBox<>(new DefaultComboBoxModel<>());
        for (Category category : DataStore.categories) categoryBox.addItem(category);
        ModernTextField dateField = new ModernTextField(12);
        InputFilters.dateOnly(dateField);
        dateField.setText(editing ? transaction.getDate().toString() : LocalDate.now().toString());
        JLabel nameError = validationLabel();
        JLabel amountError = validationLabel();
        JLabel categoryError = validationLabel();
        JLabel dateError = validationLabel();
        AppStyle.styleInput(nameField);
        AppStyle.styleInput(amountField);
        AppStyle.styleInput(categoryBox);
        AppStyle.styleInput(dateField);
        AppStyle.styleInput(typeBox);
        if (editing && transaction instanceof Expense expense) {
            typeBox.setSelectedItem("Expense");
            categoryBox.setSelectedItem(expense.getCategory());
        } else if (editing) {
            typeBox.setSelectedItem("Income");
        }
        typeBox.setEnabled(!editing);
        categoryBox.setEnabled(editing ? transaction instanceof Expense
                : "Expense".equals(typeBox.getSelectedItem()));
        typeBox.addActionListener(e -> categoryBox.setEnabled(typeBox.getSelectedItem().equals("Expense")));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 9));
        addFormRow(form, "Type", typeBox, null);
        addFormRow(form, "Description / source", nameField, nameError, "Up to 100 characters");
        addFormRow(form, "Amount", amountField, amountError, "Numbers only, up to 2 decimals");
        addFormRow(form, "Category", categoryBox, categoryError);
        addFormRow(form, "Date (YYYY-MM-DD)", dateField, dateError, "Enter a real date in YYYY-MM-DD format");
        int result = AnimatedDialog.showValidatedConfirmDialog(this, form,
                editing ? "Edit transaction" : "Add transaction", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, () -> validateTransaction(nameField, amountField, categoryBox,
                        typeBox, dateField, nameError, amountError, categoryError, dateError));
        if (result != JOptionPane.OK_OPTION) return;

        String name = nameField.getText().trim();
        double amount = Double.parseDouble(amountField.getText().trim());
        LocalDate date = LocalDate.parse(dateField.getText().trim());
        if (typeBox.getSelectedItem().equals("Expense")) {
            Category category = (Category) categoryBox.getSelectedItem();
            if (category == null) return;
            if (editing) ((Expense) transaction).editExpense(name, amount, category, date);
            else new Expense(name, amount, category, date).addExpense(user);
        } else if (editing) {
            ((Income) transaction).editIncome(name, amount, date);
        } else {
            new Income(name, amount, date).addIncome(user);
        }
        refresh();
        Toast.showSuccess(this, editing ? "Transaction updated" : "Transaction added");
    }

    private void deleteTransaction(Transaction transaction) {
        if (transaction == null) return;
        int result = AnimatedDialog.showConfirmDialog(this,
                "Delete “" + transaction.getDescription() + "” permanently?",
                "Delete transaction", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) return;
        if (transaction instanceof Expense expense) expense.deleteExpense(user);
        else user.getTransactions().remove(transaction);
        refresh();
        if (user.getTransactions().contains(transaction)) Toast.showError(this, "Could not delete this transaction.");
        else Toast.showSuccess(this, "Transaction deleted");
    }

    private void refresh() {
        model.setRowCount(0);
        double income = 0;
        double expenses = 0;
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String type = (String) typeFilter.getSelectedItem();
        Object category = categoryFilter.getSelectedItem();
        YearMonth month = null;
        boolean invalidMonth = false;
        String monthText = monthField.getText().trim();
        filterMessage.setForeground(AppStyle.MUTED);
        try {
            if (!monthText.isEmpty()) month = YearMonth.parse(monthText);
            filterMessage.setText(" ");
        } catch (DateTimeParseException ex) {
            invalidMonth = true;
            filterMessage.setText("Month must be YYYY-MM; clear the field to show all dates.");
            filterMessage.setForeground(AppStyle.RED);
        }
        for (Transaction transaction : user.getTransactions()) {
            boolean expense = transaction instanceof Expense;
            String transactionType = expense ? "Expense" : "Income";
            Category expenseCategory = expense ? ((Expense) transaction).getCategory() : null;
            String transactionCategory = expense
                    ? expenseCategory == null ? "Uncategorized" : expenseCategory.getName() : "—";
            if (expense) expenses += transaction.getAmount();
            else income += transaction.getAmount();
            if (invalidMonth) continue;
            if (type != null && !type.equals("All types") && !type.equals(transactionType)) continue;
            if (category instanceof Category selected && (!expense || selected != expenseCategory)) continue;
            if (month != null && !YearMonth.from(transaction.getDate()).equals(month)) continue;
            if (!query.isEmpty() && !transaction.getDescription().toLowerCase(Locale.ROOT).contains(query) &&
                    !transactionCategory.toLowerCase(Locale.ROOT).contains(query)) continue;
            model.addRow(new Object[]{transaction.getDate(), transaction.getDescription(), transactionType,
                    transactionCategory, "", transaction.getAmount(), transaction});
        }
        if (model.getRowCount() == 0 && !invalidMonth) {
            boolean noTransactions = user.getTransactions().isEmpty();
            filterMessage.setText(noTransactions ? "Add your first transaction to start tracking." : "No transactions match these filters.");
            table.setEmptyState(noTransactions ? "No transactions yet" : "No matching transactions",
                    noTransactions ? "Add an income or expense to see it listed here." : "Try changing or clearing the filters.");
        } else {
            table.setEmptyState("No transactions match these filters", "Adjust your search or filters to see matching records.");
        }
        incomeSummary.setValue(income, "Across all transactions");
        expenseSummary.setValue(expenses, "Across all transactions");
        double balance = income - expenses;
        balanceSummary.setValueColor(balance < 0 ? UITheme.SPENDING : UITheme.INCOME);
        balanceSummary.setValue(balance, "Income minus expenses");
    }

    private boolean validateTransaction(JTextField nameField, JTextField amountField,
                                        JComboBox<Category> categoryBox, JComboBox<String> typeBox,
                                        JTextField dateField, JLabel nameError, JLabel amountError,
                                        JLabel categoryError, JLabel dateError) {
        boolean valid = true;
        nameError.setText(" ");
        amountError.setText(" ");
        categoryError.setText(" ");
        dateError.setText(" ");
        if (nameField.getText().trim().isEmpty()) {
            nameError.setText("Enter a description or income source.");
            valid = false;
        }
        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            if (!Double.isFinite(amount) || amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            amountError.setText("Enter an amount greater than 0.");
            valid = false;
        }
        if ("Expense".equals(typeBox.getSelectedItem()) && categoryBox.getSelectedItem() == null) {
            categoryError.setText("Choose a category.");
            valid = false;
        }
        try {
            LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            dateError.setText("Use the date format YYYY-MM-DD.");
            valid = false;
        }
        if (!valid) {
            if (!nameError.getText().isBlank()) nameField.requestFocusInWindow();
            else if (!amountError.getText().isBlank()) amountField.requestFocusInWindow();
            else if (!categoryError.getText().isBlank()) categoryBox.requestFocusInWindow();
            else dateField.requestFocusInWindow();
        }
        return valid;
    }

    private static void addFormRow(JPanel form, String title, JComponent input, JLabel error) {
        addFormRow(form, title, input, error, null);
    }

    private static void addFormRow(JPanel form, String title, JComponent input, JLabel error, String hint) {
        JLabel label = new JLabel(title);
        label.setLabelFor(input);
        form.add(label);
        JPanel field = new JPanel(new BorderLayout(0, 3));
        field.setOpaque(false);
        field.add(input, BorderLayout.CENTER);
        if (hint != null || error != null) {
            JPanel notes = new JPanel();
            notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
            notes.setOpaque(false);
            if (hint != null) notes.add(helperHint(hint));
            if (error != null) notes.add(error);
            field.add(notes, BorderLayout.SOUTH);
        }
        form.add(field);
    }

    private static JPanel fieldWithHint(JComponent input, String hint) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setOpaque(false);
        group.add(input);
        group.add(helperHint(hint));
        return group;
    }

    private static JLabel helperHint(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        label.setForeground(UITheme.MUTED_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel validationLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(AppStyle.RED);
        label.setFont(Theme.font(Font.PLAIN, 12));
        return label;
    }
}

// A list of one user's transactions that saves every add/remove to the database.
class TransactionList extends ArrayList<Transaction> {
    private final User owner;

    TransactionList(User owner) { this.owner = owner; }

    @Override public boolean add(Transaction t) {
        if (!Database.insertTransaction(owner, t)) return false;
        return super.add(t);
    }

    @Override public boolean remove(Object o) {
        if (o instanceof Transaction t && contains(t)) {
            if (!Database.deleteTransaction(t)) return false;
        }
        return super.remove(o);
    }

    // used when loading from the database (no save)
    void addLoaded(Transaction t) { super.add(t); }
}