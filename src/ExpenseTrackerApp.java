import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExpenseTrackerApp extends JFrame {
    static {
        Theme.configureTextAntialiasing();
        Theme.apply();
    }
    private final AnimatedPageHost pages = new AnimatedPageHost();
    private final JLabel pageTitle = new JLabel();
    private final List<DashboardPanel> dashboards = new ArrayList<>();
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final Map<String, JPanel> pagePanels = new LinkedHashMap<>();
    private int pageCount;
    private int seenRecommendationCount;

    public ExpenseTrackerApp(User user) {
        super("Expense Tracker");
        AppStyle.apply();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(AppStyle.BACKGROUND);
        boolean personalWorkspace = !(user instanceof Administrator) && !(user instanceof FinancialAdvisor);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppStyle.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0,
                        AppStyle.BORDER), BorderFactory.createEmptyBorder(12, 22, 12, 22)));
        UITheme.BrandMark brandMark = new UITheme.BrandMark(UITheme.TEAL, 32);
        JLabel brand = new JLabel("Expense Tracker");
        brand.setFont(Theme.font(Font.BOLD, 16));
        brand.setForeground(UITheme.PRIMARY_TEXT);
        pageTitle.setFont(Theme.font(Font.BOLD, 15));
        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        headerLeft.setOpaque(false);
        headerLeft.add(brandMark);
        headerLeft.add(brand);
        headerLeft.add(pageTitle);
        JButton logoutBtn = new JButton("Logout");
        AppStyle.secondary(logoutBtn);
        logoutBtn.addActionListener(e -> logout(user));
        JLabel account = new JLabel("Signed in: " + user.getName() + "  ·  " + user.getRole());
        account.setForeground(UITheme.BODY_TEXT);
        account.setFont(Theme.font(Font.PLAIN, 13));
        JPanel accountActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        accountActions.setOpaque(false);
        accountActions.add(new UITheme.AvatarBadge(user.getName(), 34));
        if (!personalWorkspace) accountActions.add(account);
        if (!personalWorkspace) accountActions.add(logoutBtn);
        header.add(headerLeft, BorderLayout.WEST);
        header.add(accountActions, BorderLayout.EAST);

        JPanel navigation = personalWorkspace ? createNavigation(user) : null;

        if (user instanceof Administrator admin) {
            addPage(navigation, "Workspace", "admin", new AdminPanel(admin));
        } else if (user instanceof FinancialAdvisor advisor) {
            addPage(navigation, "Advisor workspace", "advisor", new AdvisorPanel(advisor));
        } else {
            DashboardPanel dashboard = new DashboardPanel(user);
            TransactionPanel transactions = new TransactionPanel(user);
            BudgetReportPanel budgets = new BudgetReportPanel(user);
            dashboards.add(dashboard);
            addPage(navigation, "Overview", "overview", dashboard);
            addPage(navigation, "Transactions", "transactions", transactions);
            addPage(navigation, "Budgets & Reports", "budget", budgets);
            addPage(navigation, "Recommendations", "recommendations", new RecommendationPanel(user));
            dashboard.setQuickActions(
                    () -> {
                        showPage("transactions", "Transactions");
                        transactions.openAddDialog("Expense");
                    },
                    () -> {
                        showPage("transactions", "Transactions");
                        transactions.openAddDialog("Income");
                    },
                    () -> {
                        showPage("budget", "Budgets & Reports");
                        budgets.focusBudgetLimit(dashboard.getSelectedMonth());
                    });
            dashboard.setViewAllTransactionsAction(() -> showPage("transactions", "Transactions"));
        }

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(AppStyle.BACKGROUND);
        if (navigation != null) body.add(navigation, BorderLayout.WEST);
        JPanel centeredPages = new JPanel(new GridBagLayout());
        centeredPages.setOpaque(false);
        pages.setMaximumSize(new Dimension(1200, Integer.MAX_VALUE));
        GridBagConstraints pageConstraints = new GridBagConstraints();
        pageConstraints.fill = GridBagConstraints.BOTH;
        pageConstraints.weightx = 1;
        pageConstraints.weighty = 1;
        centeredPages.add(pages, pageConstraints);
        body.add(centeredPages, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        setFocusCycleRoot(true);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1200, 780);
        setLocationRelativeTo(null);
    }

    private JPanel createNavigation(User user) {
        JPanel navigation = new JPanel();
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBackground(Theme.NAVIGATION_BACKGROUND);
        navigation.setBorder(BorderFactory.createEmptyBorder(20, 12, 16, 12));
        navigation.setPreferredSize(new Dimension(224, 0));
        JLabel sectionLabel = new JLabel("YOUR WORKSPACE");
        sectionLabel.setForeground(UITheme.MUTED_TEXT);
        sectionLabel.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
        sectionLabel.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 0));
        sectionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.add(sectionLabel);
        navigation.add(Box.createVerticalStrut(4));
        navigation.add(Box.createVerticalGlue());

        ModernCard profileCard = new ModernCard(new BorderLayout(0, 10));
        profileCard.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        JPanel identity = new JPanel(new BorderLayout(9, 0));
        identity.setOpaque(false);
        identity.add(new UITheme.AvatarBadge(user.getName(), 34), BorderLayout.WEST);
        JPanel nameAndRole = new JPanel();
        nameAndRole.setLayout(new BoxLayout(nameAndRole, BoxLayout.Y_AXIS));
        nameAndRole.setOpaque(false);
        JLabel name = new JLabel(user.getName());
        name.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
        name.setForeground(Theme.NAVY);
        JLabel role = new JLabel(user.getRole());
        role.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        role.setForeground(UITheme.MUTED_TEXT);
        nameAndRole.add(name);
        nameAndRole.add(Box.createVerticalStrut(2));
        nameAndRole.add(role);
        identity.add(nameAndRole, BorderLayout.CENTER);
        profileCard.add(identity, BorderLayout.NORTH);
        ModernButton logout = new ModernButton("Log out", Theme.ButtonKind.SECONDARY);
        logout.addActionListener(event -> logout(user));
        profileCard.add(logout, BorderLayout.SOUTH);
        profileCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.add(profileCard);
        return navigation;
    }

    private void addPage(JPanel navigation, String title, String key, JPanel panel) {
        if (navigation != null) {
            JButton button = "recommendations".equals(key)
                    ? new RecommendationNavigationButton(title)
                    : new JButton(title, new NavigationIcon(key));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setIconTextGap(11);
            AppStyle.navigation(button, false);
            if (button instanceof RecommendationNavigationButton) {
                button.setFont(Theme.font(Font.BOLD, 13));
            }
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            button.addActionListener(e -> showPage(key, title));
            navigationButtons.put(key, button);
            int footerIndex = Math.max(0, navigation.getComponentCount() - 2);
            navigation.add(button, footerIndex);
            navigation.add(Box.createVerticalStrut(6), footerIndex + 1);
        }
        pages.addPage(key, panel);
        pagePanels.put(key, panel);
        if (panel instanceof RecommendationPanel recommendations) {
            updateRecommendationBadge(recommendations.getRecommendationCount());
        }
        if (pageCount++ == 0) showPage(key, title);
    }

    private void showPage(String key, String title) {
        pages.showPage(key);
        pageTitle.setText(title);
        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            JButton button = entry.getValue();
            boolean selected = entry.getKey().equals(key);
            AppStyle.navigationSelected(button, selected);
        }
        JPanel activePage = pagePanels.get(key);
        if (activePage instanceof BudgetReportPanel budgetReport) budgetReport.refreshOnOpen();
        else if (activePage instanceof RecommendationPanel recommendations) {
            recommendations.refreshOnOpen();
            seenRecommendationCount = recommendations.getRecommendationCount();
            updateRecommendationBadge(recommendations.getRecommendationCount());
        }
        for (DashboardPanel dashboard : dashboards) dashboard.refresh();
    }

    private void updateRecommendationBadge(int totalCount) {
        JButton button = navigationButtons.get("recommendations");
        if (button instanceof RecommendationNavigationButton recommendationButton) {
            recommendationButton.setUnreadCount(Math.max(0, totalCount - seenRecommendationCount));
        }
    }

    private void logout(User user) {
        user.logout();
        dispose();
        new LoginForm().setVisible(true);
    }

    private static final class NavigationIcon implements Icon {
        private final String key;

        private NavigationIcon(String key) { this.key = key; }
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.applyRenderingHints(g);
            g.setColor(component.isEnabled() ? component.getForeground() : UITheme.MUTED_TEXT);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (key) {
                case "overview" -> {
                    g.drawRoundRect(x + 2, y + 2, 14, 14, 3, 3);
                    g.drawLine(x + 5, y + 13, x + 5, y + 10);
                    g.drawLine(x + 9, y + 13, x + 9, y + 7);
                    g.drawLine(x + 13, y + 13, x + 13, y + 5);
                }
                case "transactions" -> {
                    g.drawRoundRect(x + 3, y + 2, 12, 14, 3, 3);
                    g.drawLine(x + 6, y + 6, x + 12, y + 6);
                    g.drawLine(x + 6, y + 9, x + 12, y + 9);
                    g.drawLine(x + 6, y + 12, x + 12, y + 12);
                }
                case "budget" -> {
                    g.drawRoundRect(x + 2, y + 3, 14, 12, 3, 3);
                    g.drawLine(x + 2, y + 7, x + 16, y + 7);
                    g.drawOval(x + 10, y + 9, 3, 3);
                }
                default -> {
                    g.drawRoundRect(x + 2, y + 3, 14, 10, 4, 4);
                    g.drawLine(x + 6, y + 13, x + 4, y + 16);
                    g.drawLine(x + 4, y + 16, x + 9, y + 13);
                    g.fillOval(x + 6, y + 7, 1, 1);
                    g.fillOval(x + 9, y + 7, 1, 1);
                    g.fillOval(x + 12, y + 7, 1, 1);
                }
            }
            g.dispose();
        }
    }

    public static void main(String[] args) {
        Theme.configureTextAntialiasing();
        Theme.apply();
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }

    private static final class RecommendationNavigationButton extends JButton {
        private int unreadCount;

        private RecommendationNavigationButton(String title) {
            super(title, new NavigationIcon("recommendations"));
            setFont(Theme.font(Font.BOLD, 13));
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(11);
        }

        private void setUnreadCount(int unreadCount) {
            this.unreadCount = Math.max(0, unreadCount);
            String accessibleName = getText();
            if (this.unreadCount > 0) {
                accessibleName += ", " + this.unreadCount + " unread recommendation"
                        + (this.unreadCount == 1 ? "" : "s");
                setToolTipText(this.unreadCount + " unread recommendation"
                        + (this.unreadCount == 1 ? "" : "s")
                        + "; opening this page marks them as read until the application restarts.");
            } else {
                setToolTipText(getText());
            }
            getAccessibleContext().setAccessibleName(accessibleName);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (unreadCount <= 0) return;
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            String text = unreadCount > 99 ? "99+" : String.valueOf(unreadCount);
            g.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
            FontMetrics metrics = g.getFontMetrics();
            int width = Math.max(22, metrics.stringWidth(text) + 10);
            int height = 18;
            int x = getWidth() - width - 10;
            int y = (getHeight() - height) / 2;
            g.setColor(UITheme.MINT);
            g.fillRoundRect(x, y, width, height, height, height);
            g.setColor(UITheme.TEAL);
            g.drawString(text, x + (width - metrics.stringWidth(text)) / 2,
                    y + (height - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }
}