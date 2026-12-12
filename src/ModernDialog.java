import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

public final class ModernDialog {
    private ModernDialog() { }

    public static void showMessageDialog(Component parent, Object message, String title, int messageType) {
        showDialog(parent, title, message, JOptionPane.DEFAULT_OPTION, messageType, null, null);
    }

    public static int showConfirmDialog(Component parent, Object message, String title,
                                        int optionType, int messageType) {
        return showDialog(parent, title, message, optionType, messageType, null, null);
    }

    public static int showValidatedConfirmDialog(Component parent, Object message, String title,
                                                 int optionType, int messageType, BooleanSupplier validator) {
        return showDialog(parent, title, message, optionType, messageType, validator, null);
    }

    public static String showInputDialog(Component parent, Object message, String title, int messageType) {
        return showInputDialog(parent, message, null, title, messageType);
    }

    public static String showInputDialog(Component parent, Object message, Object initialValue) {
        return showInputDialog(parent, message, initialValue, "Input", JOptionPane.QUESTION_MESSAGE);
    }

    public static String showValidatedInputDialog(Component parent, String prompt, String title,
                                                  String initialValue, Function<String, String> validator) {
        return showValidatedInputDialog(parent, prompt, title, initialValue, validator, 0, null);
    }

    public static String showValidatedInputDialog(Component parent, String prompt, String title,
                                                  String initialValue, Function<String, String> validator,
                                                  int maxLength, String helperText) {
        JTextField input = new ModernTextField(24);
        if (maxLength > 0) InputFilters.maxLength(input, maxLength);
        input.setText(initialValue == null ? "" : initialValue);
        JLabel error = errorLabel();
        JPanel content = inputContent(prompt, input, error, helperText);
        BooleanSupplier check = () -> {
            String validationError = validator == null ? null : validator.apply(input.getText().trim());
            error.setText(validationError == null || validationError.isBlank() ? " " : validationError);
            if (validationError != null && !validationError.isBlank()) input.requestFocusInWindow();
            return validationError == null || validationError.isBlank();
        };
        int result = showDialog(parent, title, content, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, check, input);
        return result == JOptionPane.OK_OPTION ? input.getText().trim() : null;
    }

    private static String showInputDialog(Component parent, Object message, Object initialValue,
                                          String title, int messageType) {
        JTextField input = new ModernTextField(24);
        input.setText(initialValue == null ? "" : initialValue.toString());
        JPanel content = inputContent(message == null ? "" : message.toString(), input, null);
        int result = showDialog(parent, title, content, JOptionPane.OK_CANCEL_OPTION, messageType, null, input);
        return result == JOptionPane.OK_OPTION ? input.getText() : null;
    }

    private static JPanel inputContent(String prompt, JTextField input, JLabel error) {
        return inputContent(prompt, input, error, null);
    }

    private static JPanel inputContent(String prompt, JTextField input, JLabel error, String helperText) {
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        JLabel label = new JLabel(prompt == null ? "" : prompt);
        label.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        label.setForeground(Theme.NAVY);
        content.add(label, BorderLayout.NORTH);
        JPanel fields = new JPanel(new BorderLayout(0, 5));
        fields.setOpaque(false);
        fields.add(input, BorderLayout.CENTER);
        if ((helperText != null && !helperText.isBlank()) || error != null) {
            JPanel notes = new JPanel();
            notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
            notes.setOpaque(false);
            if (helperText != null && !helperText.isBlank()) {
                JLabel hint = new JLabel(helperText);
                hint.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
                hint.setForeground(UITheme.MUTED_TEXT);
                notes.add(hint);
            }
            if (error != null) notes.add(error);
            fields.add(notes, BorderLayout.SOUTH);
        }
        content.add(fields, BorderLayout.CENTER);
        return content;
    }

