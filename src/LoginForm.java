import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

public class LoginForm extends JFrame {
    static {
        Theme.configureTextAntialiasing();
        Theme.apply();
    }
    private final ModernTextField usernameField = new ModernTextField(22, "Enter your username");
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel feedback = new JLabel(" ");
    private char passwordEchoChar;

    public LoginForm() {
        super("Expense Tracker | Sign in");
        AppStyle.apply();
        InputFilters.maxLength(usernameField, 30);
        InputFilters.maxLength(passwordField, 50);
        AppStyle.styleInput(usernameField);
        AppStyle.styleInput(passwordField);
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
        form.add(inputHint("Up to 30 characters"));
        form.add(Box.createVerticalStrut(13));
        form.add(fieldLabel("Password"));
        form.add(Box.createVerticalStrut(7));

        ModernButton visibilityButton = new ModernButton("Show", Theme.ButtonKind.SECONDARY);
        visibilityButton.getAccessibleContext().setAccessibleName("Show password");
        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setOpaque(false);
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, UITheme.BUTTON_HEIGHT));
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(visibilityButton, BorderLayout.EAST);
        form.add(passwordRow);
        form.add(inputHint("Up to 50 characters"));
        form.add(Box.createVerticalStrut(14));

        ModernButton loginButton = new ModernButton("Sign In");
        ModernButton registerButton = new ModernButton("Create account", Theme.ButtonKind.SECONDARY);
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
        ModernTextField nameField = new ModernTextField(18, "Choose a username");
        InputFilters.maxLength(nameField, 30);
        ModernTextField emailField = new ModernTextField(18, "name@example.com");
        InputFilters.maxLength(emailField, 100);
        JPasswordField newPasswordField = new JPasswordField(18);
        InputFilters.maxLength(newPasswordField, 50);
        ModernComboBox<String> roleBox = new ModernComboBox<>(new String[]{"Personal account", "Financial advisor"});
        AppStyle.styleInput(newPasswordField);
        JLabel nameError = registrationError();
        JLabel emailError = registrationError();
        JLabel passwordError = registrationError();
        JLabel passwordStrength = new JLabel("Use at least 4 characters.");
        passwordStrength.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        passwordStrength.setForeground(UITheme.MUTED_TEXT);
        ModernButton visibilityButton = new ModernButton("Show", Theme.ButtonKind.SECONDARY);
        visibilityButton.getAccessibleContext().setAccessibleName("Show registration password");
        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setOpaque(false);
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, UITheme.BUTTON_HEIGHT));
        passwordRow.add(newPasswordField, BorderLayout.CENTER);
        passwordRow.add(visibilityButton, BorderLayout.EAST);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        addRegistrationField(form, "Username", nameField, nameError, "Up to 30 characters");
        addRegistrationField(form, "Email", emailField, emailError, "Up to 100 characters");
        form.add(fieldLabel("Password"));
        form.add(Box.createVerticalStrut(6));
        form.add(passwordRow);
        form.add(Box.createVerticalStrut(4));
        form.add(inputHint("Up to 50 characters"));
        form.add(Box.createVerticalStrut(2));
        form.add(passwordError);
        form.add(passwordStrength);
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("Account type"));
        form.add(Box.createVerticalStrut(6));
        form.add(roleBox);
        roleBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.setPreferredSize(new Dimension(420, 360));
        visibilityButton.addActionListener(event -> {
            boolean visible = newPasswordField.getEchoChar() != 0;
            newPasswordField.setEchoChar(visible ? (char) 0 : passwordEchoChar);
            visibilityButton.setText(visible ? "Hide" : "Show");
            visibilityButton.getAccessibleContext().setAccessibleName(visible
                    ? "Hide registration password" : "Show registration password");
        });
        newPasswordField.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                passwordError.setText(" ");
                updatePasswordStrength(newPasswordField, passwordStrength);
            }
            @Override public void insertUpdate(DocumentEvent event) { update(); }
            @Override public void removeUpdate(DocumentEvent event) { update(); }
            @Override public void changedUpdate(DocumentEvent event) { update(); }
        });
        clearRegistrationError(nameField, nameError);
        clearRegistrationError(emailField, emailError);
        updatePasswordStrength(newPasswordField, passwordStrength);
        int result = AnimatedDialog.showValidatedConfirmDialog(this, form, "Create account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, () -> {
                    String name = nameField.getText().trim();
                    String email = emailField.getText().trim();
                    String password = new String(newPasswordField.getPassword());
                    nameError.setText(name.isEmpty() ? "Enter a username." : " ");
                    emailError.setText(email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") ? " " : "Enter a valid email address.");
                    passwordError.setText(password.length() < 4 ? "Use at least 4 characters." : " ");
                    if (name.isEmpty()) nameField.requestFocusInWindow();
                    else if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) emailField.requestFocusInWindow();
                    else if (password.length() < 4) newPasswordField.requestFocusInWindow();
                    return !name.isEmpty() && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") && password.length() >= 4;
                });
        if (result != JOptionPane.OK_OPTION) return;

        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(newPasswordField.getPassword());
        User user = roleBox.getSelectedIndex() == 1
                ? new FinancialAdvisor(name, email, password, "General")
                : new User(name, email, password);
        if (user.register()) {
            Toast.showSuccess(this, "Account created. Sign in to continue.");
        } else {
            Toast.showError(this, "That username or email is already in use.");
        }
    }

    private void addRegistrationField(JPanel form, String labelText, JComponent field, JLabel error, String hint) {
        form.add(fieldLabel(labelText));
        form.add(Box.createVerticalStrut(6));
        form.add(field);
        form.add(Box.createVerticalStrut(4));
        form.add(inputHint(hint));
        form.add(Box.createVerticalStrut(2));
        form.add(error);
        form.add(Box.createVerticalStrut(12));
    }

    private JLabel inputHint(String text) {
        JLabel hint = new JLabel(text);
        hint.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        hint.setForeground(UITheme.MUTED_TEXT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        return hint;
    }

    private JLabel registrationError() {
        JLabel error = new JLabel(" ");
        error.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        error.setForeground(UITheme.SPENDING);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        return error;
    }

    private void updatePasswordStrength(JPasswordField passwordField, JLabel strength) {
        int length = passwordField.getPassword().length;
        if (length < 4) {
            strength.setText("Weak · use at least 4 characters.");
            strength.setForeground(UITheme.SPENDING);
        } else if (length < 8) {
            strength.setText("Fair · a longer password is safer.");
            strength.setForeground(UITheme.WARNING);
        } else {
            strength.setText("Good length.");
            strength.setForeground(UITheme.INCOME);
        }
    }

    private void clearRegistrationError(JTextField field, JLabel error) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void clear() { error.setText(" "); }
            @Override public void insertUpdate(DocumentEvent event) { clear(); }
            @Override public void removeUpdate(DocumentEvent event) { clear(); }
            @Override public void changedUpdate(DocumentEvent event) { clear(); }
        });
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