package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BrowserChooser {

    private static String cachedBrowser;

    public static void open(String url) {
        String saved = ConfigManager.getPreferredBrowser();
        if (saved != null && !saved.isEmpty()) {
            if (new File(saved).isFile()) {
                launchBrowser(saved, url);
                return;
            }
            ConfigManager.setPreferredBrowser("");
        }
        showDialogAndLaunch(url);
    }

    private static void showDialogAndLaunch(String url) {
        if (SwingUtilities.isEventDispatchThread()) {
            showDialogAndLaunchOnEDT(url);
            return;
        }
        try {
            SwingUtilities.invokeAndWait(() -> showDialogAndLaunchOnEDT(url));
        } catch (Exception e) {
            NeoKitLogger.error("Failed to show browser chooser", e);
            fallbackOpen(url);
        }
    }

    private static void showDialogAndLaunchOnEDT(String url) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();

        List<BrowserEntry> browsers = detectBrowsers();

        JDialog dialog = new JDialog((Frame) null, "Choose Browser", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(theme.panelBackground);
        root.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 12),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));

        JLabel title = new JLabel("Select a browser to open the login link");
        UIFactory.style(title, fontName, Font.BOLD, 14);
        title.setForeground(theme.titleColor);
        title.setBorder(UIScale.border(0, 0, 16, 0));
        root.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 2, 10, 10));
        grid.setBackground(theme.panelBackground);
        grid.setBorder(UIScale.border(0, 0, 12, 0));

        ButtonGroup group = new ButtonGroup();
        JRadioButton[] buttons = new JRadioButton[browsers.size() + 1];
        int defaultIdx = 0;

        for (int i = 0; i < browsers.size(); i++) {
            BrowserEntry be = browsers.get(i);
            JRadioButton rb = new JRadioButton(be.displayName);
            UIFactory.style(rb, fontName, Font.PLAIN, 13);
            rb.setForeground(theme.foreground);
            rb.setBackground(theme.cardBackground);
            rb.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(theme.cardBorder, 1, 8),
                    UIScale.border(10, 14, 10, 14)));
            rb.setFocusPainted(false);
            rb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            group.add(rb);
            buttons[i] = rb;

            int idx = i;
            rb.addItemListener(e -> {
                if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) {
                    for (int j = 0; j < buttons.length; j++) {
                        if (j == idx) {
                            buttons[j].setBackground(theme.selectionBackground);
                            buttons[j].setForeground(theme.selectionForeground);
                            buttons[j].setBorder(BorderFactory.createCompoundBorder(
                                    new UIFactory.RoundedBorder(theme.accentColor, 1, 8),
                                    UIScale.border(10, 14, 10, 14)));
                        } else if (buttons[j] != null) {
                            buttons[j].setBackground(theme.cardBackground);
                            buttons[j].setForeground(theme.foreground);
                            buttons[j].setBorder(BorderFactory.createCompoundBorder(
                                    new UIFactory.RoundedBorder(theme.cardBorder, 1, 8),
                                    UIScale.border(10, 14, 10, 14)));
                        }
                    }
                }
            });

            addHover(rb, theme);
            grid.add(rb);
        }

        int browseIdx = browsers.size();
        JRadioButton browseRb = new JRadioButton("Browse for browser...");
        UIFactory.style(browseRb, fontName, Font.PLAIN, 13);
        browseRb.setForeground(theme.foreground);
        browseRb.setBackground(theme.cardBackground);
        browseRb.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.cardBorder, 1, 8),
                UIScale.border(10, 14, 10, 14)));
        browseRb.setFocusPainted(false);
        browseRb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        group.add(browseRb);
        buttons[browseIdx] = browseRb;
        addHover(browseRb, theme);
        grid.add(browseRb);

        if (buttons[defaultIdx] != null) {
            buttons[defaultIdx].setSelected(true);
        }

        root.add(grid, BorderLayout.CENTER);

        JCheckBox rememberBox = new JCheckBox("Remember my choice");
        UIFactory.style(rememberBox, fontName, Font.PLAIN, 11);
        rememberBox.setForeground(theme.subtleText);
        rememberBox.setBackground(theme.panelBackground);
        rememberBox.setFocusPainted(false);
        rememberBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(theme.panelBackground);
        bottom.add(rememberBox, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(theme.panelBackground);

        JButton cancelBtn = UIFactory.createSmallButton("Cancel", theme, fontName, null);
        cancelBtn.addActionListener(e -> dialog.dispose());
        actions.add(cancelBtn);

        JButton okBtn = UIFactory.createAccentButton("Open", theme, fontName);
        okBtn.addActionListener(e -> {
            String browserPath = null;
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i] != null && buttons[i].isSelected()) {
                    if (i == browseIdx) {
                        browserPath = browseForBrowser();
                        if (browserPath == null) return;
                    } else if (i < browsers.size()) {
                        browserPath = browsers.get(i).path;
                    }
                    break;
                }
            }
            if (browserPath == null) return;

            if (rememberBox.isSelected()) {
                ConfigManager.setPreferredBrowser(browserPath);
            }
            dialog.dispose();
            launchBrowser(browserPath, url);
        });
        actions.add(okBtn);

        bottom.add(actions, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
    }

    private static void addHover(JRadioButton rb, ThemeManager.Theme theme) {
        rb.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (!rb.isSelected()) {
                    rb.setBackground(theme.buttonHover);
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                if (!rb.isSelected()) {
                    rb.setBackground(theme.cardBackground);
                }
            }
        });
    }

    private static String browseForBrowser() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        File initialDirectory;
        javax.swing.filechooser.FileNameExtensionFilter filter = null;
        if (os.contains("win")) {
            initialDirectory = new File("C:\\Program Files");
            filter = new javax.swing.filechooser.FileNameExtensionFilter("Executables (*.exe)", "exe");
        } else if (os.contains("mac")) {
            initialDirectory = new File("/Applications");
        } else {
            initialDirectory = new File("/usr/bin");
        }
        File selected = PlatformFileChooser.chooseFile(null, "Select Browser Executable", filter, initialDirectory);
        return selected == null ? null : selected.getAbsolutePath();
    }

    private static void launchBrowser(String browserPath, String url) {
        try {
            String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
            String lower = browserPath.toLowerCase(Locale.ROOT);

            if (os.contains("win")) {
                if (lower.endsWith(".exe")) {
                    new ProcessBuilder(browserPath, url).inheritIO().start();
                } else {
                    new ProcessBuilder("cmd", "/c", "start", "", url).inheritIO().start();
                }
            } else if (os.contains("mac")) {
                if (lower.contains("browser") || lower.contains("firefox") || lower.contains("chrome") || lower.contains("safari") || lower.contains("brave") || lower.contains("edge") || lower.contains("opera")) {
                    new ProcessBuilder("open", "-a", browserPath, url).inheritIO().start();
                } else {
                    new ProcessBuilder(browserPath, url).inheritIO().start();
                }
            } else {
                if (Files.isExecutable(Path.of(browserPath))) {
                    new ProcessBuilder(browserPath, url).inheritIO().start();
                } else {
                    new ProcessBuilder("xdg-open", url).inheritIO().start();
                }
            }
        } catch (Exception e) {
            NeoKitLogger.error("Failed to open browser: " + browserPath, e);
            fallbackOpen(url);
        }
    }

    private static void fallbackOpen(String url) {
        try {
            PlatformPaths.openUrl(url);
        } catch (Exception e2) {
            NeoKitLogger.error("Fallback browser also failed", e2);
        }
    }

    private static List<BrowserEntry> detectBrowsers() {
        List<BrowserEntry> list = new ArrayList<>();
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            detectWindowsBrowsers(list);
        } else if (os.contains("mac")) {
            detectMacBrowsers(list);
        } else {
            detectLinuxBrowsers(list);
        }
        return list;
    }

    private static void detectWindowsBrowsers(List<BrowserEntry> list) {
        String localAppData = System.getenv("LOCALAPPDATA");
        String programFiles = System.getenv("ProgramFiles");
        String programFilesX86 = System.getenv("ProgramFiles(x86)");
        if (localAppData == null) localAppData = "";
        if (programFiles == null) programFiles = "";
        if (programFilesX86 == null) programFilesX86 = "";

        String[][] candidates = {
            {"Google Chrome", localAppData + "\\Google\\Chrome\\Application\\chrome.exe"},
            {"Google Chrome", programFilesX86 + "\\Google\\Chrome\\Application\\chrome.exe"},
            {"Google Chrome", programFiles + "\\Google\\Chrome\\Application\\chrome.exe"},
            {"Microsoft Edge", programFilesX86 + "\\Microsoft\\Edge\\Application\\msedge.exe"},
            {"Microsoft Edge", programFiles + "\\Microsoft\\Edge\\Application\\msedge.exe"},
            {"Mozilla Firefox", programFilesX86 + "\\Mozilla Firefox\\firefox.exe"},
            {"Mozilla Firefox", programFiles + "\\Mozilla Firefox\\firefox.exe"},
            {"Mozilla Firefox", localAppData + "\\Mozilla Firefox\\firefox.exe"},
            {"Brave", localAppData + "\\BraveSoftware\\Brave-Browser\\Application\\brave.exe"},
            {"Brave", programFilesX86 + "\\BraveSoftware\\Brave-Browser\\Application\\brave.exe"},
            {"Opera", programFilesX86 + "\\Opera\\launcher.exe"},
            {"Opera", programFiles + "\\Opera\\launcher.exe"},
            {"Vivaldi", localAppData + "\\Vivaldi\\Application\\vivaldi.exe"},
            {"Vivaldi", programFilesX86 + "\\Vivaldi\\Application\\vivaldi.exe"},
            {"Internet Explorer", programFiles + "\\Internet Explorer\\iexplore.exe"},
        };

        for (String[] c : candidates) {
            if (c[1] != null && Files.exists(Path.of(c[1]))) {
                if (list.stream().noneMatch(e -> e.displayName.equals(c[0]))) {
                    list.add(new BrowserEntry(c[0], c[1]));
                }
            }
        }

        if (list.isEmpty()) {
            try {
                ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "where", "chrome", "firefox", "msedge");
                Process p = pb.start();
                try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (!line.isEmpty() && Files.exists(Path.of(line))) {
                            String raw = new File(line).getName().replace(".exe", "");
                            String display;
                            if (raw.equals("chrome")) display = "Google Chrome";
                            else if (raw.equals("firefox")) display = "Mozilla Firefox";
                            else if (raw.equals("msedge")) display = "Microsoft Edge";
                            else display = Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
                            String finalName = display;
                            String finalPath = line;
                            if (list.stream().noneMatch(e -> e.displayName.equalsIgnoreCase(finalName) || e.path.equals(finalPath))) {
                                list.add(new BrowserEntry(finalName, finalPath));
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    private static void detectMacBrowsers(List<BrowserEntry> list) {
        String[][] candidates = {
            {"Safari", "/Applications/Safari.app"},
            {"Google Chrome", "/Applications/Google Chrome.app"},
            {"Mozilla Firefox", "/Applications/Firefox.app"},
            {"Brave", "/Applications/Brave Browser.app"},
            {"Opera", "/Applications/Opera.app"},
            {"Microsoft Edge", "/Applications/Microsoft Edge.app"},
            {"Vivaldi", "/Applications/Vivaldi.app"},
        };
        for (String[] c : candidates) {
            if (Files.exists(Path.of(c[1]))) {
                list.add(new BrowserEntry(c[0], c[1]));
            }
        }
    }

    private static void detectLinuxBrowsers(List<BrowserEntry> list) {
        String[] names = {"google-chrome", "google-chrome-stable", "chromium", "chromium-browser",
                          "firefox", "mozilla-firefox", "brave-browser", "opera", "vivaldi",
                          "microsoft-edge", "microsoft-edge-stable", "edge"};
        String path = System.getenv("PATH");
        for (String name : names) {
            if (path == null) break;
            String resolved = null;
            for (String directory : path.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                if (directory.isBlank()) continue;
                Path candidate = Path.of(directory).resolve(name);
                if (Files.isExecutable(candidate)) {
                    resolved = candidate.toAbsolutePath().normalize().toString();
                    break;
                }
            }
            if (resolved == null) continue;
            String display = name;
            if (name.contains("chrome")) display = "Google Chrome";
            else if (name.contains("firefox")) display = "Mozilla Firefox";
            else if (name.contains("edge")) display = "Microsoft Edge";
            else display = Character.toUpperCase(name.charAt(0)) + name.substring(1).replace("-", " ");
            list.add(new BrowserEntry(display, resolved));
        }
    }

    private static class BrowserEntry {
        final String displayName;
        final String path;
        BrowserEntry(String displayName, String path) {
            this.displayName = displayName;
            this.path = path;
        }
    }
}
