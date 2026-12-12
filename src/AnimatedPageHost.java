import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

public class AnimatedPageHost extends JPanel {
    private final CardLayout pageLayout = new CardLayout();
    private final Map<String, AnimatedCard> pages = new LinkedHashMap<>();
    private String currentKey;
    private BufferedImage outgoingSnapshot;
    private float outgoingOpacity;
    private Animator outgoingAnimation;
    private Animator incomingAnimation;

    public AnimatedPageHost() {
        super();
        setLayout(pageLayout);
        setBackground(Theme.BACKGROUND);
        setOpaque(true);
    }

    public void addPage(String key, JComponent page) {
        if (pages.containsKey(key)) throw new IllegalArgumentException("A page already exists for key: " + key);
        AnimatedCard card = new AnimatedCard(page);
        pages.put(key, card);
        add(card, key);
        if (currentKey == null) {
            currentKey = key;
            pageLayout.show(this, key);
        }
    }

    public void showPage(String key) {
        AnimatedCard next = pages.get(key);
        if (next == null) throw new IllegalArgumentException("Unknown page key: " + key);
        if (key.equals(currentKey)) return;

        BufferedImage previousFrame = currentKey == null ? null : captureCurrentFrame();
        cancelTransition();
        currentKey = key;
        pageLayout.show(this, key);
        next.setTransition(0f, 12f);
        outgoingSnapshot = previousFrame;
        outgoingOpacity = previousFrame == null ? 0f : 1f;

        if (previousFrame == null) {
            next.setTransition(1f, 0f);
            repaint();
            return;
        }

        outgoingAnimation = Animator.animate(150, progress -> {
            outgoingOpacity = (float) (1.0 - progress);
            repaint();
        }, () -> {
            outgoingSnapshot = null;
            outgoingOpacity = 0f;
            repaint();
        });
        incomingAnimation = Animator.animate(250, progress -> {
            next.setTransition((float) progress, (float) (12.0 * (1.0 - progress)));
            repaint();
        }, () -> next.setTransition(1f, 0f));
    }

    public String getCurrentKey() {
        return currentKey;
    }

    public void cancelTransition() {
        if (outgoingAnimation != null) outgoingAnimation.cancel();
        if (incomingAnimation != null) incomingAnimation.cancel();
        outgoingAnimation = null;
        incomingAnimation = null;
        outgoingSnapshot = null;
        outgoingOpacity = 0f;
        AnimatedCard current = pages.get(currentKey);
        if (current != null) current.setTransition(1f, 0f);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        Theme.applyRenderingHints(copy);
        super.paintComponent(copy);
        copy.dispose();
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (outgoingSnapshot == null || outgoingOpacity <= 0f) return;
        Graphics2D copy = (Graphics2D) graphics.create();
        Theme.applyRenderingHints(copy);
        copy.setComposite(AlphaComposite.SrcOver.derive(outgoingOpacity));
        copy.drawImage(outgoingSnapshot, 0, 0, getWidth(), getHeight(), null);
        copy.dispose();
    }

    private BufferedImage captureCurrentFrame() {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return null;
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = frame.createGraphics();
        Theme.applyRenderingHints(graphics);
        paintAll(graphics);
        graphics.dispose();
        return frame;
    }

    private static final class AnimatedCard extends JPanel {
        private float alpha = 1f;
        private float verticalOffset;

        private AnimatedCard(JComponent page) {
            super(new BorderLayout());
            setOpaque(false);
            add(page, BorderLayout.CENTER);
        }

        private void setTransition(float alpha, float verticalOffset) {
            this.alpha = Math.max(0f, Math.min(1f, alpha));
            this.verticalOffset = verticalOffset;
            repaint();
        }

        @Override
        public void paint(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            Theme.applyRenderingHints(copy);
            copy.translate(0, verticalOffset);
            copy.setComposite(AlphaComposite.SrcOver.derive(alpha));
            super.paint(copy);
            copy.dispose();
        }
    }
}