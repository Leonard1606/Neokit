package de.neokit.launcher.ui;

import de.neokit.launcher.service.LauncherStatusService;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import javax.swing.*;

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
    private final WrapText updateStatus = new WrapText("Checking GitHub for updates...");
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

        WrapText title = new WrapText("Updates & System Status");
        UIFactory.style(title, fontName, Font.BOLD, 26);
        title.setForeground(theme.titleColor);
        title.setWrapToParentWidth(true);
        content.add(title);
        content.add(Box.createVerticalStrut(UIScale.px(8)));

        WrapText subtitle = new WrapText(
                "Check for newer GitHub commits and missing launcher dependencies.");
        UIFactory.style(subtitle, fontName, Font.PLAIN, 13);
        subtitle.setForeground(theme.subtleText);
        subtitle.setWrapToParentWidth(true);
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
        UIFactory.style(updateStatus, fontName, Font.PLAIN, 12);
        updateStatus.setForeground(theme.subtleText);
        updateStatus.setWrapToParentWidth(true);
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
        refreshButton.addActionListener(_ -> refresh());
        updateButton.addActionListener(_ -> updateNow());
        githubButton.addActionListener(_ -> openGitHub());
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

        WrapText detailLabel = new WrapText(detail);
        UIFactory.style(detailLabel, fontName, Font.PLAIN, 11);
        detailLabel.setForeground(available == null
                ? theme.subtleText
                : available ? theme.successColor : theme.errorColor);
        detailLabel.setWrapToParentWidth(true);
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
            boolean hasAsset = !update.assetUrl().isBlank();
            if (hasAsset) {
                updateStatus.setText("An update is available: " + releaseLabel + " (" + date + ").");
                updateButton.setText("Update now");
            } else {
                updateStatus.setText("An update is available: " + releaseLabel + " (" + date
                        + "), but no GitHub Release package is published for this system yet.");
                updateButton.setText("Update instructions");
            }
            updateStatus.setForeground(theme.warningColor);
            updateButton.setEnabled(true);
        } else {
            String baseline = latest.isBlank()
                    ? (update.releaseTag().isBlank() ? "GitHub release" : "NeoKit " + update.releaseTag())
                    : "GitHub commit (" + latest + ")";
            updateStatus.setText("This build is current with the latest " + baseline + ".");
            updateStatus.setForeground(theme.successColor);
            updateButton.setText("Update now");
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
        if (update == null) {
            return;
        }
        if (update.assetUrl().isBlank()) {
            showManualUpdateInstructions(update);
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

        new SwingWorker<UpdateDownload, Void>() {
            @Override
            protected UpdateDownload doInBackground() throws Exception {
                Path downloaded = statusService.downloadUpdate(update);
                String openError = null;
                try {
                    PlatformPaths.openPath(downloaded);
                } catch (IOException e) {
                    NeoKitLogger.error("Could not open downloaded NeoKit update", e);
                    openError = e.getMessage();
                }
                return new UpdateDownload(downloaded, openError);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    UpdateDownload result = get();
                    String hint = manualInstallHint(result.path());
                    if (result.openError() == null) {
                        updateStatus.setText("Update downloaded and opened: " + update.assetName()
                                + (hint.isEmpty() ? "" : " | " + hint));
                        updateStatus.setForeground(theme.successColor);
                    } else {
                        updateStatus.setText("Downloaded " + result.path().getFileName()
                                + ", but it could not be opened: " + result.openError()
                                + (hint.isEmpty() ? "" : " | " + hint));
                        updateStatus.setForeground(theme.warningColor);
                        updateButton.setEnabled(true);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    updateStatus.setText("Update download was interrupted.");
                    updateStatus.setForeground(theme.warningColor);
                    updateButton.setEnabled(true);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    NeoKitLogger.error("Could not download NeoKit update", cause);
                    updateStatus.setText("Update download failed: " + cause.getMessage());
                    updateStatus.setForeground(theme.errorColor);
                    updateButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showManualUpdateInstructions(LauncherStatusService.UpdateStatus update) {
        String versionLabel = !update.releaseTag().isBlank() ? update.releaseTag()
                : !update.latestCommit().isBlank()
                        ? "commit " + update.latestCommit().substring(0, Math.min(7, update.latestCommit().length()))
                        : "";
        StringBuilder message = new StringBuilder(
                "No downloadable package is published for a GitHub Release on this system yet.\n\n"
                + "To install the latest version" + (versionLabel.isEmpty() ? "" : " (" + versionLabel + ")")
                + ", update from source:\n");
        for (String command : manualUpdateCommands()) {
            message.append("  ").append(command).append('\n');
        }
        message.append("\nOr check the GitHub releases page for a new package.");

        JTextArea instructions = new JTextArea(message.toString());
        instructions.setEditable(false);
        instructions.setLineWrap(true);
        instructions.setWrapStyleWord(true);
        instructions.setOpaque(false);
        UIFactory.style(instructions, fontName, Font.PLAIN, 12);
        JScrollPane instructionsScroll = new JScrollPane(instructions);
        instructionsScroll.setBorder(null);
        instructionsScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        instructionsScroll.setPreferredSize(UIScale.dim(560, 220));

        int choice = JOptionPane.showConfirmDialog(this, instructionsScroll,
                "Update NeoKit", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            openGitHub();
        }
    }

    private static List<String> manualUpdateCommands() {
        if (!PlatformPaths.isLinux()) {
            return List.of("git pull", "cd minecraft-launcher && mvn clean package");
        }
        String distro = LauncherStatusService.getLinuxDistribution().toLowerCase(java.util.Locale.ROOT);
        if (distro.contains("arch") || distro.contains("manjaro") || distro.contains("endeavouros")) {
            return List.of("cd minecraft-launcher", "makepkg -si");
        }
        return List.of("git pull",
                "cd minecraft-launcher && bash ./build-linux-packages.sh",
                "sudo apt install ./target/installers/*.deb");
    }

    private static String manualInstallHint(Path file) {
        if (!PlatformPaths.isLinux()) {
            return "";
        }
        String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        String path = file.toAbsolutePath().toString();
        if (name.endsWith(".deb")) {
            return "Manual install: sudo apt install " + path;
        }
        if (name.endsWith(".rpm")) {
            return "Manual install: sudo dnf install " + path;
        }
        if (name.endsWith(".appimage")) {
            return "Manual start: chmod +x " + path + " && " + path;
        }
        if (name.endsWith(".jar")) {
            return "Manual start: java -jar " + path;
        }
        return "";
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

    private record UpdateDownload(Path path, String openError) {}
}
