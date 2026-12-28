package de.neokit.launcher.ui.performance;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.launcher_core.GpuDetector;
import de.neokit.launcher.ui.FlowGridLayout;
import de.neokit.launcher.ui.IconGenerator;
import de.neokit.launcher.ui.ThemeManager;
import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;

import javax.swing.*;
import java.awt.*;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.ThreadMXBean;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.regex.Pattern;

public class PerformancePanel extends JPanel {

    private static final String[] FPS_OPTIONS = {
        "Unlimited", "240 FPS", "144 FPS", "120 FPS", "90 FPS", "60 FPS", "30 FPS", "20 FPS", "10 FPS"
    };
    private static final String[] QUALITY_OPTIONS = { "fast", "fancy", "fabulous" };

    private final ThemeManager.Theme theme;
    private final String fontName;
    private final TileTheme tt;

    private StatTile cpuTile, ramTile, gpuTile, vramTile, threadTile, gcCountTile, gcTimeTile;
    private MetricTile heapTile, nonHeapTile;
    private InfoRow osRow, cpuRow, coresRow, threadsRow, ramRow, gpuRow, javaRow, launcherRow;
    private JLabel liveIndicator;
    private int dotPhase = 0;
    private Timer refreshTimer;

    public PerformancePanel(ThemeManager.Theme theme, String fontName) {
        this.theme = theme;
        this.fontName = fontName;
        this.tt = new TileTheme(theme, fontName);
        setLayout(new BorderLayout());
        setBackground(theme.background);
        buildUI();
        loadSystemInfo();
        startRefreshTimer();
    }

    private void buildUI() {
        add(createHeader(), BorderLayout.NORTH);

        ScrollView view = new ScrollView();
        view.setLayout(new FlowGridLayout(600, 0, 14));
        view.setBorder(UIScale.border(0, 32, 32, 32));
        view.setOpaque(false);

        view.add(createOverviewGroup());
        view.add(createMemoryGroup());
        view.add(createGraphicsGroup());
        view.add(createFeaturesGroup());
        view.add(createLaunchGroup());
        view.add(createCompatibilityGroup());
        view.add(createSystemGroup());

        JScrollPane scrollPane = new JScrollPane(view);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(theme.background);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(theme.background);
        header.setBorder(UIScale.border(24, 32, 16, 32));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);

        JLabel title = UIFactory.label("Performance", fontName, Font.BOLD, 22);
        title.setForeground(theme.titleColor);
        titleRow.add(title);

        liveIndicator = new JLabel("\u25CF");
        UIFactory.style(liveIndicator, fontName, Font.BOLD, 10);
        liveIndicator.setForeground(theme.successColor);
        liveIndicator.setToolTipText("Live monitoring active");
        titleRow.add(liveIndicator);

