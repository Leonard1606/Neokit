package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.launcher_core.GameLauncher;
import de.neokit.launcher.launcher_core.JavaDetector;
import de.neokit.launcher.loader.InstalledLoader;
import de.neokit.launcher.loader.LoaderManager;
import de.neokit.launcher.loader.LoaderType;
import de.neokit.launcher.optifine.OptifineManager;
import de.neokit.launcher.ui.DesignSystem;
import de.neokit.launcher.ui.auth.AuthDialog;
import de.neokit.launcher.ui.auth.AuthManager;
import de.neokit.launcher.ui.home.HomePanel;
import de.neokit.launcher.ui.performance.PerformancePanel;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;
import de.neokit.launcher.version_manager.Version;
import de.neokit.launcher.version_manager.VersionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.event.WindowEvent;
import java.awt.*;
import java.awt.event.AWTEventListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class MainWindow extends JFrame {
    private static final int SIDEBAR_WIDTH = 200;
    private static final int CARD_MIN_WIDTH = 220;
    private static final int CARD_HEIGHT = 112;
    private static final int CARD_GAP = 16;

    private JPanel contentContainer;
    private JLayeredPane contentLayeredPane;
    private CardLayout contentLayout;
    private HomePanel homePanel;
    private JPanel versionsPanel, skinsPanel, performancePanel, modsPanel, updateStatusPanel;
    private JList<Version> versionList;
    private DefaultListModel<Version> versionListModel;
    private VersionCardRenderer versionCardRenderer;
    private JLabel statusLabel, javaLabel, userLabel;
    private JProgressBar progressBar;
    private JScrollPane contentScroll;
    private String detectedJavaPath = "";
    private Version selectedVersion = null;
    private boolean launching;
    private JPanel[] sidebarItems;
    private JPanel[] sidebarStrips;
    private JLabel[] sidebarIconLabels;
    private JLabel[] sidebarTextLabels;
    private int activeSidebarIndex = 0;

    private JButton playButton, logoutButton;
    private JCheckBox optifineCheckbox;
    private JTextField searchField;
    private JToggleButton hideSnapshotsBtn;
    private boolean hideSnapshots = false;
    private List<Version> allVersions = List.of();

    public MainWindow() {
        // Remove default title bar
        setUndecorated(true);
        
        setTitle("NeoKit Launcher");
        setIconImages(IconGenerator.getAppIcons());
        setSize(UIScale.dim(1200, 780));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setMinimumSize(UIScale.dim(760, 520));

        UIScale.attachResizeListener(this);

        ThemeManager.applyTheme(this);
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();

        // Main container with rounded corners
        JPanel rootPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(theme.background);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 
                    DesignSystem.Radii.WINDOW_RADIUS, DesignSystem.Radii.WINDOW_RADIUS);
                g2.dispose();
            }
        };
        rootPanel.setOpaque(false);
        setContentPane(rootPanel);

        // Add custom title bar
        TitleBar titleBar = new TitleBar(this, theme, fontName);
        rootPanel.add(titleBar, BorderLayout.NORTH);

        // Main content panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(theme.background);
        mainPanel.setBorder(UIFactory.border(0, 0, 0, 0));

        JPanel sidebar = createSidebar(theme, fontName);
        mainPanel.add(sidebar, BorderLayout.WEST);

        contentContainer = new JPanel();
        contentLayout = new CardLayout();
        contentContainer.setLayout(contentLayout);
        contentContainer.setBackground(theme.background);

        homePanel = new HomePanel(theme, fontName, new HomePanel.Callbacks() {
            @Override public void onLaunch() {
                onLaunchClicked();
            }
            @Override public void onRefresh() {
                loadVersions();
            }
            @Override public void onVersionSelected(Version v) {
                selectedVersion = v;
                ConfigManager.setLastVersion(v.getId());
                updateLaunchButtonState();
            }
            @Override public void onQuickPlay(Version v) {
                selectedVersion = v;
                ConfigManager.setLastVersion(v.getId());
                onLaunchClicked();
            }
        });
        homePanel.setName("home");
        versionsPanel = createVersionsPanel(theme, fontName);
        versionsPanel.setName("versions");
        modsPanel = new ModsPanel(theme, fontName);
        modsPanel.setName("mods");
        skinsPanel = new SkinsPanel(theme, fontName);
        skinsPanel.setName("skins");
        performancePanel = new PerformancePanel(theme, fontName);
        performancePanel.setName("performance");
        updateStatusPanel = new UpdateStatusPanel(theme, fontName, message ->
                SwingUtilities.invokeLater(() -> {
                    if (isShowing()) {
                        ToastNotification.show(this, message, ToastNotification.Type.WARNING);
                    }
                }));
        updateStatusPanel.setName("update-status");

        contentContainer.add(homePanel, "home");
        contentContainer.add(versionsPanel, "versions");
        contentContainer.add(modsPanel, "mods");
        contentContainer.add(skinsPanel, "skins");
        contentContainer.add(performancePanel, "performance");
        contentContainer.add(updateStatusPanel, "update-status");

        contentLayeredPane = new JLayeredPane();
        contentContainer.setBounds(0, 0, 1, 1);
        contentLayeredPane.add(contentContainer, JLayeredPane.DEFAULT_LAYER);
        contentLayeredPane.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                Dimension size = contentLayeredPane.getSize();
                contentContainer.setBounds(0, 0, size.width, size.height);
            }
        });

        mainPanel.add(contentLayeredPane, BorderLayout.CENTER);

        JPanel bottomBar = createBottomBar(theme, fontName);
        mainPanel.add(bottomBar, BorderLayout.SOUTH);

        rootPanel.add(mainPanel, BorderLayout.CENTER);

        installWindowResizeHandler();

        loadVersions();
        updateJavaStatus();
        updateUserLabel();
    }

    private JPanel createSidebar(ThemeManager.Theme theme, String fontName) {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(theme.sidebarBackground);
        sidebar.setPreferredSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH), 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, theme.borderColor));

        JPanel logoPanel = new JPanel(new BorderLayout(UIScale.px(12), 0));
        logoPanel.setBackground(theme.sidebarBackground);
        logoPanel.setBorder(UIScale.border(18, 18, 16, 18));
        logoPanel.setMaximumSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH), 76));
        JLabel logo = new JLabel(IconGenerator.getIcon(IconGenerator.Icon.LOGO, UIScale.px(26), theme.accentColor));
        logoPanel.add(logo, BorderLayout.WEST);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandName = UIFactory.label("NeoKit", fontName, Font.BOLD, 17);
        brandName.setForeground(theme.titleColor);
        JLabel brandCaption = UIFactory.label("MINECRAFT LAUNCHER", fontName, Font.BOLD, 9);
        brandCaption.setForeground(theme.subtleText);
        brandText.add(brandName);
        brandText.add(Box.createVerticalStrut(UIScale.px(2)));
        brandText.add(brandCaption);
        logoPanel.add(brandText, BorderLayout.CENTER);
        sidebar.add(logoPanel);

        sidebar.add(Box.createVerticalStrut(UIScale.px(18)));
        JLabel libraryLabel = UIFactory.label("LIBRARY", fontName, Font.BOLD, 11);
        libraryLabel.setForeground(theme.titleColor);
        libraryLabel.setBorder(UIScale.border(0, 0, 10, 0));
        libraryLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        libraryLabel.setHorizontalAlignment(SwingConstants.CENTER);
        libraryLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, libraryLabel.getPreferredSize().height));
        sidebar.add(libraryLabel);

        String[] navNames = {"Home", "Versions", "Mods", "Skins", "Performance", "System Status", "Settings"};
        IconGenerator.Icon[] navIcons = {
            IconGenerator.Icon.HOME, IconGenerator.Icon.VERSIONS,
            IconGenerator.Icon.MODS, IconGenerator.Icon.SKINS,
            IconGenerator.Icon.PERFORMANCE, IconGenerator.Icon.SYSTEM_INFO, IconGenerator.Icon.SETTINGS
        };

        sidebarItems = new JPanel[navNames.length];
        sidebarStrips = new JPanel[navNames.length];
        sidebarIconLabels = new JLabel[navNames.length];
        sidebarTextLabels = new JLabel[navNames.length];

        for (int i = 0; i < navNames.length; i++) {
            if (i == 6) {
                sidebar.add(Box.createVerticalStrut(UIScale.px(16)));
                JLabel settingsLabel = UIFactory.label("PREFERENCES", fontName, Font.BOLD, 11);
                settingsLabel.setForeground(theme.titleColor);
                settingsLabel.setBorder(UIScale.border(0, 0, 10, 0));
                settingsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                settingsLabel.setHorizontalAlignment(SwingConstants.CENTER);
                settingsLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, settingsLabel.getPreferredSize().height));
                sidebar.add(settingsLabel);
            }
            final int idx = i;
            boolean active = i == 0;

            JPanel itemWrapper = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    if (activeSidebarIndex == idx) {
                        g2.setPaint(new GradientPaint(0, 0, theme.accentGradientStart, getWidth(), 0, theme.accentGradientEnd));
                    } else {
                        g2.setColor(getBackground());
                    }
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), UIScale.px(10), UIScale.px(10));
                    g2.dispose();
                }
            };
            itemWrapper.setBackground(active ? theme.sidebarActive : theme.sidebarBackground);
            itemWrapper.setOpaque(false);
            itemWrapper.setMaximumSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH - 16), 44));
            itemWrapper.setPreferredSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH - 16), 44));
            itemWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
            itemWrapper.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            UIFactory.GradientBar strip = new UIFactory.GradientBar(
                    theme.accentGradientStart, theme.accentGradientEnd, true);
            strip.setPreferredSize(UIScale.dim(4, 42));
            strip.setVisible(active);
            sidebarStrips[i] = strip;
            itemWrapper.add(strip, BorderLayout.WEST);

            JPanel itemContent = new JPanel(new BorderLayout(UIScale.px(12), 0));
            itemContent.setOpaque(false);
            itemContent.setBorder(UIScale.border(0, 14, 0, 12));

            JLabel iconLabel = new JLabel();
            iconLabel.setIcon(IconGenerator.getIcon(navIcons[i], UIScale.px(18), active ? Color.WHITE : theme.subtleText));
            iconLabel.setVerticalAlignment(SwingConstants.CENTER);

            JLabel textLabel = new JLabel(navNames[i]);
            UIFactory.style(textLabel, fontName, Font.PLAIN, 12);
            textLabel.setForeground(active ? Color.WHITE : theme.subtleText);
            textLabel.setVerticalAlignment(SwingConstants.CENTER);

            itemContent.add(iconLabel, BorderLayout.WEST);
            itemContent.add(textLabel, BorderLayout.CENTER);
            itemWrapper.add(itemContent, BorderLayout.CENTER);

            sidebarIconLabels[i] = iconLabel;
            sidebarTextLabels[i] = textLabel;

            MouseAdapter navHover = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    if (idx != activeSidebarIndex) {
                        itemWrapper.setBackground(theme.sidebarHover);
                        iconLabel.setIcon(IconGenerator.getIcon(navIcons[idx], UIScale.px(18), theme.foreground));
                        textLabel.setForeground(theme.foreground);
                    }
                }
                @Override public void mouseExited(MouseEvent e) {
                    if (idx != activeSidebarIndex) {
                        itemWrapper.setBackground(theme.sidebarBackground);
                        iconLabel.setIcon(IconGenerator.getIcon(navIcons[idx], UIScale.px(18), theme.subtleText));
                        textLabel.setForeground(theme.subtleText);
                    }
                }
                @Override public void mouseClicked(MouseEvent e) {
                    setActiveSidebar(idx);
                }
            };
            itemWrapper.addMouseListener(navHover);
            itemContent.addMouseListener(navHover);
            iconLabel.addMouseListener(navHover);
            textLabel.addMouseListener(navHover);
            sidebarItems[i] = itemWrapper;
            sidebar.add(itemWrapper);
            sidebar.add(Box.createVerticalStrut(UIScale.px(4)));
        }

        sidebar.add(Box.createVerticalGlue());

        return sidebar;
    }

    private void setActiveSidebar(int idx) {
        if (idx == activeSidebarIndex) return;
        if (idx == 6) {
            new SettingsDialog(this).setVisible(true);
            return;
        }
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        JPanel oldItem = sidebarItems[activeSidebarIndex];
        oldItem.setBackground(theme.sidebarBackground);
        sidebarStrips[activeSidebarIndex].setVisible(false);
        sidebarIconLabels[activeSidebarIndex].setIcon(IconGenerator.getIcon(getNavIcon(activeSidebarIndex), UIScale.px(18), theme.subtleText));
        sidebarTextLabels[activeSidebarIndex].setForeground(theme.subtleText);

        int oldIdx = activeSidebarIndex;
        activeSidebarIndex = idx;

        JPanel newItem = sidebarItems[idx];
        newItem.setBackground(theme.sidebarActive);
        sidebarStrips[idx].setVisible(true);
        sidebarIconLabels[idx].setIcon(IconGenerator.getIcon(getNavIcon(idx), UIScale.px(18), Color.WHITE));
        sidebarTextLabels[idx].setForeground(Color.WHITE);

        String[] panelNames = {"home", "versions", "mods", "skins", "performance", "update-status"};
        int direction = idx > oldIdx ? -1 : 1;
        UIFactory.slideTransition(contentLayeredPane, contentContainer, contentLayout, panelNames[idx], direction);
    }

    private IconGenerator.Icon getNavIcon(int idx) {
        return switch (idx) {
            case 0 -> IconGenerator.Icon.HOME;
            case 1 -> IconGenerator.Icon.VERSIONS;
            case 2 -> IconGenerator.Icon.MODS;
            case 3 -> IconGenerator.Icon.SKINS;
            case 4 -> IconGenerator.Icon.PERFORMANCE;
            case 5 -> IconGenerator.Icon.SYSTEM_INFO;
            case 6 -> IconGenerator.Icon.SETTINGS;
            default -> IconGenerator.Icon.HOME;
        };
    }

    private JPanel createVersionsPanel(ThemeManager.Theme theme, String fontName) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(theme.background);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(theme.background);
        header.setBorder(new EmptyBorder(24, UIFactory.PANEL_PADDING, 14, UIFactory.PANEL_PADDING));

        JLabel title = new JLabel("Version Selection");
        UIFactory.style(title, fontName, Font.BOLD, 22);
        title.setForeground(theme.titleColor);
        header.add(title, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);

        JButton importBtn = UIFactory.createAccentButton("+ Import", theme, fontName);
        importBtn.setBorder(UIScale.border(8, 16, 8, 16));
        importBtn.setToolTipText("Import a custom Minecraft version from a .jar file");
        importBtn.addActionListener(e -> showImportVersionDialog());
        controls.add(importBtn);

        JButton loaderBtn = UIFactory.createAccentButton("+ Loader", theme, fontName);
        loaderBtn.setBorder(UIScale.border(8, 16, 8, 16));
        loaderBtn.setToolTipText("Install a mod loader (Fabric, Quilt, Forge) for a version");
        loaderBtn.addActionListener(e -> showInstallLoaderDialog("fabric"));
        controls.add(loaderBtn);

        hideSnapshotsBtn = new JToggleButton("Snapshots");
        UIFactory.style(hideSnapshotsBtn, fontName, Font.PLAIN, 12);
        hideSnapshotsBtn.setSelected(false);
        hideSnapshotsBtn.setToolTipText("Toggle snapshot version visibility");
        hideSnapshotsBtn.setFocusPainted(false);
        hideSnapshotsBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        hideSnapshotsBtn.setBorder(UIScale.border(8, 14, 8, 14));
        hideSnapshotsBtn.setBackground(theme.buttonBackground);
        hideSnapshotsBtn.setForeground(theme.foreground);
        hideSnapshotsBtn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (!hideSnapshotsBtn.isSelected()) hideSnapshotsBtn.setBackground(theme.buttonHover);
            }
            @Override public void mouseExited(MouseEvent e) {
                if (!hideSnapshotsBtn.isSelected()) hideSnapshotsBtn.setBackground(theme.buttonBackground);
            }
        });
        hideSnapshotsBtn.addActionListener(e -> {
            hideSnapshots = hideSnapshotsBtn.isSelected();
            filterVersions();
        });
        controls.add(hideSnapshotsBtn);

        JPanel searchWrapper = new JPanel(new BorderLayout(0, 0));
        searchWrapper.setOpaque(false);
        searchField = new JTextField(16);
        searchField.putClientProperty("JTextField.placeholderText", "Version suchen...");
        UIFactory.style(searchField, fontName, Font.PLAIN, 12);
        searchField.setBackground(theme.cardBackground);
        searchField.setForeground(theme.foreground);
        searchField.setCaretColor(theme.foreground);
        searchField.setBorder(BorderFactory.createCompoundBorder(
            new UIFactory.RoundedBorder(theme.borderColor, 1, 10),
            UIScale.border(8, 12, 8, 12)
        ));
        searchWrapper.add(searchField, BorderLayout.CENTER);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterVersions(); }
            @Override public void removeUpdate(DocumentEvent e) { filterVersions(); }
            @Override public void changedUpdate(DocumentEvent e) { filterVersions(); }
        });
        controls.add(searchWrapper);

        header.add(controls, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);

        versionListModel = new DefaultListModel<>();
        versionList = new JList<>(versionListModel);
        versionList.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        versionList.setVisibleRowCount(-1);
        versionCardRenderer = new VersionCardRenderer();
        versionList.setCellRenderer(versionCardRenderer);
        versionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        versionList.setBackground(theme.background);
        versionList.setBorder(null);
        versionList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectedVersion = versionList.getSelectedValue();
                updateLaunchButtonState();
            }
        });

        versionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int idx = versionList.locationToIndex(e.getPoint());
                if (idx >= 0 && e.getButton() == MouseEvent.BUTTON3) {
                    versionList.setSelectedIndex(idx);
                    Version v = versionListModel.getElementAt(idx);
                    if (v != null && v.isCustom()) {
                        showVersionContextMenu(e, v);
                    }
                }
            }
        });

        versionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1) return;
                int idx = versionList.locationToIndex(e.getPoint());
                if (idx < 0) return;
                Rectangle cell = versionList.getCellBounds(idx, idx);
                if (cell == null || !cell.contains(e.getPoint())) return;
                Rectangle b = versionCardRenderer != null ? versionCardRenderer.getPlayButtonBounds() : null;
                if (b == null || b.width <= 0) return;
                if (b.contains(e.getX() - cell.x, e.getY() - cell.y)) {
                    Version v = versionListModel.getElementAt(idx);
                    if (v != null) {
                        selectedVersion = v;
                        ConfigManager.setLastVersion(v.getId());
                        onLaunchClicked();
                    }
                }
            }
        });

        contentScroll = new JScrollPane(versionList);
        UIFactory.styleScrollPane(contentScroll, theme);
        contentScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        contentScroll.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                recalculateCardWidth();
            }
        });

        panel.add(contentScroll, BorderLayout.CENTER);

        return panel;
    }

    private void filterVersions() {
        String query = searchField.getText().toLowerCase().trim();
        Predicate<Version> filter = v -> {
            if (hideSnapshots && v.getType() == Version.Type.SNAPSHOT) return false;
            return query.isEmpty() || v.getId().toLowerCase().contains(query);
        };
        versionListModel.clear();
        allVersions.stream().filter(filter).forEach(versionListModel::addElement);
        if (versionListModel.size() > 0) {
            versionList.setSelectedIndex(0);
        }
    }

    private void recalculateCardWidth() {
        int available = contentScroll.getViewport().getWidth();
        if (available <= 0) return;
        int minWidth = UIScale.px(CARD_MIN_WIDTH);
        int gap = UIScale.px(CARD_GAP);
        int cols = Math.max(1, (available + gap) / (minWidth + gap));
        while (cols > 1 && (available - (cols + 1) * gap) / cols < minWidth) {
            cols--;
        }
        int cardWidth = Math.max(1, (available - (cols + 1) * gap) / cols);
        versionList.setFixedCellWidth(cardWidth);
        versionList.setFixedCellHeight(UIScale.px(CARD_HEIGHT));
        versionList.revalidate();
        versionList.repaint();
    }

    private void showVersionContextMenu(MouseEvent e, Version version) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();

        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(theme.panelBackground);
        menu.setBorder(BorderFactory.createLineBorder(theme.borderColor));

        JMenuItem selectItem = new JMenuItem("Select");
        UIFactory.style(selectItem, fontName, Font.PLAIN, 12);
        selectItem.setForeground(theme.foreground);
        selectItem.setBackground(theme.panelBackground);
        selectItem.addActionListener(ev -> {
            selectedVersion = version;
            updateLaunchButtonState();
        });
        menu.add(selectItem);

        menu.addSeparator();

        JMenuItem deleteItem = new JMenuItem("Remove");
        UIFactory.style(deleteItem, fontName, Font.PLAIN, 12);
        deleteItem.setForeground(theme.errorColor);
        deleteItem.setBackground(theme.panelBackground);
        deleteItem.addActionListener(ev -> {
            int result = JOptionPane.showConfirmDialog(
                    this,
                    "Remove \"" + version.getId() + "\" from the version list?\nThis will not delete game files.",
                    "Remove Version",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (result == JOptionPane.YES_OPTION) {
                VersionManager.removeCustomVersion(version.getId());
                loadVersions();
            }
        });
        menu.add(deleteItem);

        menu.show(versionList, e.getX(), e.getY());
    }

    private void showImportVersionDialog() {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();

        JDialog dialog = new JDialog(this, "Import Custom Version", true);
        dialog.setIconImages(IconGenerator.getAppIcons());
        dialog.setSize(UIScale.dim(480, 460));
        dialog.setLocationRelativeTo(this);
        ThemeManager.applyTheme(dialog);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(24, 28, 24, 28));

        JLabel titleLabel = new JLabel("Import Custom Version");
        UIFactory.style(titleLabel, fontName, Font.BOLD, 18);
        titleLabel.setForeground(theme.titleColor);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);

        JLabel subtitleLabel = new JLabel("Add a modded, legacy, or custom Minecraft version");
        UIFactory.style(subtitleLabel, fontName, Font.PLAIN, 12);
        subtitleLabel.setForeground(theme.subtleText);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(subtitleLabel);
        panel.add(Box.createVerticalStrut(UIScale.px(16)));

        JButton launcherProfilesBtn = UIFactory.createAccentButton("Import from launcher_profiles.json", theme, fontName);
        launcherProfilesBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        launcherProfilesBtn.setMaximumSize(UIScale.dimMax(36));
        launcherProfilesBtn.addActionListener(ev -> {
            File initialFile = null;
            String mcDir = ConfigManager.getMinecraftDirectory();
            if (mcDir != null) {
                File defaultFile = new File(mcDir, "launcher_profiles.json");
                if (defaultFile.exists()) initialFile = defaultFile;
            }
            File selectedFile = PlatformFileChooser.chooseFile(dialog, "Select launcher_profiles.json",
                    new javax.swing.filechooser.FileNameExtensionFilter("JSON Files", "json"), initialFile);
            if (selectedFile != null) {
                Path selectedPath = selectedFile.toPath();
                List<VersionManager.LauncherProfile> profiles = VersionManager.readLauncherProfiles(selectedPath);
                if (profiles.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog, "No profiles found in launcher_profiles.json", "No Profiles", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                String[] profileNames = profiles.stream().map(p -> p.name + " (" + p.lastVersionId + ")").toArray(String[]::new);
                java.util.List<Integer> selectedIndices = showMultiSelectDialog(dialog, "Select profiles to import", profileNames);
                if (selectedIndices.isEmpty()) return;

                int imported = 0;
                for (int idx : selectedIndices) {
                    VersionManager.LauncherProfile lp = profiles.get(idx);
                    String versionType = lp.type.contains("snapshot") ? "snapshot" : "release";
                    String desc = lp.name;
                    if (!lp.notes.isEmpty()) desc += " - " + lp.notes;
                    boolean ok = VersionManager.importCustomVersion(lp.lastVersionId, desc, "", "", versionType);
                    if (ok) imported++;
                }
                JOptionPane.showMessageDialog(dialog, "Imported " + imported + " profile(s)", "Import Complete", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                loadVersions();
            }
        });
        panel.add(launcherProfilesBtn);
        panel.add(Box.createVerticalStrut(UIScale.px(8)));

        JLabel orLabel = new JLabel("Or import manually:");
        UIFactory.style(orLabel, fontName, Font.PLAIN, 11);
        orLabel.setForeground(theme.subtleText);
        orLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(orLabel);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        JTextField nameField = createDialogField("Version Name", "e.g. 1.20.1-fabric", theme, fontName, panel);
        JTextField descField = createDialogField("Description (optional)", "e.g. Fabric with Sodium", theme, fontName, panel);

        JLabel typeLabelComp = new JLabel("Version Type");
        UIFactory.style(typeLabelComp, fontName, Font.BOLD, 12);
        typeLabelComp.setForeground(theme.foreground);
        typeLabelComp.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(typeLabelComp);
        panel.add(Box.createVerticalStrut(UIScale.px(4)));

        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"Custom", "Release", "Snapshot"});
        UIFactory.styleComboBox(typeCombo, theme, fontName);
        typeCombo.setMaximumSize(UIScale.dimMax(36));
        typeCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(typeCombo);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        JLabel jarLabel = new JLabel("Client JAR file");
        UIFactory.style(jarLabel, fontName, Font.BOLD, 12);
        jarLabel.setForeground(theme.foreground);
        jarLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(jarLabel);
        panel.add(Box.createVerticalStrut(UIScale.px(4)));

        JTextField jarField = new JTextField();
        UIFactory.style(jarField, fontName, Font.PLAIN, 13);
        jarField.setBackground(theme.comboBoxBackground);
        jarField.setForeground(theme.foreground);
        jarField.setCaretColor(theme.foreground);
        jarField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                UIScale.border(8, 12, 8, 12)
        ));
        jarField.setMaximumSize(UIScale.dimMax(36));
        jarField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(jarField);

        JPanel jarRow = new JPanel(new BorderLayout(6, 0));
        jarRow.setOpaque(false);
        jarRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        jarRow.add(jarField, BorderLayout.CENTER);

        JButton jarBrowse = UIFactory.createSmallButton("Browse...", theme, fontName, e -> {
            File selectedFile = PlatformFileChooser.chooseFile(dialog, "Select Client JAR",
                    new javax.swing.filechooser.FileNameExtensionFilter("JAR Files", "jar"), null);
            if (selectedFile != null) {
                jarField.setText(selectedFile.getAbsolutePath());
                if (nameField.getText().trim().isEmpty()) {
                    String name = selectedFile.getName();
                    if (name.endsWith(".jar")) name = name.substring(0, name.length() - 4);
                    nameField.setText(name);
                }
            }
        });
        jarRow.add(jarBrowse, BorderLayout.EAST);

        jarField.getParent().remove(jarField);
        panel.add(jarRow);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        JLabel jsonLabel = new JLabel("Version JSON (optional)");
        UIFactory.style(jsonLabel, fontName, Font.BOLD, 12);
        jsonLabel.setForeground(theme.foreground);
        jsonLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(jsonLabel);
        panel.add(Box.createVerticalStrut(UIScale.px(4)));

        JTextField jsonField = new JTextField();
        UIFactory.style(jsonField, fontName, Font.PLAIN, 13);
        jsonField.setBackground(theme.comboBoxBackground);
        jsonField.setForeground(theme.foreground);
        jsonField.setCaretColor(theme.foreground);
        jsonField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                UIScale.border(8, 12, 8, 12)
        ));
        jsonField.setMaximumSize(UIScale.dimMax(36));
        jsonField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel jsonRow = new JPanel(new BorderLayout(6, 0));
        jsonRow.setOpaque(false);
        jsonRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        jsonRow.add(jsonField, BorderLayout.CENTER);

        JButton jsonBrowse = UIFactory.createSmallButton("Browse...", theme, fontName, e -> {
            File selectedFile = PlatformFileChooser.chooseFile(dialog, "Select Version JSON",
                    new javax.swing.filechooser.FileNameExtensionFilter("JSON Files", "json"), null);
            if (selectedFile != null) {
                jsonField.setText(selectedFile.getAbsolutePath());
            }
        });
        jsonRow.add(jsonBrowse, BorderLayout.EAST);
        panel.add(jsonRow);
        panel.add(Box.createVerticalStrut(UIScale.px(20)));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);
        btnPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton cancelBtn = UIFactory.createSecondaryButton("Cancel", theme, fontName);
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton importBtn = UIFactory.createAccentButton("Import Version", theme, fontName);
        importBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            String jarPath = jarField.getText().trim();
            String jsonPath = jsonField.getText().trim();
            String type = switch (typeCombo.getSelectedIndex()) {
                case 1 -> "release";
                case 2 -> "snapshot";
                default -> "custom";
            };

            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Version name is required", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (desc.isEmpty()) desc = "Custom version";

            boolean success = VersionManager.importCustomVersion(name, desc, jarPath, jsonPath, type);
            if (success) {
                dialog.dispose();
                loadVersions();
            } else {
                JOptionPane.showMessageDialog(dialog, "Failed to import version", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnPanel.add(cancelBtn);
        btnPanel.add(importBtn);
        panel.add(btnPanel);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    private void showInstallLoaderDialog(String initialLoader) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();
        Path mcDir = Paths.get(ConfigManager.getMinecraftDirectory());
        Path versionsDir = mcDir.resolve("versions");

        List<String> candidates = new java.util.ArrayList<>();
        if (Files.exists(versionsDir)) {
            try (var stream = Files.list(versionsDir)) {
                candidates = stream.filter(Files::isDirectory)
                        .map(p -> p.getFileName().toString())
                        .filter(id -> !id.endsWith("-OptiFine"))
                        .filter(id -> !LoaderManager.isLoaderVersion(id, mcDir))
                        .sorted()
                        .collect(Collectors.toList());
            } catch (Exception ignored) {}
        }
        if (candidates.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No vanilla versions available to install a loader for.\nInstall a Minecraft version first.",
                    "Loader Installer", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Install Mod Loader", true);
        dialog.setSize(UIScale.dim(430, 460));
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);
        ThemeManager.applyTheme(dialog);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(22, 22, 22, 22));

        JLabel title = new JLabel("Install Mod Loader");
        UIFactory.style(title, fontName, Font.BOLD, 15);
        title.setForeground(theme.foreground);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(UIScale.px(6)));

        JLabel sub = new JLabel("Choose a loader and a Minecraft version to install it for:");
        UIFactory.style(sub, fontName, Font.PLAIN, 11);
        sub.setForeground(theme.subtleText);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sub);
        panel.add(Box.createVerticalStrut(UIScale.px(14)));

        JComboBox<LoaderType> loaderCombo = new JComboBox<>(LoaderType.values());
        loaderCombo.setSelectedItem(LoaderType.fromId(initialLoader));
        loaderCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof LoaderType) {
                    setText(((LoaderType) value).getDisplayName());
                }
                return this;
            }
        });
        UIFactory.styleComboBox(loaderCombo, theme, fontName);
        loaderCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        loaderCombo.setMaximumSize(UIScale.dimMax(36));
        panel.add(loaderCombo);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        String[] items = candidates.toArray(new String[0]);
        JList<String> versionList = new JList<>(items);
        versionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        versionList.setSelectedIndex(0);
        UIFactory.style(versionList, fontName, Font.PLAIN, 13);
        versionList.setBackground(theme.comboBoxBackground);
        versionList.setForeground(theme.foreground);
        versionList.setBorder(BorderFactory.createLineBorder(theme.borderColor, 1));
        JScrollPane scroll = new JScrollPane(versionList);
        UIFactory.styleScrollPane(scroll, theme);
        scroll.setBorder(BorderFactory.createLineBorder(theme.borderColor, 1));
        scroll.setMaximumSize(UIScale.dimMax(220));
        panel.add(scroll);
        panel.add(Box.createVerticalStrut(UIScale.px(10)));

        JLabel hintLabel = new JLabel(" ");
        UIFactory.style(hintLabel, fontName, Font.PLAIN, 11);
        hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(hintLabel);
        panel.add(Box.createVerticalStrut(UIScale.px(10)));

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());
        UIFactory.style(cancelBtn, fontName, Font.PLAIN, 12);
        cancelBtn.setBackground(theme.buttonBackground);
        cancelBtn.setForeground(theme.foreground);
        cancelBtn.setBorder(BorderFactory.createLineBorder(theme.borderColor, 1));

        JButton installBtn = UIFactory.createAccentButton("Install", theme, fontName);
        installBtn.addActionListener(e -> {
            LoaderType type = (LoaderType) loaderCombo.getSelectedItem();
            String selected = versionList.getSelectedValue();
            if (type != null && selected != null) {
                dialog.dispose();
                showLoaderInstallProgress(type.getId(), selected);
            }
        });

        Runnable updateHint = () -> {
            LoaderType type = (LoaderType) loaderCombo.getSelectedItem();
            String version = versionList.getSelectedValue();
            String message = " ";
            Color color = theme.subtleText;
            boolean ok = true;
            if (type != null && version != null) {
                String min = switch (type) {
                    case FABRIC, QUILT -> "1.14";
                    case FORGE -> null;
                };
                if (min != null && !versionAtLeast(version, min)) {
                    message = type.getDisplayName() + " unterst\u00fctzt " + version + " nicht (fr\u00fchestens ab " + min + "). \u2013 Nutze Forge f\u00fcr diese Version.";
                    color = theme.warningColor;
                    ok = false;
                }
            }
            hintLabel.setText(message);
            hintLabel.setForeground(color);
            installBtn.setEnabled(ok);
        };

        loaderCombo.addActionListener(e -> updateHint.run());
        versionList.addListSelectionListener(e -> updateHint.run());
        updateHint.run();

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(cancelBtn);
        btnPanel.add(installBtn);
        panel.add(btnPanel);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    private static boolean versionAtLeast(String version, String minVersion) {
        try {
            String[] a = version.split("[.-]");
            String[] b = minVersion.split("[.-]");
            int n = Math.max(a.length, b.length);
            for (int i = 0; i < n; i++) {
                int av = i < a.length && a[i].matches("\\d+") ? Integer.parseInt(a[i]) : 0;
                int bv = i < b.length && b[i].matches("\\d+") ? Integer.parseInt(b[i]) : 0;
                if (av != bv) return av > bv;
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    private void showLoaderInstallProgress(String loader, String baseVersion) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();
        LoaderType type = LoaderType.fromId(loader);
        String display = type != null ? type.getDisplayName() : loader;

        JDialog dialog = new JDialog(this, "Installing " + display + " Loader...", true);
        dialog.setSize(UIScale.dim(430, 180));
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);
        ThemeManager.applyTheme(dialog);

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(20, 20, 20, 20));

        JLabel title = new JLabel("Installing " + display + " Loader for \"" + baseVersion + "\"");
        UIFactory.style(title, fontName, Font.BOLD, 13);
        title.setForeground(theme.foreground);
        panel.add(title, BorderLayout.NORTH);

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setStringPainted(true);
        UIFactory.style(bar, fontName, Font.PLAIN, 11);
        panel.add(bar, BorderLayout.CENTER);

        JLabel sub = new JLabel("Fetching loader files for " + baseVersion + "...");
        UIFactory.style(sub, fontName, Font.PLAIN, 11);
        sub.setForeground(theme.subtleText);
        panel.add(sub, BorderLayout.SOUTH);

        dialog.setContentPane(panel);

        CompletableFuture.supplyAsync(() -> {
            try {
                Path mcDir = Paths.get(ConfigManager.getMinecraftDirectory());
                LoaderManager.installLoader(loader, baseVersion, mcDir);
                return LoaderManager.prepareLoaderVersion(baseVersion, loader, mcDir);
            } catch (Exception ex) {
                NeoKitLogger.error(display + " installation failed for " + baseVersion, ex);
                return null;
            }
        }, ShutdownManager.getInstance().getExecutorService())
                .orTimeout(15, java.util.concurrent.TimeUnit.MINUTES)
                .exceptionally(ex -> {
                    NeoKitLogger.warning(display + " installation timed out for " + baseVersion);
                    return null;
                }).thenAcceptAsync(loaderVersionId -> {
            dialog.dispose();
            if (loaderVersionId != null) {
                JOptionPane.showMessageDialog(this,
                        display + " installed successfully.\nVersion \"" + loaderVersionId + "\" is now available.",
                        "Loader Installer", JOptionPane.INFORMATION_MESSAGE);
                loadVersions();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Failed to install " + display + " for \"" + baseVersion + "\".\nCheck the launcher log for details.",
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }, javax.swing.SwingUtilities::invokeLater);

        dialog.setVisible(true);
    }

    private JTextField createDialogField(String label, String placeholder, ThemeManager.Theme theme, String fontName, JPanel parent) {
        JLabel labelComp = new JLabel(label);
        UIFactory.style(labelComp, fontName, Font.BOLD, 12);
        labelComp.setForeground(theme.foreground);
        labelComp.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(labelComp);
        parent.add(Box.createVerticalStrut(UIScale.px(4)));

        JTextField field = new JTextField();
        UIFactory.style(field, fontName, Font.PLAIN, 13);
        field.setBackground(theme.comboBoxBackground);
        field.setForeground(theme.foreground);
        field.setCaretColor(theme.foreground);
        field.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                UIScale.border(8, 12, 8, 12)
        ));
        field.setMaximumSize(UIScale.dimMax(36));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(field);
        parent.add(Box.createVerticalStrut(UIScale.px(12)));
        return field;
    }

    private java.util.List<Integer> showMultiSelectDialog(Component parent, String title, String[] items) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), title, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(UIScale.dim(400, 350));
        dlg.setLocationRelativeTo(parent);
        ThemeManager.applyTheme(dlg);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(16, 16, 16, 16));

        JLabel info = new JLabel("Select profiles to import:");
        UIFactory.style(info, fontName, Font.BOLD, 13);
        info.setForeground(theme.titleColor);
        panel.add(info, BorderLayout.NORTH);

        boolean[] btn = new boolean[]{false};

        JList<String> list = new JList<>(items);
        UIFactory.style(list, fontName, Font.PLAIN, 12);
        list.setBackground(theme.cardBackground);
        list.setForeground(theme.foreground);
        list.setSelectionBackground(theme.accentColor);
        list.setSelectionForeground(Color.WHITE);
        list.setVisibleRowCount(Math.min(items.length, 10));
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    btn[0] = true;
                    dlg.dispose();
                }
            }
        });

        JScrollPane sp = new JScrollPane(list);
        UIFactory.styleScrollPane(sp, theme);
        sp.setBorder(null);
        panel.add(sp, BorderLayout.CENTER);
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);

        JButton cancelBtn = UIFactory.createSecondaryButton("Cancel", theme, fontName);
        cancelBtn.addActionListener(e -> dlg.dispose());

        JButton okBtn = UIFactory.createAccentButton("Import", theme, fontName);
        okBtn.addActionListener(e -> {
            btn[0] = true;
            dlg.dispose();
        });

        btnPanel.add(cancelBtn);
        btnPanel.add(okBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        dlg.setContentPane(panel);
        dlg.setVisible(true);

        if (btn[0]) {
            int[] indices = list.getSelectedIndices();
            java.util.List<Integer> result = new java.util.ArrayList<>();
            for (int idx : indices) result.add(idx);
            return result;
        }
        return java.util.List.of();
    }

    private JPanel createBottomBar(ThemeManager.Theme theme, String fontName) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(UIScale.border(0, 0, 0, 0));
        bar.setPreferredSize(UIScale.dim(0, 64));

        JPanel glassPanel = UIFactory.createGlassPanel(theme, DesignSystem.Colors.BG_SECONDARY);
        glassPanel.setLayout(new BorderLayout(8, 0));
        glassPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, theme.borderColor));

        statusLabel = new JLabel("Bereit");
        UIFactory.style(statusLabel, fontName, Font.PLAIN, 12);
        statusLabel.setForeground(theme.subtleText);
        statusLabel.setBorder(UIScale.border(0, 24, 0, 20));

        javaLabel = new JLabel("Java: Wird geprüft...");
        UIFactory.style(javaLabel, fontName, Font.PLAIN, 12);
        javaLabel.setForeground(theme.subtleText);

        progressBar = new JProgressBar();
        progressBar.setVisible(false);
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(UIScale.dim(220, 4));
        progressBar.setBackground(theme.panelBackground.darker());
        progressBar.setForeground(theme.accentColor);
        progressBar.setBorderPainted(false);
        JPanel progressPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        progressPanel.setOpaque(false);
        progressPanel.setBorder(UIScale.border(0, 12, 0, 12));
        progressPanel.add(progressBar);

        userLabel = new JLabel("Nicht angemeldet");
        UIFactory.style(userLabel, fontName, Font.PLAIN, 12);
        userLabel.setForeground(theme.subtleText);

        JButton signInBtn = UIFactory.createAccentButton("Anmelden", theme, fontName);
        UIFactory.style(signInBtn, fontName, Font.BOLD, 12);
        signInBtn.setBorder(UIScale.border(8, 18, 8, 18));
        signInBtn.addActionListener(e -> {
            new AuthDialog(MainWindow.this).setVisible(true);
            updateUserLabel();
        });

        logoutButton = UIFactory.createSecondaryButton("Abmelden", theme, fontName);
        UIFactory.style(logoutButton, fontName, Font.PLAIN, 12);
        logoutButton.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, DesignSystem.Radii.BUTTON_RADIUS),
                UIScale.border(8, 18, 8, 18)));
        logoutButton.setVisible(false);
        logoutButton.addActionListener(e -> {
            int result = JOptionPane.showConfirmDialog(this,
                    "Möchtest du dich wirklich abmelden?",
                    "Abmelden",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (result == JOptionPane.YES_OPTION) {
                AuthManager.logout();
                ConfigManager.setAccessToken("");
                ConfigManager.setRefreshToken("");
                updateUserLabel();
            }
        });

        optifineCheckbox = new JCheckBox("OptiFine");
        UIFactory.style(optifineCheckbox, fontName, Font.PLAIN, 11);
        optifineCheckbox.setForeground(theme.foreground);
        optifineCheckbox.setBackground(theme.panelBackground);
        optifineCheckbox.setFocusPainted(false);
        optifineCheckbox.setOpaque(false);
        optifineCheckbox.setSelected(ConfigManager.isOptifineEnabled());
        optifineCheckbox.addActionListener(e -> ConfigManager.setOptifineEnabled(optifineCheckbox.isSelected()));

        JButton profileBtn = UIFactory.createSecondaryButton("Profile", theme, fontName);
        UIFactory.style(profileBtn, fontName, Font.PLAIN, 12);
        profileBtn.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, DesignSystem.Radii.BUTTON_RADIUS),
                UIScale.border(8, 18, 8, 18)));
        profileBtn.addActionListener(e -> new ProfileManagerDialog(MainWindow.this).setVisible(true));

        playButton = UIFactory.createGradientButton("SPIELEN", theme, fontName, Font.BOLD, 13);
        playButton.setBorder(UIScale.border(10, 34, 10, 34));
        playButton.setEnabled(false);
        playButton.addActionListener(e -> onLaunchClicked());

        JPanel rightSide = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightSide.setOpaque(false);
        rightSide.setBorder(UIScale.border(8, 0, 8, 20));

        userLabel.setPreferredSize(null);
        signInBtn.setMinimumSize(signInBtn.getPreferredSize());
        logoutButton.setMinimumSize(logoutButton.getPreferredSize());
        profileBtn.setMinimumSize(profileBtn.getPreferredSize());
        playButton.setMinimumSize(playButton.getPreferredSize());

        rightSide.add(userLabel);
        rightSide.add(signInBtn);
        rightSide.add(logoutButton);
        rightSide.add(optifineCheckbox);
        rightSide.add(profileBtn);
        rightSide.add(playButton);

        glassPanel.add(statusLabel, BorderLayout.WEST);
        glassPanel.add(progressPanel, BorderLayout.CENTER);
        glassPanel.add(rightSide, BorderLayout.EAST);

        bar.add(glassPanel, BorderLayout.CENTER);

        return bar;
    }

    private void updateUserLabel() {
        String username = ConfigManager.getUsername();
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        boolean loggedIn = ConfigManager.isAuthenticated() && !username.equals("Player");
        if (loggedIn) {
            userLabel.setText(" " + username);
            userLabel.setIcon(IconGenerator.getIcon(IconGenerator.Icon.USER, UIScale.px(14), theme.foreground));
            userLabel.setForeground(theme.foreground);
            logoutButton.setVisible(true);
            for (Component c : ((JPanel) logoutButton.getParent()).getComponents()) {
                if (c != logoutButton && c instanceof JButton btn && btn.getText() != null && (btn.getText().equals("Authenticate") || btn.getText().equals("Anmelden"))) {
                    btn.setVisible(false);
                    break;
                }
            }
        } else {
            userLabel.setText("Nicht angemeldet");
            userLabel.setIcon(null);
            userLabel.setForeground(theme.subtleText);
            logoutButton.setVisible(false);
            for (Component c : ((JPanel) logoutButton.getParent()).getComponents()) {
                if (c != logoutButton && c instanceof JButton btn && btn.getText() != null && (btn.getText().equals("Authenticate") || btn.getText().equals("Anmelden"))) {
                    btn.setVisible(true);
                    break;
                }
            }
        }
        homePanel.updateUser();
    }

    private void loadVersions() {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        homePanel.setLoadingVersions(true);
        statusLabel.setText("Versionen werden geladen...");
        statusLabel.setForeground(theme.foreground);
        progressBar.setVisible(true);
        progressBar.revalidate();
        progressBar.repaint();
        playButton.setEnabled(false);
        homePanel.setLaunchEnabled(false);

        CompletableFuture.supplyAsync(() -> {
            try {
                return VersionManager.loadVersionsAsync().get();
            } catch (Exception e) {
                NeoKitLogger.error("Error loading versions", e);
                return List.<Version>of();
            }
        }).thenAcceptAsync(versions -> {
            SwingUtilities.invokeLater(() -> {
                allVersions = versions;
                homePanel.setLoadingVersions(false);
                versionListModel.clear();
                for (Version v : versions) versionListModel.addElement(v);

                String last = ConfigManager.getLastVersion();
                if (last != null && !last.isEmpty()) {
                    for (int i = 0; i < versionListModel.size(); i++) {
                        if (versionListModel.getElementAt(i).getId().equals(last)) {
                            versionList.setSelectedIndex(i);
                            break;
                        }
                    }
                } else if (versionListModel.size() > 0) {
                    versionList.setSelectedIndex(0);
                }

                progressBar.setVisible(false);
                progressBar.revalidate();
                progressBar.repaint();

                if (!versions.isEmpty()) {
                    statusLabel.setText("Bereit \u00B7 " + versions.size() + " Versionen");
                    statusLabel.setForeground(theme.successColor);
                    updateLaunchButtonState();
                } else {
                    statusLabel.setText("Keine Versionen gefunden");
                    statusLabel.setForeground(theme.errorColor);
                }

                homePanel.setVersions(versions);
                recalculateCardWidth();
            });
        }, SwingUtilities::invokeLater);
    }
    private void updateJavaStatus() {
        ShutdownManager.getInstance().getExecutorService().submit(() -> {
            Optional<String> jp = JavaDetector.detectJavaPath();
            ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
            if (jp.isPresent()) {
                detectedJavaPath = jp.get();
                SwingUtilities.invokeLater(() -> {
                    String display = ConfigManager.getJavaPath();
                    if (display.equals("auto")) {
                        display = detectedJavaPath;
                    }
                    javaLabel.setText(display.replace("\\", "/").substring(Math.max(0, display.length() - 26)));
                    javaLabel.setForeground(theme.successColor);
                    updateLaunchButtonState();
                });
            } else {
                SwingUtilities.invokeLater(() -> {
                    javaLabel.setText("Nicht gefunden");
                    javaLabel.setForeground(theme.errorColor);
                    updateLaunchButtonState();
                });
            }
        });
    }

    private void updateLaunchButtonState() {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        boolean enabled = !launching && selectedVersion != null && detectedJavaPath != null && !detectedJavaPath.isEmpty();
        playButton.setEnabled(enabled);
        homePanel.setSelectedVersion(selectedVersion);
        homePanel.setLaunchEnabled(enabled);
        if (enabled) {
            playButton.setBackground(theme.accentColor);
            playButton.setForeground(Color.WHITE);
        } else {
            playButton.setBackground(theme.buttonBackground);
            playButton.setForeground(theme.subtleText);
        }
    }

    private void onLaunchClicked() {
        if (selectedVersion == null) {
            JOptionPane.showMessageDialog(this, "Please select a version", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String jp = ConfigManager.getJavaPath();
        if (jp.equals("auto")) {
            jp = detectedJavaPath;
            if (jp == null || jp.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Java not detected. Please set Java path in settings.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        if (!java.nio.file.Files.exists(java.nio.file.Paths.get(jp))) {
            JOptionPane.showMessageDialog(this,
                "Java executable not found at:\n" + jp + "\n\nPlease check your Java path in settings.",
                "Java Not Found", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!ConfigManager.isAuthenticated()) {
            int result = JOptionPane.showConfirmDialog(this,
                    "You are not logged in. Continue in offline mode?",
                    "Not Authenticated",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (result == JOptionPane.NO_OPTION) {
                new AuthDialog(this).setVisible(true);
                updateUserLabel();
                return;
            }
        }

        ConfigManager.setLastVersion(selectedVersion.getId());

        String authMode = ConfigManager.getAuthMode();
        String loader = ConfigManager.getSelectedLoader();
        if (loader != null && !"none".equals(loader)
                && !LoaderManager.isLoaderVersion(selectedVersion.getId(), Paths.get(ConfigManager.getMinecraftDirectory()))) {
            resolveLoaderForLaunch(loader, selectedVersion.getId(), jp, authMode);
            return;
        }

        launchVersion(selectedVersion.getId(), jp, authMode);
    }

    private void resolveLoaderForLaunch(String loader, String mcVersion, String jp, String authMode) {
        Path mcDir = Paths.get(ConfigManager.getMinecraftDirectory());
        if (LoaderManager.isInstalled(loader, mcVersion)) {
            try {
                String loaderVersionId = LoaderManager.prepareLoaderVersion(mcVersion, loader, mcDir);
                launchVersion(loaderVersionId, jp, authMode);
            } catch (Exception e) {
                NeoKitLogger.error("Failed to prepare loader version", e);
                statusLabel.setText("Launch failed: " + e.getMessage());
                resetLaunchUI();
                JOptionPane.showMessageDialog(this,
                        "Failed to prepare loader version:\n" + e.getMessage(),
                        "Launch Error", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Loader \"" + loader + "\" ist nicht installiert \u2013 Installiere jetzt\u2026",
                "Loader nicht installiert",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            resetLaunchUI();
            return;
        }

        showLoaderInstallProgress(loader, mcVersion, jp, authMode);
    }

    private void showLoaderInstallProgress(String loader, String mcVersion, String jp, String authMode) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();

        JDialog dialog = new JDialog(this, "Installing " + loader + " Loader...", true);
        dialog.setSize(UIScale.dim(430, 180));
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);
        ThemeManager.applyTheme(dialog);

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(20, 20, 20, 20));

        JLabel title = new JLabel("Installing " + loader + " for Minecraft " + mcVersion);
        UIFactory.style(title, fontName, Font.BOLD, 13);
        title.setForeground(theme.foreground);
        panel.add(title, BorderLayout.NORTH);

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setStringPainted(true);
        UIFactory.style(bar, fontName, Font.PLAIN, 11);
        panel.add(bar, BorderLayout.CENTER);

        JLabel sub = new JLabel("Downloading loader files into ./loaders/" + loader + "/ ...");
        UIFactory.style(sub, fontName, Font.PLAIN, 11);
        sub.setForeground(theme.subtleText);
        panel.add(sub, BorderLayout.SOUTH);

        dialog.setContentPane(panel);

        CompletableFuture.supplyAsync(() -> {
            try {
                Path mcDir = Paths.get(ConfigManager.getMinecraftDirectory());
                LoaderManager.installLoader(loader, mcVersion, mcDir);
                return LoaderManager.prepareLoaderVersion(mcVersion, loader, mcDir);
            } catch (Exception ex) {
                NeoKitLogger.error("Loader installation failed for " + loader + " / " + mcVersion, ex);
                return null;
            }
        }, ShutdownManager.getInstance().getExecutorService())
                .orTimeout(15, java.util.concurrent.TimeUnit.MINUTES)
                .exceptionally(ex -> {
                    NeoKitLogger.warning("Loader installation timed out for " + loader);
                    return null;
                })
                .thenAcceptAsync(loaderVersionId -> {
                    dialog.dispose();
                    if (loaderVersionId != null) {
                        loadVersions();
                        launchVersion(loaderVersionId, jp, authMode);
                    } else {
                        resetLaunchUI();
                        JOptionPane.showMessageDialog(this,
                                "Failed to install \"" + loader + "\" for Minecraft " + mcVersion + ".\nCheck the launcher log for details.",
                                "Loader Installation Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }, javax.swing.SwingUtilities::invokeLater);

        dialog.setVisible(true);
    }

    private void launchVersion(String versionId, String jp, String authMode) {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        launching = true;
        statusLabel.setText("Launching " + versionId + "...");
        statusLabel.setForeground(theme.foreground);
        progressBar.setVisible(true);
        progressBar.revalidate();
        progressBar.repaint();
        playButton.setEnabled(false);
        playButton.setText("STARTET...");
        homePanel.setLaunchEnabled(false);
        homePanel.setLaunching(true);
        GameLauncher.launchMinecraft(versionId, jp, this, authMode)
                .whenComplete((result, error) -> SwingUtilities.invokeLater(this::resetLaunchUI));
    }

    private void resetLaunchUI() {
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        launching = false;
        playButton.setText("SPIELEN");
        updateLaunchButtonState();
        homePanel.setLaunching(false);
        progressBar.setVisible(false);
        statusLabel.setForeground(theme.foreground);
        statusLabel.setText("Bereit");
    }

    private static final class VersionCardRenderer extends JPanel implements ListCellRenderer<Version> {
        private final ThemeManager.Theme t = ThemeManager.getCurrentTheme();
        private final JLabel nameLabel;
        private final JLabel typeLabel;
        private final JLabel timeLabel;
        private final JLabel badgeLabel;
        private final NeoKitButton playBtn;

        VersionCardRenderer() {
            setLayout(new BorderLayout(UIScale.px(12), 0));
            setOpaque(true);

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setOpaque(false);

            nameLabel = new JLabel();
            UIFactory.style(nameLabel, ThemeManager.getSystemFontName(), Font.BOLD, 15);
            nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(8), 0));
            metaRow.setOpaque(false);
            metaRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            badgeLabel = new JLabel();
            UIFactory.style(badgeLabel, ThemeManager.getSystemFontName(), Font.BOLD, 10);
            metaRow.add(badgeLabel);

            typeLabel = new JLabel();
            UIFactory.style(typeLabel, ThemeManager.getSystemFontName(), Font.PLAIN, 11);
            metaRow.add(typeLabel);

            timeLabel = new JLabel();
            UIFactory.style(timeLabel, ThemeManager.getSystemFontName(), Font.PLAIN, 11);
            timeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            textPanel.add(nameLabel);
            textPanel.add(Box.createVerticalStrut(UIScale.px(8)));
            textPanel.add(metaRow);
            textPanel.add(Box.createVerticalStrut(UIScale.px(6)));
            textPanel.add(timeLabel);

            playBtn = new NeoKitButton("", true,
                    t.accentGradientStart, t.accentGradientEnd,
                    t.buttonBackground, t.accentColor,
                    Color.WHITE, ThemeManager.lighten(t.accentGradientEnd, 0.25f));
            playBtn.setIcon(IconGenerator.getIcon(IconGenerator.Icon.PLAY, UIScale.px(14), Color.WHITE));
            UIFactory.style(playBtn, ThemeManager.getSystemFontName(), Font.BOLD, 12);
            playBtn.setCornerRadius(8);
            playBtn.setBorder(UIScale.border(8, 14, 8, 14));
            playBtn.setToolTipText("Diese Version starten");

            JPanel btnWrap = new JPanel(new GridBagLayout());
            btnWrap.setOpaque(false);
            btnWrap.add(playBtn);

            add(textPanel, BorderLayout.CENTER);
            add(btnWrap, BorderLayout.EAST);
        }

        Rectangle getPlayButtonBounds() {
            Rectangle r = playBtn.getBounds();
            Component c = playBtn.getParent();
            while (c != null && c != this) {
                r.translate(c.getX(), c.getY());
                c = c.getParent();
            }
            return r;
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Version> list, Version value, int index, boolean isSelected, boolean cellHasFocus) {
            Version.Type vt = value.getType();
            String badge;
            Color badgeColor;
            if (value.isCustom()) {
                String desc = value.getDescription() == null ? "" : value.getDescription().toLowerCase(java.util.Locale.ROOT);
                if (desc.contains("optifine")) { badge = "OptiFine"; badgeColor = t.warningColor; }
                else if (desc.contains("forge")) { badge = "Forge"; badgeColor = new Color(0xE67E22); }
                else if (desc.contains("fabric")) { badge = "Fabric"; badgeColor = t.accentColor; }
                else { badge = "CUSTOM"; badgeColor = t.accentColor; }
            } else {
                switch (vt) {
                    case RELEASE -> { badge = "RELEASE"; badgeColor = t.successColor; }
                    case SNAPSHOT -> { badge = "SNAPSHOT"; badgeColor = t.warningColor; }
                    case OLD_BETA -> { badge = "BETA"; badgeColor = t.errorColor; }
                    case OLD_ALPHA -> { badge = "ALPHA"; badgeColor = t.errorColor; }
                    default -> { badge = ""; badgeColor = t.subtleText; }
                }
            }

            if (isSelected) {
                setBackground(ThemeManager.lighten(t.cardBackground, 0.08f));
                setBorder(BorderFactory.createCompoundBorder(
                        new UIFactory.RoundedBorder(t.accentColor, 2, UIFactory.CARD_RADIUS),
                        UIScale.border(14, 16, 14, 16)));
                nameLabel.setForeground(Color.WHITE);
            } else {
                setBackground(t.cardBackground);
                setBorder(BorderFactory.createCompoundBorder(
                        new UIFactory.RoundedBorder(t.cardBorder, 1, UIFactory.CARD_RADIUS),
                        UIScale.border(14, 16, 14, 16)));
                nameLabel.setForeground(t.foreground);
            }

            nameLabel.setText(value.getId());
            typeLabel.setText(value.isCustom() ? (value.getDescription() != null && !value.getDescription().isBlank() ? value.getDescription() : "Custom") : vt.name());
            typeLabel.setForeground(t.textSecondary);
            timeLabel.setText(value.getReleaseTime() != null ? value.getReleaseTime().toLocalDate().toString() : "");
            timeLabel.setForeground(t.subtleText);

            if (!badge.isEmpty()) {
                badgeLabel.setText(badge);
                badgeLabel.setForeground(badgeColor);
                badgeLabel.setBorder(BorderFactory.createCompoundBorder(
                        new UIFactory.RoundedBorder(badgeColor, 1, 8),
                        UIScale.border(2, 8, 2, 8)));
            } else {
                badgeLabel.setText("");
                badgeLabel.setBorder(null);
            }
            return this;
        }
    }

    private void installWindowResizeHandler() {
        final int grip = UIScale.px(8);
        final AWTEventListener listener = event -> {
            if (!(event instanceof MouseEvent me) || !isDisplayable()) return;
            Window eventWindow = me.getComponent() instanceof Window w ? w : SwingUtilities.getWindowAncestor(me.getComponent());
            if (eventWindow != this) return;
            if (getExtendedState() == JFrame.MAXIMIZED_BOTH) return;

            Point p = SwingUtilities.convertPoint(me.getComponent(), me.getPoint(), getRootPane());
            int w = getWidth();
            int h = getHeight();
            boolean left = p.x >= 0 && p.x < grip;
            boolean right = p.x >= w - grip && p.x <= w;
            boolean top = p.y >= 0 && p.y < grip;
            boolean bottom = p.y >= h - grip && p.y <= h;
            if (!(left || right || top || bottom)) {
                if (getRootPane().getCursor().getType() != Cursor.DEFAULT_CURSOR && me.getID() == MouseEvent.MOUSE_MOVED) {
                    getRootPane().setCursor(Cursor.getDefaultCursor());
                }
                return;
            }

            int cursor = Cursor.DEFAULT_CURSOR;
            if (left && top) cursor = Cursor.NW_RESIZE_CURSOR;
            else if (right && top) cursor = Cursor.NE_RESIZE_CURSOR;
            else if (left && bottom) cursor = Cursor.SW_RESIZE_CURSOR;
            else if (right && bottom) cursor = Cursor.SE_RESIZE_CURSOR;
            else if (left) cursor = Cursor.W_RESIZE_CURSOR;
            else if (right) cursor = Cursor.E_RESIZE_CURSOR;
            else if (top) cursor = Cursor.N_RESIZE_CURSOR;
            else if (bottom) cursor = Cursor.S_RESIZE_CURSOR;
            getRootPane().setCursor(Cursor.getPredefinedCursor(cursor));

            if (me.getID() == MouseEvent.MOUSE_PRESSED && me.getButton() == MouseEvent.BUTTON1) {
                Component src = me.getComponent();
                if (top && !left && !right && (src instanceof TitleBar || SwingUtilities.getAncestorOfClass(TitleBar.class, src) != null)) {
                    return;
                }
                final int resizeCursor = cursor;
                final Point startScreen = me.getLocationOnScreen();
                final Rectangle startBounds = getBounds();
                final AWTEventListener[] dragHolder = new AWTEventListener[1];
                dragHolder[0] = ev -> {
                    if (!(ev instanceof MouseEvent de)) return;
                    Window dw = de.getComponent() instanceof Window ww ? ww : SwingUtilities.getWindowAncestor(de.getComponent());
                    if (dw != MainWindow.this && de.getID() != MouseEvent.MOUSE_RELEASED) return;
                    if (de.getID() == MouseEvent.MOUSE_DRAGGED) {
                        int dx = de.getXOnScreen() - startScreen.x;
                        int dy = de.getYOnScreen() - startScreen.y;
                        Rectangle b = new Rectangle(startBounds);
                        Dimension min = getMinimumSize();
                        if (resizeCursor == Cursor.E_RESIZE_CURSOR || resizeCursor == Cursor.NE_RESIZE_CURSOR || resizeCursor == Cursor.SE_RESIZE_CURSOR) {
                            b.width = Math.max(min.width, startBounds.width + dx);
                        }
                        if (resizeCursor == Cursor.S_RESIZE_CURSOR || resizeCursor == Cursor.SW_RESIZE_CURSOR || resizeCursor == Cursor.SE_RESIZE_CURSOR) {
                            b.height = Math.max(min.height, startBounds.height + dy);
                        }
                        if (resizeCursor == Cursor.W_RESIZE_CURSOR || resizeCursor == Cursor.NW_RESIZE_CURSOR || resizeCursor == Cursor.SW_RESIZE_CURSOR) {
                            int newW = Math.max(min.width, startBounds.width - dx);
                            b.x = startBounds.x + (startBounds.width - newW);
                            b.width = newW;
                        }
                        if (resizeCursor == Cursor.N_RESIZE_CURSOR || resizeCursor == Cursor.NW_RESIZE_CURSOR || resizeCursor == Cursor.NE_RESIZE_CURSOR) {
                            int newH = Math.max(min.height, startBounds.height - dy);
                            b.y = startBounds.y + (startBounds.height - newH);
                            b.height = newH;
                        }
                        setBounds(b);
                    } else if (de.getID() == MouseEvent.MOUSE_RELEASED) {
                        Toolkit.getDefaultToolkit().removeAWTEventListener(dragHolder[0]);
                        getRootPane().setCursor(Cursor.getDefaultCursor());
                    }
                };
                Toolkit.getDefaultToolkit().addAWTEventListener(dragHolder[0], AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK);
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(listener, AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK);
    }
}
