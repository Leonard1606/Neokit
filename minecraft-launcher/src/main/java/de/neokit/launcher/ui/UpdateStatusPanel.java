package de.neokit.launcher.ui;

import de.neokit.launcher.service.LauncherStatusService;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class UpdateStatusPanel extends JPanel {
    private final ThemeManager.Theme theme;
    private final String fontName;
    private final LauncherStatusService statusService = new LauncherStatusService();
    private final JLabel updateStatus = new JLabel("Checking GitHub for updates...");
    private final JPanel dependencyList = new JPanel();
    private final JButton refreshButton;
    private final JButton updateButton;
    private final JButton githubButton;
    private final Consumer<String> attentionListener;
    private boolean initialCheckPending = true;
    private LauncherStatusService.UpdateStatus availableUpdate;

    public UpdateStatusPanel(ThemeManager.Theme theme, String fontName, Consumer<String> attentionListener) {
        super(new BorderLayout());
        this.theme = theme;
        this.fontName = fontName;
        this.attentionListener = attentionListener;
        setBackground(theme.background);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(theme.background);
        content.setBorder(UIScale.border(28, 32, 28, 32));

        JLabel title = UIFactory.label("Updates & System Status", fontName, Font.BOLD, 26);
        title.setForeground(theme.titleColor);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(UIScale.px(8)));

        JLabel subtitle = UIFactory.label(
                "Check for newer GitHub commits and missing launcher dependencies.",
                fontName, Font.PLAIN, 13);
        subtitle.setForeground(theme.subtleText);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(subtitle);
        content.add(Box.createVerticalStrut(UIScale.px(24)));

        JPanel updateCard = UIFactory.createCardWithBorder(theme, false);
        updateCard.setLayout(new BorderLayout(UIScale.px(16), 0));
        updateCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel updateText = new JPanel();
        updateText.setOpaque(false);
        updateText.setLayout(new BoxLayout(updateText, BoxLayout.Y_AXIS));
        JLabel updateTitle = UIFactory.label("GitHub update", fontName, Font.BOLD, 15);
        updateTitle.setForeground(theme.titleColor);
        updateStatus.setFont(UIFactory.font(fontName, Font.PLAIN, 12));
        updateStatus.setForeground(theme.subtleText);
        updateText.add(updateTitle);
        updateText.add(Box.createVerticalStrut(UIScale.px(6)));
        updateText.add(updateStatus);
        updateCard.add(updateText, BorderLayout.CENTER);

        JPanel updateActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIScale.px(8), 0));
        updateActions.setOpaque(false);
        refreshButton = UIFactory.createSecondaryButton("Check again", theme, fontName);
        refreshButton.setBorder(UIScale.border(8, 16, 8, 16));
        updateButton = UIFactory.createAccentButton("Update now", theme, fontName);
        updateButton.setBorder(UIScale.border(10, 20, 10, 20));
        updateButton.setEnabled(false);
        githubButton = UIFactory.createAccentButton("Open GitHub", theme, fontName);
        githubButton.setBorder(UIScale.border(10, 20, 10, 20));
        githubButton.setEnabled(false);
        refreshButton.addActionListener(event -> refresh());
        updateButton.addActionListener(event -> updateNow());
        githubButton.addActionListener(event -> openGitHub());
        updateActions.add(refreshButton);
        updateActions.add(updateButton);
        updateActions.add(githubButton);
        updateCard.add(updateActions, BorderLayout.EAST);
        content.add(updateCard);

        JLabel dependenciesTitle = UIFactory.label("Dependencies", fontName, Font.BOLD, 17);
        dependenciesTitle.setForeground(theme.titleColor);
        dependenciesTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        dependenciesTitle.setBorder(UIScale.border(24, 0, 10, 0));
        content.add(dependenciesTitle);

        dependencyList.setLayout(new BoxLayout(dependencyList, BoxLayout.Y_AXIS));
        dependencyList.setBackground(theme.background);
        dependencyList.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(dependencyList);

        JScrollPane scrollPane = new JScrollPane(content);
        UIFactory.styleScrollPane(scrollPane, theme);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    private void refresh() {
        boolean notifyOnResult = initialCheckPending;
        initialCheckPending = false;
        refreshButton.setEnabled(false);
        updateButton.setEnabled(false);
        githubButton.setEnabled(false);
        updateStatus.setForeground(theme.subtleText);
        updateStatus.setText("Checking GitHub for updates...");
        dependencyList.removeAll();
        dependencyList.add(statusRow("Checking local dependencies...", null, ""));
        dependencyList.revalidate();
        dependencyList.repaint();

        new SwingWorker<StatusSnapshot, Void>() {
            @Override
            protected StatusSnapshot doInBackground() {
                List<LauncherStatusService.DependencyStatus> dependencies = statusService.checkDependencies();
                try {
                    return new StatusSnapshot(dependencies, statusService.checkForUpdates(), null);
                } catch (IOException e) {
                    NeoKitLogger.warning("GitHub update check failed: " + e.getMessage());
                    return new StatusSnapshot(dependencies, null, e.getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    NeoKitLogger.warning("GitHub update check was interrupted.");
                    return new StatusSnapshot(dependencies, null, "The update check was interrupted.");
                }
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    StatusSnapshot snapshot = get();
                    showDependencies(snapshot.dependencies());
                    showUpdate(snapshot);
                    notifyIfNeeded(snapshot, notifyOnResult);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showUpdateError("The status check was interrupted.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    NeoKitLogger.error("Could not check launcher status", cause);
                    showUpdateError("Could not check launcher status: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void notifyIfNeeded(StatusSnapshot snapshot, boolean notify) {
        if (!notify || attentionListener == null) {
            return;
        }
        boolean hasMissingDependency = snapshot.dependencies().stream()
                .anyMatch(dependency -> !dependency.available());
        boolean hasUpdate = snapshot.update() != null && snapshot.update().updateAvailable();
        if (hasUpdate && hasMissingDependency) {
            attentionListener.accept("A NeoKit update and missing dependencies were found. See System Status.");
        } else if (hasUpdate) {
            attentionListener.accept("A NeoKit update is available. See System Status.");
        } else if (hasMissingDependency) {
            attentionListener.accept("Missing launcher dependencies were found. See System Status.");
        }
    }

    private void showDependencies(List<LauncherStatusService.DependencyStatus> dependencies) {
        dependencyList.removeAll();
        boolean allAvailable = true;
        for (LauncherStatusService.DependencyStatus dependency : dependencies) {
            dependencyList.add(statusRow(dependency.name(), dependency.available(), dependency.detail()));
            dependencyList.add(Box.createVerticalStrut(UIScale.px(8)));
            allAvailable &= dependency.available();
        }
        if (PlatformPaths.isLinux() && !allAvailable) {
            JLabel installHint = UIFactory.label(
                    "Arch Linux: sudo pacman -S --needed xdg-utils libxrandr libxinerama fontconfig alsa-lib",
                    fontName, Font.PLAIN, 11);
            installHint.setForeground(theme.subtleText);
            installHint.setAlignmentX(Component.LEFT_ALIGNMENT);
            installHint.setBorder(UIScale.border(4, 2, 8, 2));
            dependencyList.add(installHint);
        }
        dependencyList.revalidate();
        dependencyList.repaint();
    }

    private JPanel statusRow(String name, Boolean available, String detail) {
        JPanel row = UIFactory.createCardWithBorder(theme, false);
        row.setLayout(new BorderLayout(UIScale.px(12), 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel nameLabel = UIFactory.label(name, fontName, Font.BOLD, 12);
        nameLabel.setForeground(theme.foreground);
        row.add(nameLabel, BorderLayout.WEST);

        JLabel detailLabel = UIFactory.label(detail, fontName, Font.PLAIN, 11);
        detailLabel.setForeground(available == null
                ? theme.subtleText
                : available ? theme.successColor : theme.errorColor);
        row.add(detailLabel, BorderLayout.CENTER);

        if (available != null) {
            JLabel badge = UIFactory.label(available ? "OK" : "MISSING", fontName, Font.BOLD, 10);
            badge.setForeground(available ? theme.successColor : theme.errorColor);
            row.add(badge, BorderLayout.EAST);
        }
        return row;
    }

    private void showUpdate(StatusSnapshot snapshot) {
        if (snapshot.update() == null) {
            updateStatus.setText("Could not check GitHub: " + snapshot.error());
            updateStatus.setForeground(theme.warningColor);
            updateButton.setEnabled(false);
            githubButton.setEnabled(true);
            return;
        }

        LauncherStatusService.UpdateStatus update = snapshot.update();
        availableUpdate = update.updateAvailable() ? update : null;
        String latest = update.latestCommit().substring(0, Math.min(7, update.latestCommit().length()));
        String date = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z")
                .withZone(ZoneId.systemDefault())
                .format(update.latestCommitTime());
        if (update.updateAvailable()) {
            String releaseLabel = update.releaseTag().isBlank()
                    ? "GitHub commit " + latest
                    : "NeoKit " + update.releaseTag();
            updateStatus.setText("An update is available: " + releaseLabel + " (" + date
                    + ").");
            updateStatus.setForeground(theme.warningColor);
            updateButton.setEnabled(!update.assetUrl().isBlank());
        } else {
            updateStatus.setText("This build is current with the latest GitHub commit (" + latest + ").");
            updateStatus.setForeground(theme.successColor);
            updateButton.setEnabled(false);
        }
        githubButton.setEnabled(true);
    }

    private void showUpdateError(String message) {
        updateStatus.setText(message);
        updateStatus.setForeground(theme.warningColor);
        updateButton.setEnabled(false);
        githubButton.setEnabled(true);
    }

    private void updateNow() {
        LauncherStatusService.UpdateStatus update = availableUpdate;
        if (update == null || update.assetUrl().isBlank()) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Download and open the NeoKit update (" + update.assetName() + ") now?",
                "Install update",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        updateButton.setEnabled(false);
        refreshButton.setEnabled(false);
        updateStatus.setText("Downloading " + update.assetName() + "... ");
        updateStatus.setForeground(theme.subtleText);

        new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws Exception {
                return statusService.downloadUpdate(update);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    Path downloaded = get();
                    PlatformPaths.openPath(downloaded);
                    updateStatus.setText("Update downloaded and installer opened: " + update.assetName());
                    updateStatus.setForeground(theme.successColor);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    updateStatus.setText("Update download was interrupted.");
                    updateStatus.setForeground(theme.warningColor);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    NeoKitLogger.error("Could not download NeoKit update", cause);
                    updateStatus.setText("Update download failed: " + cause.getMessage());
                    updateStatus.setForeground(theme.errorColor);
                    updateButton.setEnabled(true);
                } catch (IOException e) {
                    NeoKitLogger.error("Could not open downloaded NeoKit update", e);
                    updateStatus.setText("Could not open installer: " + e.getMessage());
                    updateStatus.setForeground(theme.errorColor);
                    updateButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void openGitHub() {
        try {
            PlatformPaths.openUrl("https://github.com/Leonard1606/Neokit");
        } catch (IOException e) {
            NeoKitLogger.error("Could not open NeoKit GitHub page", e);
            JOptionPane.showMessageDialog(this, e.getMessage(), "Could not open GitHub",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private record StatusSnapshot(
            List<LauncherStatusService.DependencyStatus> dependencies,
            LauncherStatusService.UpdateStatus update,
            String error) {}
}
