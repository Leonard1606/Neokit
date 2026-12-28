package de.neokit.launcher.ui.home;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.launcher_core.GpuDetector;
import de.neokit.launcher.ui.FlowGridLayout;
import de.neokit.launcher.ui.HfwLayout;
import de.neokit.launcher.ui.IconGenerator;
import de.neokit.launcher.ui.TabScroll;
import de.neokit.launcher.ui.ThemeManager;
import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.ui.WrapText;
import de.neokit.launcher.ui.auth.AuthManager;
import de.neokit.launcher.ui.performance.InfoRow;
import de.neokit.launcher.ui.performance.InfoTile;
import de.neokit.launcher.ui.performance.MetricTile;
import de.neokit.launcher.ui.performance.StatTile;
import de.neokit.launcher.ui.performance.TileGroup;
import de.neokit.launcher.ui.performance.TileTheme;
import de.neokit.launcher.version_manager.Version;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class HomePanel extends JPanel {

    public interface Callbacks {
        void onLaunch();
        void onRefresh();
        void onVersionSelected(Version version);
        void onQuickPlay(Version version);
    }

    private static final int QUICK_PLAY_LIMIT = 6;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ThemeManager.Theme theme;
    private final String fontName;
    private final TileTheme tt;
    private final Callbacks callbacks;
    private final TabScroll view;

    private JLabel welcomeLabel;
    private JLabel sessionDotLabel;
    private JLabel sessionStatusLabel;
    private JLabel versionStatusLabel;
    private JLabel heroVersionLabel;
    private JButton launchButton;

    private StatTile totalTile, releaseTile, snapshotTile, customTile;
    private TileGroup quickPlayGroup;
    private MetricTile heapTile;
    private InfoRow profileUserRow, profileUuidRow, profileAuthRow, profileStatusRow;
    private InfoRow modsCountRow, modsOptifineRow, modsJavaRow, modsRamRow;
    private InfoRow osRow, cpuRow, coresRow, threadsRow, ramRow, gpuRow;

    private List<Version> versions = List.of();
    private String selectedVersionId = "";
    private javax.swing.Timer heapTimer;

    public HomePanel(ThemeManager.Theme theme, String fontName, Callbacks callbacks) {
        this.theme = theme;
        this.fontName = fontName;
        this.tt = new TileTheme(theme, fontName);
        this.callbacks = callbacks;

        setLayout(new BorderLayout());
        setBackground(theme.background);

        add(createHeader(), BorderLayout.NORTH);

        FlowGridLayout rootLayout = new FlowGridLayout(0, 0, 14);

        view = new TabScroll();
        view.setLayout(rootLayout);
        view.setBorder(UIScale.border(0, 32, 32, 32));
        view.setOpaque(false);

        view.add(createLaunchHero());
        quickPlayGroup = createQuickPlayGroup();
        view.add(quickPlayGroup);
        view.add(createOverviewGroup());
        view.add(createProfileGroup());
        view.add(createModsGroup());
        view.add(createSystemGroup());
        view.add(createNewsGroup());

        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(theme.background);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        updateUser();
        loadSystemInfo();
        loadModCount();
        setLaunchEnabled(false);
        startHeapMonitor();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(UIScale.px(16), 0));
        header.setBackground(theme.background);
        header.setBorder(UIScale.border(24, 32, 18, 32));

        JPanel welcomeText = new JPanel();
        welcomeText.setLayout(new BoxLayout(welcomeText, BoxLayout.Y_AXIS));
        welcomeText.setOpaque(false);

        welcomeLabel = UIFactory.label("Welcome to NeoKit", fontName, Font.BOLD, 23);
        welcomeLabel.setForeground(theme.titleColor);
        welcomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        welcomeText.add(welcomeLabel);

        welcomeText.add(Box.createVerticalStrut(UIScale.px(4)));

        JLabel subtitle = UIFactory.label("Your Minecraft worlds, ready when you are.", fontName, Font.PLAIN, 12);
        subtitle.setForeground(theme.subtleText);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        welcomeText.add(subtitle);

        welcomeText.add(Box.createVerticalStrut(UIScale.px(12)));

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(6), 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        sessionDotLabel = new JLabel();
        UIScale.setScaledIcon(sessionDotLabel, IconGenerator.Icon.BADGE_DOT, 8, theme.subtleText);
        statusRow.add(sessionDotLabel);

        sessionStatusLabel = UIFactory.label("Offline", fontName, Font.BOLD, 11);
        sessionStatusLabel.setForeground(theme.subtleText);
        statusRow.add(sessionStatusLabel);

        JLabel separator = UIFactory.label("\u00b7", fontName, Font.PLAIN, 11);
        separator.setForeground(theme.subtleText);
        statusRow.add(separator);

        versionStatusLabel = UIFactory.label("No version selected", fontName, Font.PLAIN, 11);
        versionStatusLabel.setForeground(theme.subtleText);
        statusRow.add(versionStatusLabel);

        welcomeText.add(statusRow);
        header.add(welcomeText, BorderLayout.WEST);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIScale.px(10), UIScale.px(4)));
        quickActions.setOpaque(false);

        JButton refreshBtn = UIFactory.createSecondaryButton("Refresh", theme, fontName);
        refreshBtn.setBorder(UIScale.border(10, 20, 10, 20));
        refreshBtn.setToolTipText("Refresh the version list");
        refreshBtn.addActionListener(e -> callbacks.onRefresh());

        quickActions.add(refreshBtn);

        header.add(quickActions, BorderLayout.EAST);

        UIFactory.GradientBar accentLine = new UIFactory.GradientBar(
                theme.accentGradientStart, theme.accentGradientEnd, false);
        accentLine.setPreferredSize(UIScale.dim(0, 3));
        header.add(accentLine, BorderLayout.SOUTH);
        return header;
    }

    private JPanel createLaunchHero() {
        LaunchHeroCard hero = new LaunchHeroCard();
        hero.setLayout(new BorderLayout(UIScale.px(12), 0));
        hero.setBorder(UIScale.border(24, 28, 24, 28));

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));

        JLabel eyebrow = UIFactory.label("NEOKIT  /  MINECRAFT LAUNCHER", fontName, Font.BOLD, 10);
        eyebrow.setForeground(theme.accentGradientStart);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(eyebrow);
        copy.add(Box.createVerticalStrut(UIScale.px(10)));

        JLabel title = UIFactory.label("Play your way.", fontName, Font.BOLD, 29);
        title.setForeground(theme.titleColor);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(title);
        copy.add(Box.createVerticalStrut(UIScale.px(5)));

        JLabel subtitle = UIFactory.label("Choose a version and jump back into your world.", fontName, Font.PLAIN, 12);
        subtitle.setForeground(theme.textSecondary);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(subtitle);
        copy.add(Box.createVerticalStrut(UIScale.px(14)));

        JPanel versionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(7), 0));
        versionRow.setOpaque(false);
        versionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel versionDot = new JLabel();
        UIScale.setScaledIcon(versionDot, IconGenerator.Icon.BADGE_DOT, 8, theme.accentColor);
        versionRow.add(versionDot);
        heroVersionLabel = UIFactory.label("Select a version to get started", fontName, Font.BOLD, 11);
        heroVersionLabel.setForeground(theme.foreground);
        versionRow.add(heroVersionLabel);
        copy.add(versionRow);
        copy.add(Box.createVerticalStrut(UIScale.px(16)));

        launchButton = UIFactory.createGradientButton("PLAY MINECRAFT", theme, fontName, Font.BOLD, 12);
        launchButton.setIcon(IconGenerator.getIcon(IconGenerator.Icon.PLAY, UIScale.px(13), Color.WHITE));
        launchButton.setIconTextGap(UIScale.px(9));
        launchButton.setBorder(UIScale.border(11, 20, 11, 20));
        launchButton.setToolTipText("Launch the selected version");
        launchButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        launchButton.addActionListener(e -> callbacks.onLaunch());
        copy.add(launchButton);
        hero.add(copy, BorderLayout.CENTER);

        hero.add(new HeroArtwork(theme), BorderLayout.EAST);
        return hero;
    }

    private TileGroup createQuickPlayGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.VERSIONS, "Quick Play", 200);
        FlowGridLayout gl = group.getContentLayout();
        gl.setBreakpoint(400, 2);
        gl.setBreakpoint(700, 3);
        gl.setBreakpoint(1100, 4);
        gl.setBreakpoint(1500, 5);
        gl.setBreakpoint(2000, 6);
        return group;
    }

    private TileGroup createOverviewGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.PERFORMANCE, "Overview", 200);
        FlowGridLayout gl = group.getContentLayout();
        gl.setBreakpoint(400, 2);
        gl.setBreakpoint(700, 3);
        gl.setBreakpoint(1000, 4);

        totalTile = new StatTile(tt, "Total Versions", theme.titleColor);
        releaseTile = new StatTile(tt, "Releases", theme.successColor);
        snapshotTile = new StatTile(tt, "Snapshots", theme.warningColor);
        customTile = new StatTile(tt, "Custom", theme.accentColor);

        group.addTile(totalTile);
        group.addTile(releaseTile);
        group.addTile(snapshotTile);
        group.addTile(customTile);
        return group;
    }

    private TileGroup createProfileGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.USER, "Profile & Session", 300);

        profileUserRow = new InfoRow(tt, "Username", "Player");
        profileUuidRow = new InfoRow(tt, "UUID", "\u2014");
        profileAuthRow = new InfoRow(tt, "Auth Mode", "\u2014");
        profileStatusRow = new InfoRow(tt, "Session", "\u2014");

        group.addTile(profileUserRow);
        group.addTile(profileUuidRow);
        group.addTile(profileAuthRow);
        group.addTile(profileStatusRow);
        return group;
    }

    private TileGroup createModsGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.MODS, "Mods & Performance", 300);

        modsCountRow = new InfoRow(tt, "Installed Mods", "\u2014");
        modsOptifineRow = new InfoRow(tt, "OptiFine", ConfigManager.isOptifineEnabled() ? "Enabled" : "Disabled");
        modsJavaRow = new InfoRow(tt, "Java", System.getProperty("java.version"));
        modsRamRow = new InfoRow(tt, "Allocated RAM", ConfigManager.getMaxRam() + " GB");

        heapTile = new MetricTile(tt, "Launcher Memory");

        group.addTile(modsCountRow);
        group.addTile(modsOptifineRow);
        group.addTile(modsJavaRow);
        group.addTile(modsRamRow);
        group.addTile(heapTile);
        return group;
    }

    private TileGroup createSystemGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.SETTINGS_INFO, "System Information", 300);

        osRow = new InfoRow(tt, "Operating System", "Detecting...");
        cpuRow = new InfoRow(tt, "Processor", "Detecting...");
        coresRow = new InfoRow(tt, "Cores", "\u2014");
        threadsRow = new InfoRow(tt, "Threads", "\u2014");
        ramRow = new InfoRow(tt, "System RAM", "Detecting...");
        gpuRow = new InfoRow(tt, "Graphics", "Detecting...");

        group.addTile(osRow);
        group.addTile(cpuRow);
        group.addTile(coresRow);
        group.addTile(threadsRow);
        group.addTile(ramRow);
        group.addTile(gpuRow);
        return group;
    }

    private TileGroup createNewsGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.INFO, "News & Tips");
        FlowGridLayout gl = group.getContentLayout();
        gl.setBreakpoint(460, 2);
        gl.setBreakpoint(760, 3);
        gl.setBreakpoint(1100, 4);

        group.addTile(new InfoTile(tt, "Latest Minecraft",
                "Check the Versions tab for the newest release and snapshot builds.", theme.accentColor));
        group.addTile(new InfoTile(tt, "OptiFine vs. Fabric",
                "OptiFine is not compatible with Fabric. Use Sodium, Lithium and Phosphor instead.", theme.warningColor));
        group.addTile(new InfoTile(tt, "Java 25 Required",
                "NeoKit requires Java 25 or newer for modern versions.", theme.successColor));
        group.addTile(new InfoTile(tt, "Shaders on Fabric",
                "For shader support on Fabric, install Iris instead of OptiFine.", theme.accentColor));

        return group;
    }

    public void setVersions(List<Version> versions) {
        this.versions = versions == null ? List.of() : versions;
        long releases = this.versions.stream().filter(v -> v.getType() == Version.Type.RELEASE).count();
        long snapshots = this.versions.stream().filter(v -> v.getType() == Version.Type.SNAPSHOT).count();
        long customs = this.versions.stream().filter(Version::isCustom).count();

        totalTile.setValue(String.valueOf(this.versions.size()));
        releaseTile.setValue(String.valueOf(releases));
        snapshotTile.setValue(String.valueOf(snapshots));
        customTile.setValue(String.valueOf(customs));

        refreshQuickPlay();
    }

    public void setLoadingVersions(boolean loading) {
        if (loading) {
            quickPlayGroup.clearTiles();
            for (int i = 0; i < 3; i++) quickPlayGroup.addTile(new QuickPlaySkeleton());
            quickPlayGroup.revalidate();
            quickPlayGroup.repaint();
        } else {
            refreshQuickPlay();
        }
    }

    public void setSelectedVersion(Version version) {
        String id = version != null ? version.getId() : "";
        boolean changed = !id.equals(selectedVersionId);
        selectedVersionId = id;
        if (changed) {
            refreshQuickPlay();
            view.revalidate();
            view.repaint();
        }
        versionStatusLabel.setText(id.isEmpty() ? "No version selected" : "Selected: " + id);
        versionStatusLabel.setForeground(id.isEmpty() ? theme.subtleText : theme.accentColor);
        heroVersionLabel.setText(id.isEmpty() ? "Select a version to get started" : "Ready to play  \u00b7  " + id);
    }

    public void setLaunchEnabled(boolean enabled) {
        launchButton.setEnabled(enabled);
        if (enabled) {
            launchButton.setBackground(theme.accentColor);
            launchButton.setForeground(Color.WHITE);
        } else {
            launchButton.setBackground(theme.buttonBackground);
            launchButton.setForeground(theme.subtleText);
        }
    }

    public void setLaunching(boolean launching) {
        launchButton.setText(launching ? "STARTING..." : "PLAY MINECRAFT");
        launchButton.setToolTipText(launching ? "Preparing Minecraft..." : "Launch the selected version");
    }

    public void updateUser() {
        String username = AuthManager.getUsername();
        boolean authed = ConfigManager.isAuthenticated() && !username.equals("Player");
        welcomeLabel.setText(authed ? "Welcome back, " + username : "Welcome");

        profileUserRow.setValue(username);
        profileUuidRow.setValue(AuthManager.getUUID());
        profileAuthRow.setValue(AuthManager.getAuthMode());

        String status;
        Color color;
        if (authed) {
            status = "Authenticated";
            color = theme.successColor;
        } else if (AuthManager.AUTH_DEMO.equals(AuthManager.getAuthMode())) {
            status = "Demo Mode";
            color = theme.warningColor;
        } else {
            status = "Offline";
            color = theme.subtleText;
        }

        sessionStatusLabel.setText(status);
        sessionStatusLabel.setForeground(color);
        UIScale.setScaledIcon(sessionDotLabel, IconGenerator.Icon.BADGE_DOT, 8, color);
        profileStatusRow.setValue(status);
    }

    private void refreshQuickPlay() {
        quickPlayGroup.clearTiles();

        if (versions.isEmpty()) {
            WrapText empty = new WrapText("No versions available. Click Refresh to load versions.");
            UIFactory.style(empty, fontName, Font.PLAIN, 12);
            empty.setForeground(theme.subtleText);
            quickPlayGroup.addTile(empty);
        } else {
            String lastVersionId = ConfigManager.getLastVersion();
            versions.stream()
                    .filter(v -> v.getType() == Version.Type.RELEASE)
                    .sorted((a, b) -> {
                        if (a.getId().equals(lastVersionId)) return -1;
                        if (b.getId().equals(lastVersionId)) return 1;
                        if (a.getReleaseTime() != null && b.getReleaseTime() != null) {
                            return b.getReleaseTime().compareTo(a.getReleaseTime());
                        }
                        return b.getId().compareTo(a.getId());
                    })
                    .limit(QUICK_PLAY_LIMIT)
                    .forEach(v -> quickPlayGroup.addTile(
                            new QuickPlayCard(theme, fontName, v, v.getId().equals(selectedVersionId),
                                    this::onCardSelected, this::onCardPlay)));
        }

        quickPlayGroup.revalidate();
        quickPlayGroup.repaint();
        view.revalidate();
        view.repaint();
    }

    private void onCardSelected(Version version) {
        callbacks.onVersionSelected(version);
    }

    private void onCardPlay(Version version) {
        callbacks.onQuickPlay(version);
    }

    private void loadModCount() {
        CompletableFuture.supplyAsync(() -> {
            int count = 0;
            try {
                String mcDir = ConfigManager.getMinecraftDirectory();
                if (mcDir == null) return 0;
                Path modsDir = Paths.get(mcDir, "mods");
                if (Files.exists(modsDir)) {
                    try (var stream = Files.list(modsDir)) {
                        count += stream.filter(p -> p.toString().endsWith(".jar")).count();
                    }
                }
                Path versionsDir = Paths.get(mcDir, "versions");
                if (Files.exists(versionsDir)) {
                    try (var stream = Files.list(versionsDir)) {
                        for (Path versionDir : stream.filter(Files::isDirectory).toList()) {
                            Path vMods = versionDir.resolve("mods");
                            if (Files.exists(vMods)) {
                                try (var vStream = Files.list(vMods)) {
                                    count += vStream.filter(p -> p.toString().endsWith(".jar")).count();
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
            return count;
        }).thenAcceptAsync(count -> SwingUtilities.invokeLater(() -> {
            modsCountRow.setValue(String.valueOf(count));
            modsCountRow.revalidate();
            modsCountRow.repaint();
        }), SwingUtilities::invokeLater);
    }

    private void loadSystemInfo() {
        GpuDetector.detectSystemInfoAsync()
            .thenAccept(info -> SwingUtilities.invokeLater(() -> {
                String cpuName = info.cpuName != null && !info.cpuName.isEmpty() ? info.cpuName : "Unknown";
                String ramDisplay = info.totalRamMb > 0 ? String.format("%.1f GB", info.totalRamMb / 1024.0) : "Unknown";

                osRow.setValue((info.osName != null ? info.osName : "Unknown")
                        + " " + (info.osVersion != null ? info.osVersion : ""));
                cpuRow.setValue(cpuName);
                coresRow.setValue(String.valueOf(info.cpuCores > 0 ? info.cpuCores : 0));
                threadsRow.setValue(String.valueOf(info.cpuThreads > 0 ? info.cpuThreads : 0));
                ramRow.setValue(ramDisplay);

                StringBuilder gpuText = new StringBuilder();
                for (GpuDetector.GpuInfo g : info.gpus) {
                    if (gpuText.length() > 0) gpuText.append("  \u00b7  ");
                    gpuText.append(g.getDisplayName()).append(" (").append(g.getVramDisplay()).append(")");
                }
                gpuRow.setValue(gpuText.length() == 0 ? "Unknown" : gpuText.toString());

                view.revalidate();
                view.repaint();
            }));
    }

    private void startHeapMonitor() {
        heapTimer = new javax.swing.Timer(2000, e -> refreshHeapMetric());
        heapTimer.setInitialDelay(0);
        heapTimer.start();
    }

    private void refreshHeapMetric() {
        if (heapTile == null) return;
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();
        long max = rt.maxMemory();
        int pct = max > 0 ? (int) Math.round(used * 100.0 / max) : 0;
        heapTile.setPercent(pct);
        heapTile.setDetail(String.format("%d MB / %d MB", used / (1024 * 1024), max / (1024 * 1024)));
        heapTile.setPercentColor(pct > 85 ? theme.warningColor : theme.successColor);
    }

    private final class LaunchHeroCard extends JPanel implements HfwLayout {
        private LaunchHeroCard() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            RoundRectangle2D card = new RoundRectangle2D.Double(0, 0, width - 1, height - 1,
                    UIScale.px(24), UIScale.px(24));
            g2.setPaint(new GradientPaint(0, 0, new Color(0x151D2B), width, height,
                    new Color(0x21182D)));
            g2.fill(card);
            g2.clip(card);
            g2.setColor(new Color(theme.accentGradientStart.getRed(), theme.accentGradientStart.getGreen(),
                    theme.accentGradientStart.getBlue(), 20));
            g2.fillOval(width - UIScale.px(235), -UIScale.px(120), UIScale.px(300), UIScale.px(300));
            g2.setColor(new Color(theme.accentGradientEnd.getRed(), theme.accentGradientEnd.getGreen(),
                    theme.accentGradientEnd.getBlue(), 18));
            g2.fillOval(width - UIScale.px(160), height - UIScale.px(100), UIScale.px(210), UIScale.px(210));
            g2.setColor(new Color(255, 255, 255, 22));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(card);
            g2.dispose();
        }

        @Override
        public int getPreferredHeight(int width) {
            return UIScale.px(236);
        }

        @Override
        public Dimension getPreferredSize() {
            return UIScale.dim(800, 236);
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(1, UIScale.px(220));
        }

    }

    private final class QuickPlaySkeleton extends JPanel {
        private QuickPlaySkeleton() {
            setOpaque(false);
            setPreferredSize(UIScale.dim(220, 92));
            setMinimumSize(UIScale.dim(160, 92));
            getAccessibleContext().setAccessibleName("Loading Minecraft instance");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g2.setColor(theme.cardBackground);
            g2.fillRoundRect(0, 0, width - 1, height - 1, UIScale.px(12), UIScale.px(12));
            g2.setColor(theme.borderColor);
            g2.drawRoundRect(0, 0, width - 1, height - 1, UIScale.px(12), UIScale.px(12));
            g2.setColor(theme.panelBackgroundAlt);
            g2.fillRoundRect(UIScale.px(14), UIScale.px(20), Math.max(50, width / 3), UIScale.px(12), 8, 8);
            g2.fillRoundRect(UIScale.px(14), UIScale.px(43), Math.max(78, width / 2), UIScale.px(9), 8, 8);
            g2.dispose();
        }
    }

    private static final class HeroArtwork extends JComponent {
        private final ThemeManager.Theme theme;
        private final Icon logo;

        private HeroArtwork(ThemeManager.Theme theme) {
            this.theme = theme;
            this.logo = IconGenerator.getIcon(IconGenerator.Icon.LOGO, UIScale.px(80), Color.WHITE);
            setPreferredSize(UIScale.dim(122, 150));
            setMinimumSize(UIScale.dim(96, 120));
            setToolTipText("NeoKit");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - UIScale.px(12);
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            g2.setColor(new Color(theme.accentGradientStart.getRed(), theme.accentGradientStart.getGreen(),
                    theme.accentGradientStart.getBlue(), 20));
            g2.fillOval(x, y, size, size);
            g2.setColor(new Color(theme.accentGradientEnd.getRed(), theme.accentGradientEnd.getGreen(),
                    theme.accentGradientEnd.getBlue(), 55));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawOval(x + UIScale.px(9), y + UIScale.px(9), size - UIScale.px(18), size - UIScale.px(18));
            logo.paintIcon(this, g2, (getWidth() - logo.getIconWidth()) / 2,
                    (getHeight() - logo.getIconHeight()) / 2);
            g2.dispose();
        }
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        if (heapTimer != null) {
            heapTimer.stop();
        }
    }

    private static IconGenerator.Icon versionIcon(Version v) {
        if (v.isCustom()) return IconGenerator.Icon.VERSION_PLAY;
        return switch (v.getType()) {
            case RELEASE -> IconGenerator.Icon.VERSION_RELEASE;
            case SNAPSHOT -> IconGenerator.Icon.VERSION_SNAPSHOT;
            case OLD_BETA -> IconGenerator.Icon.VERSION_BETA;
            case OLD_ALPHA -> IconGenerator.Icon.VERSION_ALPHA;
            default -> IconGenerator.Icon.VERSION_UNKNOWN;
        };
    }

    private static class QuickPlayCard extends JPanel implements HfwLayout {
        private final ThemeManager.Theme theme;
        private final String fontName;
        private final Version version;
        private final boolean selected;
        private final Consumer<Version> onSelect;
        private final Consumer<Version> onPlay;

        QuickPlayCard(ThemeManager.Theme theme, String fontName, Version version, boolean selected,
                      Consumer<Version> onSelect, Consumer<Version> onPlay) {
            this.theme = theme;
            this.fontName = fontName;
            this.version = version;
            this.selected = selected;
            this.onSelect = onSelect;
            this.onPlay = onPlay;

            setLayout(new BorderLayout(UIScale.px(10), 0));
            setBackground(selected ? theme.panelBackgroundAlt : theme.cardBackground);
            setBorder(buildBorder());
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel iconLabel = new JLabel();
            UIScale.setScaledIcon(iconLabel, versionIcon(version), 26,
                    selected ? theme.accentColor : theme.subtleText);
            JPanel iconWrap = new JPanel(new GridBagLayout());
            iconWrap.setOpaque(false);
            iconWrap.add(iconLabel);
            add(iconWrap, BorderLayout.WEST);

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setOpaque(false);

            WrapText nameLabel = new WrapText(version.getId());
            UIFactory.style(nameLabel, fontName, Font.BOLD, 13);
            nameLabel.setForeground(theme.titleColor);
            nameLabel.setMaxLines(1);
            nameLabel.setToolTipText(version.getId());
            nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            textPanel.add(nameLabel);

            textPanel.add(Box.createVerticalStrut(UIScale.px(3)));

            JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(6), 0));
            metaRow.setOpaque(false);
            metaRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel typeLabel = UIFactory.label(version.isCustom() ? "Custom" : version.getType().name(),
                    fontName, Font.BOLD, 9);
            typeLabel.setForeground(typeColor(version));
            metaRow.add(typeLabel);

            String extra = extraInfo(version);
            if (!extra.isEmpty()) {
                JLabel sep = UIFactory.label("\u00b7", fontName, Font.PLAIN, 10);
                sep.setForeground(theme.subtleText);
                metaRow.add(sep);
                JLabel extraLabel = UIFactory.label(extra, fontName, Font.PLAIN, 10);
                extraLabel.setForeground(theme.subtleText);
                metaRow.add(extraLabel);
            }

            if (version.getId().equals(ConfigManager.getLastVersion())) {
                JLabel lastLabel = UIFactory.label("Last played", fontName, Font.BOLD, 9);
                lastLabel.setForeground(theme.accentColor);
                metaRow.add(lastLabel);
            }

            textPanel.add(metaRow);
            add(textPanel, BorderLayout.CENTER);

            JButton playBtn = new JButton();
            playBtn.setIcon(IconGenerator.getIcon(IconGenerator.Icon.PLAY, UIScale.px(12), Color.WHITE));
            UIFactory.style(playBtn, fontName, Font.BOLD, 12);
            playBtn.setForeground(Color.WHITE);
            playBtn.setBackground(theme.accentColor);
            playBtn.setFocusPainted(false);
            playBtn.setBorder(UIScale.border(6, 12, 6, 12));
            playBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            playBtn.addActionListener(e -> onPlay.accept(version));
            UIFactory.addButtonFade(playBtn, theme.accentColor, theme.accentColorHover);

            JPanel btnPanel = new JPanel(new GridBagLayout());
            btnPanel.setOpaque(false);
            btnPanel.add(playBtn);
            add(btnPanel, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    onSelect.accept(version);
                }
                @Override public void mouseEntered(MouseEvent e) {
                    if (!selected) {
                        setBackground(theme.panelBackgroundAlt);
                    }
                }
                @Override public void mouseExited(MouseEvent e) {
                    if (!selected) {
                        setBackground(theme.cardBackground);
                    }
                }
            });
        }

        private Border buildBorder() {
            Border outer = selected
                    ? new UIFactory.GlowRoundedBorder(theme.accentColor, 2, UIFactory.CARD_RADIUS, 60)
                    : new UIFactory.RoundedBorder(theme.cardBorder, 1, UIFactory.CARD_RADIUS);
            return BorderFactory.createCompoundBorder(outer, UIScale.border(10, 12, 10, 12));
        }

        private Color typeColor(Version v) {
            if (v.isCustom()) return theme.accentColor;
            return switch (v.getType()) {
                case RELEASE -> theme.successColor;
                case SNAPSHOT -> theme.warningColor;
                default -> theme.subtleText;
            };
        }

        private String extraInfo(Version v) {
            if (v.isCustom() && v.getDescription() != null && !v.getDescription().isEmpty()) {
                return v.getDescription();
            }
            if (v.getReleaseTime() != null) {
                return v.getReleaseTime().format(DATE_FMT);
            }
            return "";
        }

        @Override public int getPreferredHeight(int width) { return UIScale.px(92); }
        @Override public Dimension getPreferredSize() { return UIScale.dim(210, 92); }
        @Override public Dimension getMinimumSize() { return new Dimension(1, 1); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE); }
    }
}