        header.add(titleRow, BorderLayout.WEST);
        return header;
    }

    private JLabel createLiveBadge() {
        JLabel badge = UIFactory.label("LIVE", fontName, Font.BOLD, 10);
        badge.setForeground(theme.successColor);
        return badge;
    }

    private TileGroup createOverviewGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.PERFORMANCE, "Performance Overview");
        group.setTrailing(createLiveBadge());
        FlowGridLayout gl = group.getContentLayout();
        gl.setBreakpoint(1180, 3);
        gl.setBreakpoint(740, 2);

        cpuTile = new StatTile(tt, "Processor", theme.successColor);
        cpuTile.setValue("Detecting...");
        ramTile = new StatTile(tt, "System RAM", theme.titleColor);
        ramTile.setValue("Detecting...");
        gpuTile = new StatTile(tt, "Graphics Card", theme.warningColor);
        gpuTile.setValue("Detecting...");
        vramTile = new StatTile(tt, "Video Memory", theme.accentColor);
        vramTile.setValue("Detecting...");
        threadTile = new StatTile(tt, "Live Threads", theme.accentColor);
        threadTile.setValue("0");
        gcCountTile = new StatTile(tt, "GC Collections", theme.warningColor);
        gcCountTile.setValue("0");
        gcTimeTile = new StatTile(tt, "GC Time", theme.successColor);
        gcTimeTile.setValue("0 ms");

        group.addTile(cpuTile);
        group.addTile(ramTile);
        group.addTile(gpuTile);
        group.addTile(vramTile);
        group.addTile(threadTile);
        group.addTile(gcCountTile);
        group.addTile(gcTimeTile);
        return group;
    }

    private TileGroup createMemoryGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.INFO, "Memory Usage");
        group.getContentLayout().setBreakpoint(900, 2);
        heapTile = new MetricTile(tt, "Heap Memory");
        nonHeapTile = new MetricTile(tt, "Non-Heap Memory");
        group.addTile(heapTile);
        group.addTile(nonHeapTile);
        return group;
    }

    private TileGroup createGraphicsGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.SETTINGS_GENERAL, "FPS & Graphics Settings");
        group.getContentLayout().setBreakpoint(900, 2);

        ComboTile fpsTile = new ComboTile(tt, "Max FPS", FPS_OPTIONS);
        fpsTile.getCombo().setSelectedItem(fpsLabel(ConfigManager.getFpsLimit()));
        fpsTile.getCombo().addActionListener(e ->
                ConfigManager.setFpsLimit(parseFps(String.valueOf(fpsTile.getCombo().getSelectedItem()))));

        ComboTile qualityTile = new ComboTile(tt, "Graphics Quality", QUALITY_OPTIONS);
        qualityTile.getCombo().setSelectedItem(ConfigManager.getGraphicsQuality());
        qualityTile.getCombo().addActionListener(e ->
                ConfigManager.setGraphicsQuality(String.valueOf(qualityTile.getCombo().getSelectedItem())));

        group.addTile(fpsTile);
        group.addTile(qualityTile);
        return group;
    }

    private TileGroup createFeaturesGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.CHECK, "Optimization Features");
        group.getContentLayout().setBreakpoint(900, 2);

        FeatureTile optifine = new FeatureTile(tt, "OptiFine",
                "Injects the OptiFine performance and HD graphics mod at launch. May conflict with some Fabric mods.",
                ConfigManager.isOptifineEnabled());
        optifine.setOnChange(() -> ConfigManager.setOptifineEnabled(optifine.isSelected()));

        FeatureTile zgc = new FeatureTile(tt, "Low-Latency Garbage Collector",
                "Switches the JVM to the ZGC garbage collector for more consistent frame times on modern hardware.",
                isZgcEnabled());
        zgc.setOnChange(() -> setZgcEnabled(zgc.isSelected()));

        group.addTile(optifine);
        group.addTile(zgc);
        return group;
    }

    private TileGroup createLaunchGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.VERSIONS, "Launch Options");
        group.setVerticalContent();

        JvmArgsTile jvmArgsTile = new JvmArgsTile(tt);
        jvmArgsTile.setArgs(ConfigManager.getJVMArgs());
        jvmArgsTile.setOnSave(e -> {
            ConfigManager.setJVMArgs(jvmArgsTile.getArgs());
            JOptionPane.showMessageDialog(this, "JVM arguments saved", "Success", JOptionPane.INFORMATION_MESSAGE);
        });
        group.addTile(jvmArgsTile);
        return group;
    }

    private TileGroup createCompatibilityGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.WARNING, "Mod Compatibility");

        group.addTile(new InfoTile(tt, "OptiFine vs. Fabric",
                "OptiFine is not compatible with Fabric mods. Use Sodium, Lithium and Phosphor for equivalent or better performance.",
                theme.warningColor));
        group.addTile(new InfoTile(tt, "Java 25 Required",
                "NeoKit requires Java 25 or newer. Older runtimes may fail to launch modern versions.",
                theme.accentColor));
        group.addTile(new InfoTile(tt, "Shaders on Fabric",
                "For shader support on Fabric, install Iris instead of OptiFine.",
                theme.successColor));

        return group;
    }

    private TileGroup createSystemGroup() {
        TileGroup group = new TileGroup(tt, IconGenerator.Icon.SETTINGS_INFO, "System Information", 600);

        osRow = new InfoRow(tt, "Operating System", "Detecting...");
        cpuRow = new InfoRow(tt, "Processor", "Detecting...");
        coresRow = new InfoRow(tt, "Cores", "0");
        threadsRow = new InfoRow(tt, "Threads", "0");
        ramRow = new InfoRow(tt, "System RAM", "Detecting...");
        gpuRow = new InfoRow(tt, "Graphics", "Detecting...");
        javaRow = new InfoRow(tt, "Java", System.getProperty("java.version"));
        launcherRow = new InfoRow(tt, "Launcher", "NeoKit Launcher");

        group.addTile(osRow);
        group.addTile(cpuRow);
        group.addTile(coresRow);
        group.addTile(threadsRow);
        group.addTile(ramRow);
        group.addTile(gpuRow);
        group.addTile(javaRow);
        group.addTile(launcherRow);
        return group;
    }

    private void loadSystemInfo() {
        GpuDetector.detectSystemInfoAsync()
            .thenAccept(info -> SwingUtilities.invokeLater(() -> applySystemInfo(info)));
    }

    private void applySystemInfo(GpuDetector.SystemInfo info) {
        String cpuName = info.cpuName != null && !info.cpuName.isEmpty() ? info.cpuName : "Unknown";
        String ramDisplay = info.totalRamMb > 0 ? formatGb(info.totalRamMb) : "Unknown";

        cpuTile.setValue(cpuName);
        ramTile.setValue(ramDisplay);

        if (!info.gpus.isEmpty()) {
            GpuDetector.GpuInfo primary = info.gpus.get(0);
            gpuTile.setValue(primary.getDisplayName());
            vramTile.setValue(primary.getVramDisplay());
        }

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
        javaRow.setValue(System.getProperty("java.version") + " \u2014 " + System.getProperty("java.vendor", ""));

        revalidate();
        repaint();
    }

    private void startRefreshTimer() {
        refreshTimer = new Timer(true);
        refreshTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    refreshStats();
                    animateLiveIndicator();
                });
            }
        }, 0, 2000);
    }

    private void animateLiveIndicator() {
        dotPhase = (dotPhase + 1) % 3;
        Color dim = new Color(theme.successColor.getRed(), theme.successColor.getGreen(), theme.successColor.getBlue(), 100);
        liveIndicator.setForeground(dotPhase == 1 ? dim : theme.successColor);
    }

    private void refreshStats() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();

        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        long heapUsed = heap.getUsed() / (1024 * 1024);
        long heapMax = heap.getMax() / (1024 * 1024);
        int heapPercent = heapMax > 0 ? (int) ((heapUsed * 100) / heapMax) : 0;
        heapTile.setDetail(heapUsed + " MB / " + heapMax + " MB");
        heapTile.setPercent(heapPercent);
        heapTile.setPercentColor(thresholdColor(heapPercent));

        MemoryUsage nonHeap = memoryBean.getNonHeapMemoryUsage();
        long nonHeapUsed = nonHeap.getUsed() / (1024 * 1024);
        long nonHeapMax = nonHeap.getMax() > 0 ? nonHeap.getMax() / (1024 * 1024) : 0;
        int nonHeapPercent = nonHeapMax > 0 ? (int) ((nonHeapUsed * 100) / nonHeapMax) : 0;
        nonHeapTile.setDetail(nonHeapUsed + " MB / " + nonHeapMax + " MB");
        nonHeapTile.setPercent(nonHeapPercent);
        nonHeapTile.setPercentColor(thresholdColor(nonHeapPercent));

        threadTile.setValue(String.valueOf(threadBean.getThreadCount()));

        long totalCollections = 0;
        long totalTime = 0;
        for (GarbageCollectorMXBean gc : gcBeans) {
            totalCollections += gc.getCollectionCount();
            totalTime += gc.getCollectionTime();
        }
        gcCountTile.setValue(String.valueOf(totalCollections));
        gcTimeTile.setValue(formatDuration(totalTime));
    }

    private Color thresholdColor(int percent) {
        if (percent >= 85) return theme.errorColor;
        if (percent >= 65) return theme.warningColor;
        return theme.successColor;
    }

    private String formatDuration(long ms) {
        if (ms < 1000) return ms + " ms";
        if (ms < 60_000) return String.format("%.1f s", ms / 1000.0);
        return String.format("%.1f min", ms / 60_000.0);
    }

    private String formatGb(long mb) {
        return String.format("%.1f GB", mb / 1024.0);
    }

    private static String fpsLabel(int fps) {
        if (fps <= 0) return "Unlimited";
        return fps + " FPS";
    }

    private static int parseFps(String label) {
        if (label == null || label.equalsIgnoreCase("Unlimited")) return 0;
        String digits = label.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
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

    public void stopRefreshTimer() {
        if (refreshTimer != null) {
            refreshTimer.cancel();
        }
    }

    private class ScrollView extends JPanel implements Scrollable {
        private FlowGridLayout flowLayout;

        @Override
        public void setLayout(LayoutManager mgr) {
            super.setLayout(mgr);
            if (mgr instanceof FlowGridLayout f) {
                flowLayout = f;
            }
        }

        @Override
        public Dimension getPreferredSize() {
            int w = 0;
            if (getParent() instanceof JViewport vp) {
                w = vp.getWidth();
            }
            if (w <= 0) w = getWidth();
            if (w <= 0) w = UIScale.px(1100);
            int h = flowLayout != null ? flowLayout.heightForWidth(this, w) : super.getPreferredSize().height;
            return new Dimension(w, h);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(UIScale.px(1100), UIScale.px(600));
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return UIScale.px(16);
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(UIScale.px(40), (visibleRect.height * 3) / 4);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
