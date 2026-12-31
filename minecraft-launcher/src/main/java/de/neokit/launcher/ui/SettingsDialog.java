package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.ui.DesignSystem;
import de.neokit.launcher.launcher_core.GpuDetector;
import de.neokit.launcher.launcher_core.JavaDetector;
import de.neokit.launcher.loader.InstalledLoader;
import de.neokit.launcher.loader.LoaderManager;
import de.neokit.launcher.ui.auth.AuthManager;
import de.neokit.launcher.ui.auth.MicrosoftAuthProvider;
import de.neokit.launcher.ui.performance.ComboTile;
import de.neokit.launcher.ui.performance.FeatureTile;
import de.neokit.launcher.ui.performance.InfoRow;
import de.neokit.launcher.ui.performance.PresetTile;
import de.neokit.launcher.ui.performance.StatTile;
import de.neokit.launcher.ui.performance.TileGroup;
import de.neokit.launcher.ui.performance.TileTheme;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class SettingsDialog extends JDialog {
    private static final int SIDEBAR_WIDTH = 200;
    private JFrame parentFrame;

    private JTextField javaPathField, minecraftDirField;
    private JComboBox<String> themeComboBox;
    private JLabel javaDetectedLabel;
    private JComboBox<String> authModeComboBox;
    private JComboBox<String> maxRamBox, minRamBox;
    private JTextField usernameField;
    private JCheckBox offlineSkinCheckBox;
    private JLabel authStatusLabel;
    private JButton msLoginBtn;
    private JLabel versionLabel;
    private JPanel[] tabPanels;
    private int activeTabIndex = 0;
    private JPanel[] tabButtons;
    private JLabel[] tabIconLabels;
    private JLabel[] tabTextLabels;
    private JPanel contentContainer;
    private JComboBox<String> activeLoaderBox;
    private final IconGenerator.Icon[] tabIcons = {
        IconGenerator.Icon.SETTINGS_GENERAL, IconGenerator.Icon.SETTINGS_AUTH, IconGenerator.Icon.PERFORMANCE, IconGenerator.Icon.INFO, IconGenerator.Icon.SETTINGS_GENERAL
    };

    public SettingsDialog(JFrame parent) {
        super(parent, "Settings", true);
        this.parentFrame = parent;
        setUndecorated(true);
        setSize(UIScale.dim(860, 580));
        setLocationRelativeTo(parent);
        setMinimumSize(UIScale.dim(720, 480));
        setResizable(true);
        setIconImages(IconGenerator.getAppIcons());

        ThemeManager.applyTheme(this);

        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        String fontName = ThemeManager.getSystemFontName();
        Font uiFont = UIFactory.font(fontName, Font.PLAIN, 13);
        Font boldFont = UIFactory.font(fontName, Font.BOLD, 13);
        Font titleFont = UIFactory.font(fontName, Font.BOLD, 20);
        Font sidebarFont = UIFactory.font(fontName, Font.PLAIN, 13);
        Font smallFont = UIFactory.font(fontName, Font.PLAIN, 12);

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(theme.background);
        rootPanel.setBorder(BorderFactory.createLineBorder(theme.borderColor, 1));
        setContentPane(rootPanel);

        DialogTitleBar titleBar = new DialogTitleBar(this, "Settings", theme, fontName);
        rootPanel.add(titleBar, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(theme.background);
        rootPanel.add(mainPanel, BorderLayout.CENTER);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(theme.sidebarBackground);
        sidebar.setPreferredSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH), 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, theme.borderColor));

        JLabel sidebarTitle = new JLabel("Settings");
        sidebarTitle.setFont(titleFont);
        sidebarTitle.setForeground(theme.titleColor);
        sidebarTitle.setBorder(UIScale.border(12, 16, 20, 16));
        sidebarTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebarTitle.setHorizontalAlignment(SwingConstants.LEFT);
        sidebar.add(sidebarTitle);

        String[] tabs = {"General", "Authentication", "Performance", "About", "Loaders"};
        tabPanels = new JPanel[5];
        tabButtons = new JPanel[5];
        tabIconLabels = new JLabel[5];
        tabTextLabels = new JLabel[5];

        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            JPanel tabBtn = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    if (idx == activeTabIndex) {
                        g2.setPaint(new GradientPaint(0, 0, theme.accentGradientStart, getWidth(), 0, theme.accentGradientEnd));
                    } else {
                        g2.setColor(getBackground());
                    }
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), UIScale.px(10), UIScale.px(10));
                    g2.dispose();
                }
            };
            tabBtn.setBackground(i == 0 ? theme.sidebarActive : theme.sidebarBackground);
            tabBtn.setMaximumSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH), 48));
            tabBtn.setPreferredSize(UIScale.dim(UIScale.px(SIDEBAR_WIDTH), 48));
            tabBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            tabBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tabBtn.setBorder(UIScale.border(0, 16, 0, 16));

            JPanel itemContent = new JPanel(new BorderLayout(UIScale.px(12), 0));
            itemContent.setOpaque(false);

            JLabel iconLabel = new JLabel();
            iconLabel.setIcon(IconGenerator.getIcon(tabIcons[i], UIScale.px(18), i == 0 ? Color.WHITE : theme.subtleText));
            iconLabel.setVerticalAlignment(SwingConstants.CENTER);

            JLabel textLabel = new JLabel(tabs[i]);
            textLabel.setFont(i == 0 ? boldFont : sidebarFont);
            textLabel.setForeground(i == 0 ? Color.WHITE : theme.foreground);
            textLabel.setVerticalAlignment(SwingConstants.CENTER);

            itemContent.add(iconLabel, BorderLayout.WEST);
            itemContent.add(textLabel, BorderLayout.CENTER);
            tabBtn.add(itemContent, BorderLayout.CENTER);

            tabButtons[i] = tabBtn;
            tabIconLabels[i] = iconLabel;
            tabTextLabels[i] = textLabel;

            final int[] hoverCount = {0};
            MouseAdapter tabHover = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    hoverCount[0]++;
                    if (idx != activeTabIndex) {
                        tabBtn.setBackground(theme.sidebarHover);
                        iconLabel.setIcon(IconGenerator.getIcon(tabIcons[idx], UIScale.px(18), theme.foreground));
                        textLabel.setForeground(theme.foreground);
                    }
                }
                @Override public void mouseExited(MouseEvent e) {
                    hoverCount[0]--;
                    if (hoverCount[0] == 0) {
                        boolean active = idx == activeTabIndex;
                        tabBtn.setBackground(active ? theme.sidebarActive : theme.sidebarBackground);
                        iconLabel.setIcon(IconGenerator.getIcon(tabIcons[idx], UIScale.px(18), active ? Color.WHITE : theme.subtleText));
                        textLabel.setForeground(active ? Color.WHITE : theme.foreground);
                    }
                }
                @Override public void mouseClicked(MouseEvent e) {
                    showTab(idx);
                }
            };
            tabBtn.addMouseListener(tabHover);
            itemContent.addMouseListener(tabHover);
            iconLabel.addMouseListener(tabHover);
            textLabel.addMouseListener(tabHover);

            sidebar.add(tabBtn);
        }

        sidebar.add(Box.createVerticalGlue());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnPanel.setBackground(theme.sidebarBackground);
        btnPanel.setBorder(UIScale.border(0, 12, 14, 12));

        JButton cancelBtn = UIFactory.createSecondaryButton("Cancel", theme, fontName);
        cancelBtn.setBorder(UIScale.border(8, 16, 8, 16));
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.setFocusPainted(false);
        cancelBtn.addActionListener(e -> dispose());

        JButton saveBtn = UIFactory.createAccentButton("Save", theme, fontName);
        saveBtn.setBorder(UIScale.border(10, 20, 10, 20));
        saveBtn.addActionListener(e -> onSave());

        btnPanel.add(cancelBtn);
        btnPanel.add(saveBtn);
        sidebar.add(btnPanel);

        mainPanel.add(sidebar, BorderLayout.WEST);

        contentContainer = new JPanel(new CardLayout());
        contentContainer.setBackground(theme.background);

        tabPanels[0] = createGeneralTab(theme, fontName, uiFont, boldFont, smallFont);
        tabPanels[1] = createAuthTab(theme, fontName, uiFont, boldFont, smallFont);
        tabPanels[2] = createPerformanceTab(theme, fontName, uiFont, boldFont, smallFont);
        tabPanels[3] = createAboutTab(theme, fontName, uiFont, boldFont);
        tabPanels[4] = createLoadersTab(theme, fontName, uiFont, boldFont, smallFont);

        for (JPanel panel : tabPanels) {
            JScrollPane sp = new JScrollPane(panel);
            UIFactory.styleScrollPane(sp, theme);
            sp.getVerticalScrollBar().setUnitIncrement(16);
            sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            contentContainer.add(sp, panel.getName());
        }

        mainPanel.add(contentContainer, BorderLayout.CENTER);

        loadSettings();
        updateAuthStatus();
    }

    private void showTab(int index) {
        activeTabIndex = index;
        CardLayout cl = (CardLayout) contentContainer.getLayout();
        cl.show(contentContainer, tabPanels[index].getName());

        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();
        for (int i = 0; i < tabButtons.length; i++) {
            boolean active = (i == index);
            tabButtons[i].setBackground(active ? theme.sidebarActive : theme.sidebarBackground);
            tabIconLabels[i].setIcon(IconGenerator.getIcon(tabIcons[i], UIScale.px(18), active ? Color.WHITE : theme.subtleText));
            tabTextLabels[i].setForeground(active ? Color.WHITE : theme.foreground);
            tabTextLabels[i].setFont(tabTextLabels[i].getFont().deriveFont(active ? Font.BOLD : Font.PLAIN));
        }
    }

    private JPanel createGeneralTab(ThemeManager.Theme theme, String fontName, Font uiFont, Font boldFont, Font smallFont) {
        TabScroll panel = new TabScroll();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(28, 28, 28, 28));
        panel.setName("General");

        JLabel sectionTitle = new JLabel("General Settings");
        UIFactory.style(sectionTitle, fontName, Font.BOLD, 20);
        sectionTitle.setForeground(theme.titleColor);
        sectionTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sectionTitle);
        panel.add(Box.createVerticalStrut(UIScale.px(24)));

        panel.add(createFieldRow("Java Path", "Path to Java executable (use 'auto' for auto-detect)", theme, fontName, uiFont, boldFont, smallFont, () -> {
            javaPathField = new JTextField();
            javaPathField.setFont(uiFont);
            javaPathField.setBackground(theme.comboBoxBackground);
            javaPathField.setForeground(theme.comboBoxForeground);
            javaPathField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));

            JButton detectBtn = UIFactory.createSmallButton("Auto-detect", theme, fontName, e -> onDetectJava());
            detectBtn.setFocusPainted(false);
            JButton browseBtn = UIFactory.createSmallButton("Browse...", theme, fontName, e -> onBrowseJava());
            browseBtn.setFocusPainted(false);

            JPanel fieldPanel = new JPanel(new BorderLayout(8, 0));
            fieldPanel.setOpaque(false);
            fieldPanel.add(javaPathField, BorderLayout.CENTER);
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            btns.setOpaque(false);
            btns.add(detectBtn);
            btns.add(browseBtn);
            fieldPanel.add(btns, BorderLayout.EAST);
            return fieldPanel;
        }));

        panel.add(createFieldRow("Theme", "Application color theme", theme, fontName, uiFont, boldFont, smallFont, () -> {
            themeComboBox = new JComboBox<>(ThemeManager.getThemeNames());
            UIFactory.styleComboBox(themeComboBox, theme, fontName);
            themeComboBox.addActionListener(e -> {
                String selected = (String) themeComboBox.getSelectedItem();
                if (selected != null) {
                    ThemeManager.applyTheme(parentFrame);
                }
            });
            return themeComboBox;
        }));

        panel.add(createFieldRow("Minecraft Directory", "Where Minecraft stores game data", theme, fontName, uiFont, boldFont, smallFont, () -> {
            minecraftDirField = new JTextField();
            minecraftDirField.setFont(uiFont);
            minecraftDirField.setBackground(theme.comboBoxBackground);
            minecraftDirField.setForeground(theme.comboBoxForeground);
            minecraftDirField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));

            JButton browseBtn = UIFactory.createSmallButton("Browse...", theme, fontName, e -> onBrowseDir());
            browseBtn.setFocusPainted(false);

            JPanel fieldPanel = new JPanel(new BorderLayout(8, 0));
            fieldPanel.setOpaque(false);
            fieldPanel.add(minecraftDirField, BorderLayout.CENTER);
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            btns.setOpaque(false);
            btns.add(browseBtn);
            fieldPanel.add(btns, BorderLayout.EAST);
            return fieldPanel;
        }));

        javaDetectedLabel = new JLabel(" ");
        javaDetectedLabel.setFont(smallFont);
        javaDetectedLabel.setForeground(theme.subtleText);
        javaDetectedLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        javaDetectedLabel.setBorder(UIScale.border(8, 16, 0, 16));
        panel.add(javaDetectedLabel);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel createAuthTab(ThemeManager.Theme theme, String fontName, Font uiFont, Font boldFont, Font smallFont) {
        TabScroll panel = new TabScroll();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(28, 28, 28, 28));
        panel.setName("Authentication");

        JLabel sectionTitle = new JLabel("Authentication");
        UIFactory.style(sectionTitle, fontName, Font.BOLD, 20);
        sectionTitle.setForeground(theme.titleColor);
        sectionTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sectionTitle);
        panel.add(Box.createVerticalStrut(UIScale.px(24)));

        panel.add(createFieldRow("Auth Mode", "Authentication method for Minecraft", theme, fontName, uiFont, boldFont, smallFont, () -> {
            authModeComboBox = new JComboBox<>(new String[]{"offline", "demo", "online"});
            UIFactory.styleComboBox(authModeComboBox, theme, fontName);
            authModeComboBox.addActionListener(e -> updateAuthStatus());
            return authModeComboBox;
        }));

        panel.add(createFieldRow("Username", "Your Minecraft username", theme, fontName, uiFont, boldFont, smallFont, () -> {
            usernameField = new JTextField();
            usernameField.setFont(uiFont);
            usernameField.setBackground(theme.comboBoxBackground);
            usernameField.setForeground(theme.comboBoxForeground);
            usernameField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));
            usernameField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                public void changedUpdate(javax.swing.event.DocumentEvent e) { updateAuthStatus(); }
                public void insertUpdate(javax.swing.event.DocumentEvent e) { updateAuthStatus(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { updateAuthStatus(); }
            });
            return usernameField;
        }));

        panel.add(createFieldRow("Offline skin", "Use the selected imported skin when launching in offline mode", theme, fontName, uiFont, boldFont, smallFont, () -> {
            offlineSkinCheckBox = new JCheckBox("Use selected skin in offline mode");
            offlineSkinCheckBox.setFont(uiFont);
            offlineSkinCheckBox.setForeground(theme.foreground);
            offlineSkinCheckBox.setOpaque(false);
            offlineSkinCheckBox.setFocusPainted(false);
            return offlineSkinCheckBox;
        }));

        authStatusLabel = new JLabel(" ");
        authStatusLabel.setFont(smallFont.deriveFont(Font.ITALIC));
        authStatusLabel.setForeground(theme.subtleText);
        authStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        authStatusLabel.setBorder(UIScale.border(12, 16, 0, 16));
        panel.add(authStatusLabel);

        msLoginBtn = UIFactory.createAccentButton("Login with Microsoft", theme, fontName);
        msLoginBtn.setBorder(BorderFactory.createEmptyBorder(10, 24, 10, 24));
        msLoginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        msLoginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, msLoginBtn.getPreferredSize().height));
        msLoginBtn.addActionListener(e -> onMicrosoftLogin());
        panel.add(msLoginBtn);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        JLabel helpLabel = new JLabel("<html><body style='width: 420px; padding: 12px; background: " + colorToHex(theme.panelBackground) + "; border: 1px solid " + colorToHex(theme.borderColor) + "; border-radius: 6px;'>" +
            "<b>Offline mode:</b> Play singleplayer with any username.<br>" +
            "<b>Demo mode:</b> Try Minecraft for free (limited).<br>" +
            "<b>Online mode:</b> Sign in with your Microsoft account for multiplayer and skins." +
            "</body></html>");
        helpLabel.setFont(smallFont);
        helpLabel.setForeground(theme.foreground);
        helpLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        helpLabel.setBorder(UIScale.border(16, 16, 0, 16));
        panel.add(helpLabel);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel createPerformanceTab(ThemeManager.Theme theme, String fontName, Font uiFont, Font boldFont, Font smallFont) {
        TileTheme tt = new TileTheme(theme, fontName);

        TabScroll panel = new TabScroll();
        panel.setLayout(new FlowGridLayout(620, 0, 14));
        panel.setBorder(UIScale.border(28, 28, 28, 28));
        panel.setBackground(theme.background);
        panel.setName("Performance");

        int recommended = GpuDetector.getRecommendedMaxRam();
        long totalRamMb = GpuDetector.getTotalSystemRamMb();
        long totalGb = totalRamMb / 1024;

        TileGroup memoryGroup = new TileGroup(tt, IconGenerator.Icon.INFO, "Memory Allocation");
        memoryGroup.getContentLayout().setBreakpoint(940, 2);

        int maxOptionsCount = Math.max(1, Math.min(32, (int) totalGb));
        String[] maxOptions = new String[maxOptionsCount];
        for (int i = 0; i < maxOptionsCount; i++) {
            maxOptions[i] = (i + 1) + " GB";
        }
        ComboTile maxRamTile = new ComboTile(tt, "Max RAM", maxOptions);
        maxRamBox = maxRamTile.getCombo();
        selectRamCombo(maxRamBox, ConfigManager.getMaxRam());

        int initialMinCount = Math.max(1, Math.min(ConfigManager.getMaxRam(), 16));
        String[] minOptions = new String[initialMinCount];
        for (int i = 0; i < initialMinCount; i++) {
            minOptions[i] = (i + 1) + " GB";
        }
        ComboTile minRamTile = new ComboTile(tt, "Min RAM", minOptions);
        minRamBox = minRamTile.getCombo();
        selectRamCombo(minRamBox, ConfigManager.getMinRam());

        maxRamBox.addActionListener(e -> rebuildMinRamOptions());

        StatTile recTile = new StatTile(tt, "Recommended", theme.successColor);
        recTile.setValue(recommended + " GB");
        StatTile sysTile = new StatTile(tt, "System RAM", theme.titleColor);
        sysTile.setValue(String.format("%.1f GB", totalRamMb / 1024.0));

        memoryGroup.addTile(maxRamTile);
        memoryGroup.addTile(minRamTile);
        memoryGroup.addTile(recTile);
        memoryGroup.addTile(sysTile);
        panel.add(memoryGroup);

        TileGroup presetGroup = new TileGroup(tt, IconGenerator.Icon.SETTINGS_GENERAL, "Performance Presets", 620);
        String[][] presets = {
            {"Balanced", "4", "2"},
            {"Performance", "8", "4"},
            {"Max Performance", "16", "8"},
            {"Low End PC", "2", "1"}
        };
        PresetTile presetTile = new PresetTile(tt, null, "Quick setup for different use cases", presets, values -> {
            int maxR = Integer.parseInt(values[1]);
            int minR = Integer.parseInt(values[2]);
            if (maxR <= (int) totalGb) {
                selectRamCombo(maxRamBox, maxR);
                rebuildMinRamOptions();
                selectRamCombo(minRamBox, minR);
            } else {
                JOptionPane.showMessageDialog(this,
                    "Preset requires " + maxR + " GB but system only has " + totalGb + " GB.",
                    "Insufficient RAM", JOptionPane.WARNING_MESSAGE);
            }
        });
        presetGroup.addTile(presetTile);
        panel.add(presetGroup);

        TileGroup optGroup = new TileGroup(tt, IconGenerator.Icon.CHECK, "Optimization");
        optGroup.getContentLayout().setBreakpoint(940, 2);

        FeatureTile optifine = new FeatureTile(tt, "OptiFine",
                "Injects the OptiFine performance and HD graphics mod at launch.",
                ConfigManager.isOptifineEnabled());
        optifine.setOnChange(() -> ConfigManager.setOptifineEnabled(optifine.isSelected()));

        FeatureTile zgc = new FeatureTile(tt, "Low-Latency Garbage Collector",
                "Switches the JVM to the ZGC garbage collector for more consistent frame times on modern hardware.",
                isZgcEnabled());
        zgc.setOnChange(() -> setZgcEnabled(zgc.isSelected()));

        optGroup.addTile(optifine);
        optGroup.addTile(zgc);
        panel.add(optGroup);

        TileGroup gpuGroup = new TileGroup(tt, IconGenerator.Icon.SETTINGS_INFO, "GPU Information", 620);
        InfoRow gpuRow = new InfoRow(tt, "Graphics", "Detecting...");
        InfoRow vramRow = new InfoRow(tt, "Video Memory", "Detecting...");
        InfoRow driverRow = new InfoRow(tt, "Driver", "Detecting...");
        gpuGroup.addTile(gpuRow);
        gpuGroup.addTile(vramRow);
        gpuGroup.addTile(driverRow);
        panel.add(gpuGroup);

        GpuDetector.detectSystemInfoAsync()
            .thenAccept(info -> SwingUtilities.invokeLater(() -> {
                GpuDetector.GpuInfo gpu = info.gpus.isEmpty()
                        ? new GpuDetector.GpuInfo("Unknown GPU", "Unknown", 0, "Unknown")
                        : info.gpus.get(0);
                gpuRow.setValue(gpu.getDisplayName());
                vramRow.setValue(gpu.getVramDisplay());
                driverRow.setValue(gpu.driverVersion == null || gpu.driverVersion.isEmpty()
                        ? "Unknown" : gpu.driverVersion);
                panel.revalidate();
                panel.repaint();
            }));

        return panel;
    }

    private void selectRamCombo(JComboBox<String> box, int gb) {
        if (box == null) return;
        for (int i = 0; i < box.getItemCount(); i++) {
            if (parseRam(box.getItemAt(i)) == gb) {
                box.setSelectedIndex(i);
                return;
            }
        }
        if (box.getItemCount() > 0) {
            box.setSelectedIndex(box.getItemCount() - 1);
        }
    }

    private void rebuildMinRamOptions() {
        if (maxRamBox == null || minRamBox == null) return;
        int max = parseRam((String) maxRamBox.getSelectedItem());
        int curMin = parseRam((String) minRamBox.getSelectedItem());
        if (curMin <= 0) curMin = ConfigManager.getMinRam();
        minRamBox.removeAllItems();
        int upper = Math.max(1, Math.min(max, 16));
        for (int i = 1; i <= upper; i++) {
            minRamBox.addItem(i + " GB");
        }
        selectRamCombo(minRamBox, Math.min(Math.max(curMin, 1), upper));
    }

    private static int parseRam(String label) {
        if (label == null) return 1;
        String digits = label.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 1;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private boolean isZgcEnabled() {
        return ConfigManager.getJVMArgs().contains("-XX:+UseZGC");
    }

    private void setZgcEnabled(boolean enabled) {
        String args = ConfigManager.getJVMArgs();
        String zgc = "-XX:+UseZGC";
        if (enabled) {
            if (!args.contains(zgc)) {
                args = args.trim().isEmpty() ? zgc : args.trim() + " " + zgc;
            }
        } else {
            args = args.replaceAll("\\s*" + Pattern.quote(zgc), "").trim();
        }
        ConfigManager.setJVMArgs(args);
    }

    private JPanel createAboutTab(ThemeManager.Theme theme, String fontName, Font uiFont, Font boldFont) {
        TabScroll panel = new TabScroll();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(28, 28, 28, 28));
        panel.setName("About");

        JLabel sectionTitle = new JLabel("About");
        UIFactory.style(sectionTitle, fontName, Font.BOLD, 20);
        sectionTitle.setForeground(theme.titleColor);
        sectionTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sectionTitle);
        panel.add(Box.createVerticalStrut(UIScale.px(24)));

        JLabel appName = new JLabel("NeoKit Launcher");
        UIFactory.style(appName, fontName, Font.BOLD, 28);
        appName.setForeground(theme.titleColor);
        appName.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(appName);

        panel.add(Box.createVerticalStrut(UIScale.px(6)));

        versionLabel = new JLabel("Version 1.0.0");
        versionLabel.setFont(uiFont);
        versionLabel.setForeground(theme.subtleText);
        versionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(versionLabel);

        panel.add(Box.createVerticalStrut(UIScale.px(24)));

        JLabel descLabel = new JLabel("<html><body style='width: 460px; color: " + colorToHex(theme.foreground) + ";'>" +
            "A modern Minecraft launcher with Modrinth integration.<br>" +
            "Browse, install, and manage mods directly from Modrinth.<br>" +
            "Supports multiple versions, offline/demo/online auth, and custom Java paths.<br><br>" +
            "Built with: Java 25, Swing (Nimbus), Gson, Log4j2, HttpClient<br>" +
            "Modrinth API v2 integration."
            + "</body></html>");
        descLabel.setFont(uiFont);
        descLabel.setForeground(theme.foreground);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(descLabel);

        panel.add(Box.createVerticalGlue());

        JLabel copyright = new JLabel("Not affiliated with Mojang AB or Microsoft.");
        UIFactory.style(copyright, fontName, Font.PLAIN, 10);
        copyright.setForeground(theme.subtleText);
        copyright.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(copyright);

        return panel;
    }

    private JPanel createLoadersTab(ThemeManager.Theme theme, String fontName, Font uiFont, Font boldFont, Font smallFont) {
        TabScroll panel = new TabScroll();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(theme.background);
        panel.setBorder(UIScale.border(28, 28, 28, 28));
        panel.setName("Loaders");

        JLabel sectionTitle = new JLabel("Mod Loaders");
        UIFactory.style(sectionTitle, fontName, Font.BOLD, 22);
        sectionTitle.setForeground(theme.titleColor);
        sectionTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sectionTitle);
        panel.add(Box.createVerticalStrut(UIScale.px(6)));

        JLabel desc = new JLabel("<html><body style='width: 500px;'>" +
                "Loaders let you run mods (Fabric, Quilt, Forge).<br>" +
                "Select an active loader \u2013 the launcher installs it automatically on launch if missing.<br>" +
                "Installed loaders are stored offline in ./loaders/ and work without internet." +
                "</body></html>");
        UIFactory.style(desc, fontName, Font.PLAIN, 13);
        desc.setForeground(theme.subtleText);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(desc);
        panel.add(Box.createVerticalStrut(UIScale.px(28)));

        // Active Loader Card
        JPanel activeLoaderCard = UIFactory.createCard(theme, false);
        activeLoaderCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        activeLoaderCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        activeLoaderCard.setLayout(new BoxLayout(activeLoaderCard, BoxLayout.Y_AXIS));
        activeLoaderCard.setBorder(BorderFactory.createCompoundBorder(
                activeLoaderCard.getBorder(),
                UIScale.border(16, 20, 16, 20)));

        JLabel activeLoaderTitle = new JLabel("Active Loader");
        UIFactory.style(activeLoaderTitle, fontName, Font.BOLD, 15);
        activeLoaderTitle.setForeground(theme.foreground);
        activeLoaderTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        activeLoaderCard.add(activeLoaderTitle);
        activeLoaderCard.add(Box.createVerticalStrut(UIScale.px(6)));

        JLabel activeLoaderDesc = new JLabel("Used when launching any Minecraft version (None = vanilla)");
        UIFactory.style(activeLoaderDesc, fontName, Font.PLAIN, 12);
        activeLoaderDesc.setForeground(theme.subtleText);
        activeLoaderDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        activeLoaderCard.add(activeLoaderDesc);
        activeLoaderCard.add(Box.createVerticalStrut(UIScale.px(14)));

        activeLoaderBox = UIFactory.createComboBox(theme, fontName, new String[]{"none", "fabric", "quilt", "forge"});
        activeLoaderBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        activeLoaderBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, activeLoaderBox.getPreferredSize().height));
        activeLoaderCard.add(activeLoaderBox);

        panel.add(activeLoaderCard);
        panel.add(Box.createVerticalStrut(UIScale.px(24)));

        // Installed Loaders Section
        JLabel installedTitle = new JLabel("Installierte Loader");
        UIFactory.style(installedTitle, fontName, Font.BOLD, 16);
        installedTitle.setForeground(theme.foreground);
        installedTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(installedTitle);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        JPanel installedPanel = new JPanel();
        installedPanel.setLayout(new BoxLayout(installedPanel, BoxLayout.Y_AXIS));
        installedPanel.setOpaque(false);
        installedPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        installedPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        panel.add(installedPanel);
        renderInstalledLoaders(installedPanel, theme, fontName, uiFont, boldFont, smallFont);

        panel.add(Box.createVerticalStrut(UIScale.px(28)));

        // Install Loader Card
        JPanel installCard = UIFactory.createCard(theme, false);
        installCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        installCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        installCard.setLayout(new BoxLayout(installCard, BoxLayout.Y_AXIS));
        installCard.setBorder(BorderFactory.createCompoundBorder(
                installCard.getBorder(),
                UIScale.border(16, 20, 16, 20)));

        JLabel installTitle = new JLabel("Loader installieren");
        UIFactory.style(installTitle, fontName, Font.BOLD, 15);
        installTitle.setForeground(theme.foreground);
        installTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        installCard.add(installTitle);
        installCard.add(Box.createVerticalStrut(UIScale.px(12)));

        java.util.List<String> installedVersions = listInstalledVersions();
        JComboBox<String> mcVersionBox = UIFactory.createComboBox(theme, fontName, installedVersions.toArray(new String[0]));
        mcVersionBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        mcVersionBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, mcVersionBox.getPreferredSize().height));
        installCard.add(mcVersionBox);
        installCard.add(Box.createVerticalStrut(UIScale.px(10)));

        JComboBox<String> loaderBox = UIFactory.createComboBox(theme, fontName, new String[]{"fabric", "quilt", "forge"});
        loaderBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        loaderBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, loaderBox.getPreferredSize().height));
        installCard.add(loaderBox);
        installCard.add(Box.createVerticalStrut(UIScale.px(16)));

        JButton installBtn = UIFactory.createAccentButton("Loader installieren", theme, fontName);
        installBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        installBtn.addActionListener(e -> {
            String mc = (String) mcVersionBox.getSelectedItem();
            String loader = (String) loaderBox.getSelectedItem();
            if (mc == null || loader == null) return;
            installLoaderWithProgress(loader, mc, installedPanel, theme, fontName, uiFont, boldFont, smallFont);
        });
        installCard.add(installBtn);

        panel.add(installCard);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private java.util.List<String> listInstalledVersions() {
        java.util.List<String> result = new java.util.ArrayList<>();
        try {
            Path versionsDir = Paths.get(ConfigManager.getMinecraftDirectory()).resolve("versions");
            if (Files.isDirectory(versionsDir)) {
                try (var stream = Files.list(versionsDir)) {
                    stream.filter(Files::isDirectory)
                            .filter(p -> LoaderManager.getLoaderNameFromVersion(p.getFileName().toString()) == null)
                            .map(p -> p.getFileName().toString())
                            .sorted()
                            .forEach(result::add);
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to list versions for loader install: " + e.getMessage());
        }
        return result;
    }

    private void renderInstalledLoaders(JPanel container, ThemeManager.Theme theme, String fontName,
                                        Font uiFont, Font boldFont, Font smallFont) {
        container.removeAll();
        java.util.List<InstalledLoader> loaders = LoaderManager.getInstalledLoaders();
        if (loaders.isEmpty()) {
            JPanel emptyCard = UIFactory.createCard(theme, false);
            emptyCard.setLayout(new BoxLayout(emptyCard, BoxLayout.Y_AXIS));
            emptyCard.setBorder(BorderFactory.createCompoundBorder(
                    emptyCard.getBorder(),
                    UIScale.border(16, 20, 16, 20)));
            emptyCard.setAlignmentX(Component.LEFT_ALIGNMENT);
            emptyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, UIScale.px(80)));

            JLabel empty = new JLabel("No loaders installed yet.");
            UIFactory.style(empty, fontName, Font.PLAIN, 14);
            empty.setForeground(theme.subtleText);
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            emptyCard.add(empty);

            container.add(emptyCard);
        } else {
            for (InstalledLoader loader : loaders) {
                container.add(createInstalledLoaderRow(loader, container, theme, fontName, uiFont, boldFont, smallFont));
                container.add(Box.createVerticalStrut(UIScale.px(12)));
            }
        }
        container.revalidate();
        container.repaint();
    }

    private JPanel createInstalledLoaderRow(InstalledLoader loader, JPanel container, ThemeManager.Theme theme,
                                            String fontName, Font uiFont, Font boldFont, Font smallFont) {
        boolean valid = LoaderManager.isValid(loader);
        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setOpaque(true);
        row.setBackground(theme.cardBackground);
        row.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, DesignSystem.Radii.CARD_RADIUS),
                UIScale.border(14, 16, 14, 16)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, UIScale.px(88)));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel nameLabel = new JLabel(loader.getLoaderName() + " " + loader.getVersion() + " - Minecraft " + loader.getMcVersion());
        UIFactory.style(nameLabel, fontName, Font.BOLD, 14);
        nameLabel.setForeground(theme.foreground);
        info.add(nameLabel);
        info.add(Box.createVerticalStrut(UIScale.px(8)));

        String status = valid ? "OK - offline-ready" : "Beschädigt - Neu installieren erforderlich";
        JLabel statusLabel = new JLabel(status);
        UIFactory.style(statusLabel, fontName, Font.PLAIN, 12);
        statusLabel.setForeground(valid ? theme.successColor : theme.warningColor);
        info.add(statusLabel);

        row.add(info, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JButton removeBtn = UIFactory.createSmallButton("Entfernen", theme, fontName, e -> {
            LoaderManager.uninstallLoader(loader.getLoaderName(), loader.getMcVersion());
            renderInstalledLoaders(container, theme, fontName, uiFont, boldFont, smallFont);
        });
        removeBtn.setForeground(theme.errorColor);
        removeBtn.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(ThemeManager.withAlpha(theme.errorColor, 140), 1, DesignSystem.Radii.BUTTON_RADIUS - 2),
                UIScale.border(6, 12, 6, 12)));
        actions.add(removeBtn);

        JButton reinstallBtn = UIFactory.createSmallButton("Neu installieren", theme, fontName, e ->
            installLoaderWithProgress(loader.getLoaderName(), loader.getMcVersion(), container, theme, fontName, uiFont, boldFont, smallFont));
        actions.add(reinstallBtn);

        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private void installLoaderWithProgress(String loader, String mcVersion, JPanel container, ThemeManager.Theme theme,
                                           String fontName, Font uiFont, Font boldFont, Font smallFont) {
        JDialog dialog = new JDialog(this, "Installing " + loader + " Loader...", true);
        dialog.setSize(UIScale.dim(430, 170));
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

        dialog.setContentPane(panel);

        CompletableFuture.supplyAsync(() -> {
            try {
                Path mcDir = Paths.get(ConfigManager.getMinecraftDirectory());
                return LoaderManager.installLoader(loader, mcVersion, mcDir);
            } catch (Exception e) {
                NeoKitLogger.error("Failed to install loader " + loader + " for " + mcVersion, e);
                return null;
            }
        }, ShutdownManager.getInstance().getExecutorService())
                .orTimeout(15, java.util.concurrent.TimeUnit.MINUTES)
                .exceptionally(ex -> null)
                .thenAcceptAsync(installed -> {
                    dialog.dispose();
                    if (installed != null) {
                        renderInstalledLoaders(container, theme, fontName, uiFont, boldFont, smallFont);
                        JOptionPane.showMessageDialog(this,
                                "Loader \"" + loader + " " + installed.getVersion() + "\" for " + mcVersion + " installed.",
                                "Installed", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this,
                                "Failed to install \"" + loader + "\" for " + mcVersion + ".\nCheck the launcher log for details.",
                                "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }, SwingUtilities::invokeLater);

        dialog.setVisible(true);
    }

    private String colorToHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private JPanel createFieldRow(String label, String description, ThemeManager.Theme theme, String fontName,
                                   Font uiFont, Font boldFont, Font smallFont, java.util.function.Supplier<JComponent> fieldSupplier) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(UIScale.border(0, 0, 20, 0));

        JLabel labelComp = new JLabel(label);
        labelComp.setFont(boldFont);
        labelComp.setForeground(theme.foreground);
        labelComp.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(labelComp);

        row.add(Box.createVerticalStrut(UIScale.px(3)));

        JLabel descComp = new JLabel(description);
        descComp.setFont(smallFont);
        descComp.setForeground(theme.subtleText);
        descComp.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(descComp);

        row.add(Box.createVerticalStrut(UIScale.px(8)));

        JComponent field = fieldSupplier.get();
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        row.add(field);

        return row;
    }

    private void loadSettings() {
        String jp = ConfigManager.getJavaPath();
        javaPathField.setText(jp.equals("auto") ? "auto" : jp);
        String themeName = ConfigManager.getTheme();
        for (int i = 0; i < themeComboBox.getItemCount(); i++) {
            if (themeComboBox.getItemAt(i).equals(themeName)) {
                themeComboBox.setSelectedIndex(i);
                break;
            }
        }
        minecraftDirField.setText(ConfigManager.getMinecraftDirectory());
        authModeComboBox.setSelectedItem(ConfigManager.getAuthMode());
        usernameField.setText(ConfigManager.getUsername());
        offlineSkinCheckBox.setSelected(ConfigManager.isOfflineSkinEnabled());
        if (maxRamBox != null) selectRamCombo(maxRamBox, ConfigManager.getMaxRam());
        if (minRamBox != null) selectRamCombo(minRamBox, ConfigManager.getMinRam());
        if (activeLoaderBox != null) activeLoaderBox.setSelectedItem(ConfigManager.getSelectedLoader());
    }

    private void updateAuthStatus() {
        String mode = (String) authModeComboBox.getSelectedItem();
        String username = usernameField.getText();
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        String status;
        Color color;

        if (mode == null) {
            status = "Not configured";
            color = theme.subtleText;
        } else {
            switch (mode) {
                case "online":
                    if (ConfigManager.getAccessToken() != null && !ConfigManager.getAccessToken().isEmpty()) {
                        status = "Online mode \u2014 " + ConfigManager.getUsername();
                        color = theme.successColor;
                    } else {
                        status = "Online mode \u2014 Click 'Login with Microsoft'";
                        color = theme.warningColor;
                    }
                    break;
                case "demo":
                    status = "Demo mode \u2014 ready";
                    color = theme.successColor;
                    break;
                case "offline":
                    if (username != null && !username.trim().isEmpty()) {
                        status = "Offline mode \u2014 " + username.trim();
                        color = theme.successColor;
                    } else {
                        status = "Enter a username for offline mode";
                        color = theme.warningColor;
                    }
                    break;
                default:
                    status = "";
                    color = theme.subtleText;
            }
        }

        authStatusLabel.setText(status);
        authStatusLabel.setForeground(color);
    }

    private void onMicrosoftLogin() {
        msLoginBtn.setEnabled(false);
        msLoginBtn.setText("Starting login...");
        authStatusLabel.setText("Requesting device code...");
        authStatusLabel.setForeground(ThemeManager.getCurrentTheme().subtleText);

        CompletableFuture<MicrosoftAuthProvider.AuthResult> future = AuthManager.loginMicrosoft(status -> {
            SwingUtilities.invokeLater(() -> authStatusLabel.setText(status));
        });

        future.thenAcceptAsync(result -> SwingUtilities.invokeLater(() -> {
            msLoginBtn.setEnabled(true);
            msLoginBtn.setText("Login with Microsoft");
            if (result.success) {
                authStatusLabel.setText("Login successful: " + result.username);
                authStatusLabel.setForeground(ThemeManager.getCurrentTheme().successColor);
                usernameField.setText(result.username);
                authModeComboBox.setSelectedItem("online");
            } else {
                authStatusLabel.setText(toUserMessage(result.error));
                authStatusLabel.setForeground(ThemeManager.getCurrentTheme().errorColor);
            }
        }));
    }

    private void onDetectJava() {
        ShutdownManager.getInstance().getExecutorService().submit(() -> {
            Optional<String> detected = JavaDetector.detectJavaPath(false);
            if (detected.isPresent()) {
                SwingUtilities.invokeLater(() -> {
                    javaPathField.setText(detected.get());
                    javaDetectedLabel.setText("Detected: " + detected.get());
                    javaDetectedLabel.setForeground(ThemeManager.getCurrentTheme().successColor);
                });
            } else {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this, "Java not detected", "Error", JOptionPane.ERROR_MESSAGE));
            }
        });
    }

    private void onBrowseJava() {
        File selected = PlatformFileChooser.chooseFile(this, "Select Java Executable", null, null);
        if (selected != null) {
            javaPathField.setText(selected.getAbsolutePath());
        }
    }

    private void onBrowseDir() {
        String currentDirectory = minecraftDirField.getText().trim();
        File initialDirectory = currentDirectory.isEmpty() ? null : new File(currentDirectory);
        File selected = PlatformFileChooser.chooseDirectory(this, "Select Minecraft Directory", initialDirectory);
        if (selected != null) {
            minecraftDirField.setText(selected.getAbsolutePath());
        }
    }

    private void onSave() {
        String jp = javaPathField.getText().trim();
        String theme = (String) themeComboBox.getSelectedItem();
        String md = minecraftDirField.getText().trim();
        String authMode = (String) authModeComboBox.getSelectedItem();
        String username = usernameField.getText().trim();

        if (jp.isEmpty() || md.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Java Path and Minecraft Directory cannot be empty", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if ("offline".equals(authMode) && username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username is required for offline mode", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        ConfigManager.setJavaPath(jp);
        ConfigManager.setTheme(theme);
        ConfigManager.setMinecraftDirectory(md);
        ConfigManager.setAuthMode(authMode);
        ConfigManager.setUsername(username);
        ConfigManager.setOfflineSkinEnabled(offlineSkinCheckBox.isSelected());

        if (maxRamBox != null && maxRamBox.getSelectedItem() != null) {
            ConfigManager.setMaxRam(parseRam((String) maxRamBox.getSelectedItem()));
        }
        if (minRamBox != null && minRamBox.getSelectedItem() != null) {
            ConfigManager.setMinRam(parseRam((String) minRamBox.getSelectedItem()));
        }

        if (authMode != null) {
            AuthManager.setAuthMode(authMode);
            if (!username.isEmpty()) {
                AuthManager.setUsername(username);
            }
        }

        if (activeLoaderBox != null && activeLoaderBox.getSelectedItem() != null) {
            ConfigManager.setSelectedLoader((String) activeLoaderBox.getSelectedItem());
        }

        ThemeManager.applyTheme(parentFrame);
        dispose();
    }

    private static String toUserMessage(String error) {
        if (error == null || error.isEmpty()) return "Login failed. Please try again.";
        if (error.contains("invalid_grant") || error.contains("Session expired")) {
            return "Microsoft login expired or invalid. Please try again.";
        }
        if (error.contains("declined")) return "Login was declined.";
        if (error.contains("No Minecraft profile")) return "No Minecraft profile found. Do you own the game?";
        if (error.contains("No Xbox account")) return "No Xbox account found. Please create one.";
        if (error.contains("No refresh token")) return "Session expired. Please log in again.";
        return error;
    }

    private static final class DialogTitleBar extends JPanel {
        private Point dragOffset;

        private DialogTitleBar(JDialog dialog, String title, ThemeManager.Theme theme, String fontName) {
            setLayout(new BorderLayout());
            setOpaque(true);
            setBackground(theme.toolbarBackground);
            setPreferredSize(UIScale.dim(0, DesignSystem.Sizes.TITLEBAR_HEIGHT));
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, theme.borderColor));

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(DesignSystem.Typography.fontBold(DesignSystem.Typography.SIZE_LG));
            titleLabel.setForeground(theme.textPrimary);
            titleLabel.setBorder(UIFactory.border(0, 16, 0, 0));
            add(titleLabel, BorderLayout.WEST);

            JButton closeBtn = new JButton();
            closeBtn.setContentAreaFilled(false);
            closeBtn.setOpaque(true);
            closeBtn.setBackground(theme.toolbarBackground);
            closeBtn.setBorderPainted(false);
            closeBtn.setFocusPainted(false);
            closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            closeBtn.setToolTipText("Close");
            closeBtn.setPreferredSize(UIFactory.dim(40, DesignSystem.Sizes.TITLEBAR_HEIGHT));
            closeBtn.setIcon(IconGenerator.getIcon(IconGenerator.Icon.CLOSE, DesignSystem.Sizes.ICON_SIZE_SM, theme.textSecondary));
            closeBtn.addActionListener(e -> dialog.dispose());
            closeBtn.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    closeBtn.setBackground(theme.errorColor);
                    closeBtn.setIcon(IconGenerator.getIcon(IconGenerator.Icon.CLOSE, DesignSystem.Sizes.ICON_SIZE_SM, Color.WHITE));
                }
                @Override public void mouseExited(MouseEvent e) {
                    closeBtn.setBackground(theme.toolbarBackground);
                    closeBtn.setIcon(IconGenerator.getIcon(IconGenerator.Icon.CLOSE, DesignSystem.Sizes.ICON_SIZE_SM, theme.textSecondary));
                }
            });

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            buttons.setOpaque(false);
            buttons.add(closeBtn);
            add(buttons, BorderLayout.EAST);

            MouseAdapter drag = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1) dragOffset = e.getPoint();
                }
                @Override public void mouseDragged(MouseEvent e) {
                    if (dragOffset != null) {
                        Point p = e.getLocationOnScreen();
                        dialog.setLocation(p.x - dragOffset.x, p.y - dragOffset.y);
                    }
                }
            };
            addMouseListener(drag);
            addMouseMotionListener(drag);
            titleLabel.addMouseListener(drag);
            titleLabel.addMouseMotionListener(drag);
        }
    }
}
