package de.neokit.launcher.ui.auth;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.ui.IconGenerator;
import de.neokit.launcher.ui.ThemeManager;
import de.neokit.launcher.ui.UIFactory;
import de.neokit.launcher.ui.UIScale;
import de.neokit.launcher.utils.NeoKitLogger;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.concurrent.CompletableFuture;

public class AuthDialog extends JDialog {
    private JFrame parent;
    private JTabbedPane tabbedPane;
    private JTextField offlineUsernameField;
    private JLabel statusLabel;
    private JPanel codePanel;
    private JLabel codeDisplayLabel;
    private JLabel codeTitleLabel;
    private JButton loginBtn;

    public AuthDialog(JFrame parent) {
        super(parent, "Authentication", true);
        this.parent = parent;
        setSize(UIScale.dim(520, 460));
        setLocationRelativeTo(parent);
        setMinimumSize(UIScale.dim(440, 380));
        setResizable(true);
        setIconImages(IconGenerator.getAppIcons());
        getRootPane().setDefaultButton(null);

        createUI();
        loadSettings();
        ThemeManager.applyTheme(this);
    }

    private void createUI() {
        String fontName = ThemeManager.getSystemFontName();
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        JPanel mainPanel = new JPanel(new BorderLayout(0, 16));
        mainPanel.setBorder(UIScale.border(20, 24, 16, 24));
        mainPanel.setBackground(theme.background);

        JLabel dialogTitle = new JLabel("Authentication");
        UIFactory.style(dialogTitle, fontName, Font.BOLD, 20);
        dialogTitle.setForeground(theme.titleColor);
        dialogTitle.setBorder(UIScale.border(0, 0, 12, 0));
        mainPanel.add(dialogTitle, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        UIFactory.style(tabbedPane, fontName, Font.PLAIN, 12);
        tabbedPane.setBackground(theme.panelBackground);
        tabbedPane.setForeground(theme.textSecondary);
        tabbedPane.setBorder(new UIFactory.RoundedBorder(theme.borderColor, 1, 12));

        tabbedPane.addTab("Offline", createOfflinePanel());
        tabbedPane.addTab("Demo", createDemoPanel());
        tabbedPane.addTab("Online (Microsoft)", createOnlinePanel());

        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 12));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(UIScale.border(12, 0, 0, 0));

