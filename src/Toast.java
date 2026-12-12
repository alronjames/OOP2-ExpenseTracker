import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;
import java.util.WeakHashMap;

public final class Toast {
    private static final Map<Window, ToastPopup> ACTIVE = new WeakHashMap<>();

    private Toast() { }

    public static void show(Component parent, String message) {
        show(parent, message, Kind.INFO);
    }

    public static void showSuccess(Component parent, String message) {
        show(parent, message, Kind.SUCCESS);
    }

    public static void showError(Component parent, String message) {
        show(parent, message, Kind.ERROR);
    }

    public static void show(Component parent, String message, Kind kind) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> show(parent, message, kind));
            return;
        }
        if (GraphicsEnvironment.isHeadless()) return;
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        ToastPopup previous = ACTIVE.get(owner);
        if (previous != null) previous.dismiss();
        ToastPopup popup = new ToastPopup(owner, message, kind == null ? Kind.INFO : kind);
        ACTIVE.put(owner, popup);
        popup.show();
    }

    public enum Kind { SUCCESS, ERROR, INFO }

    private static final class ToastPopup {
        private final Window owner;
        private final JWindow window;
        private final ToastSurface surface;
        private final Timer dismissTimer;
        private Animator animation;
        private boolean closing;

        private ToastPopup(Window owner, String message, Kind kind) {
            this.owner = owner;
            window = new JWindow(owner);
            window.setFocusableWindowState(false);
            window.setBackground(UITheme.SURFACE);
            surface = new ToastSurface(kind);
            surface.setLayout(new BorderLayout());
            surface.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 4, 0, 0, kindColor(kind)),
                    new EmptyBorder(13, 14, 13, 18)));
            JTextArea label = new JTextArea(message == null ? "" : message);
            label.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
            label.setForeground(Theme.NAVY);
            label.setOpaque(false);
            label.setEditable(false);
            label.setFocusable(false);
            label.setLineWrap(true);
            label.setWrapStyleWord(true);
            label.setColumns(38);
            label.setRows(Math.max(1, Math.min(3, (label.getText().length() / 42) + 1)));
            surface.add(label, BorderLayout.CENTER);
            window.setContentPane(surface);
            window.pack();
            window.setSize(Math.max(280, Math.min(420, window.getWidth() + 1)), Math.max(58, window.getHeight()));
            positionWindow();
            dismissTimer = new Timer(2500, event -> dismiss());
            dismissTimer.setRepeats(false);
        }

        private void show() {
            surface.setAlpha(0f);
            window.setVisible(true);
            animation = Animator.animate(150, value -> surface.setAlpha((float) value), () -> surface.setAlpha(1f));
            dismissTimer.start();
        }

        private void dismiss() {
            if (closing) return;
            closing = true;
            dismissTimer.stop();
            if (animation != null) animation.cancel();
            float start = surface.getAlpha();
            animation = Animator.animate(300, progress -> surface.setAlpha(start * (float) (1 - progress)), () -> {
                window.dispose();
                if (ACTIVE.get(owner) == this) ACTIVE.remove(owner);
            });
        }

        private void positionWindow() {
            GraphicsConfiguration configuration = owner == null ? null : owner.getGraphicsConfiguration();
            if (configuration == null) {
                configuration = GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice().getDefaultConfiguration();
            }
            Rectangle bounds = owner == null ? configuration.getBounds() : owner.getBounds();
            Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
            int x = bounds.x + bounds.width - window.getWidth() - 24;
            int y = bounds.y + bounds.height - insets.bottom - window.getHeight() - 24;
            window.setLocation(Math.max(bounds.x + insets.left, x), Math.max(bounds.y + insets.top, y));
        }
    }

    private static Color kindColor(Kind kind) {
        return switch (kind) {
            case SUCCESS -> UITheme.INCOME;
            case ERROR -> UITheme.SPENDING;
            case INFO -> UITheme.TEAL;
        };
    }

    private static final class ToastSurface extends JPanel {
        private float alpha = 1f;

        private ToastSurface(Kind kind) {
            setOpaque(false);
        }

        private void setAlpha(float alpha) {
            this.alpha = Math.max(0, Math.min(1, alpha));
            repaint();
        }

        private float getAlpha() { return alpha; }

        @Override
        public void paint(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            UITheme.applyRenderingHints(g);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setColor(UITheme.SURFACE);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g.setColor(new Color(15, 23, 42, 24));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            super.paint(g);
            g.dispose();
        }
    }
}