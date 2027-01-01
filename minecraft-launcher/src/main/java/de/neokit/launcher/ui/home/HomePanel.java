package de.neokit.launcher.ui.home;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.launcher_core.GpuDetector;
import de.neokit.launcher.ui.DesignSystem;
import de.neokit.launcher.ui.FlowGridLayout;
import de.neokit.launcher.ui.HfwLayout;
import de.neokit.launcher.ui.IconGenerator;
import de.neokit.launcher.ui.TabScroll;
import de.neokit.launcher.ui.ThemeManager;
import de.neokit.launcher.ui.NeoKitButton;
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

    private WrapText welcomeLabel;
    private JLabel sessionDotLabel;
    private JLabel sessionStatusLabel;
    private WrapText versionStatusLabel;
    private WrapText heroVersionLabel;
    private WrapText heroEyebrow, heroTitle, heroSubtitle;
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
        UIFactory.styleScrollPane(scroll, theme);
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

        welcomeLabel = new WrapText("Willkommen bei NeoKit");
        UIFactory.style(welcomeLabel, fontName, Font.BOLD, 23);
        welcomeLabel.setForeground(theme.titleColor);
        welcomeLabel.setWrapToParentWidth(true);
        welcomeText.add(welcomeLabel);

        welcomeText.add(Box.createVerticalStrut(UIScale.px(4)));

        WrapText subtitle = new WrapText("Your Minecraft worlds, ready when you are.");
        UIFactory.style(subtitle, fontName, Font.PLAIN, 13);
        subtitle.setForeground(theme.subtleText);
        subtitle.setWrapToParentWidth(true);
        welcomeText.add(subtitle);

        welcomeText.add(Box.createVerticalStrut(UIScale.px(10)));

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(8), 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        sessionDotLabel = new JLabel();
        UIScale.setScaledIcon(sessionDotLabel, IconGenerator.Icon.BADGE_DOT, 8, theme.subtleText);
        statusRow.add(sessionDotLabel);

        sessionStatusLabel = UIFactory.label("Offline", fontName, Font.BOLD, 12);
        sessionStatusLabel.setForeground(theme.subtleText);
        statusRow.add(sessionStatusLabel);

        JLabel separator = UIFactory.label("?", fontName, Font.PLAIN, 12);
        separator.setForeground(theme.subtleText);
        statusRow.add(separator);

        versionStatusLabel = new WrapText("Keine Version ausgewählt");
        UIFactory.style(versionStatusLabel, fontName, Font.PLAIN, 12);
        versionStatusLabel.setForeground(theme.subtleText);
        versionStatusLabel.setWrapToParentWidth(true);
        statusRow.add(versionStatusLabel);

        welcomeText.add(statusRow);
        header.add(welcomeText, BorderLayout.WEST);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIScale.px(10), UIScale.px(4)));
        quickActions.setOpaque(false);

        JButton refreshBtn = UIFactory.createSecondaryButton("Aktualisieren", theme, fontName);
        refreshBtn.setBorder(UIScale.border(10, 20, 10, 20));
        refreshBtn.setToolTipText("Versionsliste aktualisieren");
        refreshBtn.setMinimumSize(refreshBtn.getPreferredSize());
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

        heroEyebrow = new WrapText("NEOKIT / MINECRAFT LAUNCHER");
        UIFactory.style(heroEyebrow, fontName, Font.BOLD, 11);
        heroEyebrow.setForeground(theme.accentColor);
        heroEyebrow.setWrapToParentWidth(true);
        copy.add(heroEyebrow);
        copy.add(Box.createVerticalStrut(UIScale.px(12)));

        heroTitle = new WrapText("Spiel auf deine Art.");
        UIFactory.style(heroTitle, fontName, Font.BOLD, 32);
        heroTitle.setForeground(theme.titleColor);
        heroTitle.setWrapToParentWidth(true);
        copy.add(heroTitle);
        copy.add(Box.createVerticalStrut(UIScale.px(6)));

        heroSubtitle = new WrapText("Wähle eine Version und spring zurück in deine Welt.");
        UIFactory.style(heroSubtitle, fontName, Font.PLAIN, 13);
        heroSubtitle.setForeground(theme.textSecondary);
        heroSubtitle.setWrapToParentWidth(true);
        copy.add(heroSubtitle);
        copy.add(Box.createVerticalStrut(UIScale.px(16)));

        JPanel versionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(8), 0));
        versionRow.setOpaque(false);
        versionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel versionDot = new JLabel();
        UIScale.setScaledIcon(versionDot, IconGenerator.Icon.BADGE_DOT, 8, theme.accentColor);
        versionRow.add(versionDot);
        heroVersionLabel = new WrapText("Wähle eine Version aus, um zu starten");
        UIFactory.style(heroVersionLabel, fontName, Font.BOLD, 12);
        heroVersionLabel.setForeground(theme.foreground);
        versionRow.add(heroVersionLabel);
        copy.add(versionRow);
        copy.add(Box.createVerticalStrut(UIScale.px(20)));

        launchButton = UIFactory.createGradientButton("SPIELEN", theme, fontName, Font.BOLD, 13);
        launchButton.setIcon(IconGenerator.getIcon(IconGenerator.Icon.PLAY, UIScale.px(14), Color.WHITE));
        launchButton.setIconTextGap(UIScale.px(10));
        launchButton.setBorder(UIScale.border(12, 26, 12, 26));
        launchButton.setToolTipText("Ausgewählte Version starten");
        launchButton.setMinimumSize(launchButton.getPreferredSize());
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
        profileUuidRow = new InfoRow(tt, "UUID", "?");
        profileAuthRow = new InfoRow(tt, "Auth Mode", "?");
        profileStatusRow = new InfoRow(tt, "Session", "?");

        group.addTile(profileUserRow);
        group.addTile(profileUuidRow);
        group.addTile(profileAuthRow);
        group.addTile(profileStatusRow);
        return group;
    }

    private TileGroup createModsGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.MODS, "Mods & Performance", 300);

        modsCountRow = new InfoRow(tt, "Installed Mods", "?");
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
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.SYSTEM_INFO, "System Information", 300);

        osRow = new InfoRow(tt, "Operating System", "Detecting...");
        cpuRow = new InfoRow(tt, "Processor", "Detecting...");
        coresRow = new InfoRow(tt, "Cores", "?");
        threadsRow = new InfoRow(tt, "Threads", "?");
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
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.NEWS, "News & Tips");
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
        final long releases = this.versions.stream().filter(v -> v.getType() == Version.Type.RELEASE).count();
        final long snapshots = this.versions.stream().filter(v -> v.getType() == Version.Type.SNAPSHOT).count();
        final long customs = this.versions.stream().filter(Version::isCustom).count();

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
        versionStatusLabel.setText(id.isEmpty() ? "Keine Version ausgewählt" : "Ausgewählt: " + id);
        versionStatusLabel.setForeground(id.isEmpty() ? theme.subtleText : theme.accentColor);
        heroVersionLabel.setText(id.isEmpty() ? "Wähle eine Version aus, um zu starten" : "Bereit zum Spielen  ?  " + id);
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
        launchButton.setText(launching ? "STARTET..." : "SPIELEN");
        launchButton.setToolTipText(launching ? "Minecraft wird vorbereitet..." : "Ausgewählte Version starten");
        Dimension pref = launchButton.getPreferredSize();
        Dimension min = launchButton.getMinimumSize();
        launchButton.setMinimumSize(new Dimension(Math.max(min.width, pref.width), Math.max(min.height, pref.height)));
    }

    public void updateUser() {
        String username = AuthManager.getUsername();
        boolean authed = ConfigManager.isAuthenticated() && !username.equals("Player");
        welcomeLabel.setText(authed ? "Willkommen zurück, " + username : "Willkommen");

        profileUserRow.setValue(username);
        String uuid = AuthManager.getUUID();
        if (uuid == null || uuid.isBlank() || "00000000-0000-0000-0000-000000000000".equals(uuid)) {
            profileUuidRow.setValue(authed ? "Nicht verfügbar" : "Keine aktive Sitzung");
        } else {
            profileUuidRow.setValue(uuid);
        }
        String authMode = AuthManager.getAuthMode();
        profileAuthRow.setValue(authMode == null || authMode.isBlank() ? "Offline" : authMode);

        String status;
        Color color;
        if (authed) {
            status = "Authentifiziert (Microsoft)";
            color = theme.successColor;
        } else if (AuthManager.AUTH_DEMO.equals(AuthManager.getAuthMode())) {
            status = "Demo-Modus";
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
            WrapText empty = new WrapText("Keine Versionen verfügbar. Klicke auf Aktualisieren, um Versionen zu laden.");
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
                        count += (int) stream.filter(p -> p.toString().endsWith(".jar")).count();
                    }
                }
                Path versionsDir = Paths.get(mcDir, "versions");
                if (Files.exists(versionsDir)) {
                    try (var stream = Files.list(versionsDir)) {
                        for (Path versionDir : stream.filter(Files::isDirectory).toList()) {
                            Path vMods = versionDir.resolve("mods");
                            if (Files.exists(vMods)) {
                                try (var vStream = Files.list(vMods)) {
                                    count += (int) vStream.filter(p -> p.toString().endsWith(".jar")).count();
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
                    if (!gpuText.isEmpty()) gpuText.append("  ?  ");
                    gpuText.append(g.getDisplayName()).append(" (").append(g.getVramDisplay()).append(")");
                }
                gpuRow.setValue(gpuText.isEmpty() ? "Unknown" : gpuText.toString());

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
            
            Color surface = DesignSystem.Colors.BG_SECONDARY;
            Color darkerSurface = new Color(
                Math.max(0, surface.getRed() - 10),
                Math.max(0, surface.getGreen() - 10),
                Math.max(0, surface.getBlue() - 10)
            );
            
            g2.setPaint(new GradientPaint(0, 0, darkerSurface, 0, height, surface));
            g2.fill(card);
            
            g2.clip(card);
            
            g2.setColor(new Color(
                theme.accentGradientStart.getRed(), 
                theme.accentGradientStart.getGreen(),
                theme.accentGradientStart.getBlue(), 
                15));
            g2.fillOval(width - UIScale.px(235), -UIScale.px(120), UIScale.px(300), UIScale.px(300));
            
            g2.setColor(new Color(
                theme.accentGradientEnd.getRed(), 
                theme.accentGradientEnd.getGreen(),
                theme.accentGradientEnd.getBlue(), 
                12));
            g2.fillOval(width - UIScale.px(160), height - UIScale.px(100), UIScale.px(210), UIScale.px(210));
            
            g2.setColor(new Color(255, 255, 255, 18));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(card);
            g2.dispose();
        }

        @Override
        public int getPreferredHeight(int width) {
            int reserved = getInsets().left + getInsets().right;
            if (getComponentCount() > 1) {
                reserved += getComponent(1).getPreferredSize().width
                        + ((BorderLayout) getLayout()).getHgap();
            }
            int copyWidth = Math.max(120, width - reserved);
            int versionWidth = Math.min(copyWidth, UIScale.px(340));
            int content = heroEyebrow.getPreferredHeight(copyWidth) + UIScale.px(12)
                    + heroTitle.getPreferredHeight(copyWidth) + UIScale.px(6)
                    + heroSubtitle.getPreferredHeight(copyWidth) + UIScale.px(16)
                    + heroVersionLabel.getPreferredHeight(versionWidth) + UIScale.px(20)
                    + launchButton.getPreferredSize().height;
            return Math.max(UIScale.px(236), getInsets().top + getInsets().bottom + content);
        }

        @Override
        public Dimension getPreferredSize() {
            int w = getWidth() > 0 ? getWidth() : UIScale.px(800);
            return new Dimension(w, getPreferredHeight(w));
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(1, 1);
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


    private static class QuickPlayCard extends JPanel implements HfwLayout {
        private final ThemeManager.Theme theme;
        private final Version version;
        private final boolean selected;
        private final Consumer<Version> onSelect;
        private final Consumer<Version> onPlay;
        private final WrapText nameLabel;
        private final JPanel metaRow;
        private final JPanel btnPanel;

        QuickPlayCard(ThemeManager.Theme theme, String fontName, Version version, boolean selected,
                      Consumer<Version> onSelect, Consumer<Version> onPlay) {
            this.theme = theme;
            this.version = version;
            this.selected = selected;
            this.onSelect = onSelect;
            this.onPlay = onPlay;

            setLayout(new BorderLayout(UIScale.px(12), 0));
            setOpaque(true);
            setBackground(selected ? ThemeManager.lighten(theme.cardBackground, 0.07f) : theme.cardBackground);
            setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(selected ? theme.accentColor : theme.cardBorder, selected ? 2 : 1, 12),
                    UIScale.border(14, 16, 14, 16)));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Version ausw?hlen");

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setOpaque(false);

            nameLabel = new WrapText(version.getId());
            UIFactory.style(nameLabel, fontName, Font.BOLD, 15);
            nameLabel.setForeground(selected ? Color.WHITE : theme.foreground);
            nameLabel.setWrapToParentWidth(true);
            nameLabel.setToolTipText(version.getId());
            textPanel.add(nameLabel);
            textPanel.add(Box.createVerticalStrut(UIScale.px(8)));

            metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UIScale.px(8), 0));
            metaRow.setOpaque(false);
            metaRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            String badge = badgeText(version);
            Color badgeColor = typeColor(theme, version);
            JLabel badgeLabel = UIFactory.label(badge, fontName, Font.BOLD, 10);
            badgeLabel.setForeground(badgeColor);
            badgeLabel.setBorder(BorderFactory.createCompoundBorder(
                    new UIFactory.RoundedBorder(badgeColor, 1, 8),
                    UIScale.border(2, 8, 2, 8)));
            metaRow.add(badgeLabel);

            String extra = extraInfo(version);
            if (!extra.isEmpty()) {
                JLabel extraLabel = UIFactory.label(extra, fontName, Font.PLAIN, 11);
                extraLabel.setForeground(theme.subtleText);
                metaRow.add(extraLabel);
            }
            if (version.getId().equals(ConfigManager.getLastVersion())) {
                JLabel lastLabel = UIFactory.label("Zuletzt gespielt", fontName, Font.PLAIN, 11);
                lastLabel.setForeground(theme.accentColor);
                metaRow.add(lastLabel);
            }

            textPanel.add(metaRow);
            add(textPanel, BorderLayout.CENTER);

            NeoKitButton playBtn = new NeoKitButton("", true,
                    theme.accentGradientStart, theme.accentGradientEnd,
                    theme.buttonBackground, theme.accentColor,
                    Color.WHITE, ThemeManager.lighten(theme.accentGradientEnd, 0.25f));
            playBtn.setIcon(IconGenerator.getIcon(IconGenerator.Icon.PLAY, UIScale.px(13), Color.WHITE));
            UIFactory.style(playBtn, fontName, Font.BOLD, 12);
            playBtn.setCornerRadius(8);
            playBtn.setBorder(UIScale.border(8, 14, 8, 14));
            playBtn.setToolTipText("Diese Version starten");
            playBtn.setFocusPainted(false);
            playBtn.addActionListener(e -> onPlay.accept(version));

            btnPanel = new JPanel(new GridBagLayout());
            btnPanel.setOpaque(false);
            btnPanel.add(playBtn);
            add(btnPanel, BorderLayout.EAST);

            MouseAdapter selectHandler = new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    onSelect.accept(version);
                }
                @Override public void mouseEntered(MouseEvent e) {
                    if (!selected) {
                        setBackground(ThemeManager.lighten(theme.cardBackground, 0.04f));
                        setBorder(BorderFactory.createCompoundBorder(
                                new UIFactory.RoundedBorder(theme.borderColor, 1, 12),
                                UIScale.border(14, 16, 14, 16)));
                    }
                }
                @Override public void mouseExited(MouseEvent e) {
                    if (!selected) {
                        setBackground(theme.cardBackground);
                        setBorder(BorderFactory.createCompoundBorder(
                                new UIFactory.RoundedBorder(theme.cardBorder, 1, 12),
                                UIScale.border(14, 16, 14, 16)));
                    } else {
                        setBackground(ThemeManager.lighten(theme.cardBackground, 0.07f));
                        setBorder(BorderFactory.createCompoundBorder(
                                new UIFactory.RoundedBorder(theme.accentColor, 2, 12),
                                UIScale.border(14, 16, 14, 16)));
                    }
                }
            };
            addMouseListener(selectHandler);
            textPanel.addMouseListener(selectHandler);
            metaRow.addMouseListener(selectHandler);
        }

        private static String badgeText(Version v) {
            if (v.isCustom()) {
                String desc = v.getDescription() == null ? "" : v.getDescription().toLowerCase(java.util.Locale.ROOT);
                if (desc.contains("optifine")) return "OptiFine";
                if (desc.contains("forge")) return "Forge";
                if (desc.contains("fabric")) return "Fabric";
                return "CUSTOM";
            }
            return switch (v.getType()) {
                case RELEASE -> "RELEASE";
                case SNAPSHOT -> "SNAPSHOT";
                case OLD_BETA -> "BETA";
                case OLD_ALPHA -> "ALPHA";
                default -> "VERSION";
            };
        }

        private static Color typeColor(ThemeManager.Theme theme, Version v) {
            if (v.isCustom()) {
                String desc = v.getDescription() == null ? "" : v.getDescription().toLowerCase(java.util.Locale.ROOT);
                if (desc.contains("optifine")) return theme.warningColor;
                if (desc.contains("forge")) return new Color(0xE67E22);
                return theme.accentColor;
            }
            return switch (v.getType()) {
                case RELEASE -> theme.successColor;
                case SNAPSHOT -> theme.warningColor;
                case OLD_BETA, OLD_ALPHA -> theme.errorColor;
                default -> theme.subtleText;
            };
        }

        private static String extraInfo(Version v) {
            if (v.isCustom() && v.getDescription() != null && !v.getDescription().isEmpty()) {
                return v.getReleaseTime() != null ? v.getReleaseTime().format(DATE_FMT) : "";
            }
            if (v.getReleaseTime() != null) {
                return v.getReleaseTime().format(DATE_FMT);
            }
            return "";
        }

        @Override
        public int getPreferredHeight(int width) {
            int reserved = btnPanel.getPreferredSize().width + ((BorderLayout) getLayout()).getHgap()
                    + getInsets().left + getInsets().right;
            int textWidth = Math.max(1, width - reserved);
            int content = nameLabel.getPreferredHeight(textWidth) + UIScale.px(8) + metaRow.getPreferredSize().height;
            return Math.max(UIScale.px(86), getInsets().top + getInsets().bottom + content);
        }

        @Override
        public Dimension getPreferredSize() {
            int w = getWidth() > 0 ? getWidth() : UIScale.px(260);
            return new Dimension(w, getPreferredHeight(w));
        }

        @Override public Dimension getMinimumSize() { return new Dimension(1, 1); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE); }
    }
}
