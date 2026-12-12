import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Theme {
    public static final Color BACKGROUND = UITheme.CANVAS;
    public static final Color SURFACE = UITheme.SURFACE;
    public static final Color NAVY = UITheme.PRIMARY_TEXT;
    public static final Color MUTED = UITheme.MUTED_TEXT;
    public static final Color TEAL = UITheme.TEAL;
    public static final Color GREEN = UITheme.INCOME;
    public static final Color RED = UITheme.SPENDING;
    public static final Color BORDER = UITheme.BORDER;
    public static final Color DISABLED_BACKGROUND = new Color(232, 236, 240);
    public static final Color DISABLED_TEXT = new Color(71, 85, 105);
    public static final Color NAVIGATION_BACKGROUND = UITheme.SIDEBAR;
    public static final Color INPUT_SELECTION_BACKGROUND = UITheme.MINT;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault());
    private static volatile String fontFamily;
    private static volatile boolean keyboardFocusVisible;
    private static boolean focusTrackingInstalled;

    private Theme() { }

    public static void configureTextAntialiasing() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
    }

    public static void apply() {
        configureTextAntialiasing();
        installFocusModalityTracking();
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", NAVY);
        UIManager.put("Label.font", font(Font.PLAIN, 14));
        UIManager.put("Button.font", font(Font.BOLD, 14));
        UIManager.put("Button.disabledText", DISABLED_TEXT);
        UIManager.put("TextField.font", font(Font.PLAIN, 14));
        UIManager.put("TextField.foreground", NAVY);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.caretForeground", TEAL);
        UIManager.put("TextField.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("TextField.selectionForeground", NAVY);
        UIManager.put("PasswordField.foreground", NAVY);
        UIManager.put("PasswordField.background", SURFACE);
        UIManager.put("PasswordField.caretForeground", TEAL);
        UIManager.put("PasswordField.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("PasswordField.selectionForeground", NAVY);
        UIManager.put("TextArea.font", font(Font.PLAIN, 14));
        UIManager.put("TextArea.foreground", NAVY);
        UIManager.put("TextArea.background", SURFACE);
        UIManager.put("TextArea.caretForeground", TEAL);
        UIManager.put("TextArea.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("TextArea.selectionForeground", NAVY);
        UIManager.put("TextPane.foreground", NAVY);
        UIManager.put("TextPane.background", SURFACE);
        UIManager.put("TextPane.caretForeground", TEAL);
        UIManager.put("TextPane.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("TextPane.selectionForeground", NAVY);
        UIManager.put("EditorPane.foreground", NAVY);
        UIManager.put("EditorPane.background", SURFACE);
        UIManager.put("EditorPane.caretForeground", TEAL);
        UIManager.put("EditorPane.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("EditorPane.selectionForeground", NAVY);
        UIManager.put("TextField.border", inputBorder(BORDER));
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", NAVY);
        UIManager.put("Table.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("Table.selectionForeground", NAVY);
        UIManager.put("TableHeader.background", UITheme.SIDEBAR);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", NAVY);
        UIManager.put("ComboBox.selectionBackground", INPUT_SELECTION_BACKGROUND);
        UIManager.put("ComboBox.selectionForeground", NAVY);
    }

    public static Font font(int style, float size) {
        String family = fontFamily;
        if (family == null) {
            family = resolveFontFamily();
            fontFamily = family;
        }
        return new Font(family, style, Math.round(size)).deriveFont(size);
    }

    private static String resolveFontFamily() {
        boolean found = false;
        for (String available : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if ("Segoe UI".equalsIgnoreCase(available)) {
                found = true;
                break;
            }
        }
        return found ? "Segoe UI" : Font.SANS_SERIF;
    }

    public static Border roundedBorder(Color color, int radius) {
        return new RoundedBorder(color, radius);
    }

    public static Border inputBorder(Color color) {
        float width = TEAL.equals(color) ? 2f : 1f;
        return BorderFactory.createCompoundBorder(new RoundedBorder(color, 9, width),
                new EmptyBorder(7, 10, 7, 10));
    }

    public static void styleInput(JComponent component) {
        if (Boolean.TRUE.equals(component.getClientProperty("theme.inputStyled"))) return;
        installFocusModalityTracking();
        component.setFont(font(Font.PLAIN, 14));
        component.setForeground(NAVY);
        component.setBackground(SURFACE);
        component.setOpaque(true);
        component.setBorder(inputBorder(BORDER));
        component.setMinimumSize(new Dimension(0, UITheme.BUTTON_HEIGHT));
        if (component instanceof JTextComponent textComponent) {
            textComponent.setCaretColor(TEAL);
            textComponent.setSelectionColor(INPUT_SELECTION_BACKGROUND);
            textComponent.setSelectedTextColor(NAVY);
        }
        Runnable updateFocusBorder = () -> component.setBorder(component.isFocusOwner() && keyboardFocusVisible
                ? inputBorder(TEAL) : inputBorder(BORDER));
        component.putClientProperty("theme.inputFocusUpdater", updateFocusBorder);
        component.putClientProperty("theme.inputStyled", Boolean.TRUE);
        component.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) {
                updateFocusBorder.run();
            }

            @Override public void focusLost(java.awt.event.FocusEvent event) {
                updateFocusBorder.run();
            }
        });
    }

    public static boolean isKeyboardFocusVisible() {
        return keyboardFocusVisible;
    }

    public static void styleLinkButton(JButton button) {
        button.setFont(font(Font.BOLD, UITheme.HELPER_SIZE));
        button.setForeground(TEAL);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(4, 6, 4, 6));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setUI(new BasicButtonUI() {
            @Override
            public void paint(Graphics graphics, JComponent component) {
                super.paint(graphics, component);
                JButton current = (JButton) component;
                if (!current.isFocusOwner() || !current.isEnabled() || !keyboardFocusVisible) return;
                Graphics2D focusGraphics = (Graphics2D) graphics.create();
                applyRenderingHints(focusGraphics);
                focusGraphics.setColor(new Color(28, 79, 143));
                focusGraphics.setStroke(new BasicStroke(2f));
                focusGraphics.drawRoundRect(1, 1, current.getWidth() - 3, current.getHeight() - 3, 8, 8);
                focusGraphics.dispose();
            }
        });
        installFocusModalityTracking();
    }

    private static synchronized void installFocusModalityTracking() {
        if (focusTrackingInstalled) return;
        KeyboardFocusManager manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        manager.addKeyEventDispatcher(event -> {
            if (event.getID() == KeyEvent.KEY_PRESSED || event.getID() == KeyEvent.KEY_TYPED) {
                setKeyboardFocusVisible(true);
            }
            return false;
        });
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event instanceof MouseEvent mouseEvent && mouseEvent.getID() == MouseEvent.MOUSE_PRESSED) {
                setKeyboardFocusVisible(false);
            }
        }, AWTEvent.MOUSE_EVENT_MASK);
        focusTrackingInstalled = true;
    }

    private static void setKeyboardFocusVisible(boolean visible) {
        if (keyboardFocusVisible == visible) return;
        keyboardFocusVisible = visible;
        Component focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (focusOwner instanceof JComponent component) {
            Object updater = component.getClientProperty("theme.inputFocusUpdater");
            if (updater instanceof Runnable update) update.run();
            else component.repaint();
        }
    }

    public static void styleButton(JButton button, ButtonKind kind) {
        installStyledButton(button, kind, false);
    }

    public static void styleNavigationButton(JButton button, boolean selected) {
        button.putClientProperty("theme.navigation", Boolean.TRUE);
        setNavigationSelected(button, selected);
        installStyledButton(button, ButtonKind.SECONDARY, true);
    }

    public static void setNavigationSelected(JButton button, boolean selected) {
        button.putClientProperty("theme.navigationSelected", selected);
        button.setForeground(selected ? Color.WHITE : NAVY);
        button.setBackground(selected ? TEAL : NAVIGATION_BACKGROUND);
        Object retarget = button.getClientProperty("theme.retargetButton");
        if (retarget instanceof Runnable update) update.run();
        else button.repaint();
    }

    private static void installStyledButton(JButton button, ButtonKind kind, boolean navigation) {
        installFocusModalityTracking();
        Color normal = navigation ? navigationFill(button) : colorFor(kind);
        Color foreground = navigation ? (isNavigationSelected(button) ? Color.WHITE : NAVY) :
                kind == ButtonKind.SECONDARY ? TEAL : Color.WHITE;
        button.setFont(font(Font.BOLD, 14));
        button.setForeground(foreground);
        button.setBackground(normal);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(9, 15, 9, 15));
        button.setMinimumSize(new Dimension(80, 38));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Color[] animatedFill = {normal};
        Color[] lastTarget = {normal};
        Animator[] hoverAnimation = {null};
        Runnable[] retarget = new Runnable[1];
        retarget[0] = () -> {
            boolean hovering = button.isEnabled() && button.getModel().isRollover();
            Color target = buttonFill(button, kind, navigation, hovering);
            if (!target.equals(lastTarget[0])) {
                lastTarget[0] = target;
                Color start = animatedFill[0];
                if (hoverAnimation[0] != null) hoverAnimation[0].cancel();
                hoverAnimation[0] = Animator.animate(150, progress -> {
                    animatedFill[0] = blend(start, target, progress);
                    button.repaint();
                }, () -> {
                    animatedFill[0] = target;
                    button.repaint();
                });
            } else {
                button.repaint();
            }
        };
        button.putClientProperty("theme.retargetButton", retarget[0]);
        button.getModel().addChangeListener(event -> retarget[0].run());
        button.setUI(new BasicButtonUI() {
            @Override
            public void paint(Graphics graphics, JComponent component) {
                JButton current = (JButton) component;
                ButtonModel model = current.getModel();
                boolean pressed = model.isArmed() && model.isPressed();
                Color currentNormal = navigation ? navigationFill(current) : colorFor(kind);
                Color fill = currentNormal;
                Color outline = kind == ButtonKind.SECONDARY ? TEAL : currentNormal;
                if (!current.isEnabled()) {
                    fill = DISABLED_BACKGROUND;
                    outline = BORDER;
                } else if (pressed) {
                    fill = navigation ? currentNormal.darker() :
                            kind == ButtonKind.SECONDARY ? new Color(218, 239, 236) : currentNormal.darker();
                } else {
                    fill = animatedFill[0];
                }

                Graphics2D backgroundGraphics = (Graphics2D) graphics.create();
                applyRenderingHints(backgroundGraphics);
                int inset = 1;
                RoundRectangle2D shape = new RoundRectangle2D.Float(inset, inset,
                        Math.max(0, current.getWidth() - inset * 2 - 1),
                        Math.max(0, current.getHeight() - inset * 2 - 1), 10, 10);
                backgroundGraphics.setColor(fill);
                backgroundGraphics.fill(shape);
                if ((!navigation && kind == ButtonKind.SECONDARY) || !current.isEnabled()) {
                    backgroundGraphics.setColor(outline);
                    backgroundGraphics.setStroke(new BasicStroke(1.5f));
                    backgroundGraphics.draw(shape);
                }
                backgroundGraphics.dispose();

                Graphics textGraphics = graphics.create();
                if (pressed) textGraphics.translate(0, 1);
                super.paint(textGraphics, component);
                textGraphics.dispose();

                if (current.isFocusOwner() && current.isEnabled() && keyboardFocusVisible) {
                    Graphics2D focusGraphics = (Graphics2D) graphics.create();
                    applyRenderingHints(focusGraphics);
                    focusGraphics.setColor(new Color(28, 79, 143));
                    focusGraphics.setStroke(new BasicStroke(2f));
                    focusGraphics.drawRoundRect(1, 1, current.getWidth() - 3, current.getHeight() - 3, 10, 10);
                    focusGraphics.dispose();
                }
            }

            @Override
            protected void paintButtonPressed(Graphics graphics, AbstractButton current) { }
        });
    }

    private static Color colorFor(ButtonKind kind) {
        return switch (kind) {
            case PRIMARY -> TEAL;
            case SECONDARY -> SURFACE;
            case DESTRUCTIVE -> RED;
        };
    }

    private static Color navigationFill(JButton button) {
        return isNavigationSelected(button) ? TEAL : NAVIGATION_BACKGROUND;
    }

    private static boolean isNavigationSelected(JButton button) {
        return Boolean.TRUE.equals(button.getClientProperty("theme.navigationSelected"));
    }

    private static Color buttonFill(JButton button, ButtonKind kind, boolean navigation, boolean hovering) {
        if (!navigation) return hovering ? hoverColor(kind) : colorFor(kind);
        if (isNavigationSelected(button)) return hovering ? UITheme.TEAL_HOVER : TEAL;
        return hovering ? new Color(223, 237, 235) : NAVIGATION_BACKGROUND;
    }

    private static Color hoverColor(ButtonKind kind) {
        return switch (kind) {
            case PRIMARY -> UITheme.TEAL_HOVER;
            case SECONDARY -> UITheme.MINT;
            case DESTRUCTIVE -> new Color(149, 44, 48);
        };
    }

    private static Color blend(Color from, Color to, double progress) {
        double t = Math.max(0, Math.min(1, progress));
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }

    public static void applyRenderingHints(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static String date(java.time.LocalDate date) {
        return DATE_FORMAT.format(date);
    }

    public enum ButtonKind {
        PRIMARY,
        SECONDARY,
        DESTRUCTIVE
    }

    private static final class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;
        private final float width;

        private RoundedBorder(Color color, int radius) {
            this(color, radius, 1f);
        }

        private RoundedBorder(Color color, int radius, float width) {
            this.color = color;
            this.radius = radius;
            this.width = width;
        }

        @Override
        public Insets getBorderInsets(Component component) {
            int inset = (int) Math.ceil(width);
            return new Insets(inset, inset, inset, inset);
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D copy = (Graphics2D) graphics.create();
            applyRenderingHints(copy);
            copy.setColor(color);
            copy.setStroke(new BasicStroke(this.width));
            copy.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            copy.dispose();
        }
    }
}