        statusLabel = new JLabel("Select an authentication method");
        UIFactory.style(statusLabel, fontName, Font.PLAIN, 12);
        statusLabel.setForeground(theme.subtleText);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        bottomPanel.add(statusLabel, BorderLayout.NORTH);

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
            buttonPanel.setOpaque(false);
            JButton cancelBtn = UIFactory.createSecondaryButton("Cancel", theme, fontName);
            cancelBtn.setBorder(UIScale.border(8, 16, 8, 16));
            cancelBtn.addActionListener(e -> dispose());
            buttonPanel.add(cancelBtn);
            bottomPanel.add(buttonPanel, BorderLayout.SOUTH);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        JScrollPane scrollPane = new JScrollPane(mainPanel);
        UIFactory.styleScrollPane(scrollPane, theme);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane);
    }

    private JPanel createOfflinePanel() {
        String fontName = ThemeManager.getSystemFontName();
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBorder(UIScale.border(20, 20, 16, 20));
        panel.setBackground(theme.panelBackground);

        JLabel infoLabel = new JLabel("<html><div style='text-align: center;'>Enter your Minecraft username for offline play.<br>A local UUID will be generated for single-player.</div></html>");
        UIFactory.style(infoLabel, fontName, Font.PLAIN, 13);
        infoLabel.setForeground(theme.textSecondary);
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        infoLabel.setBorder(UIScale.border(0, 0, 16, 0));
        panel.add(infoLabel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = UIScale.insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel usernameLbl = new JLabel("Username:");
        UIFactory.style(usernameLbl, fontName, Font.BOLD, 13);
        usernameLbl.setForeground(theme.foreground);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(usernameLbl, gbc);

        offlineUsernameField = new JTextField();
        UIFactory.style(offlineUsernameField, fontName, Font.PLAIN, 13);
        offlineUsernameField.setPreferredSize(UIScale.dim(240, 32));
        offlineUsernameField.setBackground(theme.cardBackground);
        offlineUsernameField.setForeground(theme.foreground);
        offlineUsernameField.setCaretColor(theme.foreground);
        offlineUsernameField.setBorder(BorderFactory.createCompoundBorder(
                new UIFactory.RoundedBorder(theme.borderColor, 1, 10),
                UIScale.border(8, 12, 8, 12)));
        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(offlineUsernameField, gbc);

        panel.add(formPanel, BorderLayout.CENTER);

        JButton loginBtn = UIFactory.createAccentButton("Login Offline", theme, fontName);
        loginBtn.setPreferredSize(UIScale.dim(180, 38));
        loginBtn.setBorder(UIScale.border(10, 24, 10, 24));
        loginBtn.addActionListener(e -> loginOffline());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(UIScale.border(16, 0, 0, 0));
        btnPanel.add(loginBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createDemoPanel() {
        String fontName = ThemeManager.getSystemFontName();
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBorder(UIScale.border(20, 20, 16, 20));
        panel.setBackground(theme.panelBackground);

        JLabel infoLabel = new JLabel("<html><div style='text-align: center;'>Demo mode lets you try Minecraft<br>with limited functionality (no multiplayer).<br><br>No login required.</div></html>");
        UIFactory.style(infoLabel, fontName, Font.PLAIN, 13);
        infoLabel.setForeground(theme.textSecondary);
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(infoLabel, BorderLayout.CENTER);

        JButton demoBtn = UIFactory.createAccentButton("Start Demo Mode", theme, fontName);
        demoBtn.setPreferredSize(UIScale.dim(180, 38));
        demoBtn.setBorder(UIScale.border(10, 24, 10, 24));
        demoBtn.addActionListener(e -> loginDemo());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(UIScale.border(16, 0, 0, 0));
        btnPanel.add(demoBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createOnlinePanel() {
        String fontName = ThemeManager.getSystemFontName();
        ThemeManager.Theme theme = ThemeManager.getCurrentTheme();

        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBorder(UIScale.border(20, 20, 16, 20));
        panel.setBackground(theme.panelBackground);

        JLabel infoLabel = new JLabel("<html><div style='text-align: center;'>Sign in with your Microsoft account<br>to play online and use skins.</div></html>");
        UIFactory.style(infoLabel, fontName, Font.PLAIN, 13);
        infoLabel.setForeground(theme.textSecondary);
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        infoLabel.setBorder(UIScale.border(0, 0, 16, 0));
        panel.add(infoLabel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = UIScale.insets(4, 4, 4, 4);

        JButton loginBtn = UIFactory.createAccentButton("Authenticate with Microsoft", theme, fontName);
        UIFactory.style(loginBtn, fontName, Font.BOLD, 15);
        loginBtn.setPreferredSize(UIScale.dim(320, 44));
        loginBtn.setBorder(UIScale.border(12, 24, 12, 24));
        loginBtn.addActionListener(e -> loginMicrosoft());
        this.loginBtn = loginBtn;
        centerPanel.add(loginBtn, gbc);

        JPanel codePanel = new JPanel();
        codePanel.setLayout(new BoxLayout(codePanel, BoxLayout.Y_AXIS));
        codePanel.setOpaque(false);
        codePanel.setVisible(false);

        JLabel codeTitleLabel = new JLabel("<html><div style='text-align: center;'><b>Enter this code at:</b> <a href='https://www.microsoft.com/link'>microsoft.com/link</a></div></html>");
        UIFactory.style(codeTitleLabel, fontName, Font.PLAIN, 13);
        codeTitleLabel.setForeground(theme.textSecondary);
        codeTitleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        codeTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        codePanel.add(codeTitleLabel);
        codePanel.add(Box.createVerticalStrut(UIScale.px(8)));

        JLabel codeDisplayLabel = new JLabel("", SwingConstants.CENTER);
        UIFactory.style(codeDisplayLabel, fontName, Font.BOLD, 26);
        codeDisplayLabel.setForeground(theme.accentColor);
        codeDisplayLabel.setBackground(theme.cardBackground);
        codeDisplayLabel.setOpaque(true);
        codeDisplayLabel.setBorder(new UIFactory.RoundedBorder(theme.borderColor, 1, 12));
        codeDisplayLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        codeDisplayLabel.setBorder(UIScale.border(12, 24, 12, 24));
        codePanel.add(codeDisplayLabel);
        codePanel.add(Box.createVerticalStrut(UIScale.px(12)));

        JButton copyCodeBtn = UIFactory.createSecondaryButton("Copy Code", theme, fontName);
        copyCodeBtn.setPreferredSize(UIScale.dim(130, 34));
        copyCodeBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        copyCodeBtn.setBorder(UIScale.border(8, 16, 8, 16));
        copyCodeBtn.addActionListener(e -> {
            String code = codeDisplayLabel.getText();
            if (!code.isEmpty()) {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(code), null);
                statusLabel.setText("Code copied to clipboard!");
                statusLabel.setForeground(ThemeManager.getCurrentTheme().successColor);
            }
        });
        codePanel.add(copyCodeBtn);
        codePanel.add(Box.createVerticalStrut(UIScale.px(4)));

        gbc.gridy = 1;
        gbc.weighty = 1;
        centerPanel.add(codePanel, gbc);

        panel.add(centerPanel, BorderLayout.CENTER);

        JButton logoutBtn = UIFactory.createSecondaryButton("Logout", theme, fontName);
        logoutBtn.setPreferredSize(UIScale.dim(110, 36));
        logoutBtn.setBorder(UIScale.border(8, 16, 8, 16));
        logoutBtn.addActionListener(e -> logout());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(UIScale.border(16, 0, 0, 0));
        btnPanel.add(logoutBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        this.codePanel = codePanel;
        this.codeDisplayLabel = codeDisplayLabel;
        this.codeTitleLabel = codeTitleLabel;

        return panel;
    }

    private void loadSettings() {
        offlineUsernameField.setText(ConfigManager.getUsername());

        String mode = ConfigManager.getAuthMode();
        switch (mode) {
            case "demo": tabbedPane.setSelectedIndex(1); break;
            case "offline": tabbedPane.setSelectedIndex(0); break;
            default: tabbedPane.setSelectedIndex(2); break;
        }
    }

    private void loginOffline() {
        String username = offlineUsernameField.getText().trim();
        if (username.isEmpty()) {
            statusLabel.setText("Please enter a username");
            statusLabel.setForeground(ThemeManager.getCurrentTheme().errorColor);
            return;
        }

        AuthManager.loginOffline(username);
        ConfigManager.setAuthMode("offline");
        ConfigManager.setUsername(username);

        statusLabel.setText("Logged in as: " + username);
        statusLabel.setForeground(ThemeManager.getCurrentTheme().successColor);
        dispose();
    }

    private void loginDemo() {
        AuthManager.loginDemo();
        ConfigManager.setAuthMode("demo");

        statusLabel.setText("Demo mode activated");
        statusLabel.setForeground(ThemeManager.getCurrentTheme().successColor);
        dispose();
    }

    private static String toUserMessage(String error) {
        if (error == null || error.isEmpty()) return "Login failed. Please try again.";
        if (error.contains("invalid_grant") || error.contains("Session expired")) {
            return "Microsoft login expired or invalid. Please try again.";
        }
        if (error.contains("declined")) return "Login was declined.";
        if (error.contains("expired")) return "Device code expired. Please try again.";
        if (error.contains("No Minecraft profile")) return "No Minecraft profile found. Do you own the game?";
        if (error.contains("No Xbox account")) return "No Xbox account found. Please create one.";
        if (error.contains("child account") || error.contains("parental consent")) {
            return "Child account requires parental consent.";
        }
        if (error.contains("banned")) return "Account is banned by Xbox.";
        if (error.contains("No refresh token")) return "Session expired. Please log in again.";
        return error;
    }

    private void loginMicrosoft() {
        statusLabel.setText("Starting Microsoft login...");
        statusLabel.setForeground(ThemeManager.getCurrentTheme().subtleText);
        setEnabled(false);

        CompletableFuture<MicrosoftAuthProvider.AuthResult> future = AuthManager.loginMicrosoft(new MicrosoftAuthProvider.Callback() {
            @Override
            public void onStatus(String status) {
                SwingUtilities.invokeLater(() -> statusLabel.setText(status));
            }

            @Override
            public void onDeviceCode(MicrosoftAuthProvider.DeviceCodeResult deviceCode) {
                SwingUtilities.invokeLater(() -> {
                    codeDisplayLabel.setText(deviceCode.userCode);
                    codePanel.setVisible(true);
                    codePanel.revalidate();
                    codePanel.repaint();
                    loginBtn.setEnabled(false);
                    loginBtn.setText("Waiting for login...");
                });
            }
        });

        future.thenAcceptAsync(result -> SwingUtilities.invokeLater(() -> {
            setEnabled(true);
            if (result.success) {
                statusLabel.setText("Login successful: " + result.username);
                statusLabel.setForeground(ThemeManager.getCurrentTheme().successColor);
                dispose();
            } else {
                statusLabel.setText(toUserMessage(result.error));
                statusLabel.setForeground(ThemeManager.getCurrentTheme().errorColor);
                codePanel.setVisible(false);
                loginBtn.setEnabled(true);
                loginBtn.setText("Authenticate with Microsoft");
            }
        }));
    }

    private void logout() {
        AuthManager.logout();
        AuthManager.clearCredentials();

        statusLabel.setText("Logged out");
        statusLabel.setForeground(ThemeManager.getCurrentTheme().warningColor);
        dispose();
    }
}
