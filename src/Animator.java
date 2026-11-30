import javax.swing.*;
import java.awt.EventQueue;
import java.lang.reflect.InvocationTargetException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.DoubleConsumer;

public final class Animator {
    public static final int FRAME_MILLIS = 16;

    private static final Set<Animator> ACTIVE = Collections.newSetFromMap(new IdentityHashMap<>());

    private final int durationMillis;
    private final DoubleConsumer frame;
    private final Runnable completion;
    private volatile boolean cancelled;
    private Timer timer;
    private long startedAt;

    private Animator(int durationMillis, DoubleConsumer frame, Runnable completion) {
        this.durationMillis = Math.max(0, durationMillis);
        this.frame = frame;
        this.completion = completion;
    }

    public static Animator animate(int durationMillis, DoubleConsumer frame, Runnable completion) {
        Animator animator = new Animator(durationMillis, frame, completion);
        if (EventQueue.isDispatchThread()) {
            animator.startOnEventThread();
        } else {
            SwingUtilities.invokeLater(animator::startOnEventThread);
        }
        return animator;
    }

    public void cancel() {
        cancelled = true;
        if (EventQueue.isDispatchThread()) {
            stopOnEventThread();
        } else {
            SwingUtilities.invokeLater(this::stopOnEventThread);
        }
    }

    public boolean isRunning() {
        return !cancelled && timer != null && timer.isRunning();
    }

    public static int activeCount() {
        if (EventQueue.isDispatchThread()) return ACTIVE.size();
        int[] count = new int[1];
        try {
            SwingUtilities.invokeAndWait(() -> count[0] = ACTIVE.size());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException ex) {
            throw new IllegalStateException("Unable to inspect active Swing animations.", ex.getCause());
        }
        return count[0];
    }

    private void startOnEventThread() {
        if (cancelled) return;
        if (durationMillis == 0) {
            frame.accept(1.0);
            completeOnEventThread();
            return;
        }
        startedAt = System.nanoTime();
        ACTIVE.add(this);
        frame.accept(0.0);
        timer = new Timer(FRAME_MILLIS, event -> tick());
        timer.setCoalesce(true);
        timer.start();
    }

    private void tick() {
        if (cancelled) {
            stopOnEventThread();
            return;
        }
        double progress = Math.min(1.0, (System.nanoTime() - startedAt) / (durationMillis * 1_000_000.0));
        frame.accept(1.0 - Math.pow(1.0 - progress, 3.0));
        if (progress >= 1.0) completeOnEventThread();
    }

    private void completeOnEventThread() {
        if (timer != null) timer.stop();
        ACTIVE.remove(this);
        if (!cancelled && completion != null) completion.run();
    }

    private void stopOnEventThread() {
        if (timer != null) timer.stop();
        ACTIVE.remove(this);
    }
}