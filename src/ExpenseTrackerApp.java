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

    public ExpenseTrackerApp(User user) {
        super("Expense Tracker");
        AppStyle.apply();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(AppStyle.BACKGROUND);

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
        logoutBtn.addActionListener(e -> {
            user.logout();
            dispose();
            new LoginForm().setVisible(true);
        });
        JLabel account = new JLabel("Signed in: " + user.getName() + "  ·  " + user.getRole());
        account.setForeground(UITheme.BODY_TEXT);
        account.setFont(Theme.font(Font.PLAIN, 13));
        JPanel accountActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        accountActions.setOpaque(false);
        accountActions.add(new UITheme.AvatarBadge(user.getName(), 34));
        accountActions.add(account);
        accountActions.add(logoutBtn);
        header.add(headerLeft, BorderLayout.WEST);
        header.add(accountActions, BorderLayout.EAST);

        JPanel navigation = new JPanel();
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBackground(Theme.NAVIGATION_BACKGROUND);
        navigation.setBorder(BorderFactory.createEmptyBorder(20, 12, 16, 12));
        navigation.setPreferredSize(new Dimension(205, 0));

        if (user instanceof Administrator admin) {
            addPage(navigation, "Workspace", "admin", new AdminPanel(admin));
        } else if (user instanceof FinancialAdvisor advisor) {
            addPage(navigation, "Advisor workspace", "advisor", new AdvisorPanel(advisor));
        } else {
            DashboardPanel dashboard = new DashboardPanel(user);
            dashboards.add(dashboard);
            addPage(navigation, "Overview", "overview", dashboard);
            addPage(navigation, "Transactions", "transactions", new TransactionPanel(user));
            addPage(navigation, "Budgets & Reports", "budget", new BudgetReportPanel(user));
            addPage(navigation, "Advisor Access", "access", new AdvisorAccessPanel(user));
            addPage(navigation, "Recommendations", "recommendations", new RecommendationPanel(user));
        }

        JPanel body = new JPanel(new BorderLayout());
        body.add(navigation, BorderLayout.WEST);
        body.add(pages, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1200, 780);
        setLocationRelativeTo(null);
    }

    private void addPage(JPanel navigation, String title, String key, JPanel panel) {
        JButton button = new JButton(title);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        AppStyle.navigation(button, false);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.addActionListener(e -> showPage(key, title));
        navigationButtons.put(key, button);
        navigation.add(button);
        navigation.add(Box.createVerticalStrut(6));
        pages.addPage(key, panel);
        if (navigationButtons.size() == 1) showPage(key, title);
    }

    private void showPage(String key, String title) {
        pages.showPage(key);
        pageTitle.setText(title);
        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            JButton button = entry.getValue();
            boolean selected = entry.getKey().equals(key);
            AppStyle.navigationSelected(button, selected);
        }
        for (DashboardPanel dashboard : dashboards) dashboard.refresh();
    }

    public static void main(String[] args) {
        Theme.configureTextAntialiasing();
        Theme.apply();
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}