import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.regex.Pattern;

public class AdminPanel extends JPanel {
    private final Administrator admin;
    private final DefaultTableModel userModel = new DefaultTableModel(
            new String[]{"Username", "Email", "Role", "Account"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel categoryModel = new DefaultTableModel(
            new String[]{"Category", "Type", "Category item"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable userTable = new JTable(userModel);
    private final JTable categoryTable = new JTable(categoryModel);
    private final TableRowSorter<DefaultTableModel> userSorter = new TableRowSorter<>(userModel);
    private final TableRowSorter<DefaultTableModel> categorySorter = new TableRowSorter<>(categoryModel);
    private final JButton deleteUserButton = new JButton("Delete account");
    private final JButton renameCategoryButton = new JButton("Rename");
    private final JButton deleteCategoryButton = new JButton("Delete");
    private final JLabel userStatus = new JLabel(" ");
    private final JLabel categoryStatus = new JLabel(" ");

    public AdminPanel(Administrator admin) {
        this.admin = admin;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        page.add(AppStyle.pageTitle("Administration", "Manage accounts and shared spending categories."), BorderLayout.NORTH);

        userTable.setRowSorter(userSorter);
        categoryTable.setRowSorter(categorySorter);
        AppStyle.styleTable(userTable);
        AppStyle.styleTable(categoryTable);
        userTable.removeColumn(userTable.getColumnModel().getColumn(3));
        categoryTable.removeColumn(categoryTable.getColumnModel().getColumn(2));

        JPanel users = managementCard("Accounts", userTable, new String[]{"Search accounts"});
        JTextField userSearch = (JTextField) users.getClientProperty("searchField");
        JPanel userActions = new JPanel(new BorderLayout());
        userActions.setOpaque(false);
        AppStyle.destructive(deleteUserButton);
        deleteUserButton.setEnabled(false);
        userStatus.setForeground(AppStyle.MUTED);
        userActions.add(userStatus, BorderLayout.CENTER);
        userActions.add(deleteUserButton, BorderLayout.EAST);
        users.add(userActions, BorderLayout.SOUTH);

        JPanel categories = managementCard("Categories", categoryTable, new String[]{"Search categories"});
        JTextField categorySearch = (JTextField) categories.getClientProperty("searchField");
        JButton addCategoryButton = new JButton("Add category");
        AppStyle.primary(addCategoryButton);
        AppStyle.secondary(renameCategoryButton);
        AppStyle.destructive(deleteCategoryButton);
        renameCategoryButton.setEnabled(false);
        deleteCategoryButton.setEnabled(false);
        categoryStatus.setForeground(AppStyle.MUTED);
        JPanel categoryActions = new JPanel(new GridLayout(0, 2, 7, 7));
        categoryActions.setOpaque(false);
        categoryActions.add(addCategoryButton);
        categoryActions.add(renameCategoryButton);
        categoryActions.add(deleteCategoryButton);
        JPanel categoryFooter = new JPanel(new BorderLayout(0, 6));
        categoryFooter.setOpaque(false);
        categoryFooter.add(categoryStatus, BorderLayout.NORTH);
        categoryFooter.add(categoryActions, BorderLayout.CENTER);
        categories.add(categoryFooter, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 14, 0));
        columns.setOpaque(false);
        columns.add(users);
        columns.add(categories);
        page.add(columns, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        installFilter(userSearch, userSorter, 3, this::updateUserActions);
        installFilter(categorySearch, categorySorter, 2, this::updateCategoryActions);
        deleteUserButton.addActionListener(e -> deleteUser());
        addCategoryButton.addActionListener(e -> addCategory());
        renameCategoryButton.addActionListener(e -> renameCategory());
        deleteCategoryButton.addActionListener(e -> deleteCategory());
        userTable.getSelectionModel().addListSelectionListener(e -> updateUserActions());
        categoryTable.getSelectionModel().addListSelectionListener(e -> updateCategoryActions());
        refresh();
    }

    private JPanel managementCard(String title, JTable table, String[] searchLabels) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(AppStyle.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 16f));
        JTextField search = new JTextField(16);
        AppStyle.styleInput(search);
        search.setToolTipText(searchLabels[0]);
        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        titleRow.add(heading, BorderLayout.WEST);
        titleRow.add(search, BorderLayout.EAST);
        card.add(titleRow, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        card.putClientProperty("searchField", search);
        return card;
    }

    private void installFilter(JTextField field, TableRowSorter<DefaultTableModel> sorter, int columns,
                               Runnable afterUpdate) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                String query = field.getText().trim();
                sorter.setRowFilter(query.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(query),
                        java.util.stream.IntStream.range(0, columns).toArray()));
                afterUpdate.run();
            }
            public void insertUpdate(DocumentEvent e) { update(); }
            public void removeUpdate(DocumentEvent e) { update(); }
            public void changedUpdate(DocumentEvent e) { update(); }
        });
    }

    private void updateUserActions() {
        User user = selectedUser();
        boolean canDelete = user != null && user != admin;
        deleteUserButton.setEnabled(canDelete);
        userStatus.setText(user == admin ? "Your own account cannot be deleted." :
                userTable.getRowCount() == 0 ? "No accounts match your search." : " ");
    }

    private void updateCategoryActions() {
        Category category = selectedCategory();
        renameCategoryButton.setEnabled(category != null);
        deleteCategoryButton.setEnabled(category != null && !category.isDefault());
        deleteCategoryButton.setToolTipText(category != null && category.isDefault()
                ? "Default categories are protected." : "Delete the selected category");
        categoryStatus.setText(category == null && categoryTable.getRowCount() == 0
                ? "No categories match your search." : " ");
    }

    private User selectedUser() {
        int row = userTable.getSelectedRow();
        return row < 0 ? null : (User) userModel.getValueAt(userTable.convertRowIndexToModel(row), 3);
    }

    private Category selectedCategory() {
        int row = categoryTable.getSelectedRow();
        return row < 0 ? null : (Category) categoryModel.getValueAt(categoryTable.convertRowIndexToModel(row), 2);
    }

    private void deleteUser() {
        User user = selectedUser();
        if (user == null) return;
        int result = AnimatedDialog.showConfirmDialog(this, "Delete the account for " + user.getName() + "?",
                "Delete account", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) return;
        if (!admin.manageUsers(user)) {
            info("Your own account cannot be deleted.");
            return;
        }
        refresh();
    }

    private void addCategory() {
        String name = AnimatedDialog.showValidatedInputDialog(this, "New category name:", "Add category", "",
                this::categoryNameError);
        if (name == null) return;
        if (!admin.manageCategories(null, name)) {
            info("This category name is unavailable.");
            return;
        }
        refresh();
    }

    private void renameCategory() {
        Category category = selectedCategory();
        if (category == null) return;
        String name = AnimatedDialog.showValidatedInputDialog(this, "New category name:", "Rename category",
                category.getName(), this::categoryNameError);
        if (name == null) return;
        if (!admin.manageCategories(category, name)) {
            info("This category name is unavailable.");
            return;
        }
        refresh();
    }

    private void deleteCategory() {
        Category category = selectedCategory();
        if (category == null) return;
        if (category.isDefault()) {
            info("Default categories are protected and cannot be deleted.");
            return;
        }
        int result = AnimatedDialog.showConfirmDialog(this, "Delete the “" + category.getName() + "” category?",
                "Delete category", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) return;
        if (!admin.manageCategories(category, null)) info("This category could not be deleted.");
        refresh();
    }

    private void refresh() {
        userModel.setRowCount(0);
        for (User user : DataStore.users) {
            userModel.addRow(new Object[]{user.getName(), user.getEmail(), user.getRole(), user});
        }
        categoryModel.setRowCount(0);
        for (Category category : DataStore.categories) {
            categoryModel.addRow(new Object[]{category.getName(), category.isDefault() ? "Default" : "Custom", category});
        }
        updateUserActions();
        updateCategoryActions();
    }

    private void info(String message) {
        AnimatedDialog.showMessageDialog(this, message, "Administration", JOptionPane.INFORMATION_MESSAGE);
    }

    private String categoryNameError(String name) {
        if (name == null || name.isBlank()) return "Enter a category name.";
        for (Category category : DataStore.categories) {
            if (category.getName().equalsIgnoreCase(name.trim())) return "That category name already exists.";
        }
        return null;
    }
}