import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

// Use Case 7 - Authorize Financial Advisor.
// The user chooses which Financial Advisor may view their spending summaries (read-only)
// and can revoke that access at any time.
public class AdvisorAccessPanel extends JPanel {
    private final User user;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Advisor", "Specialization", "Status", "Advisor item"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel currentName = new JLabel(" ");
    private final JLabel currentDetail = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final JButton authorizeButton = new JButton("Authorize selected");
    private final JButton revokeButton = new JButton("Revoke access");

    public AdvisorAccessPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();

        JButton reloadButton = new JButton("Reload advisors");
        AppStyle.secondary(reloadButton);
        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setOpaque(false);
        heading.add(AppStyle.pageTitle("Advisor Access",
                "Choose which Financial Advisor can view your spending summaries (read-only)."), BorderLayout.CENTER);
        heading.add(reloadButton, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);

        // Current advisor card
        JPanel current = new JPanel(new BorderLayout(12, 0));
        current.setBackground(AppStyle.SURFACE);
        current.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel currentTitle = new JLabel("Current advisor");
        currentTitle.setForeground(AppStyle.MUTED);
        currentTitle.setFont(Theme.font(Font.PLAIN, 12));
        currentName.setFont(Theme.font(Font.BOLD, 16));
        currentDetail.setForeground(AppStyle.MUTED);
        currentDetail.setFont(Theme.font(Font.PLAIN, 12));
        JPanel currentText = new JPanel();
        currentText.setLayout(new BoxLayout(currentText, BoxLayout.Y_AXIS));
        currentText.setOpaque(false);
        currentTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        currentName.setAlignmentX(Component.LEFT_ALIGNMENT);
        currentDetail.setAlignmentX(Component.LEFT_ALIGNMENT);
        currentText.add(currentTitle);
        currentText.add(Box.createVerticalStrut(4));
        currentText.add(currentName);
        currentText.add(Box.createVerticalStrut(2));
        currentText.add(currentDetail);
        AppStyle.destructive(revokeButton);
        current.add(currentText, BorderLayout.CENTER);
        current.add(revokeButton, BorderLayout.EAST);

        // Available advisors card
        AppStyle.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.removeColumn(table.getColumnModel().getColumn(3));
        JPanel list = new JPanel(new BorderLayout(0, 10));
        list.setBackground(AppStyle.SURFACE);
        list.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel listTitle = new JLabel("Financial Advisors");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 16f));
        list.add(listTitle, BorderLayout.NORTH);
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        AppStyle.primary(authorizeButton);
        status.setForeground(AppStyle.MUTED);
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        footer.add(authorizeButton, BorderLayout.EAST);
        list.add(footer, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(current, BorderLayout.NORTH);
        center.add(list, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        reloadButton.addActionListener(e -> refresh());
        authorizeButton.addActionListener(e -> authorizeSelected());
        revokeButton.addActionListener(e -> revoke());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        refresh();
    }

    private void refresh() {
        FinancialAdvisor currentAdvisor = user.getAuthorizedAdvisor();
        model.setRowCount(0);
        for (User other : DataStore.users) {
            if (other instanceof FinancialAdvisor advisor) {
                model.addRow(new Object[]{advisor.getName(), advisor.getSpecialization(),
                        advisor == currentAdvisor ? "Authorized" : "Not authorized", advisor});
            }
        }
        if (currentAdvisor == null) {
            currentName.setText("No advisor has access");
            currentDetail.setText("Your records are private. Authorize an advisor below to receive recommendations.");
        } else {
            currentName.setText(currentAdvisor.getName() + "  ·  " + currentAdvisor.getSpecialization());
            currentDetail.setText("Can view your spending summaries and send recommendations (read-only).");
        }
        revokeButton.setEnabled(currentAdvisor != null);
        if (model.getRowCount() == 0) status.setText("No Financial Advisor accounts exist yet.");
        else if (status.getText().isBlank()) status.setText("Select an advisor, then click Authorize.");
        updateButtons();
    }

    private void updateButtons() {
        FinancialAdvisor selected = selectedAdvisor();
        authorizeButton.setEnabled(selected != null && selected != user.getAuthorizedAdvisor());
    }

    private FinancialAdvisor selectedAdvisor() {
        int row = table.getSelectedRow();
        return row < 0 ? null : (FinancialAdvisor) model.getValueAt(table.convertRowIndexToModel(row), 3);
    }

    private void authorizeSelected() {
        FinancialAdvisor advisor = selectedAdvisor();
        if (advisor == null) return;
        user.authorizeAdvisor(advisor);
        if (user.getAuthorizedAdvisor() == advisor) {
            status.setForeground(AppStyle.GREEN);
            status.setText(advisor.getName() + " can now view your spending summaries.");
        } else {
            status.setForeground(AppStyle.RED);
            status.setText("Could not save the authorization. Please try again.");
        }
        refresh();
    }

    private void revoke() {
        FinancialAdvisor advisor = user.getAuthorizedAdvisor();
        if (advisor == null) return;
        user.revokeAdvisor();
        if (user.getAuthorizedAdvisor() == null) {
            status.setForeground(AppStyle.MUTED);
            status.setText(advisor.getName() + " no longer has access to your records.");
        } else {
            status.setForeground(AppStyle.RED);
            status.setText("Could not remove the authorization. Please try again.");
        }
        refresh();
    }
}
