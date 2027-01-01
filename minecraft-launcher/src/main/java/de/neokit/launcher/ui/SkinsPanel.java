package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.service.MinecraftSkinService;
import de.neokit.launcher.ui.auth.MicrosoftAuthProvider;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletionException;

public class SkinsPanel extends JPanel {
    private final ThemeManager.Theme theme;
    private final String fontName;
    private JLabel currentSkinName;
    private JLabel currentSkinDesc;
    private JLabel currentSkinSource;
    private JPanel currentSkinBadge;
    private JPanel skinPreviewPanel;
    private JPanel builtInGrid;
    private JPanel customGrid;
    private JPanel customSection;
    private JScrollPane scrollPane;
    private JTextField searchField;
    private JButton uploadSkinButton;
    private JLabel skinActionStatus;
    private String selectedSkinId;
    private String searchQuery = "";
    private volatile BufferedImage accountSkinImage;
    private boolean skinLoadFailed = false;
    private final ConcurrentHashMap<String, BufferedImage> imageCache = new ConcurrentHashMap<>();
    private double headYaw = 0;
    private JLabel modelTypeLabel;

    public SkinsPanel(ThemeManager.Theme theme, String fontName) {
        this.theme = theme;
        this.fontName = fontName;
        this.selectedSkinId = resolveDefaultSkinId();
        setLayout(new BorderLayout());
        setBackground(theme.background);
        buildUI();
        refresh();
        loadAccountSkin();
        startAnimation();
    }

    private String resolveDefaultSkinId() {
        String saved = ConfigManager.getCurrentSkinId();
        if (saved != null && !"steve".equals(saved)) {
            return saved;
        }
        if (ConfigManager.isAuthenticated() && SkinsManager.hasAccountSkin()) {
            return "account";
        }
        return saved != null ? saved : "steve";
    }

    private void startAnimation() {
        javax.swing.Timer animTimer = new javax.swing.Timer(50, e -> {
            headYaw += 0.03;
            if (headYaw > Math.PI * 2) headYaw -= Math.PI * 2;
            skinPreviewPanel.repaint();
        });
        animTimer.start();
    }

