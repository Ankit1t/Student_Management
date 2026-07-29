package com.sms.ui;

import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Tiny helper that runs blocking work (typically database access) on a
 * background thread via {@link SwingWorker} and delivers the result or error
 * back on the Event Dispatch Thread. This keeps the UI responsive - no DB call
 * ever runs on the EDT.
 */
public final class SwingWorkers {

    private SwingWorkers() {
    }

    /**
     * @param background work to run off the EDT (may throw)
     * @param onSuccess  consumer invoked on the EDT with the result
     * @param onError    consumer invoked on the EDT with the unwrapped failure
     */
    public static <T> void run(Supplier<T> background,
                               Consumer<T> onSuccess,
                               Consumer<Throwable> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return background.get();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    onError.accept(e.getCause() != null ? e.getCause() : e);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    onError.accept(e);
                } catch (RuntimeException e) {
                    onError.accept(e);
                }
            }
        }.execute();
    }
}
