import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;

public class TransactionPanel extends JPanel {
    private final User user;
    private final JTextField searchField = new JTextField(15);
    private final JTextField monthField = new JTextField(8);
    private final JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All types", "Expense", "Income"});
    private final JComboBox<Object> categoryFilter = new JComboBox<>();
    private final JLabel filterMessage = new JLabel(" ");
    private final JLabel incomeLabel = new JLabel();
    private final JLabel expenseLabel = new JLabel();
    private final JLabel balanceLabel = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Date", "Description", "Type", "Category", "Amount", "Transaction"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton editButton = new JButton("Edit selected");
    private final JButton deleteButton = new JButton("Delete selected");

    public TransactionPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        JLabel title = AppStyle.pageTitle("Transactions", "Search, review, and manage your income and spending.");

        JPanel filters = new JPanel(new GridLayout(2, 1, 0, 4));
        filters.setBackground(AppStyle.SURFACE);
        filters.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        AppStyle.styleInput(searchField);
        AppStyle.styleInput(monthField);
        AppStyle.styleInput(typeFilter);
        AppStyle.styleInput(categoryFilter);
        searchField.setToolTipText("Search descriptions and categories");
        monthField.setToolTipText("Optional month filter, YYYY-MM");
        JPanel filterFields = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 3));
        filterFields.setOpaque(false);
        filterFields.add(new JLabel("Search"));
        filterFields.add(searchField);
        filterFields.add(new JLabel("Type"));
        filterFields.add(typeFilter);
        filterFields.add(new JLabel("Category"));
        filterFields.add(categoryFilter);
        JPanel dateAndAction = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 3));
        dateAndAction.setOpaque(false);
        dateAndAction.add(new JLabel("Month (YYYY-MM)"));
        dateAndAction.add(monthField);
        JButton addButton = new JButton("Add transaction");
        AppStyle.primary(addButton);
        dateAndAction.add(addButton);
        filters.add(filterFields);
        filters.add(dateAndAction);

        JPanel header = new JPanel(new BorderLayout(0, 7));
        header.setOpaque(false);
        header.add(filters, BorderLayout.CENTER);
        filterMessage.setForeground(AppStyle.MUTED);
        header.add(filterMessage, BorderLayout.SOUTH);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(header, BorderLayout.CENTER);
        page.add(top, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        AppStyle.styleTable(table);
        table.removeColumn(table.getColumnModel().getColumn(5));
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object value) {
                setText(value instanceof Number number ? AppStyle.currency(number.doubleValue()) : "");
                setHorizontalAlignment(SwingConstants.RIGHT);
            }
        });
        table.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object value) {
                setText(value instanceof LocalDate date ? AppStyle.date(date) : "");
            }
        });
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(AppStyle.SURFACE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(2, 2, 2, 2)));
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        actions.setBackground(AppStyle.SURFACE);
        AppStyle.secondary(editButton);
        AppStyle.destructive(deleteButton);
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        actions.add(editButton);
        actions.add(deleteButton);
        tableCard.add(actions, BorderLayout.SOUTH);
        page.add(tableCard, BorderLayout.CENTER);

        JPanel summary = new JPanel(new GridLayout(1, 3, 12, 0));
        summary.setOpaque(false);
        summary.add(AppStyle.card("TOTAL INCOME", incomeLabel, AppStyle.GREEN));
        summary.add(AppStyle.card("TOTAL EXPENSES", expenseLabel, AppStyle.RED));
        summary.add(AppStyle.card("NET BALANCE", balanceLabel, AppStyle.TEAL));
        page.add(summary, BorderLayout.SOUTH);
        add(page, BorderLayout.CENTER);

        addButton.addActionListener(e -> editTransaction(null));
        editButton.addActionListener(e -> editTransaction(selectedTransaction()));
        deleteButton.addActionListener(e -> deleteSelected());
        categoryFilter.addItem("All categories");
        for (Category category : DataStore.categories) categoryFilter.addItem(category);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selected = table.getSelectedRow() >= 0;
                editButton.setEnabled(selected);
                deleteButton.setEnabled(selected);
            }
        });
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

    private void editTransaction(Transaction transaction) {
        boolean editing = transaction != null;
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"Expense", "Income"});
        JTextField nameField = new JTextField(editing ? transaction.getDescription() : "", 20);
        JTextField amountField = new JTextField(editing ? String.valueOf(transaction.getAmount()) : "", 12);
        JComboBox<Category> categoryBox = new JComboBox<>();
        for (Category category : DataStore.categories) categoryBox.addItem(category);
        JTextField dateField = new JTextField(editing ? transaction.getDate().toString() : LocalDate.now().toString(), 12);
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
        categoryBox.setEnabled(!editing || transaction instanceof Expense);
        typeBox.addActionListener(e -> categoryBox.setEnabled(typeBox.getSelectedItem().equals("Expense")));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 9));
        addFormRow(form, "Type", typeBox, null);
        addFormRow(form, "Description / source", nameField, nameError);
        addFormRow(form, "Amount", amountField, amountError);
        addFormRow(form, "Category", categoryBox, categoryError);
        addFormRow(form, "Date (YYYY-MM-DD)", dateField, dateError);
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
    }

    private void deleteSelected() {
        Transaction transaction = selectedTransaction();
        if (transaction == null) return;
        int result = AnimatedDialog.showConfirmDialog(this,
                "Delete “" + transaction.getDescription() + "” permanently?",
                "Delete transaction", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) return;
        if (transaction instanceof Expense expense) expense.deleteExpense(user);
        else user.getTransactions().remove(transaction);
        refresh();
    }

    private Transaction selectedTransaction() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        return (Transaction) model.getValueAt(modelRow, 5);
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
            String transactionCategory = expense ? ((Expense) transaction).getCategory().getName() : "—";
            if (expense) expenses += transaction.getAmount();
            else income += transaction.getAmount();
            if (invalidMonth) continue;
            if (type != null && !type.equals("All types") && !type.equals(transactionType)) continue;
            if (category instanceof Category selected && (!expense || selected != ((Expense) transaction).getCategory())) continue;
            if (month != null && !YearMonth.from(transaction.getDate()).equals(month)) continue;
            if (!query.isEmpty() && !transaction.getDescription().toLowerCase(Locale.ROOT).contains(query) &&
                    !transactionCategory.toLowerCase(Locale.ROOT).contains(query)) continue;
            model.addRow(new Object[]{transaction.getDate(), transaction.getDescription(), transactionType,
                    transactionCategory, transaction.getAmount(), transaction});
        }
        if (model.getRowCount() == 0 && !invalidMonth) {
            filterMessage.setText("No transactions match these filters.");
            filterMessage.setForeground(AppStyle.MUTED);
        }
        incomeLabel.setText(AppStyle.currency(income));
        expenseLabel.setText(AppStyle.currency(expenses));
        double balance = income - expenses;
        balanceLabel.setText(AppStyle.currency(balance));
        balanceLabel.setForeground(balance < 0 ? AppStyle.RED : AppStyle.GREEN);
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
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
        JLabel label = new JLabel(title);
        label.setLabelFor(input);
        form.add(label);
        JPanel field = new JPanel(new BorderLayout(0, 3));
        field.setOpaque(false);
        field.add(input, BorderLayout.CENTER);
        if (error != null) field.add(error, BorderLayout.SOUTH);
        form.add(field);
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