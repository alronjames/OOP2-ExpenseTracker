import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

public class LoginForm extends JFrame {
    static {
        Theme.configureTextAntialiasing();
        Theme.apply();
    }
    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel feedback = new JLabel(" ");
    private char passwordEchoChar;

    public LoginForm() {
        super("Expense Tracker | Sign in");
        AppStyle.apply();
        UITheme.styleInput(usernameField);
        UITheme.styleInput(passwordField);
        passwordEchoChar = passwordField.getEchoChar();
        if (passwordEchoChar == 0) passwordEchoChar = '\u2022';
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(UITheme.SURFACE);

        LoginBrandPanel brand = new LoginBrandPanel();
        brand.setPreferredSize(new Dimension(360, 500));
        JPanel signInPanel = new JPanel(new GridBagLayout());
        signInPanel.setBackground(UITheme.SURFACE);
        signInPanel.setBorder(BorderFactory.createEmptyBorder(36, 44, 36, 44));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        JLabel title = new JLabel("Welcome back");
        title.setFont(UITheme.font(Font.BOLD, 26));
        title.setForeground(UITheme.PRIMARY_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("Sign in to your personal finance workspace.");
        subtitle.setFont(UITheme.font(Font.PLAIN, UITheme.BODY_SIZE));
        subtitle.setForeground(UITheme.BODY_TEXT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(28));
        form.add(fieldLabel("Username"));
        form.add(Box.createVerticalStrut(7));
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, UITheme.BUTTON_HEIGHT));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(usernameField);
        form.add(Box.createVerticalStrut(17));
        form.add(fieldLabel("Password"));
        form.add(Box.createVerticalStrut(7));