    private void buildUI() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(theme.background);
        header.setBorder(UIScale.border(24, 32, 12, 32));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);

        JLabel title = new JLabel("Skins");
        UIFactory.style(title, fontName, Font.BOLD, 26);
        title.setForeground(theme.titleColor);
        title.setBorder(UIScale.border(0, 0, 8, 0));
        titleRow.add(title, BorderLayout.WEST);

        JButton addSkinBtn = UIFactory.createAccentButton("+ Add Skin", theme, fontName);
        addSkinBtn.setBorder(UIScale.border(8, 16, 8, 16));
        addSkinBtn.addActionListener(e -> showAddSkinDialog());
        titleRow.add(addSkinBtn, BorderLayout.EAST);

        header.add(titleRow, BorderLayout.NORTH);

        JLabel subtitle = new JLabel("Preview and organize skins, upload to your account, or use imported skins in offline worlds.");
        UIFactory.style(subtitle, fontName, Font.PLAIN, 13);
        subtitle.setForeground(theme.subtleText);
        subtitle.setBorder(UIScale.border(8, 0, 16, 0));
        header.add(subtitle, BorderLayout.CENTER);

        JPanel searchRow = new JPanel(new BorderLayout());
        searchRow.setOpaque(false);
        searchRow.setBorder(UIScale.border(10, 0, 0, 0));

        JPanel searchWrapper = new JPanel(new BorderLayout(0, 0));
        searchWrapper.setOpaque(false);
        
        JLabel searchIcon = new JLabel();
        searchIcon.setIcon(IconGenerator.getIcon(IconGenerator.Icon.INFO, UIScale.px(14), theme.subtleText));
        searchIcon.setBorder(UIScale.border(0, 4, 0, 8));
        searchWrapper.add(searchIcon, BorderLayout.WEST);
        
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search skins...");
        UIFactory.style(searchField, fontName, Font.PLAIN, 13);
        searchField.setBackground(theme.cardBackground);
        searchField.setForeground(theme.foreground);
        searchField.setCaretColor(theme.foreground);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 10),
                UIScale.border(10, 16, 10, 16)
        ));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { applySearch(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { applySearch(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { applySearch(); }
        });
        searchWrapper.add(searchField, BorderLayout.CENTER);
        
        searchRow.add(searchWrapper, BorderLayout.CENTER);
        header.add(searchRow, BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);

        TabScroll contentPanel = new TabScroll();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(theme.background);
        contentPanel.setBorder(UIScale.border(0, 32, 32, 32));

        JPanel currentSection = createCurrentSkinSection();
        currentSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(currentSection);
        contentPanel.add(Box.createVerticalStrut(UIScale.px(28)));

        JPanel librarySection = createLibrarySection();
        librarySection.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(librarySection);

        scrollPane = new JScrollPane(contentPanel);
        UIFactory.styleScrollPane(scrollPane, theme);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void applySearch() {
        searchQuery = searchField.getText().toLowerCase().trim();
        loadPresets();
    }

    private void loadAccountSkin() {
        if (!ConfigManager.isAuthenticated() || !SkinsManager.hasAccountSkin()) {
            return;
        }
        skinLoadFailed = false;
        String skinUrl = ConfigManager.getSkinUrl();
        CompletableFuture.supplyAsync(() -> {
            try {
                return ImageIO.read(new URL(skinUrl));
            } catch (Exception e) {
                NeoKitLogger.error("Failed to load account skin from URL, attempting refresh", e);
                return null;
            }
        }).thenCompose(image -> {
            if (image != null) {
                return CompletableFuture.completedFuture(image);
            }
            NeoKitLogger.info("Skin URL expired, refreshing session for fresh skin URL...");
            return MicrosoftAuthProvider.refreshSession().thenCompose(refreshResult -> {
                if (refreshResult.success) {
                    String newUrl = ConfigManager.getSkinUrl();
                    if (newUrl != null && !newUrl.isEmpty()) {
                        return CompletableFuture.supplyAsync(() -> {
                            try {
                                return ImageIO.read(new URL(newUrl));
                            } catch (Exception e) {
                                NeoKitLogger.error("Failed to load skin from refreshed URL", e);
                                return null;
                            }
                        });
                    }
                }
                return CompletableFuture.completedFuture(null);
            });
        }).thenAccept(image -> {
            if (image != null) {
                accountSkinImage = image;
                skinLoadFailed = false;
                imageCache.put("account", image);
            } else {
                skinLoadFailed = true;
                NeoKitLogger.error("Could not load account skin after retry", null);
            }
            SwingUtilities.invokeLater(() -> {
                skinPreviewPanel.repaint();
                builtInGrid.repaint();
                customGrid.repaint();
            });
        });
    }

    private JPanel createCurrentSkinSection() {
        JPanel section = new JPanel(new BorderLayout(24, 0));
        section.setOpaque(false);

        JPanel previewWrapper = new JPanel(new BorderLayout());
        previewWrapper.setOpaque(false);
        previewWrapper.setPreferredSize(UIScale.dim(200, 240));
        previewWrapper.setMinimumSize(UIScale.dim(120, 140));

        skinPreviewPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int previewSize = Math.min(w, h) - 24;

                SkinPreset currentSkin = SkinsManager.getPresetById(selectedSkinId);
                BufferedImage img = imageCache.get(selectedSkinId);
                if (accountSkinImage != null && "account".equals(selectedSkinId)) {
                    img = accountSkinImage;
                }

                if (img != null) {
                    int cx = w / 2;
                    int cy = h / 2;
                    g2.setColor(new Color(0, 0, 0, 30));
                    g2.fill(new RoundRectangle2D.Double(cx - previewSize / 2 + 4, cy - previewSize / 2 + 6, previewSize, previewSize, 18, 18));
                    boolean slim = currentSkin != null && currentSkin.isSlim();
                    SkinRenderer3D.render(g2, img, cx, cy, previewSize, slim, headYaw);
                } else {
                    Color skinColor = currentSkin != null ? currentSkin.getPreviewColor() : new Color(0x00AAAA);
                    int cx = w / 2 - previewSize / 2;
                    int cy = h / 2 - previewSize / 2;
                    g2.setColor(skinColor.darker().darker());
                    g2.fill(new RoundRectangle2D.Double(cx + 4, cy + 6, previewSize, previewSize, 18, 18));
                    g2.setColor(skinColor);
                    g2.fill(new RoundRectangle2D.Double(cx, cy, previewSize, previewSize, 18, 18));

                    if (currentSkin != null) {
                        g2.setColor(new Color(255, 255, 255, 40));
                        g2.setFont(UIFactory.font(fontName, Font.BOLD, 28));
                        FontMetrics fm = g2.getFontMetrics();
                        String initial = currentSkin.getName().substring(0, 1).toUpperCase();
                        g2.drawString(initial, w / 2 - fm.stringWidth(initial) / 2, h / 2 + 10);
                    }

                    if (skinLoadFailed && "account".equals(selectedSkinId)) {
                        g2.setColor(new Color(255, 255, 255, 180));
                        g2.setFont(UIFactory.font(fontName, Font.PLAIN, 10));
                        FontMetrics fm2 = g2.getFontMetrics();
                        String msg = "Skin unavailable";
                        g2.drawString(msg, w / 2 - fm2.stringWidth(msg) / 2, h / 2 + previewSize / 2 + 16);
                    }
                }
                g2.dispose();
            }
        };
        skinPreviewPanel.setOpaque(false);
        previewWrapper.add(skinPreviewPanel, BorderLayout.CENTER);
        section.add(previewWrapper, BorderLayout.WEST);

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);
        infoPanel.setBorder(UIScale.border(12, 0, 0, 0));

        JLabel currentLabel = new JLabel("CURRENT SKIN");
        UIFactory.style(currentLabel, fontName, Font.BOLD, 10);
        currentLabel.setForeground(theme.subtleText);
        currentLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(currentLabel);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(6)));

        currentSkinName = new JLabel("Steve");
        UIFactory.style(currentSkinName, fontName, Font.BOLD, 22);
        currentSkinName.setForeground(theme.titleColor);
        currentSkinName.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(currentSkinName);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(6)));

        currentSkinDesc = new JLabel("The classic Minecraft skin");
        UIFactory.style(currentSkinDesc, fontName, Font.PLAIN, 13);
        currentSkinDesc.setForeground(theme.subtleText);
        currentSkinDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(currentSkinDesc);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(10)));

        currentSkinSource = new JLabel();
        UIFactory.style(currentSkinSource, fontName, Font.PLAIN, 11);
        currentSkinSource.setForeground(theme.subtleText);
        currentSkinSource.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(currentSkinSource);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(10)));

        currentSkinBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        currentSkinBadge.setOpaque(false);
        currentSkinBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(currentSkinBadge);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(12)));

        JPanel modelRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        modelRow.setOpaque(false);
        modelRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel modelPrefix = new JLabel("Model: ");
        UIFactory.style(modelPrefix, fontName, Font.PLAIN, 11);
        modelPrefix.setForeground(theme.subtleText);
        modelRow.add(modelPrefix);
        modelTypeLabel = new JLabel("Classic");
        UIFactory.style(modelTypeLabel, fontName, Font.BOLD, 11);
        modelTypeLabel.setForeground(theme.accentColor);
        modelRow.add(modelTypeLabel);
        infoPanel.add(modelRow);

        infoPanel.add(Box.createVerticalStrut(UIScale.px(14)));

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        uploadSkinButton = UIFactory.createAccentButton("Upload to Minecraft", theme, fontName);
        uploadSkinButton.setToolTipText("Upload this custom skin to your signed-in Minecraft account.");
        uploadSkinButton.addActionListener(e -> uploadSelectedSkin());
        actionRow.add(uploadSkinButton);
        infoPanel.add(actionRow);

        skinActionStatus = new JLabel(" ");
        UIFactory.style(skinActionStatus, fontName, Font.PLAIN, 11);
        skinActionStatus.setForeground(theme.subtleText);
        skinActionStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(Box.createVerticalStrut(UIScale.px(8)));
        infoPanel.add(skinActionStatus);

        section.add(infoPanel, BorderLayout.CENTER);
        return section;
    }

    private JPanel createLibrarySection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setOpaque(false);

        JLabel libraryTitle = new JLabel("Skin library");
        UIFactory.style(libraryTitle, fontName, Font.BOLD, 16);
        libraryTitle.setForeground(theme.titleColor);
        libraryTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.add(libraryTitle);
        section.add(Box.createVerticalStrut(UIScale.px(12)));

        builtInGrid = new JPanel();
        builtInGrid.setLayout(new FlowGridLayout(170, 14, 14));
        ((FlowGridLayout) builtInGrid.getLayout()).setBreakpoint(640, 3);
        ((FlowGridLayout) builtInGrid.getLayout()).setBreakpoint(900, 4);
        ((FlowGridLayout) builtInGrid.getLayout()).setBreakpoint(1200, 5);
        ((FlowGridLayout) builtInGrid.getLayout()).setBreakpoint(1600, 6);
        ((FlowGridLayout) builtInGrid.getLayout()).setBreakpoint(2000, 7);
        builtInGrid.setOpaque(false);
        JLabel builtInTitle = new JLabel("Featured skins");
        UIFactory.style(builtInTitle, fontName, Font.BOLD, 13);
        builtInTitle.setForeground(theme.foreground);
        builtInTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.add(builtInTitle);
        section.add(Box.createVerticalStrut(UIScale.px(8)));
        section.add(builtInGrid);

        section.add(Box.createVerticalStrut(UIScale.px(8)));

        customSection = new JPanel();
        customSection.setLayout(new BoxLayout(customSection, BoxLayout.Y_AXIS));
        customSection.setOpaque(false);

        customGrid = new JPanel();
        customGrid.setLayout(new FlowGridLayout(170, 14, 14));
        ((FlowGridLayout) customGrid.getLayout()).setBreakpoint(640, 3);
        ((FlowGridLayout) customGrid.getLayout()).setBreakpoint(900, 4);
        ((FlowGridLayout) customGrid.getLayout()).setBreakpoint(1200, 5);
        ((FlowGridLayout) customGrid.getLayout()).setBreakpoint(1600, 6);
        ((FlowGridLayout) customGrid.getLayout()).setBreakpoint(2000, 7);
        customGrid.setOpaque(false);
        customSection.add(customGrid);
        section.add(customSection);

        return section;
    }

    public void refresh() {
        SkinPreset current = SkinsManager.getPresetById(selectedSkinId);
        currentSkinName.setText(current.getName());
        currentSkinDesc.setText(current.getDescription());
        modelTypeLabel.setText(current.isSlim() ? "Slim (Alex)" : "Classic (Steve)");

        String source;
        if ("account".equals(selectedSkinId)) {
            source = "Minecraft Account";
        } else if (current.isBuiltIn()) {
            source = "Built-in Preset";
        } else {
            String url = current.getTextureUrl();
            if (url != null && url.startsWith("http")) {
                source = "Custom URL";
            } else if (url != null && !url.equals("custom")) {
                source = "Local File";
            } else {
                source = "Custom Skin";
            }
        }
        currentSkinSource.setText("Source: " + source);

        currentSkinBadge.removeAll();
        Color badgeColor;
        String badgeText;
        if ("account".equals(selectedSkinId)) {
            badgeColor = theme.accentColor;
            badgeText = "ACCOUNT";
        } else if (current.isBuiltIn()) {
            badgeColor = theme.successColor;
            badgeText = "BUILT-IN";
        } else {
            badgeColor = theme.warningColor;
            badgeText = "CUSTOM";
        }
        JLabel badge = new JLabel(" " + badgeText);
        UIFactory.style(badge, fontName, Font.BOLD, 9);
        badge.setForeground(badgeColor);
        badge.setIcon(IconGenerator.generate(IconGenerator.Icon.BADGE_DOT, 8, badgeColor));
        currentSkinBadge.add(badge);

        updateUploadAction(current);
        skinPreviewPanel.repaint();
        loadPresets();
    }

    private void updateUploadAction(SkinPreset current) {
        boolean customSkin = !current.isBuiltIn() && !"account".equals(current.getId());
        boolean signedIn = "online".equals(ConfigManager.getAuthMode())
                && ConfigManager.isAuthenticated()
                && !ConfigManager.getAccessToken().isBlank();
        boolean hasLocalTexture = customSkin && hasLocalTexture(current);
        uploadSkinButton.setEnabled(customSkin && signedIn && hasLocalTexture);

        if (!customSkin) {
            uploadSkinButton.setToolTipText("Select one of your imported custom skins to upload it.");
        } else if (!signedIn) {
            uploadSkinButton.setToolTipText("Sign in with Microsoft to upload a skin to your account.");
        } else if (!hasLocalTexture) {
            uploadSkinButton.setToolTipText("This skin has no local PNG file. Import a PNG skin to upload it.");
        } else {
            uploadSkinButton.setToolTipText("Upload this custom skin to your signed-in Minecraft account.");
        }
    }

    private boolean hasLocalTexture(SkinPreset preset) {
        if (preset.getTextureUrl() == null) {
            return false;
        }
        try {
            return Files.isRegularFile(Path.of(preset.getTextureUrl()));
        } catch (InvalidPathException e) {
            return false;
        }
    }

    private void uploadSelectedSkin() {
        SkinPreset preset = SkinsManager.getPresetById(selectedSkinId);
        if (preset.isBuiltIn() || "account".equals(preset.getId()) || !hasLocalTexture(preset)) {
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Upload \"" + preset.getName() + "\" to the Minecraft account "
                        + ConfigManager.getUsername() + "?\nThis will replace the skin currently on that account.",
                "Replace Minecraft Account Skin",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        Path skinFile = Path.of(preset.getTextureUrl());
        uploadSkinButton.setEnabled(false);
        skinActionStatus.setForeground(theme.subtleText);
        skinActionStatus.setText("Uploading skin...");

        CompletableFuture.runAsync(() -> {
            try {
                MinecraftSkinService.upload(skinFile, preset.getModelType(), ConfigManager.getAccessToken());
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new CompletionException(e);
            }
        }, ShutdownManager.getInstance().getExecutorService()).exceptionallyCompose(error -> {
            Throwable cause = error instanceof CompletionException && error.getCause() != null
                    ? error.getCause() : error;
            if (!(cause instanceof MinecraftSkinService.SkinUploadException uploadError)
                    || uploadError.getStatusCode() != 401) {
                return CompletableFuture.failedFuture(cause);
            }
            return MicrosoftAuthProvider.refreshSession().thenCompose(result -> {
                if (!result.success) {
                    return CompletableFuture.failedFuture(new IOException(
                            "Your Microsoft session expired. Sign in again and retry the upload."));
                }
                return CompletableFuture.runAsync(() -> {
                    try {
                        MinecraftSkinService.upload(skinFile, preset.getModelType(), ConfigManager.getAccessToken());
                    } catch (IOException | InterruptedException e) {
                        if (e instanceof InterruptedException) {
                            Thread.currentThread().interrupt();
                        }
                        throw new CompletionException(e);
                    }
                }, ShutdownManager.getInstance().getExecutorService());
            });
        }).whenComplete((ignored, error) -> SwingUtilities.invokeLater(() -> {
            if (error == null) {
                try {
                    BufferedImage uploadedSkin = ImageIO.read(skinFile.toFile());
                    if (uploadedSkin != null) {
                        accountSkinImage = uploadedSkin;
                        imageCache.put("account", uploadedSkin);
                    }
                } catch (IOException e) {
                    NeoKitLogger.error("Skin was uploaded, but the account preview could not be refreshed", e);
                }
                skinActionStatus.setForeground(theme.successColor);
                skinActionStatus.setText("Skin uploaded to your Minecraft account.");
                skinPreviewPanel.repaint();
                builtInGrid.repaint();
            } else {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause() : error;
                NeoKitLogger.error("Failed to upload Minecraft skin", cause);
                skinActionStatus.setForeground(theme.errorColor);
                skinActionStatus.setText("Upload failed: " + cause.getMessage());
            }
            updateUploadAction(SkinsManager.getPresetById(selectedSkinId));
        }));
    }

    private void loadPresets() {
        builtInGrid.removeAll();
        customSection.removeAll();
        customGrid.removeAll();

        List<SkinPreset> builtInPresets = SkinsManager.getBuiltInPresets();
        List<SkinPreset> customPresets = SkinsManager.getCustomPresets();

        boolean hasAccount = ConfigManager.isAuthenticated() && SkinsManager.hasAccountSkin();
        SkinPreset accountSkin = hasAccount ? SkinsManager.getAccountSkin() : null;

        List<SkinPreset> filteredBuiltIn = builtInPresets.stream()
                .filter(p -> searchQuery.isEmpty() || p.getName().toLowerCase().contains(searchQuery))
                .collect(java.util.stream.Collectors.toList());

        List<SkinPreset> filteredCustom = customPresets.stream()
                .filter(p -> searchQuery.isEmpty() || p.getName().toLowerCase().contains(searchQuery))
                .collect(java.util.stream.Collectors.toList());

        boolean accountMatch = hasAccount && (searchQuery.isEmpty() || searchQuery.contains("account") || "account".contains(searchQuery));

        if (accountMatch && accountSkin != null) {
            builtInGrid.add(createSkinCard(accountSkin));
        }

        for (SkinPreset preset : filteredBuiltIn) {
            builtInGrid.add(createSkinCard(preset));
        }

        if (searchQuery.isEmpty() && filteredCustom.isEmpty()) {
            customSection.setVisible(false);
        } else {
            customSection.setVisible(true);
            if (!searchQuery.isEmpty() || !filteredCustom.isEmpty()) {
                JLabel customTitle = new JLabel("Custom Skins");
                UIFactory.style(customTitle, fontName, Font.BOLD, 14);
                customTitle.setForeground(theme.foreground);
                customTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
                customSection.add(customTitle);
                customSection.add(Box.createVerticalStrut(UIScale.px(10)));
            }

            if (filteredCustom.isEmpty() && !searchQuery.isEmpty()) {
                JLabel noResults = new JLabel("No custom skins match your search");
                UIFactory.style(noResults, fontName, Font.PLAIN, 12);
                noResults.setForeground(theme.subtleText);
                noResults.setAlignmentX(Component.LEFT_ALIGNMENT);
                customSection.add(noResults);
            } else {
                for (SkinPreset preset : filteredCustom) {
                    customGrid.add(createSkinCard(preset));
                }
                customSection.add(customGrid);
            }
        }

        builtInGrid.revalidate();
        builtInGrid.repaint();
        customSection.revalidate();
        customSection.repaint();
    }

    private JPanel createSkinCard(SkinPreset preset) {
        boolean isSelected = preset.getId().equals(selectedSkinId);
        boolean isCustom = !preset.isBuiltIn() && !"account".equals(preset.getId());

        JPanel previewPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int previewSize = Math.min(w, h) - 12;

                BufferedImage img = imageCache.get(preset.getId());
                if (accountSkinImage != null && "account".equals(preset.getId())) {
                    img = accountSkinImage;
                }

                if (img != null) {
                    SkinRenderer3D.render(g2, img, w / 2, h / 2, previewSize, preset.isSlim());
                } else {
                    Color skinColor = preset.getPreviewColor();
                    int cx = w / 2 - previewSize / 2;
                    int cy = h / 2 - previewSize / 2;
                    g2.setColor(skinColor.darker().darker());
                    g2.fill(new RoundRectangle2D.Double(cx + 2, cy + 4, previewSize, previewSize, 12, 12));
                    g2.setColor(skinColor);
                    g2.fill(new RoundRectangle2D.Double(cx, cy, previewSize, previewSize, 12, 12));

                    g2.setColor(new Color(255, 255, 255, 35));
                    g2.setFont(UIFactory.font(fontName, Font.BOLD, 22));
                    FontMetrics fm = g2.getFontMetrics();
                    String initial = preset.getName().substring(0, 1).toUpperCase();
                    g2.drawString(initial, w / 2 - fm.stringWidth(initial) / 2, h / 2 + 8);
                }
                g2.dispose();
            }
        };
        previewPanel.setOpaque(false);
        previewPanel.setPreferredSize(UIScale.dim(150, 110));
        previewPanel.setMinimumSize(UIScale.dim(100, 70));

        loadSkinImage(preset);

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JPanel nameRow = new JPanel(new BorderLayout(UIScale.px(4), 0));
        nameRow.setOpaque(false);

        WrapText nameLabel = new WrapText(preset.getName());
        UIFactory.style(nameLabel, fontName, Font.BOLD, 11);
        nameLabel.setForeground(theme.foreground);
        nameLabel.setWrapToParentWidth(true);
        nameRow.add(nameLabel, BorderLayout.CENTER);

        if (isSelected) {
            JLabel checkLabel = new JLabel("\u2713");
            UIFactory.style(checkLabel, fontName, Font.BOLD, 11);
            checkLabel.setForeground(theme.accentColor);
            checkLabel.setHorizontalAlignment(SwingConstants.RIGHT);
            nameRow.add(checkLabel, BorderLayout.EAST);
        }

        textPanel.add(nameRow);

        WrapText descLabel = new WrapText(preset.getDescription());
        UIFactory.style(descLabel, fontName, Font.PLAIN, 9);
        descLabel.setForeground(theme.subtleText);
        descLabel.setWrapToParentWidth(true);
        textPanel.add(descLabel);

        JPanel modelRow = new JPanel(new BorderLayout());
        modelRow.setOpaque(false);
        JLabel modelIcon = new JLabel(preset.isSlim() ? "S" : "C");
        UIFactory.style(modelIcon, fontName, Font.BOLD, 8);
        modelIcon.setForeground(theme.subtleText);
        modelRow.add(modelIcon, BorderLayout.WEST);
        textPanel.add(modelRow);

        JPanel card = new JPanel(new BorderLayout(0, UIScale.px(6))) {
            private int preferredHeight(int width) {
                int inner = Math.max(1, width - getInsets().left - getInsets().right);
                int nameWidth = isSelected
                        ? Math.max(1, inner - UIScale.px(20))
                        : inner;
                int textHeight = Math.max(nameRow.getPreferredSize().height,
                        nameLabel.getPreferredHeight(nameWidth))
                        + descLabel.getPreferredHeight(inner)
                        + modelRow.getPreferredSize().height;
                return getInsets().top + getInsets().bottom
                        + previewPanel.getPreferredSize().height
                        + ((BorderLayout) getLayout()).getVgap()
                        + textHeight;
            }

            @Override public Dimension getPreferredSize() {
                int w = UIScale.px(170);
                return new Dimension(w, preferredHeight(w));
            }

            @Override public Dimension getMinimumSize() { return new Dimension(1, 1); }
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE); }
        };
        card.setBackground(isSelected ? theme.panelBackgroundAlt : theme.cardBackground);
        card.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(
                        isSelected ? theme.accentColor : theme.cardBorder,
                        isSelected ? 2 : 1, UIFactory.CARD_RADIUS
                ),
                UIScale.border(10, 10, 10, 10)
        ));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.add(previewPanel, BorderLayout.CENTER);
        card.add(textPanel, BorderLayout.SOUTH);

        MouseAdapter cardListener = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!preset.getId().equals(selectedSkinId)) {
                    card.setBackground(theme.panelBackgroundAlt);
                    card.setBorder(BorderFactory.createCompoundBorder(
                            new UIFactory.RoundedBorder(theme.borderColor, 1, UIFactory.CARD_RADIUS),
                            UIScale.border(10, 10, 10, 10)
                    ));
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!preset.getId().equals(selectedSkinId)) {
                    card.setBackground(theme.cardBackground);
                    card.setBorder(BorderFactory.createCompoundBorder(
                            new UIFactory.RoundedBorder(theme.cardBorder, 1, UIFactory.CARD_RADIUS),
                            UIScale.border(10, 10, 10, 10)
                    ));
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    selectSkin(preset.getId());
                } else if (e.getButton() == MouseEvent.BUTTON3 && isCustom) {
                    showSkinContextMenu(e, preset);
                }
            }
        };
        card.addMouseListener(cardListener);

        if (isCustom) {
            cardComponent_putContext(card, preset);
        }

        return card;
    }

    private void cardComponent_putContext(JPanel card, SkinPreset preset) {
        card.getComponent(0).addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON3) {
                    showSkinContextMenu(e, preset);
                }
            }
        });
        card.getComponent(1).addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON3) {
                    showSkinContextMenu(e, preset);
                }
            }
        });
    }

    private void showSkinContextMenu(MouseEvent e, SkinPreset preset) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(theme.panelBackground);
        menu.setBorder(BorderFactory.createLineBorder(theme.borderColor));

        JMenuItem selectItem = new JMenuItem("Select Skin");
        UIFactory.style(selectItem, fontName, Font.PLAIN, 12);
        selectItem.setForeground(theme.foreground);
        selectItem.setBackground(theme.panelBackground);
        selectItem.addActionListener(ev -> selectSkin(preset.getId()));
        menu.add(selectItem);

        menu.addSeparator();

        JMenuItem deleteItem = new JMenuItem("Delete");
        UIFactory.style(deleteItem, fontName, Font.PLAIN, 12);
        deleteItem.setForeground(theme.errorColor);
        deleteItem.setBackground(theme.panelBackground);
        deleteItem.addActionListener(ev -> {
            int result = JOptionPane.showConfirmDialog(
                    this,
                    "Delete \"" + preset.getName() + "\"?\nThis cannot be undone.",
                    "Delete Skin",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (result == JOptionPane.YES_OPTION) {
                if (!SkinsManager.removeCustomPreset(preset.getId())) {
                    JOptionPane.showMessageDialog(this, "Could not save the skin library changes.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (preset.getId().equals(selectedSkinId)) {
                    selectedSkinId = "steve";
                    SkinsManager.setCurrentSkin("steve");
                }
                refresh();
            }
        });
        menu.add(deleteItem);

        menu.show(card_findParent(e.getComponent()), e.getX(), e.getY());
    }

    private Component card_findParent(Component c) {
        while (c != null) {
            if (c instanceof JPopupMenu) return c;
            c = c.getParent();
        }
        return scrollPane;
    }

    private void selectSkin(String skinId) {
        selectedSkinId = skinId;
        SkinsManager.setCurrentSkin(skinId);
        skinActionStatus.setText(" ");
        refresh();
    }

    private void loadSkinImage(SkinPreset preset) {
        String id = preset.getId();
        if (imageCache.containsKey(id)) return;
        if (SkinsManager.NO_SKIN_ID.equals(id)) return;

        if ("account".equals(id)) {
            if (accountSkinImage != null) {
                imageCache.put(id, accountSkinImage);
                SwingUtilities.invokeLater(() -> builtInGrid.repaint());
            }
            return;
        }

        String url = preset.getTextureUrl();
        if (url == null || url.isEmpty() || "custom".equals(url)) {
            generateDefaultSkinTexture(preset);
            return;
        }

        CompletableFuture.supplyAsync(() -> {
            try {
                if (url.startsWith("http") || url.startsWith("https")) {
                    return ImageIO.read(new URL(url));
                } else {
                    File file = new File(url);
                    if (file.exists()) {
                        return ImageIO.read(file);
                    }
                }
            } catch (Exception e) {
                NeoKitLogger.error("Failed to load skin image for " + id, e);
            }
            return null;
        }).thenAccept(img -> {
            if (img != null) {
                imageCache.put(id, img);
                SwingUtilities.invokeLater(() -> {
                    builtInGrid.repaint();
                    customGrid.repaint();
                });
            } else {
                generateDefaultSkinTexture(preset);
            }
        });
    }

    private void generateDefaultSkinTexture(SkinPreset preset) {
        if ("steve".equals(preset.getId())) {
            loadDefaultSteveTexture();
        } else if ("alex".equals(preset.getId()) || !preset.isSlim()) {
            CompletableFuture.supplyAsync(() -> {
                try {
                    URL url = SkinRenderer3D.class.getResource("/skins/" + preset.getId() + ".png");
                    if (url != null) return ImageIO.read(url);
                    return null;
                } catch (Exception e) {
                    return null;
                }
            }).thenAccept(img -> {
                if (img != null) {
                    imageCache.put(preset.getId(), img);
                    SwingUtilities.invokeLater(() -> {
                        builtInGrid.repaint();
                        customGrid.repaint();
                    });
                }
            });
        }
    }

    private void loadDefaultSteveTexture() {
        CompletableFuture.supplyAsync(() -> {
            try {
                URL url = SkinRenderer3D.class.getResource("/skins/steve.png");
                if (url != null) return ImageIO.read(url);
                url = SkinRenderer3D.class.getResource("/assets/skins/steve.png");
                if (url != null) return ImageIO.read(url);
                return createBuiltInTexture(new Color(0x00AAAA), new Color(0x006666), new Color(0x004488));
            } catch (Exception e) {
                return createBuiltInTexture(new Color(0x00AAAA), new Color(0x006666), new Color(0x004488));
            }
        }).thenAccept(img -> {
            if (img != null) {
                imageCache.put("steve", img);
                SwingUtilities.invokeLater(() -> {
                    builtInGrid.repaint();
                    customGrid.repaint();
                });
            }
        });
    }

    private BufferedImage createBuiltInTexture(Color shirt, Color pants, Color shoes) {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, 64, 64);
        g.setComposite(AlphaComposite.SrcOver);

        Color skin = new Color(0xD4A574);
        Color skinDark = new Color(0xB8864C);
        Color skinLight = new Color(0xEECD9D);

        g.setColor(skin);
        g.fillRect(8, 8, 8, 8);
        g.fillRect(16, 8, 8, 8);
        g.fillRect(0, 8, 8, 8);

        g.setColor(skinLight);
        g.fillRect(8, 0, 8, 8);

        g.setColor(skinDark);
        g.fillRect(16, 0, 8, 8);

        g.setColor(shirt);
        g.fillRect(20, 20, 8, 12);
        g.fillRect(16, 20, 4, 12);
        g.fillRect(28, 20, 4, 12);
        g.fillRect(20, 16, 8, 4);
        g.fillRect(28, 16, 8, 4);

        g.setColor(shirt.darker());
        g.fillRect(32, 20, 8, 12);

        g.setColor(skin);
        g.fillRect(44, 20, 4, 12);
        g.fillRect(40, 20, 4, 12);
        g.fillRect(44, 16, 4, 4);
        g.fillRect(48, 16, 4, 4);

        g.setColor(skin);
        g.fillRect(36, 52, 4, 12);
        g.fillRect(32, 52, 4, 12);
        g.fillRect(36, 48, 4, 4);
        g.fillRect(40, 48, 4, 4);

        g.setColor(pants);
        g.fillRect(4, 20, 4, 12);
        g.fillRect(0, 20, 4, 12);
        g.fillRect(4, 16, 4, 4);
        g.fillRect(8, 16, 4, 4);

        g.setColor(pants.darker());
        g.fillRect(12, 20, 4, 12);

        g.setColor(pants);
        g.fillRect(20, 52, 4, 12);
        g.fillRect(16, 52, 4, 12);
        g.fillRect(20, 48, 4, 4);
        g.fillRect(24, 48, 4, 4);

        g.dispose();
        return img;
    }

    private void showAddSkinDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Import Custom Skin", true);
        dialog.setIconImages(IconGenerator.getAppIcons());
        dialog.setSize(UIScale.dim(460, 480));
        dialog.setLocationRelativeTo(this);

        ThemeManager.applyTheme(dialog);
        ThemeManager.Theme dlgTheme = ThemeManager.getCurrentTheme();
        String dlgFont = ThemeManager.getSystemFontName();

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(dlgTheme.background);
        panel.setBorder(UIScale.border(24, 28, 24, 28));

        JLabel title = new JLabel("Import Custom Skin");
        UIFactory.style(title, dlgFont, Font.BOLD, 18);
        title.setForeground(dlgTheme.titleColor);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);

        JLabel subtitle = new JLabel("Choose a PNG skin (64x64 or legacy 64x32). You can upload it to your account later.");
        UIFactory.style(subtitle, dlgFont, Font.PLAIN, 12);
        subtitle.setForeground(dlgTheme.subtleText);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(UIScale.px(20)));

        JTextField nameField = createDialogField("Skin Name", dlgTheme, dlgFont, panel);
        JTextField descField = createDialogField("Description", dlgTheme, dlgFont, panel);
        JTextField urlField = createDialogField("PNG Skin File", dlgTheme, dlgFont, panel);
        urlField.setEditable(false);
        urlField.setToolTipText("Choose a PNG skin image from your computer.");

        JButton browseBtn = new JButton("Choose PNG...");
        UIFactory.style(browseBtn, dlgFont, Font.PLAIN, 12);
        browseBtn.setForeground(dlgTheme.buttonForeground);
        browseBtn.setBackground(dlgTheme.buttonBackground);
        browseBtn.setFocusPainted(false);
        browseBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(dlgTheme.borderColor),
                UIScale.border(6, 14, 6, 14)
        ));
        browseBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        browseBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        browseBtn.setMaximumSize(UIScale.dimMax(36));
        browseBtn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { browseBtn.setBackground(dlgTheme.buttonHover); }
            @Override public void mouseExited(MouseEvent e) { browseBtn.setBackground(dlgTheme.buttonBackground); }
        });
        browseBtn.addActionListener(e -> {
            File selectedFile = PlatformFileChooser.chooseFile(dialog, "Select a PNG Skin",
                    new javax.swing.filechooser.FileNameExtensionFilter("PNG Images", "png"), null);
            if (selectedFile != null) {
                String path = selectedFile.getAbsolutePath();
                urlField.setText(path);
                if (nameField.getText().trim().isEmpty()) {
                    String fileName = selectedFile.getName();
                    if (fileName.contains(".")) {
                        fileName = fileName.substring(0, fileName.lastIndexOf('.'));
                    }
                    nameField.setText(fileName);
                }
            }
        });
        panel.add(browseBtn);
        panel.add(Box.createVerticalStrut(UIScale.px(12)));

        JLabel modelLabel = new JLabel("Model Type");
        UIFactory.style(modelLabel, dlgFont, Font.BOLD, 12);
        modelLabel.setForeground(dlgTheme.foreground);
        modelLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(modelLabel);
        panel.add(Box.createVerticalStrut(UIScale.px(4)));

        JPanel modelToggle = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        modelToggle.setOpaque(false);
        modelToggle.setAlignmentX(Component.LEFT_ALIGNMENT);
        ButtonGroup modelGroup = new ButtonGroup();
        JRadioButton classicBtn = new JRadioButton("Classic (4px arms)");
        UIFactory.style(classicBtn, dlgFont, Font.PLAIN, 12);
        classicBtn.setForeground(dlgTheme.foreground);
        classicBtn.setBackground(dlgTheme.background);
        classicBtn.setSelected(true);
        JRadioButton slimBtn = new JRadioButton("Slim (3px arms)");
        UIFactory.style(slimBtn, dlgFont, Font.PLAIN, 12);
        slimBtn.setForeground(dlgTheme.foreground);
        slimBtn.setBackground(dlgTheme.background);
        modelGroup.add(classicBtn);
        modelGroup.add(slimBtn);
        modelToggle.add(classicBtn);
        modelToggle.add(Box.createHorizontalStrut(UIScale.px(16)));
        modelToggle.add(slimBtn);
        panel.add(modelToggle);

        panel.add(Box.createVerticalStrut(UIScale.px(16)));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);
        btnPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton cancelBtn = UIFactory.createSecondaryButton("Cancel", dlgTheme, dlgFont);
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton addBtn = UIFactory.createAccentButton("Import Skin", dlgTheme, dlgFont);
        addBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            String sourcePath = urlField.getText().trim();
            SkinPreset.ModelType modelType = slimBtn.isSelected() ? SkinPreset.ModelType.SLIM : SkinPreset.ModelType.CLASSIC;

            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Name is required", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (sourcePath.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Choose a PNG skin file to import.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (desc.isEmpty()) desc = "Custom skin";

            try {
                String importedPath = SkinsManager.importLocalSkin(sourcePath, name, desc, modelType);
                SkinPreset imported = SkinsManager.getCustomPresets().stream()
                        .filter(preset -> importedPath.equals(preset.getTextureUrl()))
                        .findFirst()
                        .orElseThrow(() -> new IOException("Imported skin could not be found."));
                selectedSkinId = imported.getId();
                SkinsManager.setCurrentSkin(selectedSkinId);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(dialog, "Failed to import skin: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            dialog.dispose();
            refresh();
        });

        btnPanel.add(cancelBtn);
        btnPanel.add(addBtn);
        panel.add(btnPanel);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    private JTextField createDialogField(String label, ThemeManager.Theme dlgTheme, String dlgFont, JPanel parent) {
        JLabel labelComp = new JLabel(label);
        UIFactory.style(labelComp, dlgFont, Font.BOLD, 12);
        labelComp.setForeground(dlgTheme.foreground);
        labelComp.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(labelComp);

        parent.add(Box.createVerticalStrut(UIScale.px(4)));

        JTextField field = new JTextField();
        UIFactory.style(field, dlgFont, Font.PLAIN, 13);
        field.setBackground(dlgTheme.comboBoxBackground);
        field.setForeground(dlgTheme.foreground);
        field.setCaretColor(dlgTheme.foreground);
        field.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(dlgTheme.borderColor, 1, 6),
                UIScale.border(8, 12, 8, 12)
        ));
        field.setMaximumSize(UIScale.dimMax(36));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(field);

        parent.add(Box.createVerticalStrut(UIScale.px(12)));

        return field;
    }
}
