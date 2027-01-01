package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.fabric.FabricManager;
import de.neokit.launcher.loader.LoaderManager;
import de.neokit.launcher.mod.ModMeta;
import de.neokit.launcher.mod.ModPipeline;
import de.neokit.launcher.mod.ModRegistry;
import de.neokit.launcher.modrinth.ModrinthApi;
import de.neokit.launcher.modrinth.ModrinthSearchResult;
import de.neokit.launcher.modrinth.ModrinthVersion;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;
import de.neokit.launcher.utils.ShutdownManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.nio.file.*;
import java.util.List;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class ModsPanel extends JPanel {
    private final ThemeManager.Theme theme;
    private final String fontName;

    private static class ModCategory {
        final String displayName;
        final String tag;
        ModCategory(String displayName, String tag) {
            this.displayName = displayName;
            this.tag = tag;
        }
    }

    private static final ModCategory[] CATEGORIES = {
        new ModCategory("All", ""),
        new ModCategory("PvP", "combat"),
        new ModCategory("Performance", "performance"),
        new ModCategory("Visuals", "visuals"),
        new ModCategory("HUD", "hud"),
        new ModCategory("Utility", "utility"),
        new ModCategory("Adventure", "adventure"),
        new ModCategory("Magic", "magic"),
        new ModCategory("Technology", "technology"),
        new ModCategory("Storage", "storage"),
        new ModCategory("Food", "food"),
        new ModCategory("Decoration", "decoration"),
        new ModCategory("Worldgen", "worldgen"),
        new ModCategory("Misc", "miscellaneous"),
    };

    private static final String[] LOADERS = {"All", "Fabric", "Forge", "Quilt", "NeoForge"};
    private static final int PAGE_SIZE = 20;
    private static final String GLOBAL_MODS_TARGET = "Global mods/";

    private JPanel sidebar;
    private JPanel modListPanel;
    private JPanel detailPanel;
    private JTextField searchField;
    private JComboBox<String> versionFilter;
    private JComboBox<String> loaderFilter;
    private JComboBox<String> sortFilter;
    private JScrollPane modScrollPane;
    private JLabel statusLabel;
    private JProgressBar progressBar;
    private JButton loadMoreBtn;
    private JComboBox<String> installTargetSelector;
    private JButton openTargetFolderBtn;
    private JButton installLocalBtn;
    private java.util.List<JToggleButton> categoryButtons;

    private String currentCategory = "";
    private String currentLoader = "";
    private String currentQuery = "";
    private String currentVersion = "";
    private String currentSort = "relevance";
    private int currentOffset = 0;
    private boolean isLoading = false;
    private List<ModrinthSearchResult.Hit> allHits = new ArrayList<>();
    private Set<String> installedModSlugs = new HashSet<>();
    private Set<String> installedModIds = new HashSet<>();
    private ModrinthSearchResult.Hit selectedMod;
    private javax.swing.Timer debounceTimer;
    private long searchRequestId;

    private enum CompatibilityState {
        COMPATIBLE,
        INCOMPATIBLE,
        UNKNOWN
    }

    public ModsPanel(ThemeManager.Theme theme, String fontName) {
        this.theme = theme;
        this.fontName = fontName;
        setLayout(new BorderLayout());
        setBackground(theme.background);
        scanInstalledMods();
        buildUI();
    }

    public void refreshInstalledMods() {
        scanInstalledMods();
        refreshInstallTargets();
    }

    private void scanInstalledMods() {
        installedModSlugs.clear();
        installedModIds.clear();
        try {
            String mcDir = ConfigManager.getMinecraftDirectory();
            if (mcDir == null) return;
            Path modsDir = Paths.get(mcDir, "mods");
            if (Files.exists(modsDir)) {
                try (var stream = Files.list(modsDir)) {
                    stream.filter(p -> p.toString().endsWith(".jar"))
                            .forEach(p -> installedModSlugs.add(p.getFileName().toString().toLowerCase()));
                }
                scanRegistryForIds(modsDir);
            }
            Path versionsDir = Paths.get(mcDir, "versions");
            if (Files.exists(versionsDir)) {
                try (var stream = Files.list(versionsDir)) {
                    stream.filter(Files::isDirectory).forEach(versionDir -> {
                        Path vMods = versionDir.resolve("mods");
                        if (Files.exists(vMods)) {
                            try (var vStream = Files.list(vMods)) {
                                vStream.filter(p -> p.toString().endsWith(".jar"))
                                        .forEach(p -> installedModSlugs.add(p.getFileName().toString().toLowerCase()));
                            } catch (Exception ignored) {}
                            scanRegistryForIds(vMods);
                        }
                    });
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to scan installed mods: " + e.getMessage());
        }
    }

    private void scanRegistryForIds(Path modsDir) {
        try {
            ModRegistry.scanAndRepair(modsDir);
            for (ModRegistry.Entry e : ModRegistry.load(modsDir)) {
                if (!e.getModId().isEmpty()) {
                    installedModIds.add(e.getModId().toLowerCase(Locale.ROOT));
                }
            }
        } catch (Exception ignored) {}
    }

    private boolean isModInstalled(ModrinthSearchResult.Hit hit) {
        if (hit.getSlug() != null) {
            if (installedModSlugs.contains(hit.getSlug().toLowerCase(Locale.ROOT) + ".jar")) return true;
            if (installedModIds.contains(hit.getSlug().toLowerCase(Locale.ROOT))) return true;
        }
        if (hit.getTitle() != null) {
            String titleLower = hit.getTitle().toLowerCase().replaceAll("[^a-z0-9]", "");
            for (String installed : installedModSlugs) {
                String nameOnly = installed.replaceAll(".jar$", "").toLowerCase().replaceAll("[^a-z0-9]", "");
                if (nameOnly.contains(titleLower) || titleLower.contains(nameOnly)) return true;
            }
        }
        return false;
    }

    private void buildUI() {
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setOpaque(false);

        mainArea.add(buildHeader(), BorderLayout.NORTH);
        mainArea.add(buildCenter(), BorderLayout.CENTER);

        sidebar = buildSidebar();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sidebar, mainArea);
        split.setBorder(null);
        split.setDividerSize(1);
        split.setResizeWeight(0);
        split.setDividerLocation(UIScale.px(180));
        split.setEnabled(true);
        add(split, BorderLayout.CENTER);

        refreshInstallTargets();
        loadVersions();
        searchMods();
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(theme.panelBackground);
        side.setBorder(UIScale.border(16, 8, 16, 8));

        JLabel sideTitle = new JLabel("Categories");
        UIFactory.style(sideTitle, fontName, Font.BOLD, 12);
        sideTitle.setForeground(theme.accentColor);
        sideTitle.setBorder(UIScale.border(0, 12, 12, 12));
        side.add(sideTitle, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel();
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.Y_AXIS));
        btnPanel.setOpaque(false);
        categoryButtons = new java.util.ArrayList<>();
        ButtonGroup group = new ButtonGroup();

        for (ModCategory cat : CATEGORIES) {
            JToggleButton btn = new JToggleButton(cat.displayName);
            UIFactory.style(btn, fontName, Font.PLAIN, 12);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.setMaximumSize(UIScale.dimMax(36));
            btn.setOpaque(true);
            btn.setContentAreaFilled(true);
            btn.setBackground(theme.panelBackground);
            btn.setForeground(theme.textSecondary);
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(theme.borderColor, 1, 10),
                    UIScale.border(8, 12, 8, 12)));
            if (cat.displayName.equals("All")) btn.setSelected(true);

            btn.addActionListener(e -> {
                for (JToggleButton b : categoryButtons) {
                    b.setBackground(theme.panelBackground);
                    b.setForeground(theme.textSecondary);
                    b.setBorder(BorderFactory.createCompoundBorder(
                            new UIFactory.RoundedBorder(theme.borderColor, 1, 10),
                            UIScale.border(8, 12, 8, 12)));
                }
                btn.setBackground(theme.accentColor);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        new UIFactory.RoundedBorder(theme.accentColor, 1, 10),
                        UIScale.border(8, 12, 8, 12)));
                currentCategory = cat.tag;
                currentOffset = 0;
                allHits.clear();
                selectedMod = null;
                detailPanel.removeAll();
                detailPanel.revalidate();
                detailPanel.repaint();
                searchMods();
            });

            group.add(btn);
            categoryButtons.add(btn);
            btnPanel.add(btn);
            btnPanel.add(Box.createVerticalStrut(UIScale.px(4)));
        }

        JScrollPane sideScroll = new JScrollPane(btnPanel);
        UIFactory.styleScrollPane(sideScroll, theme);
        sideScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sideScroll.getVerticalScrollBar().setUnitIncrement(8);
        sideScroll.getViewport().setBackground(theme.panelBackground);
        side.add(sideScroll, BorderLayout.CENTER);

        if (!categoryButtons.isEmpty()) {
            JToggleButton allBtn = categoryButtons.get(0);
            allBtn.setBackground(theme.accentColor);
            allBtn.setForeground(Color.WHITE);
            allBtn.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(theme.accentColor, 1, 10),
                    UIScale.border(8, 12, 8, 12)));
        }

        return side;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(UIScale.border(20, 24, 0, 24));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);

        JLabel title = new JLabel("Mod Installer");
        UIFactory.style(title, fontName, Font.BOLD, 24);
        title.setForeground(theme.titleColor);
        titleRow.add(title, BorderLayout.WEST);

        JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        headerButtons.setOpaque(false);
        installLocalBtn = UIFactory.createSecondaryButton("Install Local Mod", theme, fontName);
        installLocalBtn.setBorder(UIScale.border(8, 16, 8, 16));
        installLocalBtn.addActionListener(e -> installLocalMod());
        headerButtons.add(installLocalBtn);
        titleRow.add(headerButtons, BorderLayout.EAST);

        header.add(titleRow, BorderLayout.NORTH);

        JPanel targetRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        targetRow.setOpaque(false);
        JLabel targetLabel = new JLabel("Install to:");
        UIFactory.style(targetLabel, fontName, Font.PLAIN, 12);
        targetLabel.setForeground(theme.textSecondary);
        targetRow.add(targetLabel);

        installTargetSelector = new JComboBox<>();
        UIFactory.styleComboBox(installTargetSelector, theme, fontName);
        installTargetSelector.setPreferredSize(UIScale.dim(220, 36));
        installTargetSelector.setToolTipText("Choose the Minecraft profile whose mods folder will receive new mods.");
        targetRow.add(installTargetSelector);

        openTargetFolderBtn = UIFactory.createSecondaryButton("Open Folder", theme, fontName);
        openTargetFolderBtn.setBorder(UIScale.border(8, 16, 8, 16));
        openTargetFolderBtn.addActionListener(e -> openSelectedModsFolder());
        targetRow.add(openTargetFolderBtn);
        header.add(targetRow, BorderLayout.CENTER);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 16));
        filterBar.setOpaque(false);
        filterBar.setBorder(UIScale.border(12, 0, 16, 0));

        JPanel searchWrapper = new JPanel(new BorderLayout(0, 0));
        searchWrapper.setOpaque(false);
        
        searchField = new JTextField(20);
        UIFactory.style(searchField, fontName, Font.PLAIN, 13);
        searchField.setBackground(theme.cardBackground);
        searchField.setForeground(theme.textPrimary);
        searchField.setCaretColor(theme.textPrimary);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 10),
                UIScale.border(10, 16, 10, 16)));
        searchField.putClientProperty("JTextField.placeholderText", "Mods suchen...");
        searchField.setToolTipText("Mods suchen");
        searchWrapper.add(searchField, BorderLayout.CENTER);
        
        filterBar.add(searchWrapper);
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void trigger() {
                if (debounceTimer != null) debounceTimer.stop();
                debounceTimer = new javax.swing.Timer(400, e -> {
                    currentQuery = searchField.getText().trim();
                    currentOffset = 0;
                    allHits.clear();
                    searchMods();
                });
                debounceTimer.setRepeats(false);
                debounceTimer.start();
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { trigger(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { trigger(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { trigger(); }
        });
        searchField.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    if (debounceTimer != null) debounceTimer.stop();
                    currentQuery = searchField.getText().trim();
                    currentOffset = 0;
                    allHits.clear();
                    searchMods();
                }
            }
        });
        versionFilter = new JComboBox<>(new String[]{"All Versions"});
        filterBar.add(versionFilter);
        UIFactory.styleComboBox(versionFilter, theme, fontName);
        versionFilter.addActionListener(e -> {
            String selected = (String) versionFilter.getSelectedItem();
            currentVersion = "All Versions".equals(selected) ? "" : selected;
            currentOffset = 0;
            allHits.clear();
            searchMods();
        });

        loaderFilter = new JComboBox<>(LOADERS);
        UIFactory.styleComboBox(loaderFilter, theme, fontName);
        loaderFilter.addActionListener(e -> {
            String selected = (String) loaderFilter.getSelectedItem();
            currentLoader = "All".equals(selected) ? "" : selected.toLowerCase(Locale.ROOT);
            currentOffset = 0;
            allHits.clear();
            searchMods();
        });
        filterBar.add(loaderFilter);

        sortFilter = new JComboBox<>(new String[]{"Relevance", "Downloads", "Newest", "Updated"});
        UIFactory.styleComboBox(sortFilter, theme, fontName);
        sortFilter.addActionListener(e -> {
            String selected = (String) sortFilter.getSelectedItem();
            currentSort = selected != null ? selected.toLowerCase() : "relevance";
            currentOffset = 0;
            allHits.clear();
            searchMods();
        });
        filterBar.add(sortFilter);

        header.add(filterBar, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);

        modListPanel = new JPanel();
        modListPanel.setLayout(new BoxLayout(modListPanel, BoxLayout.Y_AXIS));
        modListPanel.setOpaque(false);

        modScrollPane = new JScrollPane(modListPanel);
        UIFactory.styleScrollPane(modScrollPane, theme);
        modScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        modScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        modScrollPane.getViewport().setBackground(theme.background);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(UIScale.border(8, 0, 12, 0));

        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusPanel.setOpaque(false);
        statusLabel = new JLabel("Browse mods by category");
        UIFactory.style(statusLabel, fontName, Font.PLAIN, 12);
        statusLabel.setForeground(theme.textSecondary);
        statusPanel.add(statusLabel);

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        progressBar.setPreferredSize(UIScale.dim(80, 3));
        statusPanel.add(progressBar);
        bottomPanel.add(statusPanel, BorderLayout.WEST);

        loadMoreBtn = UIFactory.createSecondaryButton("Load More", theme, fontName);
        loadMoreBtn.setVisible(false);
        loadMoreBtn.addActionListener(e -> {
            currentOffset += PAGE_SIZE;
            searchMods(true);
        });
        bottomPanel.add(loadMoreBtn, BorderLayout.EAST);

        detailPanel = new JPanel(new BorderLayout());
        detailPanel.setOpaque(false);
        detailPanel.setBorder(UIScale.border(8, 0, 0, 0));

        JPanel listArea = new JPanel(new BorderLayout());
        listArea.setOpaque(false);
        listArea.add(modScrollPane, BorderLayout.CENTER);
        listArea.add(bottomPanel, BorderLayout.SOUTH);

        JSplitPane verticalSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, listArea, detailPanel);
        verticalSplit.setBorder(null);
        verticalSplit.setDividerSize(1);
        verticalSplit.setResizeWeight(1);
        verticalSplit.setDividerLocation(UIScale.px(400));
        verticalSplit.setEnabled(false);
        center.add(verticalSplit, BorderLayout.CENTER);

        return center;
    }

    private void loadVersions() {
        versionFilter.removeAllItems();
        versionFilter.addItem("All Versions");
        getInstalledBaseVersions().stream()
                .sorted()
                .forEach(versionFilter::addItem);
        if (!currentVersion.isEmpty()) {
            for (int i = 0; i < versionFilter.getItemCount(); i++) {
                if (versionFilter.getItemAt(i).equals(currentVersion)) {
                    versionFilter.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void searchMods() { searchMods(false); }

    private void searchMods(boolean append) {
        long requestId = ++searchRequestId;
        isLoading = true;
        progressBar.setVisible(true);
        if (!append) {
            modListPanel.removeAll();
            showModState("Searching mods...", "Loading projects from Modrinth.");
            statusLabel.setText("Searching...");
        }
        loadMoreBtn.setVisible(false);

        ModrinthApi.searchMods(currentQuery, currentLoader, currentVersion, currentCategory, currentSort, PAGE_SIZE, currentOffset)
                .thenAcceptAsync(result -> {
                    SwingUtilities.invokeLater(() -> {
                        if (requestId != searchRequestId) return;
                        isLoading = false;
                        progressBar.setVisible(false);
                        if (result.hasError()) {
                            showModState("Search failed",
                                    result.getErrorMessage() != null ? result.getErrorMessage()
                                            : "Check your internet connection and try again.");
                            statusLabel.setText("Error");
                            modListPanel.revalidate();
                            modListPanel.repaint();
                            return;
                        }
                        if (result.getHits() != null) {
                            allHits.addAll(result.getHits());
                            for (ModrinthSearchResult.Hit hit : result.getHits()) {
                                modListPanel.add(createModRow(hit));
                                modListPanel.add(Box.createVerticalStrut(UIScale.px(4)));
                            }
                        }
                        int total = allHits.size();
                        int totalHits = result.getTotalHits();
                        if (total == 0) {
                            showModState("No mods found", "Try another search or broaden the filters.");
                            statusLabel.setText("0 mods");
                        } else {
                            statusLabel.setText(total + " of " + totalHits + " mods" +
                                    (isModInstalled(result) ? "  \u2022  " + countInstalledAmongHits(allHits) + " installed" : ""));
                        }
                        loadMoreBtn.setVisible(total > 0 && total < totalHits);
                        modListPanel.revalidate();
                        modListPanel.repaint();
                    });
                }, javax.swing.SwingUtilities::invokeLater)
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> {
                        if (requestId != searchRequestId) return;
                        isLoading = false;
                        progressBar.setVisible(false);
                        showModState("Search failed", "Check your internet connection and try again.");
                        statusLabel.setText("Error");
                    });
                    return null;
                });
    }

    private int countInstalledAmongHits(List<ModrinthSearchResult.Hit> hits) {
        int count = 0;
        for (ModrinthSearchResult.Hit h : hits) { if (isModInstalled(h)) count++; }
        return count;
    }

    private boolean isModInstalled(ModrinthSearchResult result) {
        return result != null && result.getHits() != null &&
                result.getHits().stream().anyMatch(this::isModInstalled);
    }

    private JPanel createModRow(ModrinthSearchResult.Hit hit) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(theme.cardBackground);
        row.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 12),
                UIScale.border(12, 14, 12, 14)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setFocusable(true);

        JLabel iconLabel = new JLabel();
        iconLabel.setPreferredSize(UIScale.dim(40, 40));
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setBorder(UIScale.border(0, 0, 0, 12));
        if (hit.getIconUrl() != null && !hit.getIconUrl().isEmpty()) {
            loadModIcon(hit.getIconUrl(), iconLabel);
        } else {
            iconLabel.setIcon(IconGenerator.getIcon(IconGenerator.Icon.MODS, UIScale.px(30), theme.subtleText));
        }
        row.add(iconLabel, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        WrapText nameLabel = new WrapText(hit.getTitle());
        UIFactory.style(nameLabel, fontName, Font.BOLD, 13);
        nameLabel.setForeground(theme.foreground);
        nameLabel.setWrapToParentWidth(true);
        nameLabel.putClientProperty("normalFg", theme.foreground);
        nameLabel.putClientProperty("hoverFg", theme.accentColor);
        info.add(nameLabel);

        String detail = hit.getDescription() == null ? "" : hit.getDescription().trim();
        final WrapText descLabel;
        if (!detail.isEmpty()) {
            descLabel = new WrapText(detail);
            UIFactory.style(descLabel, fontName, Font.PLAIN, 11);
            descLabel.setForeground(theme.textSecondary);
            descLabel.setWrapToParentWidth(true);
            info.add(Box.createVerticalStrut(UIScale.px(4)));
            info.add(descLabel);
        } else {
            descLabel = null;
        }

        row.add(info, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.setBorder(UIScale.border(0, 12, 0, 0));

        boolean installed = isModInstalled(hit);
        if (installed) {
            JLabel badge = new JLabel("Installed");
            UIFactory.style(badge, fontName, Font.BOLD, 9);
            badge.setForeground(theme.successColor);
            badge.setBackground(new Color(theme.successColor.getRed(), theme.successColor.getGreen(), theme.successColor.getBlue(), 20));
            badge.setOpaque(true);
            badge.setBorder(new UIFactory.RoundedBorder(theme.successColor, 1, 6));
            badge.setBorder(UIScale.border(3, 8, 3, 8));
            right.add(badge);
        }

        String downloads = formatDownloads(hit.getDownloads());
        JLabel dlLabel = new JLabel(downloads + " dl");
        UIFactory.style(dlLabel, fontName, Font.PLAIN, 10);
        dlLabel.setForeground(theme.subtleText);
        right.add(dlLabel);

        row.add(right, BorderLayout.EAST);

        final WrapText fNameLabel = nameLabel;
        row.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                UIFactory.fadeBackground(row, theme.cardBackground, theme.panelBackgroundAlt);
                UIFactory.fadeForeground(fNameLabel, theme.foreground, theme.accentColor);
                if (descLabel != null) UIFactory.fadeForeground(descLabel, theme.textSecondary, theme.textPrimary);
            }
            @Override public void mouseExited(MouseEvent e) {
                UIFactory.fadeBackground(row, theme.panelBackgroundAlt, theme.cardBackground);
                UIFactory.fadeForeground(fNameLabel, theme.accentColor, theme.foreground);
                if (descLabel != null) UIFactory.fadeForeground(descLabel, theme.textPrimary, theme.textSecondary);
            }
            @Override public void mouseClicked(MouseEvent e) {
                selectMod(hit);
            }
        });
        row.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "selectMod");
        row.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "selectMod");
        row.getActionMap().put("selectMod", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                selectMod(hit);
            }
        });

        return row;
    }

    private void selectMod(ModrinthSearchResult.Hit hit) {
        selectedMod = hit;
        detailPanel.removeAll();
        detailPanel.setBackground(theme.panelBackground);
        detailPanel.setBorder(UIScale.border(12, 16, 12, 16));

        JPanel detail = new JPanel(new BorderLayout(12, 0));
        detail.setOpaque(false);

        JLabel iconLabel = new JLabel();
        iconLabel.setPreferredSize(UIScale.dim(48, 48));
        iconLabel.setVerticalAlignment(SwingConstants.TOP);
        if (hit.getIconUrl() != null && !hit.getIconUrl().isEmpty()) {
            loadModIconLarge(hit.getIconUrl(), iconLabel);
        } else {
            iconLabel.setIcon(IconGenerator.getIcon(IconGenerator.Icon.MODS, UIScale.px(40), theme.subtleText));
        }
        detail.add(iconLabel, BorderLayout.WEST);

        JPanel textArea = new JPanel();
        textArea.setLayout(new BoxLayout(textArea, BoxLayout.Y_AXIS));
        textArea.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(UIScale.px(8), 0));
        titleRow.setOpaque(false);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        WrapText titleLabel = new WrapText(hit.getTitle());
        UIFactory.style(titleLabel, fontName, Font.BOLD, 14);
        titleLabel.setForeground(theme.textPrimary);
        titleLabel.setWrapToParentWidth(true);
        titleRow.add(titleLabel, BorderLayout.CENTER);

        boolean installed = isModInstalled(hit);
        if (installed) {
            JLabel badge = new JLabel("Installed");
            UIFactory.style(badge, fontName, Font.BOLD, 8);
            badge.setForeground(theme.successColor);
            badge.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(theme.successColor, 1, 3),
                    UIScale.border(1, 5, 1, 5)));
            titleRow.add(badge, BorderLayout.EAST);
        }
        textArea.add(titleRow);

        JLabel authorLabel = new JLabel("");
        UIFactory.style(authorLabel, fontName, Font.PLAIN, 10);
        authorLabel.setForeground(theme.textSecondary);
        textArea.add(authorLabel);

        WrapText descLabel = new WrapText(hit.getDescription() == null ? "" : hit.getDescription());
        UIFactory.style(descLabel, fontName, Font.PLAIN, 11);
        descLabel.setForeground(theme.textSecondary);
        descLabel.setWrapToParentWidth(true);
        textArea.add(Box.createVerticalStrut(UIScale.px(4)));
        textArea.add(descLabel);

        JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        metaRow.setOpaque(false);

        if (hit.getLoaders() != null && !hit.getLoaders().isEmpty()) {
            String l = hit.getLoaders().stream().map(s -> s.substring(0, 1).toUpperCase() + s.substring(1))
                    .collect(Collectors.joining(", "));
            JLabel lc = new JLabel(l);
            UIFactory.style(lc, fontName, Font.PLAIN, 9);
            lc.setForeground(theme.textSecondary);
            lc.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(theme.borderColor, 1, 3),
                    UIScale.border(1, 5, 1, 5)));
            metaRow.add(lc);
        }

        JLabel dlLabel = new JLabel(formatDownloads(hit.getDownloads()) + " downloads");
        UIFactory.style(dlLabel, fontName, Font.PLAIN, 9);
        dlLabel.setForeground(theme.textSecondary);
        metaRow.add(dlLabel);

        if (hit.getClientSide() != null || hit.getServerSide() != null) {
            String side = getSideLabel(hit.getClientSide(), hit.getServerSide());
            if (!side.isEmpty()) {
                JLabel sideBadge = new JLabel(side);
                UIFactory.style(sideBadge, fontName, Font.BOLD, 9);
                sideBadge.setForeground(theme.textSecondary);
                sideBadge.setBorder(BorderFactory.createCompoundBorder(
                        new UIFactory.RoundedBorder(theme.borderColor, 1, 3),
                        UIScale.border(1, 5, 1, 5)));
                metaRow.add(sideBadge);
            }
        }

        textArea.add(Box.createVerticalStrut(UIScale.px(2)));
        textArea.add(metaRow);
        detail.add(textArea, BorderLayout.CENTER);

        JPanel actionCol = new JPanel();
        actionCol.setLayout(new BoxLayout(actionCol, BoxLayout.Y_AXIS));
        actionCol.setOpaque(false);

        JButton installBtn = UIFactory.createAccentButton("Install", theme, fontName);
        installBtn.setMaximumSize(UIScale.dim(90, 28));
        installBtn.addActionListener(e -> showVersionsForInstall(hit));
        actionCol.add(installBtn);

        if (hit.getSlug() != null) {
            actionCol.add(Box.createVerticalStrut(UIScale.px(4)));
            JButton pageBtn = new JButton("Open Page");
            UIFactory.style(pageBtn, fontName, Font.PLAIN, 10);
            pageBtn.setForeground(theme.textSecondary);
            pageBtn.setBackground(theme.comboBoxBackground);
            pageBtn.setFocusPainted(false);
            pageBtn.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(theme.borderColor, 1, 5),
                    UIScale.border(4, 10, 4, 10)));
            pageBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            pageBtn.setMaximumSize(UIScale.dim(90, 24));
            pageBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            pageBtn.addActionListener(e -> {
                try { Desktop.getDesktop().browse(new java.net.URI("https://modrinth.com/mod/" + hit.getSlug())); }
                catch (Exception ex) { NeoKitLogger.error("Failed to open URL", ex); }
            });
            actionCol.add(pageBtn);
        }

        detail.add(actionCol, BorderLayout.EAST);

        detailPanel.removeAll();
        JScrollPane detailScroll = new JScrollPane(detail);
        detailScroll.setBorder(null);
        detailScroll.getVerticalScrollBar().setUnitIncrement(16);
        detailScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        detailPanel.add(detailScroll, BorderLayout.CENTER);
        detailPanel.revalidate();
        detailPanel.repaint();

        JSplitPane parent = (JSplitPane) detailPanel.getParent();
        if (parent != null) parent.setDividerLocation(UIScale.px(320));
    }

    private void showVersionsForInstall(ModrinthSearchResult.Hit hit) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Install " + hit.getTitle(), true);
        dialog.setSize(UIScale.dim(480, 400));
        dialog.setLocationRelativeTo(this);
        ThemeManager.applyTheme(dialog);
        ThemeManager.Theme dlgTheme = ThemeManager.getCurrentTheme();

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(dlgTheme.background);
        panel.setBorder(UIScale.border(16, 16, 16, 16));

        JLabel title = new JLabel("Select a version to install");
        UIFactory.style(title, fontName, Font.BOLD, 14);
        title.setForeground(dlgTheme.textPrimary);
        panel.add(title, BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);

        JScrollPane listScroll = new JScrollPane(listPanel);
        listScroll.setBorder(null);
        listScroll.getViewport().setBackground(dlgTheme.background);
        panel.add(listScroll, BorderLayout.CENTER);

        dialog.setContentPane(panel);

        JPanel loadingPanel = new JPanel();
        loadingPanel.setLayout(new BoxLayout(loadingPanel, BoxLayout.Y_AXIS));
        loadingPanel.setOpaque(false);
        JLabel loading = new JLabel("Loading versions...");
        UIFactory.style(loading, fontName, Font.PLAIN, 12);
        loading.setForeground(dlgTheme.textSecondary);
        loadingPanel.add(loading);
        loadingPanel.add(Box.createVerticalStrut(UIScale.px(8)));
        JProgressBar loadingBar = new JProgressBar();
        loadingBar.setIndeterminate(true);
        loadingBar.setPreferredSize(UIScale.dim(200, 6));
        loadingBar.setBorderPainted(false);
        loadingBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        loadingPanel.add(loadingBar);
        listPanel.add(loadingPanel);

        String target = getSelectedInstallTarget();
        String loaderFilter = GLOBAL_MODS_TARGET.equals(target) ? currentLoader : getTargetLoader(target);
        String versionFilter = GLOBAL_MODS_TARGET.equals(target) ? currentVersion : getTargetMinecraftVersion(target);
        String loader = loaderFilter == null || loaderFilter.isEmpty() ? null : loaderFilter;
        String version = versionFilter == null || versionFilter.isEmpty() ? null : versionFilter;

        ModrinthApi.getProjectVersions(hit.getSlug(), loader, version)
                .orTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .exceptionally(ex -> {
                    NeoKitLogger.warning("Failed to load versions for " + hit.getSlug() + ": " + ex.getMessage());
                    return java.util.Collections.emptyList();
                })
                .thenAcceptAsync(versions -> {
                    SwingUtilities.invokeLater(() -> {
                        List<ModrinthVersion> sorted = new ArrayList<>(versions);
                        sorted.sort(Comparator.comparing(ModrinthVersion::getDatePublished,
                                Comparator.nullsLast(Comparator.reverseOrder())));
                        listPanel.removeAll();
                        if (sorted.isEmpty()) {
                            JLabel empty = new JLabel("No versions available");
                            UIFactory.style(empty, fontName, Font.PLAIN, 12);
                            empty.setForeground(dlgTheme.textSecondary);
                            listPanel.add(empty);
                        } else {
                            AtomicInteger shown = new AtomicInteger(0);
                            JButton loadMoreBtn = UIFactory.createSmallButton("Load older versions", dlgTheme, fontName, null);
                            loadMoreBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
                            loadMoreBtn.addActionListener(e -> {
                                renderVersionBatch(sorted, shown.get(), 40, listPanel, hit, dialog, dlgTheme, loadMoreBtn, shown);
                            });
                            renderVersionBatch(sorted, 0, 40, listPanel, hit, dialog, dlgTheme, loadMoreBtn, shown);
                        }
                        listPanel.revalidate();
                        listPanel.repaint();
                    });
                }, javax.swing.SwingUtilities::invokeLater);

        dialog.setVisible(true);
    }

    private void renderVersionBatch(List<ModrinthVersion> sorted, int start, int count,
                                    JPanel listPanel, ModrinthSearchResult.Hit hit, JDialog dialog,
                                    ThemeManager.Theme dlgTheme, JButton loadMoreBtn, AtomicInteger shown) {
        int end = Math.min(start + count, sorted.size());
        for (int i = start; i < end; i++) {
            listPanel.add(createVersionRow(sorted.get(i), hit, dialog, dlgTheme));
            listPanel.add(Box.createVerticalStrut(UIScale.px(4)));
        }
        shown.set(end);
        listPanel.remove(loadMoreBtn);
        if (end < sorted.size()) {
            listPanel.add(Box.createVerticalStrut(UIScale.px(2)));
            listPanel.add(loadMoreBtn);
        }
        listPanel.revalidate();
        listPanel.repaint();
    }

    private CompatibilityState getCompatibilityState(ModrinthVersion version) {
        if (version == null) return CompatibilityState.UNKNOWN;

        List<String> loaders = version.getLoaders();
        List<String> gameVersions = version.getGameVersions();
        boolean hasLoaderMetadata = loaders != null && !loaders.isEmpty();
        boolean hasGameMetadata = gameVersions != null && !gameVersions.isEmpty();
        if (!hasLoaderMetadata || !hasGameMetadata) return CompatibilityState.UNKNOWN;

        String target = getSelectedInstallTarget();
        String targetLoader = GLOBAL_MODS_TARGET.equals(target) ? currentLoader : getTargetLoader(target);
        String targetVersion = GLOBAL_MODS_TARGET.equals(target) ? currentVersion : getTargetMinecraftVersion(target);
        if (targetLoader != null && !targetLoader.isEmpty()
                && loaders.stream().noneMatch(loader -> loader.equalsIgnoreCase(targetLoader))) {
            return CompatibilityState.INCOMPATIBLE;
        }
        if (targetVersion != null && !targetVersion.isEmpty()
                && gameVersions.stream().noneMatch(gameVersion -> gameVersion.equalsIgnoreCase(targetVersion))) {
            return CompatibilityState.INCOMPATIBLE;
        }
        return CompatibilityState.COMPATIBLE;
    }

    private JPanel createVersionRow(ModrinthVersion ver, ModrinthSearchResult.Hit hit, JDialog parentDialog, ThemeManager.Theme dlgTheme) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setBackground(dlgTheme.cardBackground);
        row.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(dlgTheme.borderColor, 1, 6),
                UIScale.border(8, 10, 8, 10)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);

        WrapText nameLabel = new WrapText(ver.getName() + " (" + ver.getVersionNumber() + ")");
        UIFactory.style(nameLabel, fontName, Font.BOLD, 11);
        nameLabel.setForeground(dlgTheme.textPrimary);
        nameLabel.setWrapToParentWidth(true);
        infoPanel.add(nameLabel);

        String meta = String.join(", ", ver.getLoaders()) + " | " +
                String.join(", ", ver.getGameVersions().subList(0, Math.min(2, ver.getGameVersions().size())));
        WrapText metaLabel = new WrapText(meta);
        UIFactory.style(metaLabel, fontName, Font.PLAIN, 9);
        metaLabel.setForeground(dlgTheme.textSecondary);
        metaLabel.setWrapToParentWidth(true);
        infoPanel.add(metaLabel);

        row.add(infoPanel, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);

        CompatibilityState compatibility = getCompatibilityState(ver);
        JLabel compatibilityBadge = new JLabel(switch (compatibility) {
            case COMPATIBLE -> "Compatible";
            case INCOMPATIBLE -> "Incompatible";
            case UNKNOWN -> "Unknown";
        });
        UIFactory.style(compatibilityBadge, fontName, Font.BOLD, 9);
        compatibilityBadge.setForeground(switch (compatibility) {
            case COMPATIBLE -> dlgTheme.successColor;
            case INCOMPATIBLE -> dlgTheme.errorColor;
            case UNKNOWN -> dlgTheme.warningColor;
        });
        compatibilityBadge.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(dlgTheme.borderColor, 1, 4),
                UIScale.border(2, 6, 2, 6)));
        compatibilityBadge.setToolTipText(switch (compatibility) {
            case COMPATIBLE -> "Matches the selected loader and Minecraft version.";
            case INCOMPATIBLE -> "Does not match the selected loader or Minecraft version.";
            case UNKNOWN -> "Loader or Minecraft version metadata is missing.";
        });
        right.add(compatibilityBadge);

        List<ModrinthVersion.Dependency> dependencies = ver.getDependencies();
        long requiredDependencies = dependencies == null ? 0 :
                dependencies.stream()
                        .filter(dependency -> "required".equalsIgnoreCase(dependency.getDependencyType()))
                        .count();
        if (requiredDependencies > 0) {
            JLabel dependencyBadge = new JLabel(requiredDependencies + " required");
            UIFactory.style(dependencyBadge, fontName, Font.BOLD, 9);
            dependencyBadge.setForeground(dlgTheme.warningColor);
            dependencyBadge.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(dlgTheme.warningColor, 1, 4),
                    UIScale.border(2, 6, 2, 6)));
            dependencyBadge.setToolTipText("This release declares required Modrinth dependencies.");
            right.add(dependencyBadge);
        }

        if (ver.getFiles() != null && !ver.getFiles().isEmpty()) {
            ModrinthVersion.ModFile primary = ver.getFiles().stream()
                    .filter(ModrinthVersion.ModFile::isPrimary).findFirst().orElse(ver.getFiles().get(0));
            long sz = primary.getSize();
            String sizeStr = sz > 1024 * 1024 ? String.format("%.1f MB", sz / (1024.0 * 1024))
                    : String.format("%.0f KB", sz / 1024.0);
            JLabel sizeLabel = new JLabel(sizeStr);
            UIFactory.style(sizeLabel, fontName, Font.PLAIN, 9);
            sizeLabel.setForeground(dlgTheme.textSecondary);
            right.add(sizeLabel);
        }

        JButton installBtn = new JButton("Install");
        UIFactory.style(installBtn, fontName, Font.BOLD, 10);
        installBtn.setForeground(Color.WHITE);
        installBtn.setBackground(dlgTheme.accentColor);
        installBtn.setFocusPainted(false);
        installBtn.setBorder(UIScale.border(4, 12, 4, 12));
        installBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installBtn.addActionListener(e -> installMod(ver, hit, parentDialog));
        right.add(installBtn);

        row.add(right, BorderLayout.EAST);
        return row;
    }

    private void installMod(ModrinthVersion ver, ModrinthSearchResult.Hit hit, JDialog parentDialog) {
        if (ver.getFiles() == null || ver.getFiles().isEmpty()) {
            JOptionPane.showMessageDialog(parentDialog, "No files available", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String mcDir = ConfigManager.getMinecraftDirectory();
        if (mcDir == null || mcDir.isBlank()) {
            JOptionPane.showMessageDialog(parentDialog, "No Minecraft directory configured", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Path versionsDir = Paths.get(mcDir, "versions");
        String target = getSelectedInstallTarget();
        Path mcDirPath = Paths.get(mcDir);
        ModrinthVersion.ModFile primary = ver.getFiles().stream()
                .filter(ModrinthVersion.ModFile::isPrimary).findFirst().orElse(ver.getFiles().get(0));

        if (GLOBAL_MODS_TARGET.equals(target)) {
            List<String> modLoaders = ver.getLoaders();
            boolean wantsFabric = modLoaders.contains("fabric");
            if (wantsFabric && !FabricManager.hasFabricVersion(mcDirPath)) {
                int choice = JOptionPane.showConfirmDialog(parentDialog,
                        "No Fabric version is installed.\nFabric mods (e.g. ModMenu) only load in a Fabric version.\n\nInstall into the global mods folder anyway?",
                        "No Fabric Version", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) return;
            }
            finishInstallTo(ver, hit, primary, parentDialog, mcDirPath.resolve("mods"), target);
            return;
        }

        List<String> modLoaders = ver.getLoaders();
        boolean wantsFabric = modLoaders.contains("fabric");
        boolean wantsForge = modLoaders.contains("forge");
        boolean loadersUnknown = modLoaders.isEmpty();
        String targetLoader = LoaderManager.getLoaderNameFromVersion(target);
        boolean targetIsFabric = FabricManager.isFabricVersion(target, mcDirPath);
        boolean targetIsForge = "forge".equals(targetLoader);

        if ((wantsForge && targetIsForge) || (wantsFabric && targetIsFabric)
                || (wantsForge && wantsFabric && (targetIsForge || targetIsFabric))
                || loadersUnknown) {
            finishInstallTo(ver, hit, primary, parentDialog, versionsDir.resolve(target).resolve("mods"), target);
            return;
        }

        if (wantsForge && !wantsFabric) {
            int choice = JOptionPane.showConfirmDialog(parentDialog,
                    "Version \"" + target + "\" has no Forge loader installed.\n" + ver.getName()
                            + " is a Forge mod and needs a Forge version.\n\nInstall into the global mods folder instead?",
                    "Forge Required", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
            finishInstallTo(ver, hit, primary, parentDialog, mcDirPath.resolve("mods"), GLOBAL_MODS_TARGET);
            return;
        }

        if (targetIsForge || target.endsWith("-OptiFine")) {
            int choice = JOptionPane.showConfirmDialog(parentDialog,
                    "Version \"" + target + "\" has no Fabric loader installed.\nFabric mods cannot load there.\n\nInstall into the global mods folder instead?",
                    "Fabric Required", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
            finishInstallTo(ver, hit, primary, parentDialog, mcDirPath.resolve("mods"), GLOBAL_MODS_TARGET);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(parentDialog,
                "Version \"" + target + "\" has no Fabric loader installed.\nFabric mods (e.g. ModMenu) cannot load in a vanilla version.\n\nInstall Fabric for \"" + target + "\" now?",
                "Fabric Required", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        installFabricFor(target, parentDialog, fabricId ->
                finishInstallTo(ver, hit, primary, parentDialog, versionsDir.resolve(fabricId).resolve("mods"), fabricId));
    }

    private void finishInstallTo(ModrinthVersion ver, ModrinthSearchResult.Hit hit, ModrinthVersion.ModFile primary,
                                 JDialog parentDialog, Path modsDir, String target) {
        Path targetPath = modsDir.resolve(primary.getFilename());
        parentDialog.dispose();
        showInstallProgress(ver, hit, primary, targetPath, target);
    }

    private void installFabricFor(String baseVersion, JDialog parentDialog, java.util.function.Consumer<String> onReady) {
        JDialog progressDialog = new JDialog(parentDialog, "Installing Fabric Loader...", true);
        progressDialog.setSize(UIScale.dim(420, 200));
        progressDialog.setMinimumSize(UIScale.dim(320, 160));
        progressDialog.setLocationRelativeTo(parentDialog);
        ThemeManager.applyTheme(progressDialog);
        ThemeManager.Theme dlgTheme = ThemeManager.getCurrentTheme();

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(dlgTheme.background);
        panel.setBorder(UIScale.border(20, 20, 20, 20));

        JLabel title = new JLabel("Installing Fabric Loader");
        UIFactory.style(title, fontName, Font.BOLD, 14);
        title.setForeground(dlgTheme.textPrimary);
        panel.add(title, BorderLayout.NORTH);

        JPanel mid = new JPanel(new BorderLayout(0, 8));
        mid.setOpaque(false);
        WrapText sub = new WrapText("Preparing \"" + baseVersion + "-fabric\" from meta.fabricmc.net...");
        UIFactory.style(sub, fontName, Font.PLAIN, 11);
        sub.setForeground(dlgTheme.textSecondary);
        sub.setWrapToParentWidth(true);
        mid.add(sub, BorderLayout.NORTH);
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setStringPainted(true);
        UIFactory.style(bar, fontName, Font.PLAIN, 11);
        mid.add(bar, BorderLayout.SOUTH);
        panel.add(mid, BorderLayout.CENTER);

        progressDialog.setContentPane(panel);

        CompletableFuture.supplyAsync(() -> {
            try {
                Path mcDir = Paths.get(ConfigManager.getMinecraftDirectory());
                return FabricManager.prepareFabricVersion(baseVersion, mcDir);
            } catch (Exception e) {
                NeoKitLogger.error("Failed to install Fabric for " + baseVersion, e);
                return null;
            }
        }).orTimeout(10, java.util.concurrent.TimeUnit.MINUTES)
                .exceptionally(ex -> {
                    NeoKitLogger.warning("Fabric installation timed out for " + baseVersion);
                    return null;
                }).thenAcceptAsync(fabricId -> {
            progressDialog.dispose();
            if (fabricId != null) {
                refreshInstallTargets();
                installTargetSelector.setSelectedItem(fabricId);
                onReady.accept(fabricId);
            } else {
                JOptionPane.showMessageDialog(parentDialog,
                        "Failed to install Fabric for \"" + baseVersion + "\".\nCheck the launcher log for details.",
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }, javax.swing.SwingUtilities::invokeLater);

        progressDialog.setVisible(true);
    }

    private void showInstallProgress(ModrinthVersion ver, ModrinthSearchResult.Hit hit,
                                     ModrinthVersion.ModFile primary, Path targetPath, String target) {
        JDialog progressDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                "Installing " + hit.getTitle(), true);
        progressDialog.setSize(UIScale.dim(480, 260));
        progressDialog.setMinimumSize(UIScale.dim(360, 220));
        progressDialog.setLocationRelativeTo(this);
        ThemeManager.applyTheme(progressDialog);
        ThemeManager.Theme dlgTheme = ThemeManager.getCurrentTheme();

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(dlgTheme.background);
        panel.setBorder(UIScale.border(20, 20, 20, 20));

        WrapText title = new WrapText("Installing " + hit.getTitle());
        UIFactory.style(title, fontName, Font.BOLD, 14);
        title.setForeground(dlgTheme.textPrimary);
        title.setWrapToParentWidth(true);
        panel.add(title, BorderLayout.NORTH);

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);

        WrapText fileLabel = new WrapText(primary.getFilename());
        UIFactory.style(fileLabel, fontName, Font.PLAIN, 11);
        fileLabel.setForeground(dlgTheme.textSecondary);
        fileLabel.setWrapToParentWidth(true);
        infoPanel.add(fileLabel);

        WrapText targetLabel = new WrapText("to " + target);
        UIFactory.style(targetLabel, fontName, Font.PLAIN, 11);
        targetLabel.setForeground(dlgTheme.textSecondary);
        targetLabel.setWrapToParentWidth(true);
        infoPanel.add(targetLabel);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(8)));

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(0);
        bar.setIndeterminate(true);
        bar.setStringPainted(true);
        UIFactory.style(bar, fontName, Font.PLAIN, 11);
        infoPanel.add(bar);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(4)));

        JLabel statusLabel = new JLabel("Preparing download...");
        UIFactory.style(statusLabel, fontName, Font.PLAIN, 11);
        statusLabel.setForeground(dlgTheme.textSecondary);
        infoPanel.add(statusLabel);

        panel.add(infoPanel, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancelBtn = UIFactory.createSmallButton("Cancel", dlgTheme, fontName, null);
        actions.add(cancelBtn);
        panel.add(actions, BorderLayout.SOUTH);

        progressDialog.setContentPane(panel);

        AtomicBoolean cancelled = new AtomicBoolean(false);
        AtomicLong lastUpdate = new AtomicLong(0);
        AtomicLong knownTotal = new AtomicLong(primary.getSize());
        AtomicLong downloaded = new AtomicLong(0);

        cancelBtn.addActionListener(e -> cancelled.set(true));

        String expectedSha1 = primary.getHashes() != null ? primary.getHashes().get("sha1") : null;
        ModrinthApi.downloadFile(primary.getUrl(), targetPath, (d, total) -> {
            if (cancelled.get()) return false;
            if (total > 0) knownTotal.set(total);
            downloaded.set(d);
            long now = System.currentTimeMillis();
            if (now - lastUpdate.get() < 80) return true;
            lastUpdate.set(now);
            SwingUtilities.invokeLater(() -> {
                long t = knownTotal.get();
                long dd = downloaded.get();
                if (t > 0) {
                    bar.setIndeterminate(false);
                    int pct = (int) ((dd * 100) / t);
                    bar.setValue(Math.min(100, pct));
                    statusLabel.setText(formatBytes(dd) + " / " + formatBytes(t));
                } else {
                    statusLabel.setText("Downloading... " + formatBytes(dd));
                }
            });
            return true;
        }, expectedSha1).thenAcceptAsync(success -> {
            SwingUtilities.invokeLater(() -> {
                progressDialog.dispose();
                if (success && !cancelled.get()) {
                    registerModrinthMod(targetPath, primary, target);
                }
                scanInstalledMods();
                refreshList();
                if (cancelled.get()) {
                    statusLabel.setText("Install cancelled: " + hit.getTitle());
                } else if (success) {
                    JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
                            "Successfully installed " + hit.getTitle() + "\n" + primary.getFilename() + "\nto " + target,
                            "Installed", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
                            "Failed to download " + hit.getTitle(), "Error", JOptionPane.ERROR_MESSAGE);
                }
                selectedMod = null;
                detailPanel.removeAll();
                detailPanel.revalidate();
                detailPanel.repaint();
            });
        }, javax.swing.SwingUtilities::invokeLater);

        progressDialog.setVisible(true);
    }

    private static String getSideLabel(String clientSide, String serverSide) {
        boolean client = "required".equalsIgnoreCase(clientSide)
                || "optional".equalsIgnoreCase(clientSide);
        boolean server = "required".equalsIgnoreCase(serverSide)
                || "optional".equalsIgnoreCase(serverSide);
        if (client && server) return "Client + Server";
        if (client) return "Client";
        if (server) return "Server";
        return "";
    }

    private String formatBytes(long bytes) {
        if (bytes >= 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        if (bytes >= 1024) return String.format("%.1f KB", bytes / 1024.0);
        return bytes + " B";
    }

    private void showModState(String title, String description) {
        modListPanel.removeAll();
        JPanel state = new JPanel();
        state.setLayout(new BoxLayout(state, BoxLayout.Y_AXIS));
        state.setOpaque(false);
        state.setAlignmentX(Component.CENTER_ALIGNMENT);
        state.setBorder(UIScale.border(48, 24, 48, 24));

        JLabel titleLabel = new JLabel(title);
        UIFactory.style(titleLabel, fontName, Font.BOLD, 16);
        titleLabel.setForeground(theme.textPrimary);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        state.add(titleLabel);

        if (description != null && !description.isEmpty()) {
            state.add(Box.createVerticalStrut(UIScale.px(6)));
            JLabel descriptionLabel = new JLabel(description);
            UIFactory.style(descriptionLabel, fontName, Font.PLAIN, 12);
            descriptionLabel.setForeground(theme.textSecondary);
            descriptionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            state.add(descriptionLabel);
        }

        modListPanel.add(state);
        modListPanel.revalidate();
        modListPanel.repaint();
    }

    private void refreshList() {
        modListPanel.removeAll();
        for (ModrinthSearchResult.Hit hit : allHits) {
            modListPanel.add(createModRow(hit));
            modListPanel.add(Box.createVerticalStrut(UIScale.px(4)));
        }
        modListPanel.revalidate();
        modListPanel.repaint();
    }

    private void openSelectedModsFolder() {
        String mcDir = ConfigManager.getMinecraftDirectory();
        if (mcDir == null || mcDir.isBlank()) {
            JOptionPane.showMessageDialog(this, "No Minecraft directory configured", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String target = getSelectedInstallTarget();
        Path modsDir = GLOBAL_MODS_TARGET.equals(target)
                ? Paths.get(mcDir).resolve("mods")
                : Paths.get(mcDir, "versions", target, "mods");
        try {
            Files.createDirectories(modsDir);
            PlatformPaths.openPath(modsDir);
        } catch (Exception e) {
            NeoKitLogger.error("Could not open mods folder " + modsDir, e);
            JOptionPane.showMessageDialog(this, "Could not open mods folder:\n" + modsDir + "\n\n" + e.getMessage(),
                    "Mods Folder", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void installLocalMod() {
        File file = PlatformFileChooser.chooseFile(this, "Mod-Datei auswählen (.jar oder .zip)",
                new javax.swing.filechooser.FileNameExtensionFilter("Mod-Dateien (*.jar, *.zip)", "jar", "zip"), null);
        if (file == null) return;
        Path source = file.toPath();

        JDialog busy = showBusyDialog("Mod validieren...", "Lese Mod-Metadaten aus " + file.getName());
        CompletableFuture.supplyAsync(() -> {
            try {
                return ModPipeline.readSource(source);
            } catch (ModPipeline.ModInstallException e) {
                NeoKitLogger.warning("Mod validation failed: " + e.getMessage());
                return null;
            }
        }, ShutdownManager.getInstance().getExecutorService()).thenAcceptAsync(meta -> {
            busy.dispose();
            if (meta == null) {
                JOptionPane.showMessageDialog(this,
                        "Die Datei konnte nicht als Mod erkannt werden.\n"
                                + "Gültig sind .jar/.zip-Dateien mit mods.toml, fabric.mod.json, quilt.mod.json oder mcmod.info.",
                        "Mod nicht erkannt", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (meta.isOptifineInstaller()) {
                JOptionPane.showMessageDialog(this,
                        "Das ist ein OptiFine-Installer.\nOptiFine wird über den OptiFine-Flow installiert – die gepatchte Version (z. B. 1.20.1-OptiFine) wird beim Aktivieren automatisch erstellt.",
                        "OptiFine erkannt", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            proceedLocalInstall(source, meta);
        }, javax.swing.SwingUtilities::invokeLater);
    }

    private void proceedLocalInstall(Path source, ModMeta meta) {
        String mcDir = ConfigManager.getMinecraftDirectory();
        if (mcDir == null || mcDir.isBlank()) {
            JOptionPane.showMessageDialog(this, "No Minecraft directory configured", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String target = getSelectedInstallTarget();
        Path mcDirPath = Paths.get(mcDir);
        Path targetModsDir = GLOBAL_MODS_TARGET.equals(target)
                ? mcDirPath.resolve("mods")
                : mcDirPath.resolve("versions").resolve(target).resolve("mods");

        if (!targetSupportsLoader(meta, target, mcDirPath)) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Version \"" + target + "\" ist für den Loader \"" + meta.getPrimaryLoader() + "\" nicht geeignet.\n\nIn den globalen Mods-Ordner installieren?",
                    "Loader-Kompatibilität", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
            target = GLOBAL_MODS_TARGET;
            targetModsDir = mcDirPath.resolve("mods");
        }
        String mcVersion = GLOBAL_MODS_TARGET.equals(target) ? "" : getTargetMinecraftVersion(target);
        final Path installDir = targetModsDir;
        final String installMcVersion = mcVersion;

        JDialog busy = showBusyDialog("Installiere " + meta.getName() + "...", "Kopiere nach " + targetModsDir);
        CompletableFuture.supplyAsync(() -> {
            try {
                return ModPipeline.installLocal(source, installDir, installMcVersion);
            } catch (ModPipeline.ModInstallException e) {
                NeoKitLogger.warning("Local install failed: " + e.getMessage());
                return null;
            }
        }, ShutdownManager.getInstance().getExecutorService()).thenAcceptAsync(result -> {
            busy.dispose();
            scanInstalledMods();
            refreshList();
            if (result == null) {
                JOptionPane.showMessageDialog(this,
                        "Die Mod konnte nicht installiert werden.\nDetails im Launcher-Log.",
                        "Installation fehlgeschlagen", JOptionPane.ERROR_MESSAGE);
                return;
            }
            StringBuilder msg = new StringBuilder("Mod erfolgreich installiert:\n" + result.getFileName());
            if (result.hasWarnings()) {
                msg.append("\n\nHinweise:");
                for (String w : result.getWarnings()) msg.append("\n - ").append(w);
            }
            JOptionPane.showMessageDialog(this, msg.toString(), "Installiert", JOptionPane.INFORMATION_MESSAGE);
        }, javax.swing.SwingUtilities::invokeLater);
    }

    private void refreshInstallTargets() {
        if (installTargetSelector == null) return;
        Object previousSelection = installTargetSelector.getSelectedItem();
        String previousTarget = previousSelection instanceof String target ? target : null;
        List<String> targets = new ArrayList<>();
        String mcDir = ConfigManager.getMinecraftDirectory();
        if (mcDir != null && !mcDir.isBlank()) {
            Path versionsDir = Paths.get(mcDir, "versions");
            if (Files.isDirectory(versionsDir)) {
                try (var stream = Files.list(versionsDir)) {
                    targets = stream.filter(Files::isDirectory)
                            .filter(path -> Files.isRegularFile(
                                    path.resolve(path.getFileName().toString() + ".json")))
                            .map(path -> path.getFileName().toString())
                            .sorted()
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    NeoKitLogger.warning("Failed to load installed versions for mod target selector: " + e.getMessage());
                }
            }
        }
        targets.add(GLOBAL_MODS_TARGET);

        installTargetSelector.removeAllItems();
        targets.forEach(installTargetSelector::addItem);
        if (targets.contains(previousTarget)) {
            installTargetSelector.setSelectedItem(previousTarget);
        } else {
            Optional<String> loaderTarget = targets.stream()
                    .filter(target -> !GLOBAL_MODS_TARGET.equals(target))
                    .filter(target -> LoaderManager.isLoaderVersion(target, Paths.get(mcDir)))
                    .findFirst();
            String preferred = loaderTarget.orElse(
                    targets.size() > 1 ? targets.get(0) : GLOBAL_MODS_TARGET);
            installTargetSelector.setSelectedItem(preferred);
        }
    }

    private String getSelectedInstallTarget() {
        if (installTargetSelector == null) return GLOBAL_MODS_TARGET;
        Object selected = installTargetSelector.getSelectedItem();
        return selected instanceof String target ? target : GLOBAL_MODS_TARGET;
    }

    private String getTargetLoader(String target) {
        String loader = LoaderManager.getLoaderNameFromVersion(target);
        String mcDir = ConfigManager.getMinecraftDirectory();
        if (loader == null && mcDir != null && !mcDir.isBlank()
                && FabricManager.isFabricVersion(target, Paths.get(mcDir))) {
            loader = "fabric";
        }
        return loader;
    }

    private String getTargetMinecraftVersion(String target) {
        return ModPipeline.baseMinecraftVersion(target);
    }

    private boolean targetSupportsLoader(ModMeta meta, String target, Path mcDirPath) {
        List<String> loaders = meta.getLoaders();
        if (loaders.isEmpty() || loaders.contains(ModMeta.LOADER_UNKNOWN)) return true;
        if (GLOBAL_MODS_TARGET.equals(target)) return true;
        String lowerTarget = target.toLowerCase(Locale.ROOT);
        String targetLoader = LoaderManager.getLoaderNameFromVersion(target);
        boolean targetIsFabric = FabricManager.isFabricVersion(target, mcDirPath);
        String loader = meta.getPrimaryLoader();
        if (ModMeta.LOADER_FORGE.equals(loader) || ModMeta.LOADER_NEOFORGE.equals(loader)) {
            if (ModMeta.LOADER_NEOFORGE.equals(loader)) {
                return lowerTarget.contains("-neoforge") || lowerTarget.contains("neoforge");
            }
            return "forge".equals(targetLoader) || lowerTarget.contains("-forge");
        }
        if (ModMeta.LOADER_FABRIC.equals(loader) || ModMeta.LOADER_QUILT.equals(loader)) {
            if (ModMeta.LOADER_QUILT.equals(loader)) {
                return lowerTarget.contains("-quilt") || lowerTarget.contains("quilt") || targetIsFabric;
            }
            return targetIsFabric;
        }
        return true;
    }

    private JDialog showBusyDialog(String title, String text) {
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dlg.setSize(UIScale.dim(420, 180));
        dlg.setMinimumSize(UIScale.dim(320, 140));
        dlg.setLocationRelativeTo(this);
        ThemeManager.applyTheme(dlg);
        ThemeManager.Theme dlgTheme = ThemeManager.getCurrentTheme();
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(dlgTheme.background);
        panel.setBorder(UIScale.border(20, 20, 20, 20));
        WrapText lbl = new WrapText(text);
        UIFactory.style(lbl, fontName, Font.PLAIN, 11);
        lbl.setForeground(dlgTheme.textSecondary);
        lbl.setWrapToParentWidth(true);
        panel.add(lbl, BorderLayout.NORTH);
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        UIFactory.style(bar, fontName, Font.PLAIN, 11);
        panel.add(bar, BorderLayout.CENTER);
        dlg.setContentPane(panel);
        dlg.setVisible(true);
        return dlg;
    }

    private void registerModrinthMod(Path jarFile, ModrinthVersion.ModFile primary, String target) {
        Path targetModsDir = jarFile.getParent();
        String mcVersion = GLOBAL_MODS_TARGET.equals(target) ? "" : ModPipeline.baseMinecraftVersion(target);
        String url = primary.getUrl();
        CompletableFuture.supplyAsync(() -> {
            try {
                return ModPipeline.registerDownloaded(jarFile, targetModsDir, mcVersion, ModRegistry.SOURCE_MODRINTH, url);
            } catch (Exception e) {
                NeoKitLogger.warning("Modrinth registry update failed: " + e.getMessage());
                return null;
            }
        }, ShutdownManager.getInstance().getExecutorService()).thenAcceptAsync(result -> {
            if (result != null && (result.hasWarnings() || !result.getErrors().isEmpty())) {
                StringBuilder msg = new StringBuilder("Installiert, aber Hinweise zu \"" + result.getFileName() + "\":");
                for (String w : result.getWarnings()) msg.append("\n - ").append(w);
                for (String e : result.getErrors()) msg.append("\n - ").append(e);
                JOptionPane.showMessageDialog(this, msg.toString(), "Installationshinweise", JOptionPane.WARNING_MESSAGE);
            }
        }, javax.swing.SwingUtilities::invokeLater);
    }

    private void loadModIcon(String url, JLabel label) {
        CompletableFuture.supplyAsync(() -> {
            try {
                var req = java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create(url))
                        .timeout(java.time.Duration.ofSeconds(10)).GET().build();
                var res = ModrinthApi.getHttpClient().send(req, java.net.http.HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() == 200) {
                    java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(res.body());
                    if (img != null) {
                        java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(36, 36, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                        java.awt.Graphics2D g = scaled.createGraphics();
                        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g.drawImage(img, 0, 0, 36, 36, null);
                        g.dispose();
                        return scaled;
                    }
                }
            } catch (Exception ignored) {}
            return null;
        }).thenAcceptAsync(img -> {
            if (img != null) label.setIcon(new ImageIcon(img));
            else label.setIcon(IconGenerator.getIcon(IconGenerator.Icon.MODS, UIScale.px(28), theme.subtleText));
        }, javax.swing.SwingUtilities::invokeLater);
    }

    private void loadModIconLarge(String url, JLabel label) {
        CompletableFuture.supplyAsync(() -> {
            try {
                var req = java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create(url))
                        .timeout(java.time.Duration.ofSeconds(10)).GET().build();
                var res = ModrinthApi.getHttpClient().send(req, java.net.http.HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() == 200) {
                    java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(res.body());
                    if (img != null) {
                        java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(48, 48, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                        java.awt.Graphics2D g = scaled.createGraphics();
                        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g.drawImage(img, 0, 0, 48, 48, null);
                        g.dispose();
                        return scaled;
                    }
                }
            } catch (Exception ignored) {}
            return null;
        }).thenAcceptAsync(img -> {
            if (img != null) label.setIcon(new ImageIcon(img));
            else label.setIcon(IconGenerator.getIcon(IconGenerator.Icon.MODS, UIScale.px(40), theme.subtleText));
        }, javax.swing.SwingUtilities::invokeLater);
    }

    private static String stripSuffix(String versionId) { return versionId.replaceAll("-.*$", ""); }
    private static Set<String> getInstalledBaseVersions() {
        Set<String> versions = new HashSet<>();
        try {
            String mcDir = ConfigManager.getMinecraftDirectory();
            if (mcDir == null) return versions;
            Path versionsDir = Paths.get(mcDir, "versions");
            if (Files.exists(versionsDir)) {
                try (var stream = Files.list(versionsDir)) {
                    stream.filter(Files::isDirectory).map(p -> stripSuffix(p.getFileName().toString()))
                            .filter(v -> !v.isEmpty()).forEach(versions::add);
                }
            }
        } catch (Exception ignored) {}
        return versions;
    }
    private String formatDownloads(int downloads) {
        if (downloads >= 1_000_000) return String.format("%.1fM", downloads / 1_000_000.0);
        if (downloads >= 1_000) return String.format("%.1fK", downloads / 1_000.0);
        return String.valueOf(downloads);
    }
}
