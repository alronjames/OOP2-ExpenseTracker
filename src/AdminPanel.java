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
    private final ModernTable userTable = new ModernTable(userModel);
    private final ModernTable categoryTable = new ModernTable(categoryModel);
    private final TableRowSorter<DefaultTableModel> userSorter = new TableRowSorter<>(userModel);
    private final TableRowSorter<DefaultTableModel> categorySorter = new TableRowSorter<>(categoryModel);
    private final ModernTextField userSearch = new ModernTextField(16, "Search accounts");
    private final ModernTextField categorySearch = new ModernTextField(16, "Search categories");
    private final ModernButton deleteUserButton = new ModernButton("Delete account", Theme.ButtonKind.DESTRUCTIVE);
    private final ModernButton addCategoryButton = new ModernButton("Add category");
    private final ModernButton renameCategoryButton = new ModernButton("Rename", Theme.ButtonKind.SECONDARY);
    private final ModernButton deleteCategoryButton = new ModernButton("Delete", Theme.ButtonKind.DESTRUCTIVE);
    private final JLabel userStatus = new JLabel(" ");
    private final JLabel categoryStatus = new JLabel(" ");

    public AdminPanel(Administrator admin) {
        this.admin = admin;
        InputFilters.maxLength(userSearch, 50);
        InputFilters.maxLength(categorySearch, 50);
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();
        page.add(AppStyle.pageTitle("Administration", "Manage accounts and shared spending categories."), BorderLayout.NORTH);

        userTable.setRowSorter(userSorter);
        categoryTable.setRowSorter(categorySorter);
        userTable.setEmptyState("No accounts found", "Matching accounts will appear here.");
        categoryTable.setEmptyState("No categories found", "Add a category to make it available in the tracker.");
        userTable.removeColumn(userTable.getColumnModel().getColumn(3));
        categoryTable.removeColumn(categoryTable.getColumnModel().getColumn(2));
        userTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        userTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        userTable.getColumnModel().getColumn(2).setPreferredWidth(84);
        categoryTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        categoryTable.getColumnModel().getColumn(1).setPreferredWidth(94);

        ModernCard users = managementCard("Accounts", userTable, userSearch);
        JPanel userActions = new JPanel(new BorderLayout());
        userActions.setOpaque(false);
        deleteUserButton.setEnabled(false);
        deleteUserButton.setToolTipText("Select an account to delete it");
        userStatus.setForeground(AppStyle.MUTED);
        userActions.add(userStatus, BorderLayout.CENTER);
        userActions.add(deleteUserButton, BorderLayout.EAST);
        users.add(userActions, BorderLayout.SOUTH);

        ModernCard categories = managementCard("Categories", categoryTable, categorySearch);
        renameCategoryButton.setEnabled(false);
        deleteCategoryButton.setEnabled(false);
        renameCategoryButton.setToolTipText("Select a category to rename it");
        deleteCategoryButton.setToolTipText("Select a custom category to delete it");
        categoryStatus.setForeground(AppStyle.MUTED);
        JPanel categoryActions = new JPanel(new GridLayout(1, 3, 8, 0));
        categoryActions.setOpaque(false);
        categoryActions.add(addCategoryButton);
        categoryActions.add(renameCategoryButton);
        categoryActions.add(deleteCategoryButton);
        JPanel categoryFooter = new JPanel(new BorderLayout(0, 8));
        categoryFooter.setOpaque(false);
        categoryFooter.add(categoryStatus, BorderLayout.NORTH);
        categoryFooter.add(categoryActions, BorderLayout.CENTER);
        categories.add(categoryFooter, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);
        columns.add(users);
        columns.add(categories);
        columns.setPreferredSize(new Dimension(900, 520));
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

    private ModernCard managementCard(String title, JTable table, JTextField search) {
        ModernCard card = new ModernCard(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
        heading.setForeground(Theme.NAVY);
        search.setToolTipText("Search " + title.toLowerCase());
        JLabel searchHint = helperHint("Up to 50 characters");
        JPanel searchGroup = new JPanel();
        searchGroup.setLayout(new BoxLayout(searchGroup, BoxLayout.Y_AXIS));
        searchGroup.setOpaque(false);
        searchGroup.add(search);
        searchGroup.add(searchHint);
        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        titleRow.add(heading, BorderLayout.WEST);
        titleRow.add(searchGroup, BorderLayout.EAST);
        card.add(titleRow, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(UITheme.SURFACE);
        card.add(tableScroll, BorderLayout.CENTER);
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
        deleteUserButton.setToolTipText(user == admin ? "Your own account cannot be deleted."
                : user == null ? "Select an account to delete it" : "Delete the selected account");
        userStatus.setText(user == admin ? "Your own account cannot be deleted." :
                userTable.getRowCount() == 0 ? "No accounts match your search." : " ");
    }

    private void updateCategoryActions() {
        Category category = selectedCategory();
        renameCategoryButton.setEnabled(category != null);
        deleteCategoryButton.setEnabled(category != null && !category.isDefault());
        deleteCategoryButton.setToolTipText(category != null && category.isDefault()
                ? "Default categories are protected. Select a custom category to delete it."
                : category == null ? "Select a custom category to delete it" : "Delete the selected category");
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
        if (user == null || user == admin) return;
        int result = AnimatedDialog.showConfirmDialog(this, "Delete the account for " + user.getName() + "?",
                "Delete account", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) return;
        if (!admin.manageUsers(user)) {
            info("Your own account cannot be deleted.");
            return;
        }
        refresh();
        Toast.showSuccess(this, "Account deleted");
    }

    private void addCategory() {
        String name = AnimatedDialog.showValidatedInputDialog(this, "New category name:", "Add category", "",
                this::categoryNameError, 30, "Up to 30 characters");
        if (name == null) return;
        if (!admin.manageCategories(null, name)) {
            info("This category name is unavailable.");
            return;
        }
        refresh();
        Toast.showSuccess(this, "Category added");
    }

    private void renameCategory() {
        Category category = selectedCategory();
        if (category == null) return;
        String name = AnimatedDialog.showValidatedInputDialog(this, "New category name:", "Rename category",
                category.getName(), this::categoryNameError, 30, "Up to 30 characters");
        if (name == null) return;
        if (!admin.manageCategories(category, name)) {
            info("This category name is unavailable.");
            return;
        }
        refresh();
        Toast.showSuccess(this, "Category updated");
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
        if (!admin.manageCategories(category, null)) {
            info("This category could not be deleted.");
            return;
        }
        refresh();
        Toast.showSuccess(this, "Category deleted");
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

    private static JLabel helperHint(String text) {
        JLabel hint = new JLabel(text);
        hint.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        hint.setForeground(UITheme.MUTED_TEXT);
        return hint;
    }
}