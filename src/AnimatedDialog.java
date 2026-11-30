import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

public final class AnimatedDialog {
    private AnimatedDialog() { }

    public static void showMessageDialog(Component parent, Object message, String title, int messageType) {
        AnimatedOptionPane pane = new AnimatedOptionPane(message, messageType, JOptionPane.DEFAULT_OPTION);
        showPane(parent, title, pane, null);
    }

    public static int showConfirmDialog(Component parent, Object message, String title,
                                        int optionType, int messageType) {
        AnimatedOptionPane pane = new AnimatedOptionPane(message, messageType, optionType);
        Object value = showPane(parent, title, pane, null);
        return value instanceof Integer result ? result : JOptionPane.CLOSED_OPTION;
    }

    public static int showValidatedConfirmDialog(Component parent, Object message, String title,
                                                 int optionType, int messageType, BooleanSupplier validator) {
        AnimatedOptionPane pane = new AnimatedOptionPane(message, messageType, optionType);
        Object value = showPane(parent, title, pane, validator);
        return value instanceof Integer result ? result : JOptionPane.CLOSED_OPTION;
    }

    public static String showInputDialog(Component parent, Object message, String title, int messageType) {
        return showInputDialog(parent, message, null, title, messageType);
    }

    public static String showInputDialog(Component parent, Object message, Object initialValue) {
        return showInputDialog(parent, message, initialValue, "Input", JOptionPane.QUESTION_MESSAGE);
    }

    public static String showValidatedInputDialog(Component parent, String prompt, String title,
                                                  String initialValue, Function<String, String> validator) {
        JLabel promptLabel = new JLabel(prompt);
        JLabel errorLabel = new JLabel(" ");
        errorLabel.setForeground(Theme.RED);
        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        JPanel message = new JPanel(new BorderLayout(0, 5));
        message.setOpaque(false);
        message.add(promptLabel, BorderLayout.NORTH);
        message.add(errorLabel, BorderLayout.SOUTH);
        AnimatedOptionPane pane = new AnimatedOptionPane(message, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.OK_CANCEL_OPTION);
        pane.setWantsInput(true);
        pane.setInitialSelectionValue(initialValue);
        BooleanSupplier validation = () -> {
            Object value = pane.getInputValue();
            String error = validator.apply(value == JOptionPane.UNINITIALIZED_VALUE || value == null
                    ? "" : value.toString());
            errorLabel.setText(error == null || error.isBlank() ? " " : error);
            if (error != null && !error.isBlank()) requestInputFocus(pane);
            return error == null || error.isBlank();
        };
        Object result = showPane(parent, title, pane, validation);
        if (result instanceof Integer option && option == JOptionPane.OK_OPTION) {
            Object value = pane.getInputValue();
            return value == JOptionPane.UNINITIALIZED_VALUE || value == null ? null : value.toString();
        }
        return null;
    }

    private static String showInputDialog(Component parent, Object message, Object initialValue,
                                          String title, int messageType) {
        AnimatedOptionPane pane = new AnimatedOptionPane(message, messageType, JOptionPane.OK_CANCEL_OPTION);
        pane.setWantsInput(true);
        pane.setInitialSelectionValue(initialValue);
        Object value = showPane(parent, title, pane, null);
        if (value instanceof Integer result && result == JOptionPane.OK_OPTION) {
            Object input = pane.getInputValue();
            return input == JOptionPane.UNINITIALIZED_VALUE || input == null ? null : input.toString();
        }
        return null;
    }

    private static Object showPane(Component parent, String title, AnimatedOptionPane pane, BooleanSupplier validator) {
        Object[] selectedValue = {JOptionPane.UNINITIALIZED_VALUE};
        boolean[] closing = {false};
        Animator[] animation = {null};
        float[] currentOpacity = {0f};
        JDialog dialog = pane.createDialog(parent, title);
        styleDialog(pane, title);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        Rectangle finalBounds = dialog.getBounds();
        dialog.setBounds(scaled(finalBounds, 0.96));
        setOpacity(dialog, 0f);

        Runnable beginClose = () -> {
            if (closing[0]) return;
            closing[0] = true;
            if (animation[0] != null) animation[0].cancel();
            Rectangle startBounds = dialog.getBounds();
            Rectangle endBounds = scaled(finalBounds, 0.96);
            float startOpacity = currentOpacity[0];
            animation[0] = Animator.animate(300, progress -> {
                dialog.setBounds(interpolate(startBounds, endBounds, progress));
                currentOpacity[0] = startOpacity * (float) (1.0 - progress);
                setOpacity(dialog, currentOpacity[0]);
            }, () -> {
                currentOpacity[0] = 0f;
                dialog.dispose();
            });
        };

        pane.setSelectionHandler(value -> {
            if (value instanceof Integer result && result == JOptionPane.OK_OPTION &&
                    validator != null && !validator.getAsBoolean()) return;
            selectedValue[0] = value;
            beginClose.run();
        });
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                if (closing[0]) return;
                animation[0] = Animator.animate(180, progress -> {
                    dialog.setBounds(interpolate(scaled(finalBounds, 0.96), finalBounds, progress));
                    currentOpacity[0] = (float) progress;
                    setOpacity(dialog, currentOpacity[0]);
                }, () -> {
                    currentOpacity[0] = 1f;
                    setOpacity(dialog, currentOpacity[0]);
                });
            }

            @Override
            public void windowClosing(WindowEvent event) {
                selectedValue[0] = JOptionPane.CLOSED_OPTION;
                beginClose.run();
            }
        });
        dialog.setVisible(true);
        return selectedValue[0];
    }

    private static void styleDialog(Container container, String title) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field) {
                AppStyle.styleInput(field);
            } else if (component instanceof JButton button) {
                String label = button.getText() == null ? "" : button.getText().toLowerCase(Locale.ROOT);
                String normalizedTitle = title == null ? "" : title.toLowerCase(Locale.ROOT);
                if (label.contains("delete") || label.contains("revoke") ||
                        (normalizedTitle.contains("delete") && label.equals("yes"))) {
                    AppStyle.destructive(button);
                } else if (label.contains("cancel") || label.equals("no")) {
                    AppStyle.secondary(button);
                } else {
                    AppStyle.primary(button);
                }
            } else if (component instanceof Container child) {
                styleDialog(child, title);
            }
        }
    }

    private static void requestInputFocus(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field) {
                field.requestFocusInWindow();
                return;
            }
            if (component instanceof Container child) requestInputFocus(child);
        }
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

    private static void setOpacity(Window window, float opacity) {
        try {
            window.setOpacity(Math.max(0f, Math.min(1f, opacity)));
        } catch (IllegalComponentStateException | UnsupportedOperationException ignored) {
        }
    }

    private static final class AnimatedOptionPane extends JOptionPane {
        private java.util.function.Consumer<Object> selectionHandler;

        private AnimatedOptionPane(Object message, int messageType, int optionType) {
            super(message, messageType, optionType);
        }

        private void setSelectionHandler(java.util.function.Consumer<Object> selectionHandler) {
            this.selectionHandler = selectionHandler;
        }

        @Override
        public void setValue(Object value) {
            if (value != UNINITIALIZED_VALUE && selectionHandler != null) {
                selectionHandler.accept(value);
            } else {
                super.setValue(value);
            }
        }
    }
}