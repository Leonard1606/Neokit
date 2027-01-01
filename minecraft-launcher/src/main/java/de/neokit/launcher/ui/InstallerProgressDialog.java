package de.neokit.launcher.ui;

import de.neokit.launcher.service.InstallerCallbacks;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class InstallerProgressDialog {
    @FunctionalInterface
    public interface Task<T> {
        T run(InstallerCallbacks callbacks) throws Exception;
    }

    private InstallerProgressDialog() {}

    public static <T> void run(Frame owner, String title, String initialStatus, Task<T> task,
                               Consumer<T> onComplete, Consumer<Throwable> onError, Runnable onCancelled) {
        Objects.requireNonNull(owner, "A stable owner frame is required");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(onComplete, "onComplete");
        Objects.requireNonNull(onError, "onError");
        Objects.requireNonNull(onCancelled, "onCancelled");

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() ->
                    run(owner, title, initialStatus, task, onComplete, onError, onCancelled));
            return;
        }

        ProgressWindow dialog = new ProgressWindow(owner, title, initialStatus);
        InstallerCallbacks callbacks = dialog;
        CompletableFuture.supplyAsync(() -> {
            callbacks.onStart(initialStatus);
            try {
                return task.run(callbacks);
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, ShutdownManager.getInstance().getExecutorService()).whenComplete((result, error) ->
                SwingUtilities.invokeLater(() -> {
                    dialog.dispose();
                    if (dialog.isCancelled()) {
                        onCancelled.run();
                    } else if (error != null) {
                        Throwable cause = unwrap(error);
                        onError.accept(cause);
                        NeoKitLogger.error(title, cause);
                        ErrorDialog.show(owner, title, errorMessage(cause));
                    } else {
                        onComplete.accept(result);
                    }
                }));
        dialog.setVisible(true);
    }

    private static Throwable unwrap(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException || cause instanceof ExecutionException)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    private static String errorMessage(Throwable error) {
        String details = error.getMessage();
        if (details == null || details.isBlank()) {
            details = error.getClass().getSimpleName();
        }
        return details;
    }

    private static final class ProgressWindow extends JDialog implements InstallerCallbacks {
        private final JLabel statusLabel;
        private final JProgressBar progressBar;
        private final JButton cancelButton;
        private final AtomicBoolean cancelled = new AtomicBoolean();
        private final AtomicLong lastProgressUpdate = new AtomicLong();

        private ProgressWindow(Frame owner, String title, String initialStatus) {
            super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            setSize(UIScale.dim(460, 190));
            setMinimumSize(UIScale.dim(360, 170));

            ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
            JPanel panel = new JPanel(new BorderLayout(0, UIScale.px(12)));
            panel.setBackground(theme.background);
            panel.setBorder(UIScale.border(20, 20, 20, 20));

            statusLabel = new JLabel(initialStatus);
            UIFactory.style(statusLabel, ThemeManager.getSystemFontName(), Font.PLAIN, 12);
            statusLabel.setForeground(theme.textSecondary);
            panel.add(statusLabel, BorderLayout.NORTH);

            progressBar = new JProgressBar();
            progressBar.setIndeterminate(true);
            progressBar.setStringPainted(true);
            UIFactory.style(progressBar, ThemeManager.getSystemFontName(), Font.PLAIN, 11);
            panel.add(progressBar, BorderLayout.CENTER);

            cancelButton = UIFactory.createSecondaryButton("Cancel", theme, ThemeManager.getSystemFontName());
            cancelButton.addActionListener(e -> requestCancellation());
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            actions.setOpaque(false);
            actions.add(cancelButton);
            panel.add(actions, BorderLayout.SOUTH);

            setContentPane(panel);
            addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) {
                    requestCancellation();
                }
            });
            setLocationRelativeTo(owner);
        }

        @Override
        public boolean isCancelled() {
            return cancelled.get();
        }

        @Override
        public void onStart(String status) {
            SwingUtilities.invokeLater(() -> {
                if (!isDisplayable() || cancelled.get()) return;
                statusLabel.setText(status);
                progressBar.setIndeterminate(true);
            });
        }

        @Override
        public boolean onProgress(long completed, long total, String status) {
            boolean keepGoing = !cancelled.get();
            long now = System.currentTimeMillis();
            if ((total <= 0 || completed < total)
                    && now - lastProgressUpdate.get() < 80) {
                return keepGoing;
            }
            lastProgressUpdate.set(now);
            SwingUtilities.invokeLater(() -> {
                if (!isDisplayable() || cancelled.get()) return;
                statusLabel.setText(status);
                if (total > 0) {
                    progressBar.setIndeterminate(false);
                    int percentage = (int) Math.min(100, Math.round((double) completed * 100 / total));
                    progressBar.setValue(percentage);
                } else {
                    progressBar.setIndeterminate(true);
                }
            });
            return keepGoing;
        }

        private void requestCancellation() {
            if (!cancelled.compareAndSet(false, true)) return;
            cancelButton.setEnabled(false);
            statusLabel.setText("Cancellation requested. Finishing the current step...");
        }
    }
}
