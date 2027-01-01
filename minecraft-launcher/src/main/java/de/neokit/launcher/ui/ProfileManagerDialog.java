package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.config.ConfigManager.LaunchProfile;

import javax.swing.*;

import java.awt.*;



public class ProfileManagerDialog extends JDialog {
    private final ThemeManager.Theme theme;
    private final String fontName;
    private DefaultListModel<LaunchProfile> profileListModel;
    private JList<LaunchProfile> profileList;
    private JTextField nameField, versionField, javaArgsField, javaPathField;
    private JCheckBox optimistCheck;
    private JSpinner maxRamSpinner, minRamSpinner;
    private JPanel detailPanel;

    public ProfileManagerDialog(JFrame parent) {
        super(parent, "Profile Manager", true);
        this.theme = ThemeManager.getCurrentTheme();
        this.fontName = ThemeManager.getSystemFontName();
        setIconImages(IconGenerator.getAppIcons());
        setSize(UIScale.dim(680, 520));
        setLocationRelativeTo(parent);
        setMinimumSize(UIScale.dim(600, 400));

        buildUI();
        loadProfiles();
    }

    private void buildUI() {
        JPanel main = new JPanel(new BorderLayout(16, 0));
        main.setBackground(theme.background);
        main.setBorder(UIScale.border(20, 24, 20, 24));

        JPanel leftPanel = new JPanel(new BorderLayout(0, 12));
        leftPanel.setOpaque(false);
        leftPanel.setPreferredSize(UIScale.dim(220, 0));

        JPanel leftHeader = new JPanel(new BorderLayout());
        leftHeader.setOpaque(false);
        leftHeader.setBorder(UIScale.border(0, 0, 12, 0));

        JLabel listTitle = new JLabel("Profiles");
        UIFactory.style(listTitle, fontName, Font.BOLD, 16);
        listTitle.setForeground(theme.titleColor);
        leftHeader.add(listTitle, BorderLayout.WEST);

        JButton addBtn = UIFactory.createAccentButton(" + Add", theme, fontName);
        addBtn.setBorder(UIScale.border(6, 12, 6, 12));
        addBtn.addActionListener(_ -> addProfile());
        leftHeader.add(addBtn, BorderLayout.EAST);

        leftPanel.add(leftHeader, BorderLayout.NORTH);

        profileListModel = new DefaultListModel<>();
        profileList = new JList<>(profileListModel);
        profileList.setCellRenderer(new ProfileListRenderer());
        profileList.setBackground(theme.cardBackground);
        profileList.setForeground(theme.foreground);
        profileList.setSelectionBackground(theme.accentColor);
        profileList.setSelectionForeground(Color.WHITE);
        profileList.setBorder(new UIFactory.RoundedBorder(theme.borderColor, 1, 10));
        profileList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showProfile(profileList.getSelectedValue());
            }
        });

        JScrollPane listScroll = new JScrollPane(profileList);
        UIFactory.styleScrollPane(listScroll, theme);
        leftPanel.add(listScroll, BorderLayout.CENTER);

        JButton deleteBtn = UIFactory.createSecondaryButton("Delete", theme, fontName);
        deleteBtn.setBorder(UIScale.border(8, 16, 8, 16));
        deleteBtn.addActionListener(_ -> deleteProfile());
        leftPanel.add(deleteBtn, BorderLayout.SOUTH);

        main.add(leftPanel, BorderLayout.WEST);

        detailPanel = new JPanel();
        detailPanel.setLayout(new BoxLayout(detailPanel, BoxLayout.Y_AXIS));
        detailPanel.setBackground(theme.cardBackground);
        detailPanel.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 12),
                UIScale.border(20, 20, 20, 20)
        ));

        JLabel selectHint = new JLabel("Select or create a profile");
        UIFactory.style(selectHint, fontName, Font.PLAIN, 13);
        selectHint.setForeground(theme.subtleText);
        selectHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(selectHint);
        detailPanel.add(Box.createVerticalStrut(UIScale.px(20)));

        JScrollPane detailScroll = new JScrollPane(detailPanel);
        UIFactory.styleScrollPane(detailScroll, theme);
        detailScroll.getVerticalScrollBar().setUnitIncrement(16);
        detailScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        main.add(detailScroll, BorderLayout.CENTER);

        add(main);
    }

    private void loadProfiles() {
        profileListModel.clear();
        for (LaunchProfile p : ConfigManager.getProfiles()) {
            profileListModel.addElement(p);
        }
        LaunchProfile active = ConfigManager.getActiveProfile();
        if (active != null) {
            for (int i = 0; i < profileListModel.size(); i++) {
                if (profileListModel.getElementAt(i).id.equals(active.id)) {
                    profileList.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void addProfile() {
        LaunchProfile profile = new LaunchProfile();
        profile.name = "Profile " + (ConfigManager.getProfiles().size() + 1);
        ConfigManager.getProfiles().add(profile);
        ConfigManager.saveConfig();
        profileListModel.addElement(profile);
        profileList.setSelectedValue(profile, true);
    }

    private void deleteProfile() {
        LaunchProfile profile = profileList.getSelectedValue();
        if (profile == null) return;
        int result = JOptionPane.showConfirmDialog(this,
                "Delete \"" + profile.name + "\"?", "Delete Profile",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.YES_OPTION) {
            ConfigManager.getProfiles().remove(profile);
            ConfigManager.saveConfig();
            LaunchProfile active = ConfigManager.getActiveProfile();
            if (active != null && profile.id.equals(active.id)) {
                ConfigManager.setActiveProfile("");
            }
            loadProfiles();
        }
    }

    private void showProfile(LaunchProfile profile) {
        if (profile == null) {
            detailPanel.removeAll();
            JLabel hint = new JLabel("Select or create a profile");
            UIFactory.style(hint, fontName, Font.PLAIN, 13);
            hint.setForeground(theme.subtleText);
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            detailPanel.add(hint);
            detailPanel.revalidate();
            detailPanel.repaint();
            return;
        }

        detailPanel.removeAll();

        JLabel title = new JLabel("Edit Profile");
        UIFactory.style(title, fontName, Font.BOLD, 16);
        title.setForeground(theme.titleColor);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(title);
        detailPanel.add(Box.createVerticalStrut(UIScale.px(16)));

        nameField = addField("Profile Name", profile.name);
        versionField = addField("Version ID", profile.lastVersion);
        javaArgsField = addField("JVM Arguments", profile.jvmArgs);
        javaPathField = addField("Java Path", profile.javaPath);

        JPanel ramRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        ramRow.setOpaque(false);
        ramRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        ramRow.setMaximumSize(UIScale.dimMax(40));

        SpinnerNumberModel maxModel = new SpinnerNumberModel(profile.maxRam, 1, 32, 1);
        maxRamSpinner = new JSpinner(maxModel);
        UIFactory.style(maxRamSpinner, fontName, Font.PLAIN, 12);
        maxRamSpinner.setPreferredSize(UIScale.dim(60, 28));
        JLabel maxLabel = new JLabel("Max RAM (GB)");
        UIFactory.style(maxLabel, fontName, Font.BOLD, 11);
        maxLabel.setForeground(theme.foreground);
        ramRow.add(maxLabel);
        ramRow.add(maxRamSpinner);

        SpinnerNumberModel minModel = new SpinnerNumberModel(profile.minRam, 1, 16, 1);
        minRamSpinner = new JSpinner(minModel);
        UIFactory.style(minRamSpinner, fontName, Font.PLAIN, 12);
        minRamSpinner.setPreferredSize(UIScale.dim(60, 28));
        JLabel minLabel = new JLabel("Min RAM (GB)");
        UIFactory.style(minLabel, fontName, Font.BOLD, 11);
        minLabel.setForeground(theme.foreground);
        ramRow.add(minLabel);
        ramRow.add(minRamSpinner);

        detailPanel.add(ramRow);

        detailPanel.add(Box.createVerticalStrut(UIScale.px(8)));

        optimistCheck = new JCheckBox("OptiFine Enabled");
        optimistCheck.setSelected(profile.optifineEnabled);
        UIFactory.style(optimistCheck, fontName, Font.PLAIN, 12);
        optimistCheck.setForeground(theme.foreground);
        optimistCheck.setBackground(theme.cardBackground);
        optimistCheck.setFocusPainted(false);
        optimistCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(optimistCheck);

        detailPanel.add(Box.createVerticalStrut(UIScale.px(16)));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton saveBtn = UIFactory.createAccentButton("Save", theme, fontName);
        saveBtn.addActionListener(_ -> saveProfile(profile));
        btnRow.add(saveBtn);

        JButton applyBtn = UIFactory.createSecondaryButton("Apply & Close", theme, fontName);
        applyBtn.addActionListener(_ -> {
            saveProfile(profile);
            ConfigManager.applyProfile(profile);
            dispose();
        });
        btnRow.add(applyBtn);

        detailPanel.add(btnRow);

        detailPanel.revalidate();
        detailPanel.repaint();
    }

    private JTextField addField(String label, String value) {
        JLabel labelComp = new JLabel(label);
        UIFactory.style(labelComp, fontName, Font.BOLD, 11);
        labelComp.setForeground(theme.foreground);
        labelComp.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(labelComp);
        detailPanel.add(Box.createVerticalStrut(UIScale.px(3)));

        JTextField field = new JTextField(value);
        UIFactory.style(field, fontName, Font.PLAIN, 12);
        field.setBackground(theme.comboBoxBackground);
        field.setForeground(theme.foreground);
        field.setCaretColor(theme.foreground);
        field.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
                UIScale.border(6, 10, 6, 10)
        ));
        field.setMaximumSize(UIScale.dimMax(30));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(field);
        detailPanel.add(Box.createVerticalStrut(UIScale.px(8)));

        return field;
    }

    private void saveProfile(LaunchProfile profile) {
        if (nameField != null) {
            String name = nameField.getText().trim();
            if (!name.isEmpty()) profile.name = name;
            profile.lastVersion = versionField.getText().trim();
            profile.jvmArgs = javaArgsField.getText().trim();
            profile.javaPath = javaPathField.getText().trim();
            profile.optifineEnabled = optimistCheck.isSelected();
            profile.maxRam = (Integer) maxRamSpinner.getValue();
            profile.minRam = (Integer) minRamSpinner.getValue();
            ConfigManager.saveConfig();
            profileList.repaint();
        }
    }

    private class ProfileListRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            LaunchProfile p = (LaunchProfile) value;
            JPanel panel = new JPanel(new BorderLayout(8, 0));
            panel.setBorder(UIScale.border(10, 12, 10, 12));
            panel.setOpaque(true);

            LaunchProfile active = ConfigManager.getActiveProfile();
            boolean isActive = active != null && p.id.equals(active.id);

            if (isSelected) {
                panel.setBackground(theme.accentColor);
            } else if (isActive) {
                panel.setBackground(theme.panelBackgroundAlt);
            } else {
                panel.setBackground(theme.cardBackground);
            }

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setOpaque(false);

            WrapText nameLabel = new WrapText(p.name);
            UIFactory.style(nameLabel, fontName, Font.BOLD, 13);
            nameLabel.setForeground(isSelected ? Color.WHITE : theme.foreground);
            nameLabel.setWrapToParentWidth(true);
            textPanel.add(nameLabel);

            if (p.lastVersion != null && !p.lastVersion.isEmpty()) {
                textPanel.add(Box.createVerticalStrut(UIScale.px(2)));
                WrapText verLabel = new WrapText(p.lastVersion);
                UIFactory.style(verLabel, fontName, Font.PLAIN, 11);
                verLabel.setForeground(isSelected ? new Color(220, 220, 220) : theme.subtleText);
                verLabel.setWrapToParentWidth(true);
                textPanel.add(verLabel);
            }

            panel.add(textPanel, BorderLayout.CENTER);

            if (isActive && !isSelected) {
                JLabel activeBadge = new JLabel("ACTIVE");
                UIFactory.style(activeBadge, fontName, Font.BOLD, 9);
                activeBadge.setForeground(theme.accentColor);
                activeBadge.setBorder(UIScale.border(0, 8, 0, 0));
                panel.add(activeBadge, BorderLayout.EAST);
            }

            return panel;
        }
    }
}