    private static JLabel errorLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
        label.setForeground(UITheme.SPENDING);
        return label;
    }

    private static int showDialog(Component parent, String title, Object message, int optionType, int messageType,
                                  BooleanSupplier validator, JTextComponent input) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title == null ? "" : title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.setBackground(UITheme.CANVAS);

        FadingPanel outer = new FadingPanel();
        outer.setLayout(new BorderLayout());
        outer.setOpaque(false);
        outer.setBorder(new EmptyBorder(7, 7, 7, 7));
        outer.setAlpha(0f);
        ModernCard card = new ModernCard(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(20, 22, 18, 22));
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title == null ? "" : title);
        titleLabel.setFont(Theme.font(Font.BOLD, UITheme.SECTION_TITLE_SIZE));
        titleLabel.setForeground(messageType == JOptionPane.ERROR_MESSAGE ? UITheme.SPENDING
                : messageType == JOptionPane.WARNING_MESSAGE ? UITheme.WARNING : Theme.NAVY);
        heading.add(titleLabel, BorderLayout.CENTER);
        ModernButton closeButton = ModernButton.iconOnly("Close dialog", new CloseIcon(), null);
        closeButton.setPreferredSize(new Dimension(32, 32));
        closeButton.setMinimumSize(new Dimension(32, 32));
        closeButton.setMaximumSize(new Dimension(32, 32));
        heading.add(closeButton, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);

        JComponent content = message instanceof JComponent component ? component : messageComponent(message);
        styleContent(content);
        JPanel contentHolder = new JPanel(new BorderLayout());
        contentHolder.setOpaque(false);
        contentHolder.add(content, BorderLayout.CENTER);
        card.add(contentHolder, BorderLayout.CENTER);

        List<Option> options = options(optionType, title);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        int[] selectedValue = {JOptionPane.CLOSED_OPTION};
        boolean[] closing = {false};
        Animator[] animation = {null};
        DimLayer dimLayer = owner == null ? null : installDimLayer(owner);
        Rectangle[] targetBounds = new Rectangle[1];
        double[] dimOpacity = {0};
        double[] dialogOpacity = {0};

        Runnable beginClose = () -> {
            if (closing[0]) return;
            closing[0] = true;
            if (animation[0] != null) animation[0].cancel();
            Rectangle from = dialog.getBounds();
            Rectangle to = targetBounds[0] == null ? from : scaled(targetBounds[0], 0.96);
            double startDim = dimOpacity[0];
            double startOpacity = dialogOpacity[0];
            animation[0] = Animator.animate(300, progress -> {
                dialog.setBounds(interpolate(from, to, progress));
                dimOpacity[0] = startDim * (1 - progress);
                dialogOpacity[0] = startOpacity * (1 - progress);
                outer.setAlpha((float) dialogOpacity[0]);
                if (dimLayer != null) dimLayer.setAlpha((float) dimOpacity[0]);
            }, () -> {
                if (dimLayer != null) dimLayer.setAlpha(0f);
                outer.setAlpha(0f);
                dialog.dispose();
            });
        };

        JButton defaultButton = null;
        for (Option option : options) {
            Theme.ButtonKind buttonKind = option.danger ? Theme.ButtonKind.DESTRUCTIVE
                    : option.primary ? Theme.ButtonKind.PRIMARY : Theme.ButtonKind.SECONDARY;
            ModernButton button = new ModernButton(option.label, buttonKind);
            button.addActionListener(event -> {
                if (option.primary && validator != null && !validator.getAsBoolean()) {
                    focusInput(input, content);
                    return;
                }
                selectedValue[0] = option.value;
                beginClose.run();
            });
            buttons.add(button);
            if (option.primary) defaultButton = button;
        }
        card.add(buttons, BorderLayout.SOUTH);
        outer.add(card, BorderLayout.CENTER);
        dialog.setContentPane(outer);
        dialog.getRootPane().setDefaultButton(defaultButton);
        closeButton.addActionListener(event -> {
            selectedValue[0] = JOptionPane.CLOSED_OPTION;
            beginClose.run();
        });
        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "modernDialog.close");
        dialog.getRootPane().getActionMap().put("modernDialog.close", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                selectedValue[0] = JOptionPane.CLOSED_OPTION;
                beginClose.run();
            }
        });
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                targetBounds[0] = dialog.getBounds();
                Rectangle start = scaled(targetBounds[0], 0.96);
                dialog.setBounds(start);
                if (input != null) SwingUtilities.invokeLater(input::requestFocusInWindow);
                animation[0] = Animator.animate(150, progress -> {
                    dialog.setBounds(interpolate(start, targetBounds[0], progress));
                    dialogOpacity[0] = progress;
                    outer.setAlpha((float) progress);
                    dimOpacity[0] = progress * 0.36;
                    if (dimLayer != null) dimLayer.setAlpha((float) dimOpacity[0]);
                }, () -> {
                    dialog.setBounds(targetBounds[0]);
                    dialogOpacity[0] = 1;
                    outer.setAlpha(1f);
                    dimOpacity[0] = 0.36;
                    if (dimLayer != null) dimLayer.setAlpha(0.36f);
                });
            }

            @Override
            public void windowClosing(WindowEvent event) {
                selectedValue[0] = JOptionPane.CLOSED_OPTION;
                beginClose.run();
            }
        });
        dialog.pack();
        Dimension preferred = dialog.getSize();
        dialog.setSize(Math.max(400, preferred.width), Math.max(170, preferred.height));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        if (dimLayer != null) dimLayer.restore();
        return selectedValue[0];
    }

    private static JComponent messageComponent(Object message) {
        JTextArea text = new JTextArea(message == null ? "" : message.toString());
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setOpaque(false);
        text.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
        text.setForeground(Theme.NAVY);
        text.setColumns(40);
        text.setRows(Math.max(2, Math.min(6, (text.getText().length() / 48) + 1)));
        return text;
    }

    private static void styleContent(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextComponent text) {
                if (text.isEditable()) {
                    AppStyle.styleInput(text);
                    if (text instanceof JTextArea area) {
                        area.setLineWrap(true);
                        area.setWrapStyleWord(true);
                    }
                } else {
                    text.setBorder(BorderFactory.createEmptyBorder());
                    text.setOpaque(false);
                }
            } else if (component instanceof JComboBox<?> combo) {
                AppStyle.styleInput(combo);
            } else if (component instanceof Container child) {
                styleContent(child);
            }
        }
    }

    private static List<Option> options(int optionType, String title) {
        boolean destructive = title != null && (title.toLowerCase(Locale.ROOT).contains("delete")
                || title.toLowerCase(Locale.ROOT).contains("remove")
                || title.toLowerCase(Locale.ROOT).contains("revoke"));
        return switch (optionType) {
            case JOptionPane.YES_NO_OPTION -> List.of(new Option("No", JOptionPane.NO_OPTION, false, false),
                    new Option("Yes", JOptionPane.YES_OPTION, true, destructive));
            case JOptionPane.YES_NO_CANCEL_OPTION -> List.of(new Option("Cancel", JOptionPane.CANCEL_OPTION, false, false),
                    new Option("No", JOptionPane.NO_OPTION, false, false),
                    new Option("Yes", JOptionPane.YES_OPTION, true, destructive));
            case JOptionPane.OK_CANCEL_OPTION -> List.of(new Option("Cancel", JOptionPane.CANCEL_OPTION, false, false),
                    new Option("OK", JOptionPane.OK_OPTION, true, false));
            default -> List.of(new Option("OK", JOptionPane.OK_OPTION, true, false));
        };
    }

    private static void focusInput(JTextComponent input, Container content) {
        if (input != null) {
            input.requestFocusInWindow();
            return;
        }
        for (Component component : content.getComponents()) {
            if (component instanceof JTextComponent text) {
                text.requestFocusInWindow();
                return;
            }
            if (component instanceof Container child) focusInput(null, child);
        }
    }

    private static DimLayer installDimLayer(Window owner) {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return null;
        DimLayer layer = new DimLayer(root, root.getGlassPane(), root.getGlassPane().isVisible());
        root.setGlassPane(layer);
        layer.setVisible(true);
        return layer;
    }

    private static Rectangle scaled(Rectangle bounds, double scale) {
        int width = (int) Math.round(bounds.width * scale);
        int height = (int) Math.round(bounds.height * scale);
        return new Rectangle(bounds.x + (bounds.width - width) / 2,
                bounds.y + (bounds.height - height) / 2, width, height);
    }

    private static Rectangle interpolate(Rectangle from, Rectangle to, double progress) {
        return new Rectangle((int) Math.round(from.x + (to.x - from.x) * progress),
                (int) Math.round(from.y + (to.y - from.y) * progress),
                (int) Math.round(from.width + (to.width - from.width) * progress),
                (int) Math.round(from.height + (to.height - from.height) * progress));
    }

    private static final class Option {
        private final String label;
        private final int value;
        private final boolean primary;
        private final boolean danger;
        private Option(String label, int value, boolean primary, boolean danger) {
            this.label = label;
            this.value = value;
            this.primary = primary;
            this.danger = danger;
        }
    }

    private static final class DimLayer extends JComponent {
        private final JRootPane root;
        private final Component previous;
        private final boolean wasVisible;
        private float alpha;

        private DimLayer(JRootPane root, Component previous, boolean wasVisible) {
            this.root = root;
            this.previous = previous;
            this.wasVisible = wasVisible;
            setOpaque(false);
        }

        private void setAlpha(float alpha) {
            this.alpha = Math.max(0, Math.min(0.36f, alpha));
            repaint();
        }

        private void restore() {
            root.setGlassPane(previous);
            previous.setVisible(wasVisible);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setColor(new Color(15, 23, 42, Math.round(255 * alpha)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }

    private static final class FadingPanel extends JPanel {
        private float alpha = 1f;

        private void setAlpha(float alpha) {
            this.alpha = Math.max(0, Math.min(1, alpha));
            repaint();
        }

        @Override
        public void paint(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            super.paint(g);
            g.dispose();
        }
    }

    private static final class CloseIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setColor(UITheme.MUTED_TEXT);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x + 3, y + 3, x + 11, y + 11);
            g.drawLine(x + 11, y + 3, x + 3, y + 11);
            g.dispose();
        }
    }
}