        JButton visibilityButton = new JButton("Show");
        UITheme.styleSecondaryButton(visibilityButton);
        visibilityButton.getAccessibleContext().setAccessibleName("Show password");
        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setOpaque(false);
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, UITheme.BUTTON_HEIGHT));
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(visibilityButton, BorderLayout.EAST);
        form.add(passwordRow);
        form.add(Box.createVerticalStrut(18));

        JButton loginButton = new JButton("Sign In");
        AppStyle.primary(loginButton);
        JButton registerButton = new JButton("Create account");
        AppStyle.secondary(registerButton);
        JPanel actions = new JPanel(new GridLayout(1, 2, 12, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, UITheme.BUTTON_HEIGHT));
        actions.add(loginButton);
        actions.add(registerButton);
        form.add(actions);
        form.add(Box.createVerticalStrut(12));
        feedback.setFont(UITheme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        feedback.setForeground(UITheme.SPENDING);
        feedback.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(feedback);
        GridBagConstraints formConstraints = new GridBagConstraints();
        formConstraints.fill = GridBagConstraints.HORIZONTAL;
        formConstraints.weightx = 1;
        signInPanel.add(form, formConstraints);

        JPanel split = new JPanel(new BorderLayout());
        split.add(brand, BorderLayout.WEST);
        split.add(signInPanel, BorderLayout.CENTER);
        add(split, BorderLayout.CENTER);
        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> login());
        registerButton.addActionListener(e -> register());
        visibilityButton.addActionListener(e -> {
            boolean showing = passwordField.getEchoChar() != 0;
            passwordField.setEchoChar(showing ? (char) 0 : passwordEchoChar);
            visibilityButton.setText(showing ? "Hide" : "Show");
            visibilityButton.getAccessibleContext().setAccessibleName(showing ? "Hide password" : "Show password");
        });
        DocumentListener clearFeedback = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { clearFeedback(); }
            @Override public void removeUpdate(DocumentEvent event) { clearFeedback(); }
            @Override public void changedUpdate(DocumentEvent event) { clearFeedback(); }
        };
        usernameField.getDocument().addDocumentListener(clearFeedback);
        passwordField.getDocument().addDocumentListener(clearFeedback);
        setMinimumSize(new Dimension(760, 480));
        setSize(820, 520);
        setLocationRelativeTo(null);
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UITheme.font(Font.BOLD, UITheme.HELPER_SIZE));
        label.setForeground(UITheme.BODY_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void clearFeedback() {
        feedback.setText(" ");
    }

    private void showFeedback(String text) {
        feedback.setForeground(UITheme.SPENDING);
        feedback.setText(text);
    }

    private void login() {
        String name = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (name.isEmpty() || password.isEmpty()) {
            showFeedback("Please enter your username and password.");
            return;
        }
        User user = DataStore.findByName(name);
        if (user != null && user.login(password)) {
            dispose();
            new ExpenseTrackerApp(user).setVisible(true);
        } else {
            passwordField.setText("");
            showFeedback("Invalid username or password. Please try again.");
        }
    }

    private void register() {
        JTextField nameField = new JTextField(18);
        JTextField emailField = new JTextField(18);
        JPasswordField newPasswordField = new JPasswordField(18);
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"Personal account", "Financial advisor"});
        AppStyle.styleInput(nameField);
        AppStyle.styleInput(emailField);
        AppStyle.styleInput(newPasswordField);
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 9));
        form.add(new JLabel("Username")); form.add(nameField);
        form.add(new JLabel("Email")); form.add(emailField);
        form.add(new JLabel("Password (at least 4 characters)")); form.add(newPasswordField);
        form.add(new JLabel("Account type")); form.add(roleBox);
        int result = AnimatedDialog.showConfirmDialog(this, form, "Create account", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(newPasswordField.getPassword());
        if (name.isEmpty() || password.length() < 4) {
            message("Enter a username and a password of at least 4 characters.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            message("Please enter a valid email address.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        User user = roleBox.getSelectedIndex() == 1
                ? new FinancialAdvisor(name, email, password, "General")
                : new User(name, email, password);
        if (user.register()) {
            message("Your account is ready. Sign in to continue.", JOptionPane.INFORMATION_MESSAGE);
        } else {
            message("That username is already taken.", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void message(String text, int type) {
        AnimatedDialog.showMessageDialog(this, text, "Personal Expense Tracker", type);
    }

    private static final class LoginBrandPanel extends JPanel {
        private LoginBrandPanel() {
            setBackground(UITheme.TEAL);
            setLayout(new GridBagLayout());
            JPanel brand = new JPanel();
            brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
            brand.setOpaque(false);

            UITheme.BrandMark mark = new UITheme.BrandMark(Color.WHITE, 54);
            mark.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel title = new JLabel("Expense Tracker");
            title.setFont(UITheme.font(Font.BOLD, 25));
            title.setForeground(Color.WHITE);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel tagline = new JLabel("<html>Smarter daily spending,<br>clearer monthly goals.</html>");
            tagline.setFont(UITheme.font(Font.PLAIN, 15));
            tagline.setForeground(new Color(225, 247, 244));
            tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
            brand.add(mark);
            brand.add(Box.createVerticalStrut(22));
            brand.add(title);
            brand.add(Box.createVerticalStrut(12));
            brand.add(tagline);

            GridBagConstraints constraints = new GridBagConstraints();
            constraints.anchor = GridBagConstraints.WEST;
            constraints.insets = new Insets(0, 42, 0, 24);
            add(brand, constraints);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D copy = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(copy);
            copy.setColor(new Color(255, 255, 255, 22));
            copy.setStroke(new BasicStroke(1.2f));
            copy.drawOval(getWidth() - 150, -65, 220, 220);
            copy.drawOval(getWidth() - 100, -15, 120, 120);
            copy.drawLine(18, getHeight() - 70, getWidth() - 30, getHeight() - 190);
            copy.drawLine(0, getHeight() - 40, getWidth() - 80, getHeight() - 155);
            copy.dispose();
        }
    }

    public static void main(String[] args) {
        Theme.configureTextAntialiasing();
        Theme.apply();
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}