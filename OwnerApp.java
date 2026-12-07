import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JDialog;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class OwnerApp {
    private static final int[] UNFINISHED_COLUMNS = {120, -1, 100, 100, 160};
    private static final int[] FINISHED_COLUMNS = {120, -1, 100, 80};
    private static final int[] REQUEST_COLUMNS = {120, -1, 90, 160, 160, 210};
    private static final int[] ORDER_COLUMNS = {-1, -1, -1, -1, -1, -1, -1, -1, -1};
    private static final double[] ORDER_COLUMN_WEIGHTS = {
        .09, .09, .13, .05, .12, .12, .11, .10, .19
    };
    private static final int[] CREW_COLUMNS = {90, -1, 120, 130, 170, 150};
    private static final int[] TRASH_COLUMNS = {-1, 100, 50, 100, 110, 72, 240};
    private static final int[] STOCK_LOG_COLUMNS = {100, -1, 70, 150, 140, 180};
    private static final int[] CUSTOMER_LOG_COLUMNS = {90, 100, -1, 65, 135, 100, 110, 150};
    private static final int[] ACTIVITY_LOG_COLUMNS = {-1, 80, 150, 180};
    private final TowHitchCore.ThemeController theme = new TowHitchCore.ThemeController();
    private final ImageIcon lightWallpaper = TowHitchCore.loadImageAsset("securitybg_light.jpg");
    private final ImageIcon darkWallpaper = TowHitchCore.loadImageAsset("securitybg_dark.jpg");
    private final ImageIcon loginLogo = TowHitchCore.loadScaledLoginLogo("logo_darknlight.png", 64);
    private final ImageIcon sidebarLogoLight = TowHitchCore.loadImageAsset("sidebar_logo_light.png");
    private final ImageIcon sidebarLogoDark = TowHitchCore.loadImageAsset("sidebar_logo_dark.png");
    private final ImageIcon dashboardIcon = TowHitchCore.loadScaledImageAsset("dashboard_icon.png", 20, 20);
    private final ImageIcon inventoryIcon = TowHitchCore.loadScaledImageAsset("inventory_icon.png", 20, 20);
    private final ImageIcon productionIcon = TowHitchCore.loadScaledImageAsset("production_icon.png", 20, 20);
    private final ImageIcon historyIcon = TowHitchCore.loadScaledImageAsset("history_icon.png", 20, 20);
    private final ImageIcon notificationIcon = TowHitchCore.loadScaledImageAsset("notification_icon.png", 24, 24);
    private final ImageIcon settingsIcon = TowHitchCore.loadScaledImageAsset("settings_icon.png", 24, 24);
    private JFrame frame;
    private JPanel pageHost;
    private JPanel applicationRoot;
    private JPanel sidebarPanel;
    private TowHitchCore.FlatIconButton headerMenuButton;
    private JPanel topBar;
    private javax.swing.Timer sidebarAnimation;
    private int sidebarWidth = 255;
    private TowHitchCore.UserAccount activeUser;
    private LoginBackgroundPanel loginBackground;
    private JLabel loginTitle;
    private JLabel loginSubtitle;
    private JLabel loginMessage;
    private JLabel loginFooter;
    private javax.swing.JWindow notificationPopup;
    private javax.swing.JWindow profilePopup;
    private TowHitchCore.AnchoredPopover anchoredPopover;
    private TowHitchCore.ProfileButton profileButton;
    private String profilePopupView = "main";
    private JPopupMenu settingsPopup;
    private TowHitchCore.FlatIconButton notificationButton;
    private final Set<String> readNotificationIds = new HashSet<>();
    private boolean notificationsUnreadOnly;
    private String currentPage = "Dashboard";
    private String searchHighlightName = "";
    private boolean sidebarExpanded = true;
    private boolean historyExpanded;
    private boolean historyParentSelected;
    private boolean compactView;
    private boolean notificationAlerts = true;
    private boolean autoRefreshInventory = true;
    private boolean lowStockPopUpAlerts = true;
    private boolean orderRequestNotifications = true;
    private boolean confirmBeforeDeleting = true;
    private boolean stockRequestSelectionMode;
    private final Set<String> selectedStockRequestIds = new HashSet<>();
    private final String[] navigationItems = {
            "Dashboard",
            "Raw Materials",
            "Finished Goods",
            "Stock Requests",
            "Customer Orders",
            "Crew Accounts",
            "Product Logs",
            "Stock Order Logs",
            "Material Consumption",
            "Customer Order Logs",
            "Trash"
    };

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new OwnerApp().start());
    }

    private void start() {
        try {
            TowHitchCore.ensureUsersFile();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null,
                    "Unable to initialize users.txt: " + e.getMessage(),
                    "Startup Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        frame = new JFrame("Owner Portal | Tow Hitch by 5-21");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1100, 700));
        frame.setSize(1280, 820);
        frame.setLocationRelativeTo(null);
        anchoredPopover = new TowHitchCore.AnchoredPopover(frame);
        TowHitchCore.installGlobalMouseHandling();
        showLogin();
        frame.setVisible(true);
    }

    private void showLogin() {
        LoginBackgroundPanel root = new LoginBackgroundPanel();
        root.setFocusable(true);
        loginBackground = root;

        GlassLoginCard card = new GlassLoginCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(38, 36, 36, 36));

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        JLabel badge = new JLabel(loginLogo);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setPreferredSize(new Dimension(64, 64));
        badge.setMaximumSize(new Dimension(64, 64));
        badge.setOpaque(false);
        addLoginGridRow(content, badge, 0, 0, 12, 0, GridBagConstraints.CENTER);

        loginTitle = new JLabel("Welcome, Admin", SwingConstants.CENTER);
        loginTitle.setFont(new Font("SansSerif", Font.BOLD, 34));
        loginTitle.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
        loginTitle.setPreferredSize(new Dimension(394, 41));
        loginTitle.setMaximumSize(new Dimension(394, 41));
        addLoginGridRow(content, loginTitle, 1, 0, 6, 0, GridBagConstraints.CENTER);

        loginSubtitle = new JLabel(
                "Manage inventory, approvals, and shop operations.", SwingConstants.CENTER);
        loginSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 15));
        loginSubtitle.setForeground(theme.isDark() ? new Color(0xC6BFBA) : new Color(0x625E5C));
        loginSubtitle.setPreferredSize(new Dimension(394, 25));
        loginSubtitle.setMaximumSize(new Dimension(394, 25));
        addLoginGridRow(content, loginSubtitle, 2, 0, 26, 0, GridBagConstraints.CENTER);

        JLabel usernameLabel = loginLabel("Username");
        LoginTextField username = new LoginTextField("Enter your username");
        JLabel passwordLabel = loginLabel("Password");
        LoginPasswordField password = new LoginPasswordField("Enter password");
        addLoginGridRow(content, usernameLabel, 3, 0, 6, 0, GridBagConstraints.WEST);
        addLoginGridRow(content, username, 4, 0, 16, 0, GridBagConstraints.WEST);
        addLoginGridRow(content, passwordLabel, 5, 0, 6, 0, GridBagConstraints.WEST);
        addLoginGridRow(content, password, 6, 0, 26, 0, GridBagConstraints.WEST);

        loginMessage = new JLabel(" ");
        loginMessage.setFont(new Font("SansSerif", Font.PLAIN, 12));
        loginMessage.setForeground(theme.danger());
        loginMessage.setVisible(false);
        loginMessage.setPreferredSize(new Dimension(394, 25));
        loginMessage.setMaximumSize(new Dimension(394, 25));
        addLoginGridRow(content, loginMessage, 7, 0, 0, 0, GridBagConstraints.WEST);

        LoginButton signIn = new LoginButton("Log in");
        signIn.setMaximumSize(new Dimension(395, 44));
        signIn.setPreferredSize(new Dimension(395, 44));
        signIn.setMinimumSize(new Dimension(395, 44));
        signIn.addActionListener(event -> authenticateOwner(username, password));
        password.addActionListener(event -> authenticateOwner(username, password));
        addLoginGridRow(content, signIn, 8, 0, 0, 0, GridBagConstraints.WEST);

        Dimension contentSize = content.getPreferredSize();
        contentSize.width = 395;
        content.setPreferredSize(contentSize);
        content.setMaximumSize(contentSize);
        loginFooter = new JLabel("Tow Hitch by 5-21 | Owner Portal", SwingConstants.CENTER);
        loginFooter.setFont(new Font("SansSerif", Font.PLAIN, 16));
        loginFooter.setForeground(theme.isDark() ? new Color(0xC6BFBA) : new Color(0x686361));
        loginFooter.setHorizontalAlignment(SwingConstants.CENTER);
        loginFooter.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        loginFooter.setPreferredSize(new Dimension(395, 42));
        loginFooter.setMaximumSize(new Dimension(395, 42));

        JPanel centeredContent = centerLoginContent(content);
        card.add(centeredContent);
        card.add(Box.createVerticalStrut(32));
        card.add(loginFooter);
        card.setPreferredSize(new Dimension(468,
                centeredContent.getPreferredSize().height + 32 + 42 + 38 + 36));
        root.setLoginComponents(card, new ThemeSwitchButton());
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    private JPanel centerLoginContent(JPanel content) {
        Dimension contentSize = new Dimension(395, content.getPreferredSize().height);
        content.setPreferredSize(contentSize);
        content.setMinimumSize(contentSize);
        content.setMaximumSize(contentSize);
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.anchor = GridBagConstraints.CENTER;
        wrapper.add(content, constraints);
        Dimension wrapperSize = new Dimension(396, contentSize.height);
        wrapper.setPreferredSize(wrapperSize);
        wrapper.setMinimumSize(wrapperSize);
        wrapper.setMaximumSize(wrapperSize);
        return wrapper;
    }

    private JLabel loginLabel(String text) {
        JLabel label = new JLabel(text);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        label.setFont(new Font("SansSerif", Font.BOLD, 21));
        label.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
        label.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        label.setPreferredSize(new Dimension(395, 27));
        label.setMinimumSize(new Dimension(395, 27));
        label.setMaximumSize(new Dimension(395, 27));
        return label;
    }

    private void addLoginGridRow(JPanel panel, Component component, int row,
                                 int topInset, int bottomInset, int verticalPadding,
                                 int anchor) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        boolean input = component instanceof JTextField || component instanceof JPasswordField
                || component instanceof JButton;
        constraints.weightx = input ? 0.0 : 1.0;
        constraints.weighty = 0.0;
        constraints.fill = input ? GridBagConstraints.NONE : verticalPadding > 0
                ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        boolean formLabel = component instanceof JLabel
                && ((JLabel) component).getHorizontalAlignment() == SwingConstants.LEFT;
        if (formLabel) {
            constraints.weightx = 0.0;
            constraints.fill = GridBagConstraints.NONE;
        }
        constraints.anchor = input || formLabel ? GridBagConstraints.WEST : anchor;
        constraints.insets = new Insets(topInset, 0, bottomInset, 0);
        constraints.ipady = verticalPadding;
        panel.add(component, constraints);
    }

    private void authenticateOwner(JTextField username, JPasswordField password) {
        String enteredUsername = username.getText().trim();
        String enteredPassword = new String(password.getPassword());
        try {
            TowHitchCore.UserAccount found = null;
            for (TowHitchCore.UserAccount account : TowHitchCore.loadUsers()) {
                if (account.username.equals(enteredUsername)
                        && account.password.equals(enteredPassword)) {
                    found = account;
                    break;
                }
            }
            if (found == null) {
                showLoginMessage("Invalid username or password.");
            } else if (!"OWNER".equals(found.role)) {
                showLoginMessage(
                        "Access denied: This portal is restricted to Owner accounts only.");
            } else {
                activeUser = found;
                buildApplication();
            }
        } catch (IOException e) {
            showLoginMessage("Unable to read users.txt: " + e.getMessage());
        }
    }

    private void showLoginMessage(String message) {
        loginMessage.setText(message);
        loginMessage.setVisible(message != null && !message.trim().isEmpty());
        java.awt.Container card = SwingUtilities.getAncestorOfClass(GlassLoginCard.class,
                loginMessage);
        if (card != null) {
            card.setPreferredSize(new Dimension(468,
                    card.getLayout().preferredLayoutSize(card).height));
        }
        loginMessage.getParent().revalidate();
        loginMessage.getParent().repaint();
    }

    private void refreshLoginTheme() {
        if (loginBackground == null) {
            return;
        }
        loginTitle.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
        loginSubtitle.setForeground(theme.isDark() ? new Color(0xC6BFBA) : new Color(0x625E5C));
        loginFooter.setForeground(theme.isDark() ? new Color(0xC6BFBA) : new Color(0x686361));
        loginMessage.setForeground(theme.danger());
        updateLoginLabelColors(loginBackground);
        loginBackground.repaint();
    }

    private void updateLoginLabelColors(Component component) {
        if (component instanceof JLabel && component != loginTitle
                && component != loginSubtitle && component != loginFooter
                && component != loginMessage) {
            component.setForeground(theme.isDark()
                    ? new Color(0xF5F1ED) : new Color(0x3A3534));
        }
        if (component instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) component).getComponents()) {
                updateLoginLabelColors(child);
            }
        }
    }

    @SuppressWarnings("this-escape")
    private class LoginBackgroundPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int CARD_WIDTH = 468;
        private GlassLoginCard glassCard;
        private ThemeSwitchButton themeSwitch;

        private LoginBackgroundPanel() {
            setOpaque(true);
            setLayout(null);
        }

        private void setLoginComponents(GlassLoginCard card, ThemeSwitchButton switchButton) {
            glassCard = card;
            themeSwitch = switchButton;
            add(glassCard);
            add(themeSwitch);
        }

        @Override
        public void doLayout() {
            if (glassCard != null) {
                int cardWidth = Math.min(CARD_WIDTH, Math.max(0, getWidth() - 32));
                int cardHeight = Math.min(glassCard.getPreferredSize().height,
                        Math.max(0, getHeight() - 32));
                glassCard.setBounds((getWidth() - cardWidth) / 2,
                        (getHeight() - cardHeight) / 2, cardWidth, cardHeight);
            }
            if (themeSwitch != null) {
                themeSwitch.setBounds(Math.max(12, getWidth() - 106), 16, 84, 40);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            ImageIcon wallpaper = theme.isDark() ? darkWallpaper : lightWallpaper;
            if (wallpaper != null) {
                g.drawImage(wallpaper.getImage(), 0, 0, getWidth(), getHeight(), this);
            } else {
                Color start = theme.isDark()
                        ? new Color(0x1F1C1A) : new Color(0xF2E3CE);
                Color end = theme.isDark()
                        ? new Color(0x4A2E2B) : new Color(0xD9C5B2);
                g.setPaint(new GradientPaint(0, 0, start, getWidth(), getHeight(), end));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    private class GlassLoginCard extends JPanel {
        private static final long serialVersionUID = 1L;

        private GlassLoginCard() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(theme.isDark()
                    ? new Color(45, 42, 38, 195) : new Color(255, 255, 255, 175));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g.setColor(theme.isDark()
                    ? new Color(255, 255, 255, 32) : new Color(255, 255, 255, 115));
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 28, 28);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    @SuppressWarnings("this-escape")
    private class LoginTextField extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;

        private LoginTextField(String placeholder) {
            this.placeholder = placeholder;
            TowHitchCore.configureTextField(this);
            setFont(new Font("SansSerif", Font.PLAIN, 14));
            setOpaque(false);
            setAlignmentX(JComponent.LEFT_ALIGNMENT);
            setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 16));
            setPreferredSize(new Dimension(395, 42));
            setMinimumSize(new Dimension(395, 42));
            setMaximumSize(new Dimension(395, 42));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fieldColor = theme.isDark()
                    ? new Color(0xB6B1AA) : new Color(0xF4EFE6);
            g.setColor(fieldColor);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.dispose();
            setForeground(new Color(0x242221));
            setCaretColor(new Color(0x242221));
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                paintLoginPlaceholder(graphics, placeholder, this);
            }
        }
    }

    @SuppressWarnings("this-escape")
    private class LoginPasswordField extends JPasswordField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;

        private LoginPasswordField(String placeholder) {
            this.placeholder = placeholder;
            setFont(new Font("SansSerif", Font.PLAIN, 14));
            setOpaque(false);
            setAlignmentX(JComponent.LEFT_ALIGNMENT);
            setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 16));
            setPreferredSize(new Dimension(395, 42));
            setMinimumSize(new Dimension(395, 42));
            setMaximumSize(new Dimension(395, 42));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fieldColor = theme.isDark()
                    ? new Color(0xB6B1AA) : new Color(0xF4EFE6);
            g.setColor(fieldColor);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.dispose();
            setForeground(new Color(0x242221));
            setCaretColor(new Color(0x242221));
            super.paintComponent(graphics);
            if (getPassword().length == 0) {
                paintLoginPlaceholder(graphics, placeholder, this);
            }
        }
    }

    private void paintLoginPlaceholder(Graphics graphics, String placeholder, JComponent field) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(theme.isDark() ? new Color(0x5D5954) : new Color(0x77716C));
        java.awt.FontMetrics metrics = g.getFontMetrics();
        int baseline = (field.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(placeholder, field.getInsets().left, baseline);
        g.dispose();
    }

    @SuppressWarnings("this-escape")
    private class LoginButton extends TowHitchCore.RoundedButton {
        private static final long serialVersionUID = 1L;

        private LoginButton(String text) {
            super(text, theme.primaryButton(), Color.WHITE, 12, theme);
            setFont(new Font("SansSerif", Font.BOLD, 14));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }
    }

    @SuppressWarnings("this-escape")
    private class ThemeSwitchButton extends JButton {
        private static final long serialVersionUID = 1L;
        private float position = theme.isDark() ? 1.0f : 0.0f;
        private Timer animation;

        private ThemeSwitchButton() {
            setPreferredSize(new Dimension(60, 30));
            setMinimumSize(new Dimension(60, 30));
            setMaximumSize(new Dimension(60, 30));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            addActionListener(event -> animateThemeChange());
        }

        private void animateThemeChange() {
            if (animation != null && animation.isRunning()) {
                animation.stop();
            }
            float start = position;
            float target = theme.isDark() ? 0.0f : 1.0f;
            int[] step = {0};
            animation = new Timer(15, event -> {
                step[0]++;
                float fraction = Math.min(1.0f, step[0] / 10.0f);
                position = start + (target - start) * fraction;
                repaint();
                if (fraction >= 1.0f) {
                    animation.stop();
                    theme.toggle();
                    if (activeUser == null) {
                        refreshLoginTheme();
                    } else {
                        buildApplication();
                    }
                }
            });
            animation.start();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            TowHitchCore.paintThemeSwitch(g, getWidth(), getHeight(), position,
                    theme.isDark());
            g.dispose();
        }
    }

    private void showSettingsPopup(Component invoker) {
        showProfileMenu(invoker);
    }

    private void showProfileMenu(Component anchor) {
        if (profilePopup != null && profilePopup.isVisible()) {
            anchoredPopover.close();
            return;
        }
        showProfilePopover(anchor, "main");
    }

    private void showProfilePopover(Component anchor, String view) {
        boolean reusePopup = profilePopup != null && profilePopup.isVisible();
        java.awt.Point popupLocation = reusePopup ? profilePopup.getLocation() : null;
        if (!reusePopup && anchoredPopover != null) anchoredPopover.close();
        javax.swing.JWindow popup = reusePopup ? profilePopup : new javax.swing.JWindow(frame);
        profilePopupView = view;
        popup.setBackground(new Color(0, 0, 0, 0));
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.panel());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(
                        theme.isDark() ? new Color(0x383C45) : new Color(0xDCD8CE),
                        18, false),
                BorderFactory.createEmptyBorder(10, 8, 10, 8)));
        if ("account".equals(view)) {
            card.add(profileMenuButton("\u2190 Back",
                    () -> showProfilePopover(anchor, "main")));
            card.add(Box.createVerticalStrut(8));
            JPanel account = profileGroupCard();
            JPanel identity = new JPanel(new BorderLayout());
            identity.setOpaque(false);
            identity.setAlignmentX(Component.LEFT_ALIGNMENT);
            JPanel identityLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            identityLeft.setOpaque(false);
            identityLeft.add(new TowHitchCore.ProfileButton(theme));
            JPanel identityText = new JPanel();
            identityText.setOpaque(false);
            identityText.setLayout(new BoxLayout(identityText, BoxLayout.Y_AXIS));
            JLabel name = new JLabel("Admin");
            name.setFont(new Font("SansSerif", Font.BOLD, 13));
            name.setForeground(theme.text());
            JLabel username = new JLabel("@" + activeUser.username);
            username.setFont(TowHitchCore.FONT_BODY);
            username.setForeground(theme.secondaryText());
            identityText.add(name);
            identityText.add(username);
            identityLeft.add(identityText);
            identity.add(identityLeft, BorderLayout.WEST);
            account.add(identity);
            account.add(Box.createVerticalStrut(8));
            addProfileDetail(account, "Role", "Owner");
            addProfileDetail(account, "Shop Branch", "Tow Hitch by 5-21");
            card.add(account);
            card.add(Box.createVerticalStrut(8));
            card.add(profileMenuButton("Change Password", true, this::changePassword));
        } else if ("settings".equals(view)) {
            card.add(profileMenuButton("\u2190 Back",
                    () -> showProfilePopover(anchor, "main")));
            card.add(Box.createVerticalStrut(10));
            JPanel settings = profileGroupCard();
            settings.add(profilePreference("Notification Alerts", notificationAlerts,
                    this::setNotificationAlerts));
            settings.add(profilePreference("Auto-Refresh Inventory", autoRefreshInventory,
                    value -> autoRefreshInventory = value));
            settings.add(profilePreference("Low-Stock Pop-Up Alerts", lowStockPopUpAlerts,
                    this::setLowStockPopUpAlerts));
            settings.add(profilePreference("Order & Request Notifications",
                    orderRequestNotifications, this::setOrderRequestNotifications));
            settings.add(profilePreference("Confirm Before Deleting", confirmBeforeDeleting,
                    value -> confirmBeforeDeleting = value));
            settings.add(Box.createVerticalStrut(6));
            addProfileDetail(settings, "Session Status", "Signed in securely");
            card.add(settings);
        } else if ("display".equals(view)) {
            card.add(profileMenuButton("\u2190 Back",
                    () -> showProfilePopover(anchor, "main")));
            card.add(Box.createVerticalStrut(10));
            JPanel display = profileGroupCard();
            JLabel title = new JLabel("Theme Mode");
            title.setFont(new Font("SansSerif", Font.BOLD, 13));
            title.setForeground(theme.text());
            display.add(title);
            JPanel modes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
            modes.setOpaque(false);
            modes.setAlignmentX(Component.LEFT_ALIGNMENT);
            TowHitchCore.ProfileRadioCard light =
                    new TowHitchCore.ProfileRadioCard("Light", !theme.isDark(), theme);
            TowHitchCore.ProfileRadioCard dark =
                    new TowHitchCore.ProfileRadioCard("Dark", theme.isDark(), theme);
            javax.swing.ButtonGroup group = new javax.swing.ButtonGroup();
            group.add(light);
            group.add(dark);
            light.addActionListener(event -> applyProfileTheme(false));
            dark.addActionListener(event -> applyProfileTheme(true));
            modes.add(light);
            modes.add(dark);
            display.add(modes);
            display.add(Box.createVerticalStrut(6));
            display.add(profilePreference("Compact View", compactView,
                    this::setCompactView));
            card.add(display);
        } else {
            JPanel identity = new JPanel(new BorderLayout(10, 0));
            identity.setOpaque(false);
            identity.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));
            identity.setAlignmentX(Component.LEFT_ALIGNMENT);
            identity.add(new TowHitchCore.ProfileButton(theme), BorderLayout.WEST);
            JPanel labels = new JPanel();
            labels.setOpaque(false);
            labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
            JLabel name = new JLabel("Admin");
            name.setFont(new Font("SansSerif", Font.BOLD, 13));
            name.setForeground(theme.text());
            JLabel username = new JLabel("Owner \u2022 @" + activeUser.username);
            username.setFont(new Font("SansSerif", Font.PLAIN, 12));
            username.setForeground(theme.secondaryText());
            labels.add(name);
            labels.add(Box.createVerticalStrut(3));
            labels.add(username);
            identity.add(labels, BorderLayout.CENTER);
            card.add(identity);
            card.add(profileMenuRow("\u25C9", "Account & Profile",
                    () -> showProfilePopover(anchor, "account")));
            card.add(Box.createVerticalStrut(4));
            card.add(profileMenuRow("\u2699", "Settings",
                    () -> showProfilePopover(anchor, "settings")));
            card.add(Box.createVerticalStrut(4));
            card.add(profileMenuRow("\u263C", "Display & Accessibility",
                    () -> showProfilePopover(anchor, "display")));
            card.add(Box.createVerticalStrut(10));
            card.add(profileDivider());
            TowHitchCore.PopoverMenuButton logout = new TowHitchCore.PopoverMenuButton(
                    "Logout", "\u21AA", false, true, theme);
            logout.addActionListener(event -> logout());
            card.add(Box.createVerticalStrut(8));
            logout.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(logout);
        }
        popup.setContentPane(card);
        popup.pack();
        profilePopup = popup;
        if (reusePopup) {
            popup.setLocation(popupLocation);
            anchoredPopover.updateAnchor(anchor);
            popup.revalidate();
            popup.repaint();
        } else {
            anchoredPopover.show(anchor, popup, true);
        }
    }

    private TowHitchCore.PopoverMenuButton profileMenuButton(String text, Runnable action) {
        return profileMenuButton(text, false, action);
    }

    private TowHitchCore.PopoverMenuButton profileMenuButton(
            String text, boolean showChevron, Runnable action) {
        TowHitchCore.PopoverMenuButton button = new TowHitchCore.PopoverMenuButton(
                text, "", showChevron, false, theme);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(event -> action.run());
        return button;
    }

    private TowHitchCore.RoundedButton ownerActionButton(String text, Color fill,
                                                          Color foreground) {
        return new TowHitchCore.RoundedButton(text, fill, foreground, 12, theme);
    }

    private TowHitchCore.PopoverMenuButton profileMenuRow(
            String icon, String label, Runnable action) {
        TowHitchCore.PopoverMenuButton button = new TowHitchCore.PopoverMenuButton(
                label, icon, true, false, theme);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(event -> action.run());
        return button;
    }

    private TowHitchCore.RoundedPanel profileGroupCard() {
        TowHitchCore.RoundedPanel group = new TowHitchCore.RoundedPanel(12);
        group.setBackground(theme.row());
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return group;
    }

    private void addProfileDetail(JPanel parent, String key, String value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        JLabel label = new JLabel(key);
        label.setForeground(theme.secondaryText());
        Component detail;
        if ("Role".equals(key)) {
            TowHitchCore.RoundedPanel badge = new TowHitchCore.RoundedPanel(10);
            badge.setBackground(theme.isDark() ? new Color(0x34312F) : new Color(0xEDE7DD));
            badge.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
            JLabel role = new JLabel(value.toUpperCase(Locale.ROOT));
            role.setFont(new Font("SansSerif", Font.BOLD, 10));
            role.setForeground(theme.text());
            badge.add(role);
            detail = badge;
        } else {
            JLabel text = new JLabel(value);
            text.setForeground(theme.text());
            detail = text;
        }
        row.add(label, BorderLayout.WEST);
        row.add(detail, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        parent.add(row);
    }

    private JPanel profilePreference(String label, boolean selected,
                                     java.util.function.Consumer<Boolean> update) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 12, 0));
        JLabel text = new JLabel(label);
        text.setFont(TowHitchCore.FONT_BODY);
        text.setForeground(theme.text());
        TowHitchCore.PillToggleSwitch toggle =
                new TowHitchCore.PillToggleSwitch(selected, theme);
        toggle.addActionListener(event -> {
            update.accept(toggle.isSelected());
            row.revalidate();
            row.repaint();
            if (profilePopup != null) {
                profilePopup.revalidate();
                profilePopup.repaint();
            }
        });
        row.add(text, BorderLayout.WEST);
        row.add(toggle, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        return row;
    }

    private void setNotificationAlerts(boolean enabled) {
        notificationAlerts = enabled;
        updateNotificationBadge();
    }

    private void setLowStockPopUpAlerts(boolean enabled) {
        lowStockPopUpAlerts = enabled;
        updateNotificationBadge();
    }

    private void setOrderRequestNotifications(boolean enabled) {
        orderRequestNotifications = enabled;
        updateNotificationBadge();
    }

    private void updateNotificationBadge() {
        if (notificationButton != null) {
            notificationButton.setUnreadCount(notificationAlerts ? getUnreadNotificationCount() : 0);
        }
    }

    private void setCompactView(boolean enabled) {
        compactView = enabled;
        buildApplication();
        refreshProfilePopover();
    }

    private void refreshProfilePopover() {
        if (profilePopup != null && profilePopup.isVisible() && profileButton != null) {
            showProfilePopover(profileButton, profilePopupView);
        }
    }

    private void changePassword() {
        TowHitchCore.showChangePasswordDialog(frame, theme, "Admin", activeUser.username,
                activeUser.password, updated -> {
                    try {
                        List<TowHitchCore.UserAccount> users = TowHitchCore.loadUsers();
                        boolean accountFound = false;
                        for (TowHitchCore.UserAccount user : users) {
                            if (user.username.equalsIgnoreCase(activeUser.username)) {
                                user.setPassword(updated);
                                accountFound = true;
                            }
                        }
                        if (!accountFound) {
                            throw new IOException("The signed-in account could not be found.");
                        }
                        TowHitchCore.saveUsers(users);
                        activeUser.setPassword(updated);
                        return true;
                    } catch (IOException e) {
                        showLoadError("the account password", e);
                        return false;
                    }
                });
    }

    private JPanel profileDivider() {
        JPanel divider = new JPanel();
        divider.setOpaque(true);
        divider.setBackground(theme.isDark() ? new Color(0x383C45) : new Color(0xE8E3DA));
        divider.setPreferredSize(new Dimension(1, 1));
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return divider;
    }

    private void applyProfileTheme(boolean dark) {
        if (theme.isDark() != dark) {
            theme.setDark(dark);
            buildApplication();
            refreshProfilePopover();
        }
    }

    private void showAccountSettings() {
        if (TowHitchCore.showModernConfirmDialog(frame, "Settings",
                "Display name: " + activeUser.fullName + "\nUsername: "
                        + activeUser.username + "\nRole: Administrator",
                "Data Backup", false)) {
            createBackup();
        }
    }

    private void positionProfilePopover(javax.swing.JWindow popup, Component anchor) {
        java.awt.Point point = anchor.getLocationOnScreen();
        java.awt.Rectangle bounds = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = Math.min(point.x + anchor.getWidth() - popup.getWidth(),
                bounds.x + bounds.width - popup.getWidth() - 8);
        x = Math.max(bounds.x + 8, x);
        int y = point.y + anchor.getHeight() + 6;
        if (y + popup.getHeight() > bounds.y + bounds.height - 8) {
            y = point.y - popup.getHeight() - 6;
        }
        popup.setLocation(x, y);
    }

    private JButton notificationLink(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.PLAIN, 12));
        button.setForeground(theme.accent());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private JLabel popupMessage(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, 13));
        label.setForeground(theme.secondaryText());
        label.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, label.getPreferredSize().height));
        return label;
    }

    private List<TowHitchCore.SystemNotification> loadNotifications() {
        try {
            List<TowHitchCore.SystemNotification> feed =
                    TowHitchCore.loadSystemNotifications(
                            "OWNER", activeUser.fullName, activeUser.username);
            readNotificationIds.clear();
            for (TowHitchCore.SystemNotification notification : feed) {
                if (notification.readByUsernames.contains(
                        activeUser.username.toLowerCase(Locale.ROOT))) {
                    readNotificationIds.add(notificationReadKey(notification));
                }
            }
            feed.removeIf(notification ->
                    notification.id.startsWith("inventory:") && !lowStockPopUpAlerts
                    || (notification.id.startsWith("order:")
                            || notification.id.startsWith("request:")
                            || notification.id.startsWith("crew:"))
                            && !orderRequestNotifications);
            return feed;
        } catch (IOException e) {
            showLoadError("system notifications", e);
            return new ArrayList<>();
        }
    }

    private int countUnreadNotifications(List<TowHitchCore.SystemNotification> feed) {
        int unread = 0;
        for (TowHitchCore.SystemNotification notification : feed) {
            if (!readNotificationIds.contains(notificationReadKey(notification))) {
                unread++;
            }
        }
        return unread;
    }

    private int getUnreadNotificationCount() {
        return countUnreadNotifications(loadNotifications());
    }

    private String notificationReadKey(TowHitchCore.SystemNotification notification) {
        return activeUser.username + "\t" + notification.id;
    }

    private void styleNotificationCard(TowHitchCore.SystemNotification notification,
                                       JPanel card, JLabel dot, JLabel label) {
        boolean unread = !readNotificationIds.contains(notificationReadKey(notification));
        card.setBackground(unread
                ? (theme.isDark() ? new Color(0x282B33) : new Color(0xF7F5F0))
                : (theme.isDark() ? new Color(0x1E2026) : Color.WHITE));
        label.setFont(new Font("SansSerif", Font.PLAIN, 13));
        label.setForeground(unread ? theme.text() : new Color(0x7A746B));
        dot.setForeground(new Color(0x2563EB));
        dot.setVisible(unread);
    }

    private String notificationMessage(TowHitchCore.SystemNotification notification) {
        String text = notification.text;
        if (text.startsWith("<html>") && text.endsWith("</html>")) {
            return text.substring(6, text.length() - 7);
        }
        return text;
    }

    private String relativeNotificationTime(long createdAtEpochMillis) {
        long minutes = Math.max(0, (System.currentTimeMillis()
                - createdAtEpochMillis) / 60_000L);
        if (minutes < 1) return "Just now";
        if (minutes < 60) return minutes + "m";
        long hours = minutes / 60;
        if (hours < 24) return hours + "h";
        long days = hours / 24;
        if (days < 7) return days + "d";
        return (days / 7) + "w";
    }

    private boolean isNewNotification(TowHitchCore.SystemNotification notification) {
        if (!readNotificationIds.contains(notificationReadKey(notification))) return true;
        return notification.createdAtEpochMillis > 0
                && System.currentTimeMillis() - notification.createdAtEpochMillis
                        < 24L * 60L * 60L * 1000L;
    }

    private void showNotificationsPopup(Component invoker) {
        if (notificationPopup != null && notificationPopup.isVisible()) {
            anchoredPopover.close();
            return;
        }
        javax.swing.JWindow popup = new javax.swing.JWindow(frame);
        popup.setBackground(new Color(0, 0, 0, 0));
        JPanel content = popupContent();
        List<TowHitchCore.SystemNotification> feed = loadNotifications();
        feed.sort(Comparator.comparingLong(
                (TowHitchCore.SystemNotification notification) ->
                        notification.createdAtEpochMillis).reversed());
        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setOpaque(false);
        JLabel headingText = new JLabel("Notifications");
        headingText.setFont(new Font("SansSerif", Font.BOLD, 15));
        headingText.setForeground(theme.text());
        JButton markAll = notificationLink("Mark all as read");
        heading.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(headingText, BorderLayout.WEST);
        heading.add(markAll, BorderLayout.EAST);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                heading.getPreferredSize().height));
        content.add(heading);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        filters.setOpaque(false);
        filters.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        javax.swing.ButtonGroup filterGroup = new javax.swing.ButtonGroup();
        javax.swing.JToggleButton all = notificationFilterButton("All",
                !notificationsUnreadOnly);
        javax.swing.JToggleButton unread = notificationFilterButton("Unread",
                notificationsUnreadOnly);
        filterGroup.add(all);
        filterGroup.add(unread);
        filters.add(all);
        filters.add(unread);
        filters.setAlignmentX(Component.LEFT_ALIGNMENT);
        filters.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                filters.getPreferredSize().height));
        content.add(filters);
        all.addActionListener(event -> {
            if (notificationsUnreadOnly) {
                notificationsUnreadOnly = false;
                anchoredPopover.close();
                SwingUtilities.invokeLater(() -> showNotificationsPopup(invoker));
            }
        });
        unread.addActionListener(event -> {
            if (!notificationsUnreadOnly) {
                notificationsUnreadOnly = true;
                anchoredPopover.close();
                SwingUtilities.invokeLater(() -> showNotificationsPopup(invoker));
            }
        });

        JPanel items = new JPanel();
        items.setOpaque(false);
        items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
        items.setAlignmentX(Component.LEFT_ALIGNMENT);
        items.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        items.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        JPanel headerDivider = new JPanel();
        headerDivider.setOpaque(true);
        headerDivider.setBackground(theme.isDark()
                ? new Color(0x32363F) : new Color(0xECEAE4));
        headerDivider.setPreferredSize(new Dimension(1, 1));
        headerDivider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        items.add(headerDivider);
        JPanel newItems = new JPanel();
        newItems.setOpaque(false);
        newItems.setLayout(new BoxLayout(newItems, BoxLayout.Y_AXIS));
        newItems.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel earlierItems = new JPanel();
        earlierItems.setOpaque(false);
        earlierItems.setLayout(new BoxLayout(earlierItems, BoxLayout.Y_AXIS));
        earlierItems.setAlignmentX(Component.LEFT_ALIGNMENT);
        List<JPanel> cards = new ArrayList<>();
        List<JLabel> dots = new ArrayList<>();
        List<JLabel> labels = new ArrayList<>();
        List<TowHitchCore.SystemNotification> visibleFeed = new ArrayList<>();
        for (TowHitchCore.SystemNotification notification : feed) {
            if (!notificationsUnreadOnly
                    || !readNotificationIds.contains(notificationReadKey(notification))) {
                visibleFeed.add(notification);
            }
        }
        int newCount = 0;
        int earlierCount = 0;
        for (TowHitchCore.SystemNotification notification : visibleFeed) {
            TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(12);
            card.setLayout(new BorderLayout(9, 0));
            card.setOpaque(true);
            card.setBorder(BorderFactory.createCompoundBorder(
                    new TowHitchCore.RoundedBorder(theme.isDark()
                            ? new Color(0x32363F) : new Color(0xECEAE4), 12),
                    BorderFactory.createEmptyBorder(10, 14, 10, 14)));
            JLabel dot = new JLabel("\u25CF");
            dot.setFont(new Font("SansSerif", Font.BOLD, 8));
            JPanel leading = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            leading.setOpaque(false);
            JLabel categoryIcon = notificationCategoryIcon(notification.category);
            leading.add(categoryIcon);
            JPanel message = new JPanel();
            message.setOpaque(false);
            message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));
            JLabel label = new JLabel(notificationHtml(notification, 240));
            label.setOpaque(false);
            label.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            label.setFont(new Font("SansSerif", Font.PLAIN, 13));
            JLabel timestamp = new JLabel(relativeNotificationTime(
                    notification.createdAtEpochMillis));
            timestamp.setFont(new Font("SansSerif", Font.PLAIN, 10));
            timestamp.setForeground(theme.secondaryText());
            message.add(label);
            message.add(Box.createVerticalStrut(3));
            message.add(timestamp);
            card.add(leading, BorderLayout.WEST);
            card.add(message, BorderLayout.CENTER);
            card.add(dot, BorderLayout.EAST);
            dot.setHorizontalAlignment(SwingConstants.RIGHT);
            styleNotificationCard(notification, card, dot, label);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
            label.setToolTipText(notification.text);
            MouseAdapter click = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (!markNotificationRead(notification)) return;
                    styleNotificationCard(notification, card, dot, label);
                    notificationButton.setUnreadCount(notificationAlerts
                            ? countUnreadNotifications(loadNotifications()) : 0);
                    if (notification.id.startsWith("crew:")) {
                        anchoredPopover.close();
                        currentPage = "Crew Accounts";
                        buildApplication();
                        return;
                    }
                    if (notificationsUnreadOnly) {
                        anchoredPopover.close();
                        SwingUtilities.invokeLater(
                                () -> showNotificationsPopup(invoker));
                    }
                }
            };
            card.addMouseListener(click);
            dot.addMouseListener(click);
            label.addMouseListener(click);
            categoryIcon.addMouseListener(click);
            leading.addMouseListener(click);
            message.addMouseListener(click);
            timestamp.addMouseListener(click);
            cards.add(card);
            dots.add(dot);
            labels.add(label);
            JPanel target = isNewNotification(notification) ? newItems : earlierItems;
            if (target == newItems) newCount++; else earlierCount++;
            target.add(Box.createVerticalStrut(4));
            target.add(card);
            JPanel divider = new JPanel();
            divider.setOpaque(true);
            divider.setBackground(theme.isDark()
                    ? new Color(0x32363F) : new Color(0xECEAE4));
            divider.setPreferredSize(new Dimension(1, 1));
            divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            target.add(divider);
        }
        if (newCount > 0) {
            items.add(notificationSectionHeader("New"));
            items.add(newItems);
        }
        if (earlierCount > 0) {
            items.add(notificationSectionHeader("Earlier"));
            items.add(earlierItems);
        }
        if (visibleFeed.isEmpty()) {
            items.add(popupMessage(notificationsUnreadOnly
                    ? "No unread notifications." : "You're all caught up."));
        }
        markAll.addActionListener(event -> {
            try {
                TowHitchCore.markSystemNotificationsRead(activeUser.username, feed);
            } catch (IOException e) {
                showLoadError("notification read state", e);
                return;
            }
            for (TowHitchCore.SystemNotification notification : feed) {
                readNotificationIds.add(notificationReadKey(notification));
            }
            for (int i = 0; i < visibleFeed.size(); i++) {
                styleNotificationCard(visibleFeed.get(i), cards.get(i), dots.get(i), labels.get(i));
            }
            notificationButton.setUnreadCount(notificationAlerts
                    ? countUnreadNotifications(loadNotifications()) : 0);
            if (notificationsUnreadOnly) {
                anchoredPopover.close();
                SwingUtilities.invokeLater(
                        () -> showNotificationsPopup(invoker));
            }
        });
        JScrollPane scroll = createInventoryScroll(items);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setPreferredSize(new Dimension(390, Math.min(360,
                Math.max(90, visibleFeed.size() * 90 + 20))));
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                resizeNotificationText(scroll, labels, visibleFeed);
            }
        });
        SwingUtilities.invokeLater(() ->
                resizeNotificationText(scroll, labels, visibleFeed));
        content.add(scroll);
        TowHitchCore.RoundedPanel popover = new TowHitchCore.RoundedPanel(18);
        popover.setBackground(theme.isDark() ? new Color(0x1E2026) : Color.WHITE);
        popover.setLayout(new BorderLayout());
        popover.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 18),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        popover.add(content, BorderLayout.CENTER);
        popup.setContentPane(popover);
        popup.pack();
        notificationPopup = popup;
        anchoredPopover.show(invoker, popup, true);
    }

    private boolean markNotificationRead(TowHitchCore.SystemNotification notification) {
        String readKey = notificationReadKey(notification);
        if (readNotificationIds.contains(readKey)) return true;
        try {
            TowHitchCore.markSystemNotificationRead(activeUser.username, notification.id);
            readNotificationIds.add(readKey);
            return true;
        } catch (IOException e) {
            showLoadError("notification read state", e);
            return false;
        }
    }

    private javax.swing.JToggleButton notificationFilterButton(String text, boolean selected) {
        javax.swing.JToggleButton button = new javax.swing.JToggleButton(text, selected);
        button.setFont(new Font("SansSerif", Font.BOLD, 11));
        button.setForeground(selected ? Color.WHITE : theme.text());
        button.setBackground(selected ? theme.primaryButton() : theme.input());
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(new TowHitchCore.RoundedBorder(
                selected ? theme.primaryButton() : new Color(0xDDD7CC), 14));
        button.setBorder(BorderFactory.createCompoundBorder(button.getBorder(),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private JLabel notificationCategoryIcon(String category) {
        if ("inventory".equals(category)) {
            JLabel warning = new JLabel(new TowHitchCore.WarningIcon(new Color(0xB7791F)));
            warning.setPreferredSize(new Dimension(22, 22));
            return warning;
        }
        String asset = "order".equals(category) ? "customerorders_icon"
                : "request".equals(category) ? "stockreq_icon" : "crewaccounts_icon";
        JLabel icon = new JLabel(TowHitchCore.loadTintedIcon(asset, 20, theme.secondaryText()));
        icon.setPreferredSize(new Dimension(22, 22));
        return icon;
    }

    private JLabel notificationSectionHeader(String text) {
        JLabel header = new JLabel(text);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setForeground(theme.secondaryText());
        header.setBorder(BorderFactory.createEmptyBorder(10, 8, 5, 4));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                header.getPreferredSize().height));
        return header;
    }

    private String notificationHtml(TowHitchCore.SystemNotification notification,
                                    int width) {
        return "<html><div style='width:" + width + "px'>"
                + notificationMessage(notification) + "</div></html>";
    }

    private void resizeNotificationText(
            JScrollPane scroll, List<JLabel> labels,
            List<TowHitchCore.SystemNotification> notifications) {
        int availableWidth = scroll.getViewport().getExtentSize().width;
        if (availableWidth <= 0) {
            availableWidth = scroll.getPreferredSize().width;
        }
        int textWidth = Math.max(150, availableWidth - 120);
        for (int i = 0; i < labels.size() && i < notifications.size(); i++) {
            labels.get(i).setText(notificationHtml(notifications.get(i), textWidth));
        }
    }

    private JPanel popupContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        return content;
    }

    private void stylePopupItem(JMenuItem item) {
        item.setOpaque(false);
        item.setBackground(theme.dashboardPanel());
        item.setForeground(theme.text());
        item.setFont(new Font("SansSerif", Font.PLAIN, 13));
        item.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private class RoundedNotificationPopup extends JPopupMenu {
        private static final long serialVersionUID = 1L;

        private RoundedNotificationPopup() {
            setOpaque(false);
            setBackground(new Color(0, 0, 0, 0));
            setBorder(BorderFactory.createEmptyBorder());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.isDark() ? new Color(0x1E2026) : Color.WHITE);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.setColor(theme.isDark() ? new Color(0x32363F) : new Color(0xECEAE4));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    private class GradientPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        private GradientPanel() {
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(theme.workspaceCanvas());
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    private class RoundedSearchPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int CORNER_RADIUS = 12;

        private RoundedSearchPanel() {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.isDark()
                    ? new Color(0x1C1F26) : new Color(0xFAF8F4));
            g.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3,
                    CORNER_RADIUS, CORNER_RADIUS);
            g.setColor(theme.isDark() ? new Color(0x383C45) : new Color(0xE2DDD3));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3,
                    CORNER_RADIUS, CORNER_RADIUS);
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    private class SearchGlass extends JComponent {
        private static final long serialVersionUID = 1L;

        private SearchGlass() {
            setOpaque(false);
            setPreferredSize(new Dimension(24, 24));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.secondaryText());
            g.setStroke(new java.awt.BasicStroke(1.8f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            int x = (getWidth() - 15) / 2;
            int y = (getHeight() - 15) / 2;
            g.drawOval(x, y, 10, 10);
            g.drawLine(x + 8, y + 8, x + 14, y + 14);
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    private class SearchDivider extends JComponent {
        private static final long serialVersionUID = 1L;

        private SearchDivider() {
            setOpaque(false);
            setPreferredSize(new Dimension(1, 22));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(theme.isDark()
                    ? new Color(244, 239, 230, 45)
                    : new Color(127, 122, 117, 45));
            int x = getWidth() / 2;
            g.drawLine(x, 2, x, getHeight() - 2);
            g.dispose();
        }
    }

    private void buildApplication() {
        applicationRoot = new GradientPanel();
        applicationRoot.setLayout(new BorderLayout());
        applicationRoot.setBorder(BorderFactory.createEmptyBorder());

        sidebarPanel = buildSidebar();
        sidebarPanel.setPreferredSize(new Dimension(sidebarExpanded ? sidebarWidth : 0, 100));
        sidebarPanel.setVisible(sidebarExpanded || sidebarWidth > 0);
        pageHost = new JPanel(new CardLayout());
        pageHost.setOpaque(false);
        for (String page : navigationItems) {
            JPanel pagePanel;
            if ("Dashboard".equals(page)) {
                pagePanel = buildDashboard();
            } else if ("Raw Materials".equals(page)) {
                pagePanel = buildUnfinishedGoodsPage();
            } else if ("Finished Goods".equals(page)) {
                pagePanel = buildFinishedGoodsPage();
            } else if ("Stock Requests".equals(page)) {
                pagePanel = buildStockRequestsPage();
            } else if ("Customer Orders".equals(page)) {
                pagePanel = buildCustomerOrdersPage();
            } else if ("Crew Accounts".equals(page)) {
                pagePanel = buildCrewAccountsPage();
            } else if ("Product Logs".equals(page)
                    || "Stock Order Logs".equals(page)
                    || "Material Consumption".equals(page)
                    || "Customer Order Logs".equals(page)) {
                pagePanel = buildHistoryPage("", page);
            } else if ("Trash".equals(page)) {
                pagePanel = buildTrashPage();
            } else {
                pagePanel = buildPlaceholderPage(page);
            }
            pageHost.add(pagePanel, page);
        }
        applicationRoot.add(sidebarPanel, BorderLayout.WEST);
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.add(buildTopBar(), BorderLayout.NORTH);
        JPanel pageContent = new JPanel(new BorderLayout());
        pageContent.setOpaque(false);
        pageContent.setBorder(compactView
                ? BorderFactory.createEmptyBorder(14, 18, 14, 18)
                : BorderFactory.createEmptyBorder(24, 28, 24, 28));
        pageContent.add(pageHost, BorderLayout.CENTER);
        content.add(pageContent, BorderLayout.CENTER);
        applicationRoot.add(content, BorderLayout.CENTER);
        frame.setContentPane(applicationRoot);
        showPage(currentPage);
        frame.revalidate();
        frame.repaint();
    }

    private JPanel buildTopBar() {
        TowHitchCore.RoundedPanel top = new TowHitchCore.RoundedPanel(0);
        top.setLayout(new GridBagLayout());
        top.setBackground(theme.panel());
        top.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        top.setPreferredSize(new Dimension(100, 56));
        top.setMinimumSize(new Dimension(100, 56));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(0, 6, 0, 6);
        headerMenuButton = new TowHitchCore.FlatIconButton("\u2630", "Navigation", theme);
        headerMenuButton.setIconButtonSize(32);
        headerMenuButton.setFont(new Font("SansSerif", Font.PLAIN, 15));
        headerMenuButton.addActionListener(event -> toggleSidebar());
        constraints.gridx = 0;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        top.add(headerMenuButton, constraints);

        RoundedSearchPanel searchPanel = new RoundedSearchPanel();
        searchPanel.setLayout(new BorderLayout());
        searchPanel.setPreferredSize(new Dimension(360, 32));
        searchPanel.setMinimumSize(new Dimension(220, 32));
        searchPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        TowHitchCore.RoundedTextField search = new TowHitchCore.RoundedTextField(
                "Search", 28, theme);
        TowHitchCore.configureSeamlessSearchField(search);
        search.setText(searchHighlightName);
        search.addActionListener(event -> performGlobalSearch(search.getText().trim(), ""));
        TowHitchCore.installSearchSuggestions(search, buildGlobalSearchSuggestions(), theme,
                suggestion -> performGlobalSearch(suggestion.query, suggestion.route));
        searchPanel.add(buildSearchLeading(), BorderLayout.WEST);
        search.setPreferredSize(new Dimension(220, 32));
        search.setMinimumSize(new Dimension(100, 32));
        search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        searchPanel.add(search, BorderLayout.CENTER);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        top.add(searchPanel, constraints);

        notificationButton = new TowHitchCore.FlatIconButton(
                TowHitchCore.loadTintedIcon(notificationIcon, 18, theme.text()),
                "Notifications", theme);
        notificationButton.setIconButtonSize(24);
        notificationButton.setUnreadCount(notificationAlerts ? getUnreadNotificationCount() : 0);
        notificationButton.addActionListener(event -> showNotificationsPopup(notificationButton));
        constraints.gridx = 2;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        top.add(notificationButton, constraints);

        profileButton = new TowHitchCore.ProfileButton(theme);
        profileButton.addActionListener(event -> showProfileMenu(profileButton));
        constraints.gridx = 3;
        top.add(profileButton, constraints);
        topBar = top;
        return top;
    }

    private JPanel buildSearchLeading() {
        JPanel leading = new JPanel(new GridBagLayout());
        leading.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(0, 0, 0, 10);
        leading.add(new SearchGlass(), constraints);
        constraints.gridx = 1;
        constraints.insets = new Insets(0, 0, 0, 0);
        leading.add(new SearchDivider(), constraints);
        return leading;
    }

    private JPanel buildSidebar() {
        TowHitchCore.RoundedPanel sidebar = new TowHitchCore.RoundedPanel(0);
        sidebar.setPreferredSize(new Dimension(255, 100));
        sidebar.setLayout(new BorderLayout(0, 0));
        sidebar.setBackground(theme.sidebar());
        sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BorderLayout());
        ImageIcon sidebarLogo = theme.isDark() ? sidebarLogoDark : sidebarLogoLight;
        JPanel logoHero = new JPanel(new GridBagLayout());
        logoHero.setOpaque(false);
        logoHero.setBorder(BorderFactory.createEmptyBorder(36, 16, 36, 16));
        logoHero.setPreferredSize(new Dimension(255, 202));
        logoHero.setMinimumSize(new Dimension(255, 202));
        logoHero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 202));
        logoHero.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        logoHero.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                searchHighlightName = "";
                currentPage = "Dashboard";
                historyParentSelected = false;
                historyExpanded = false;
                refreshApplication();
            }
        });
        if (sidebarLogo != null) {
            JLabel logo = new JLabel(TowHitchCore.loadScaledImageAssetFit(
                    theme.isDark() ? "sidebar_logo_dark.png" : "sidebar_logo_light.png",
                    210, 130));
            logo.setHorizontalAlignment(SwingConstants.CENTER);
            logo.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            logo.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent event) {
                    searchHighlightName = "";
                    currentPage = "Dashboard";
                    historyParentSelected = false;
                    historyExpanded = false;
                    refreshApplication();
                }
            });
            logoHero.add(logo);
        }
        top.add(logoHero, BorderLayout.NORTH);
        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (String item : navigationItems) {
            if ("Product Logs".equals(item)) {
                addNavigationButton(navigation, "History / Archive",
                        historyParentSelected, historyIcon, 0, () -> {
                            historyExpanded = !historyExpanded;
                            historyParentSelected = true;
                            buildApplication();
                        });
                if (historyExpanded) {
                    addNavigationButton(navigation, item,
                            !historyParentSelected && item.equals(currentPage), historyIcon,
                            18, () -> navigate(item));
                }
                continue;
            }
            if ("Stock Order Logs".equals(item) || "Material Consumption".equals(item)
                    || "Customer Order Logs".equals(item)) {
                if (historyExpanded) {
                    addNavigationButton(navigation, item,
                            !historyParentSelected && item.equals(currentPage), historyIcon,
                            18, () -> navigate(item));
                }
                continue;
            }
            boolean selected = !historyParentSelected && item.equals(currentPage);
            Color foreground = selected ? Color.WHITE : theme.secondaryText();
            TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(item,
                    selected ? new Color(0x1C1B19) : theme.sidebar(), foreground, 12, theme);
            button.setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 14));
            button.setPreferredSize(new Dimension(231, 42));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            button.setMargin(new Insets(6, 14, 6, 14));
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            String customIcon = customNavigationIcon(item);
            ImageIcon icon = navigationIcon(item);
            if (customIcon != null) {
                button.setIcon(TowHitchCore.loadTintedIcon(customIcon, 20, foreground));
                button.setIconTextGap(10);
            } else if (icon != null) {
                button.setIcon(TowHitchCore.loadTintedIcon(icon, 20, foreground));
                button.setIconTextGap(10);
            }
            button.addActionListener(event -> navigate(item));
            navigation.add(button);
            navigation.add(Box.createVerticalStrut(6));
        }
        navigation.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(navigation, BorderLayout.CENTER);
        sidebar.add(top, BorderLayout.CENTER);

        JPanel logoutArea = new JPanel(new GridBagLayout());
        logoutArea.setOpaque(false);
        TowHitchCore.RoundedButton logout = new TowHitchCore.RoundedButton(
                "Logout", theme.sidebar(), theme.text(), 12, theme);
        logout.setFont(new Font("SansSerif", Font.PLAIN, 14));
        logout.setPreferredSize(new Dimension(184, 42));
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        logout.setMargin(new Insets(6, 14, 6, 14));
        logout.setIcon(TowHitchCore.loadTintedIcon("logout_icon", 18,
                theme.isDark() ? Color.WHITE : new Color(0x3B3936)));
        logout.setIconTextGap(7);
        logout.setHorizontalAlignment(SwingConstants.CENTER);
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);
        logout.addActionListener(event -> logout());
        GridBagConstraints logoutConstraints = new GridBagConstraints();
        logoutConstraints.anchor = GridBagConstraints.CENTER;
        logoutArea.add(logout, logoutConstraints);
        sidebar.add(logoutArea, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavigationButton(JPanel navigation, String text, boolean selected,
                                     ImageIcon icon, int indent, Runnable action) {
        int rowHeight = "History / Archive".equals(text) ? 40 : indent > 0 ? 38 : 42;
        Color foreground = selected ? Color.WHITE : theme.secondaryText();
        TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(
                text, selected ? new Color(0x1C1B19) : theme.sidebar(), foreground, 12, theme);
        button.setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 13));
        button.setPreferredSize(new Dimension(indent > 0 ? 213 : 231, rowHeight));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowHeight));
        button.setMargin(new Insets(6, 14, 6, 14));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        if (icon != null) {
            button.setIcon(TowHitchCore.loadTintedIcon(icon, 18, foreground));
            button.setIconTextGap(8);
        }
        button.addActionListener(event -> action.run());
        if (indent > 0) {
            JPanel indented = new JPanel(new BorderLayout());
            indented.setOpaque(false);
            indented.setPreferredSize(new Dimension(213, rowHeight));
            indented.setMinimumSize(new Dimension(0, rowHeight));
            indented.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowHeight));
            indented.setBorder(BorderFactory.createEmptyBorder(0, indent, 0, 0));
            indented.add(button, BorderLayout.CENTER);
            indented.setAlignmentX(Component.LEFT_ALIGNMENT);
            navigation.add(indented);
        } else {
            navigation.add(button);
        }
        navigation.add(Box.createVerticalStrut(
                indent > 0 || "History / Archive".equals(text) ? 4 : 6));
    }

    private boolean isHistoryPage(String page) {
        return "Product Logs".equals(page) || "Stock Order Logs".equals(page)
                || "Material Consumption".equals(page)
                || "Customer Order Logs".equals(page);
    }

    private void navigate(String page) {
        currentPage = page;
        historyParentSelected = false;
        if (!isHistoryPage(page)) {
            historyExpanded = false;
        }
        buildApplication();
    }

    private void toggleSidebar() {
        sidebarExpanded = !sidebarExpanded;
        if (sidebarPanel == null) {
            return;
        }
        sidebarPanel.setVisible(true);
        if (sidebarAnimation != null) {
            sidebarAnimation.stop();
        }
        int target = sidebarExpanded ? 255 : 0;
        int startWidth = sidebarWidth;
        long animationStart = System.nanoTime();
        int durationMillis = 170;
        topBar.revalidate();
        topBar.repaint();
        sidebarAnimation = new javax.swing.Timer(15, event -> {
            double elapsedMillis = (System.nanoTime() - animationStart) / 1_000_000.0;
            double progress = Math.min(1.0, elapsedMillis / durationMillis);
            double easedProgress = 1.0 - Math.pow(1.0 - progress, 3.0);
            sidebarWidth = (int) Math.round(startWidth
                    + (target - startWidth) * easedProgress);
            sidebarPanel.setPreferredSize(new Dimension(sidebarWidth, 100));
            sidebarPanel.getParent().revalidate();
            sidebarPanel.getParent().repaint();
            if (progress >= 1.0) {
                sidebarWidth = target;
                sidebarPanel.setPreferredSize(new Dimension(sidebarWidth, 100));
                sidebarPanel.setVisible(sidebarWidth > 0);
                topBar.revalidate();
                topBar.repaint();
                sidebarPanel.getParent().revalidate();
                sidebarPanel.getParent().repaint();
                sidebarAnimation.stop();
            }
        });
        sidebarAnimation.start();
    }

    private ImageIcon navigationIcon(String page) {
        if ("Dashboard".equals(page)) {
            return dashboardIcon;
        }
        if ("History / Archive".equals(page)) {
            return historyIcon;
        }
        if ("Stock Requests".equals(page) || "Customer Orders".equals(page)) {
            return productionIcon;
        }
        return inventoryIcon;
    }

    private String customNavigationIcon(String page) {
        if ("Customer Orders".equals(page)) return "customerorders_icon";
        if ("Stock Requests".equals(page)) return "stockreq_icon";
        if ("Trash".equals(page)) return "trash_icon";
        if ("Crew Accounts".equals(page)) return "crewaccounts_icon";
        return null;
    }

    private static final class UserGroupIcon implements javax.swing.Icon {
        private final Color color;

        private UserGroupIcon(Color color) {
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 20;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(color);
            g.setStroke(new java.awt.BasicStroke(1.7f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g.drawOval(x + 7, y + 2, 6, 6);
            g.drawOval(x + 1, y + 6, 5, 5);
            g.drawOval(x + 14, y + 6, 5, 5);
            g.drawArc(x + 4, y + 9, 12, 9, 0, 180);
            g.drawArc(x, y + 11, 8, 7, 0, 150);
            g.drawArc(x + 12, y + 11, 8, 7, 30, 150);
            g.dispose();
        }
    }

    private void showPage(String page) {
        currentPage = page;
        CardLayout layout = (CardLayout) pageHost.getLayout();
        layout.show(pageHost, page);
    }

    private JPanel buildDashboard() {
        JPanel dashboard = new JPanel(new BorderLayout(0, 16));
        dashboard.setOpaque(false);

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Owner Dashboard");
        title.setFont(new Font("SansSerif", Font.BOLD, 26));
        title.setForeground(theme.text());
        heading.add(title);
        heading.add(pageSubtitle(
                "Real-time overview of inventory levels, stock alerts, and active shop transactions."));
        dashboard.add(heading, BorderLayout.NORTH);

        try {
            TowHitchCore.syncCustomerOrderReadiness();
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
        }
        List<TowHitchCore.InventoryItem> inventory = loadInventorySafely();
        int unfinishedTypes = 0;
        int unfinishedLow = 0;
        int finishedUnits = 0;
        int finishedLow = 0;
        for (TowHitchCore.InventoryItem item : inventory) {
            if ("F".equals(item.type)) {
                finishedUnits += item.quantity;
            } else if ("U".equals(item.type) || "R".equals(item.type)) {
                unfinishedTypes++;
                if (item.quantity <= item.minAlert) {
                    unfinishedLow++;
                }
            }
        }

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(summaryCard("Raw Materials",
                unfinishedTypes + " types", unfinishedLow + " low stock"));
        cards.add(summaryCard("Finished Goods",
                finishedUnits + " units", finishedLow + " low stock"));
        cards.add(summaryCard("Pending Stock Requests",
                countPendingStockRequests() + " pending", "Stock workflow"));
        cards.add(summaryCard("Pending Customer Orders",
                countPendingCustomerOrders() + " pending", "Customer workflow"));
        center.add(cards, BorderLayout.NORTH);
        center.add(buildLowStockPanel(inventory), BorderLayout.CENTER);
        dashboard.add(center, BorderLayout.CENTER);
        return dashboard;
    }

    private JPanel summaryCard(String title, String primary, String secondary) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.panel());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        titleLabel.setForeground(theme.secondaryText());
        JLabel primaryLabel = new JLabel(primary);
        primaryLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        primaryLabel.setForeground(theme.text());
        JLabel secondaryLabel = new JLabel(secondary);
        secondaryLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        secondaryLabel.setForeground(theme.danger());

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(primaryLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(secondaryLabel);
        return card;
    }

    private JPanel buildLowStockPanel(List<TowHitchCore.InventoryItem> inventory) {
        TowHitchCore.RoundedPanel panel = new TowHitchCore.RoundedPanel(18);
        panel.setBackground(theme.panel());
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("\u26A0  Low Stocks Alert");
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        heading.setForeground(theme.text());
        JLabel subtitle = new JLabel(
                "Items at or below their configured minimum alert level");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(theme.secondaryText());
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        panel.add(header, BorderLayout.NORTH);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        int rowCount = 0;
        for (TowHitchCore.InventoryItem item : inventory) {
            if (!"F".equals(item.type) && item.quantity <= item.minAlert) {
                rows.add(buildAlertRow(item));
                rows.add(Box.createVerticalStrut(8));
                rowCount++;
            }
        }
        if (rowCount == 0) {
            JLabel clear = new JLabel("No low-stock items.");
            clear.setForeground(theme.success());
            clear.setBorder(BorderFactory.createEmptyBorder(14, 4, 14, 4));
            rows.add(clear);
        }

        JScrollPane scroll = new JScrollPane(rows);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        TowHitchCore.configureSmoothScroll(scroll);
        scroll.getVerticalScrollBar().setUI(new TowHitchCore.MinimalScrollBarUI(theme));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAlertRow(TowHitchCore.InventoryItem item) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        Color divider = theme.isDark() ? new Color(0x333740) : new Color(0xE5E2DC);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, divider),
                BorderFactory.createEmptyBorder(12, 4, 12, 4)));
        JLabel name = new JLabel(item.itemName);
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        name.setForeground(theme.text());
        JLabel quantity = new JLabel(item.quantity + " stocks");
        quantity.setFont(new Font("SansSerif", Font.BOLD, 14));
        quantity.setForeground(theme.danger());
        row.add(name, BorderLayout.WEST);
        row.add(quantity, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private JPanel buildUnfinishedGoodsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Raw Materials");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.add(title);
        titleBlock.add(pageSubtitle(
                "Central raw material inventory with direct stock adjustments, threshold controls, and item management."));
        header.add(titleBlock, BorderLayout.WEST);
        TowHitchCore.RoundedButton add = new TowHitchCore.RoundedButton(
                "+ Add Material", theme.primaryButton(), Color.WHITE, 12, theme);
        add.setPreferredSize(new Dimension(170, 42));
        add.addActionListener(event -> openMaterialDialog(null));
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerActions.setOpaque(false);
        headerActions.add(add);
        header.add(headerActions, BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);

        TowHitchCore.RoundedPanel outer = inventoryOuterCard();
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        int materialCount = 0;
        for (TowHitchCore.InventoryItem item : loadInventorySafely()) {
            if ("U".equals(item.type) || "R".equals(item.type)) {
                rows.add(buildMaterialRow(item));
                rows.add(Box.createVerticalStrut(8));
                materialCount++;
            }
        }
        if (materialCount == 0) {
            JLabel empty = new JLabel("No raw materials have been added.");
            empty.setForeground(theme.secondaryText());
            empty.setBorder(BorderFactory.createEmptyBorder(14, 4, 14, 4));
            rows.add(empty);
        }
        JPanel table = new JPanel(new BorderLayout(0, 8));
        table.setOpaque(false);
        table.add(inventoryTableHeader(
                new String[] {"Status", "Material Name", "On Hand", "Min Alert", ""},
                UNFINISHED_COLUMNS), BorderLayout.NORTH);
        table.add(createInventoryScroll(rows), BorderLayout.CENTER);
        outer.add(table, BorderLayout.CENTER);
        page.add(outer, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildMaterialRow(TowHitchCore.InventoryItem item) {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setName(item.itemName);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JLabel name = new JLabel(item.itemName);
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        name.setForeground(theme.text());
        boolean low = item.quantity <= item.minAlert;
        addAlignedTableCell(row, new TowHitchCore.StatusPillBadge(
                low ? "LOW STOCK" : "IN STOCK", theme), 0, UNFINISHED_COLUMNS,
                SwingConstants.CENTER);
        addAlignedTableCell(row, name, 1, UNFINISHED_COLUMNS, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(Integer.toString(item.quantity)), 2,
                UNFINISHED_COLUMNS, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(Integer.toString(item.minAlert)), 3,
                UNFINISHED_COLUMNS, SwingConstants.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        controls.setOpaque(false);
        TowHitchCore.MoreOptionsButton actions = new TowHitchCore.MoreOptionsButton(theme);
        actions.addActionListener(event -> showInventoryActions(actions, item));
        controls.add(actions);
        addAlignedTableCell(row, controls, 4, UNFINISHED_COLUMNS, SwingConstants.CENTER);
        return row;
    }

    private JPanel inventoryTableHeader(String[] labels, int[] widths) {
        JPanel header = new TowHitchCore.RoundedPanel(12);
        header.setLayout(new GridBagLayout());
        header.setOpaque(true);
        header.setBackground(theme.isDark() ? new Color(0x1E2026) : Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        for (int i = 0; i < labels.length; i++) {
            JLabel label = tableCell(labels[i]);
            label.setFont(new Font("SansSerif", Font.BOLD, 11));
            label.setForeground(theme.secondaryText());
            addAlignedTableCell(header, label, i, widths,
                    i == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
        }
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return header;
    }

    private void alignHeaderToTableViewport(JPanel header, JScrollPane scroll) {
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        int scrollbarWidth = scroll.getVerticalScrollBar().getPreferredSize().width;
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10 + scrollbarWidth)));
    }

    private JPanel buildFinishedGoodsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Finished Goods");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.add(title);
        titleBlock.add(pageSubtitle(
                "Completed product catalog with live stock counts, Bill of Materials recipes, and threshold settings."));
        header.add(titleBlock, BorderLayout.WEST);
        TowHitchCore.RoundedButton add = new TowHitchCore.RoundedButton(
                "+ Add Product", theme.primaryButton(), Color.WHITE, 12, theme);
        add.setPreferredSize(new Dimension(170, 42));
        add.addActionListener(event -> openProductDialog(null));
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerActions.setOpaque(false);
        headerActions.add(add);
        header.add(headerActions, BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);

        TowHitchCore.RoundedPanel outer = inventoryOuterCard();
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        try {
            TowHitchCore.syncCustomerOrderReadiness();
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
        }
        List<TowHitchCore.InventoryItem> inventory = loadInventorySafely();
        Map<String, List<TowHitchCore.BOMItem>> bom;
        try {
            bom = TowHitchCore.loadBOM();
        } catch (IOException e) {
            showLoadError("bom_data.txt", e);
            bom = new LinkedHashMap<>();
        }
        for (TowHitchCore.InventoryItem item : inventory) {
            if ("F".equals(item.type)) {
                rows.add(buildFinishedRow(item, inventory,
                        bom.getOrDefault(item.itemName, new ArrayList<TowHitchCore.BOMItem>())));
                rows.add(Box.createVerticalStrut(8));
            }
        }
        if (rows.getComponentCount() == 0) {
            JLabel empty = new JLabel("No finished goods have been added.");
            empty.setForeground(theme.secondaryText());
            empty.setBorder(BorderFactory.createEmptyBorder(14, 4, 14, 4));
            rows.add(empty);
        }
        JScrollPane finishedScroll = createInventoryScroll(rows);
        finishedScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        JPanel finishedTable = new JPanel(new BorderLayout(0, 8));
        finishedTable.setOpaque(false);
        JPanel finishedHeader = inventoryTableHeader(
                new String[] {"Status", "Product Name", "On Hand", ""},
                FINISHED_COLUMNS);
        alignHeaderToTableViewport(finishedHeader, finishedScroll);
        finishedTable.add(finishedHeader, BorderLayout.NORTH);
        finishedTable.add(finishedScroll, BorderLayout.CENTER);
        outer.add(finishedTable, BorderLayout.CENTER);
        page.add(outer, BorderLayout.CENTER);
        return page;
    }

    private TowHitchCore.RoundedPanel inventoryOuterCard() {
        TowHitchCore.RoundedPanel outer = new TowHitchCore.RoundedPanel(20);
        outer.setBackground(theme.isDark() ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        outer.setLayout(new BorderLayout());
        outer.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x2E323B) : new Color(0xE6E2D8), 20),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        return outer;
    }

    private JPanel buildFinishedRow(TowHitchCore.InventoryItem item,
                                    List<TowHitchCore.InventoryItem> inventory,
                                    List<TowHitchCore.BOMItem> recipe) {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setName(item.itemName);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new BorderLayout(10, 6));
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        boolean low = "LOW STOCK".equals(productStockStatus(item, inventory, recipe));
        JPanel cells = new JPanel(new GridBagLayout());
        cells.setOpaque(false);
        cells.add(new TowHitchCore.StatusPillBadge(
                low ? "LOW STOCK" : "IN STOCK", theme),
                tableConstraints(0, FINISHED_COLUMNS, SwingConstants.CENTER));
        JPanel nameDetails = new JPanel();
        nameDetails.setOpaque(false);
        nameDetails.setLayout(new BoxLayout(nameDetails, BoxLayout.Y_AXIS));
        nameDetails.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel productHeading = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        productHeading.setOpaque(false);
        productHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel name = new JLabel(item.itemName);
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        name.setForeground(theme.text());
        TowHitchCore.ChevronButton bomToggle = new TowHitchCore.ChevronButton(theme);
        bomToggle.addActionListener(event -> {
            bomToggle.setExpanded(!bomToggle.isExpanded());
            toggleBOMPreview(row, item, bomToggle);
        });
        productHeading.add(name);
        productHeading.add(bomToggle);
        nameDetails.add(productHeading);
        String readyNote = readyOrderOnHandNote(item.itemName);
        String reminder = customerOrderReminder(item.itemName);
        if (!readyNote.isEmpty()) {
            JLabel readyLabel = new JLabel(readyNote);
            readyLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
            readyLabel.setForeground(theme.isDark()
                    ? new Color(0xB6D1BB) : new Color(0x52785A));
            readyLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            nameDetails.add(readyLabel);
        }
        if (!reminder.isEmpty()) {
            JLabel reminderLabel = new JLabel(reminder);
            reminderLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
            reminderLabel.setForeground(theme.isDark()
                    ? new Color(0xD18A82) : new Color(0xA63A3A));
            reminderLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            nameDetails.add(reminderLabel);
        }
        cells.add(nameDetails, tableConstraints(1, FINISHED_COLUMNS, SwingConstants.LEFT));
        cells.add(tableCell(Integer.toString(item.quantity)),
                tableConstraints(2, FINISHED_COLUMNS, SwingConstants.CENTER));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.setOpaque(false);
        TowHitchCore.MoreOptionsButton actions = new TowHitchCore.MoreOptionsButton(theme);
        actions.addActionListener(event -> showInventoryActions(actions, item));
        controls.add(actions);
        cells.add(controls, tableConstraints(3, FINISHED_COLUMNS, SwingConstants.CENTER));
        row.add(cells, BorderLayout.CENTER);
        return row;
    }

    private String productStockStatus(TowHitchCore.InventoryItem product,
                                      List<TowHitchCore.InventoryItem> inventory,
                                      List<TowHitchCore.BOMItem> recipe) {
        for (TowHitchCore.BOMItem component : recipe) {
            int matches = 0;
            int available = 0;
            for (TowHitchCore.InventoryItem material : inventory) {
                if (!"F".equals(material.type)
                        && material.itemName.equalsIgnoreCase(component.materialName)) {
                    matches++;
                    available = material.quantity;
                }
            }
            TowHitchCore.InventoryItem matched = null;
            for (TowHitchCore.InventoryItem material : inventory) {
                if (!"F".equals(material.type)
                        && material.itemName.equalsIgnoreCase(component.materialName)) {
                    matched = material;
                    break;
                }
            }
            if (matches != 1 || matched == null || available < component.quantityRequired
                    || available <= matched.minAlert) return "LOW STOCK";
        }
        return "IN STOCK";
    }

    private String customerOrderReminder(String productName) {
        try {
            int count = 0;
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                if (("PENDING".equals(order.status) || "READY".equals(order.status))
                        && orderContainsProduct(order, productName)) {
                    count++;
                }
            }
            return count == 0 ? "" : "\u2022 " + count + "x customer order";
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
            return "";
        }
    }

    private String readyOrderOnHandNote(String productName) {
        try {
            int readyQuantity = 0;
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                if ("READY".equals(order.status)) {
                    for (TowHitchCore.OrderItem item : order.orderItems) {
                        if (item.productName.equalsIgnoreCase(productName)) {
                            readyQuantity += item.quantity;
                        }
                    }
                }
            }

            return readyQuantity == 0 ? ""
                    : "\u2022 " + readyQuantity + "x " + productName + " on hand";
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
            return "";
        }
    }

    private boolean orderContainsProduct(TowHitchCore.CustomerOrder order, String productName) {
        for (TowHitchCore.OrderItem item : order.orderItems) {
            if (item.productName.equalsIgnoreCase(productName)) return true;
        }
        return false;
    }

    private GridBagConstraints tableConstraints(int column, int[] widths, int alignment) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = 0;
        constraints.weightx = widths[column] < 0 ? 1.0 : 0.0;
        constraints.fill = widths[column] < 0
                ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
        constraints.anchor = alignment == SwingConstants.LEFT
                ? GridBagConstraints.WEST : GridBagConstraints.CENTER;
        constraints.insets = new Insets(0, 4, 0, 4);
        return constraints;
    }

    private JScrollPane createInventoryScroll(JPanel rows) {
        JScrollPane scroll = new JScrollPane(rows);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        TowHitchCore.configureSmoothScroll(scroll);
        scroll.getVerticalScrollBar().setUI(new TowHitchCore.MinimalScrollBarUI(theme));
        scroll.getHorizontalScrollBar().setUI(new TowHitchCore.MinimalScrollBarUI(theme));
        return scroll;
    }

    private TowHitchCore.RoundedButton compactButton(String text) {
        Color fill = theme.input();
        Color foreground = theme.text();
        if ("Approve".equals(text) || "Accept".equals(text)
                || "Confirm & Release".equals(text)) {
            fill = new Color(0x2E6F40);
            foreground = new Color(0xF8FAFC);
        } else if ("Reject".equals(text) || "Cancel".equals(text)
                || "Cancel Order".equals(text)
                || "Delete".equals(text) || "Remove".equals(text)) {
            fill = new Color(0xA63A3A);
            foreground = new Color(0xFAF8F5);
        }
        TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(
                text, fill, foreground, 12, theme);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setMargin(new Insets(4, 8, 4, 8));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private JPanel buildStockRequestsPage() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        JLabel title = new JLabel("Stock Requests");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.add(title);
        titleBlock.add(pageSubtitle(
                "Review Staff stock requests or add Raw Material stock directly."));
        JPanel pageHeader = new JPanel(new BorderLayout(10, 0));
        pageHeader.setOpaque(false);
        pageHeader.add(titleBlock, BorderLayout.CENTER);
        JPanel pageHeaderActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pageHeaderActions.setOpaque(false);
        TowHitchCore.RoundedButton createRequest = ownerActionButton(
                "+ Add New Stocks", theme.primaryButton(), Color.WHITE);
        createRequest.addActionListener(event -> openAddNewStocksDialog());
        pageHeaderActions.add(createRequest);
        pageHeader.add(pageHeaderActions, BorderLayout.EAST);
        panel.add(pageHeader, BorderLayout.NORTH);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        List<TowHitchCore.StockRequest> requests;
        try {
            requests = TowHitchCore.loadStockRequests();
        } catch (IOException e) {
            requests = new ArrayList<>();
            showLoadError("stock_requests.txt", e);
        }
        requests.removeIf(request -> !"PENDING".equals(request.status));
        requests.sort(Comparator.comparing((TowHitchCore.StockRequest request) ->
                request.timestamp).reversed());
        int[] requestWidths = stockRequestSelectionMode
                ? new int[] {34, 120, -1, 80, 140, 130, 220}
                : REQUEST_COLUMNS;
        for (TowHitchCore.StockRequest request : requests) {
            rows.add(buildStockRequestRow(request, requestWidths));
            rows.add(Box.createVerticalStrut(8));
        }
        if (requests.isEmpty()) {
            JLabel empty = new JLabel("No stock requests.");
            empty.setForeground(theme.secondaryText());
            rows.add(empty);
        }
        JPanel table = new JPanel(new BorderLayout(0, 6));
        table.setOpaque(false);
        String[] requestHeaders = stockRequestSelectionMode
                ? new String[] {"", "Status", "Material", "Qty", "Requested By", "Date", ""}
                : new String[] {"Status", "Material", "Qty", "Requested By", "Date", ""};
        JPanel header = transactionHeader(requestHeaders, requestWidths);
        JScrollPane scroll = createInventoryScroll(rows);
        alignHeaderToTableViewport(header, scroll);
        table.add(header, BorderLayout.NORTH);
        table.add(scroll, BorderLayout.CENTER);
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.setOpaque(false);
        JPanel cardHeader = new JPanel(new BorderLayout(8, 0));
        cardHeader.setOpaque(false);
        JButton moreActions = new JButton() {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isRollover()
                        ? (theme.isDark() ? new Color(0x4A4540) : new Color(0xEEE9E0))
                        : (theme.isDark() ? new Color(0x34312F) : Color.WHITE));
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.setColor(theme.text());
                for (int x : new int[] {10, 16, 22}) g.fillOval(x - 1, 15, 3, 3);
                g.dispose();
            }
        };
        moreActions.setOpaque(false);
        moreActions.setContentAreaFilled(false);
        moreActions.setBorderPainted(false);
        moreActions.setFocusPainted(false);
        moreActions.setPreferredSize(new Dimension(32, 32));
        moreActions.setMinimumSize(new Dimension(32, 32));
        moreActions.setMaximumSize(new Dimension(32, 32));
        moreActions.setBorder(BorderFactory.createEmptyBorder());
        moreActions.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        moreActions.addActionListener(event -> showStockRequestActions(moreActions));
        cardHeader.add(moreActions, BorderLayout.EAST);
        if (stockRequestSelectionMode) {
            JPanel bulkActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            bulkActions.setOpaque(false);
            JLabel selectedCount = new JLabel(selectedStockRequestIds.size() + " selected");
            selectedCount.setFont(TowHitchCore.FONT_BODY);
            selectedCount.setForeground(theme.secondaryText());
            TowHitchCore.RoundedButton approveSelected = compactButton("Approve Selected");
            TowHitchCore.RoundedButton rejectSelected = compactButton("Reject Selected");
            TowHitchCore.RoundedButton cancelSelection = compactButton("Cancel");
            approveSelected.addActionListener(event -> approveSelectedStockRequests());
            rejectSelected.addActionListener(event -> rejectSelectedStockRequests());
            cancelSelection.addActionListener(event -> clearStockRequestSelection());
            bulkActions.add(selectedCount);
            bulkActions.add(approveSelected);
            bulkActions.add(rejectSelected);
            bulkActions.add(cancelSelection);
            JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            headerActions.setOpaque(false);
            headerActions.add(bulkActions);
            headerActions.add(moreActions);
            cardHeader.add(headerActions, BorderLayout.EAST);
        }
        list.add(cardHeader, BorderLayout.NORTH);
        list.add(table, BorderLayout.CENTER);
        list.add(archiveFooter(
                "Staff decisions and Admin direct restocks appear in History / Archive \u2192 Stock Order Logs."),
                BorderLayout.SOUTH);
        panel.add(sectionContainer(list), BorderLayout.CENTER);
        return panel;
    }

    private JLabel archiveFooter(String text) {
        JLabel footer = new JLabel(text);
        footer.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.setForeground(theme.secondaryText());
        footer.setBorder(BorderFactory.createEmptyBorder(7, 4, 0, 4));
        return footer;
    }

    private void openAddNewStocksDialog() {
        JDialog dialog = createThemedDialog("Add New Stocks", 440, 280);
        JPanel content = (JPanel) dialog.getContentPane();
        TowHitchCore.SearchableItemDropdown material =
                new TowHitchCore.SearchableItemDropdown(inventoryNames(false), "", theme);
        TowHitchCore.RoundedBorder.QuantityStepper quantity =
                new TowHitchCore.RoundedBorder.QuantityStepper(1, 1, 1000000, theme);
        quantity.setPreferredWidth(140);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addMaterialFormRow(form, "Material Name", material, 0);
        addMaterialFormRow(form, "Quantity to Add", quantity, 1);
        content.add(form);
        content.add(Box.createVerticalGlue());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = ownerActionButton(
                "Cancel", theme.input(), theme.text());
        TowHitchCore.RoundedButton submit = ownerActionButton(
                "Add New Stocks", theme.primaryButton(), Color.WHITE);
        cancel.addActionListener(event -> dialog.dispose());
        submit.addActionListener(event -> {
            String name = material.getText().trim();
            if (name.isEmpty()) {
                showDialogError(dialog, "Material name cannot be empty.");
                return;
            }
            try {
                int amount = quantity.getValue();
                if (amount < 1) {
                    showDialogError(dialog, "Quantity must be at least one.");
                    return;
                }
                TowHitchCore.addRawMaterialStock(name, amount, activeUser.fullName);
                dialog.dispose();
                refreshApplication();
            } catch (IOException | IllegalArgumentException e) {
                showDialogError(dialog, "Unable to add stock: " + e.getMessage());
            }
        });
        actions.add(cancel);
        actions.add(submit);
        content.add(actions);
        dialog.setVisible(true);
    }

    private void showStockRequestActions(Component anchor) {
        javax.swing.JWindow popup = new javax.swing.JWindow(frame);
        popup.setBackground(new Color(0, 0, 0, 0));
        TowHitchCore.RoundedPanel menu = new TowHitchCore.RoundedPanel(14);
        menu.setBackground(theme.panel());
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(
                        theme.isDark() ? new Color(0x383C45) : new Color(0xDCD8CE),
                        14, false),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        TowHitchCore.RoundedCheckBox selectItems = new TowHitchCore.RoundedCheckBox(
                "Select Items", stockRequestSelectionMode, theme);
        selectItems.addActionListener(event -> {
            anchoredPopover.close();
            stockRequestSelectionMode = selectItems.isSelected();
            if (!stockRequestSelectionMode) selectedStockRequestIds.clear();
            refreshApplication();
        });
        selectItems.setFont(TowHitchCore.FONT_BODY);
        TowHitchCore.RoundedCheckBox selectAll = new TowHitchCore.RoundedCheckBox(
                "Select All Pending", allPendingStockRequestsSelected(), theme);
        selectAll.setFont(TowHitchCore.FONT_BODY);
        selectAll.addActionListener(event -> {
            anchoredPopover.close();
            stockRequestSelectionMode = true;
            if (selectAll.isSelected()) {
                selectAllPendingStockRequests();
            } else {
                selectedStockRequestIds.clear();
                refreshApplication();
            }
        });
        menu.add(selectItems);
        menu.add(Box.createVerticalStrut(4));
        menu.add(selectAll);
        popup.setContentPane(menu);
        popup.pack();
        anchoredPopover.show(anchor, popup, true);
    }

    private void selectAllPendingStockRequests() {
        selectedStockRequestIds.clear();
        try {
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                if ("PENDING".equals(request.status)) {
                    selectedStockRequestIds.add(request.requestId);
                }
            }
        } catch (IOException e) {
            showLoadError("stock_requests.txt", e);
        }
        refreshApplication();
    }

    private void clearStockRequestSelection() {
        selectedStockRequestIds.clear();
        stockRequestSelectionMode = false;
        refreshApplication();
    }

    private JPanel buildStockRequestRow(TowHitchCore.StockRequest request, int[] widths) {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        boolean selectionMode = widths.length == REQUEST_COLUMNS.length + 1;
        if (selectionMode) {
            if ("PENDING".equals(request.status)) {
                TowHitchCore.RoundedCheckBox selected = new TowHitchCore.RoundedCheckBox(
                        "", selectedStockRequestIds.contains(request.requestId), theme);
                selected.setPreferredSize(new Dimension(22, 24));
                selected.setMinimumSize(new Dimension(22, 24));
                selected.setMaximumSize(new Dimension(22, 24));
                selected.addActionListener(event -> {
                    if (selected.isSelected()) {
                        selectedStockRequestIds.add(request.requestId);
                    } else {
                        selectedStockRequestIds.remove(request.requestId);
                    }
                    refreshApplication();
                });
                addAlignedTableCell(row, selected, 0, widths, SwingConstants.CENTER);
            } else {
                addAlignedTableCell(row, new JLabel(), 0, widths, SwingConstants.CENTER);
            }
        }
        int columnOffset = selectionMode ? 1 : 0;
        addAlignedTableCell(row, statusPill(request.status), columnOffset, widths,
                SwingConstants.CENTER);
        addAlignedTableCell(row, tableNameCell(request.materialName), columnOffset + 1, widths,
                SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(Integer.toString(request.quantity)), columnOffset + 2, widths,
                SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(request.requestedBy), columnOffset + 3, widths,
                SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(formatTransactionDate(request.timestamp)),
                columnOffset + 4, widths, SwingConstants.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        controls.setOpaque(false);
        if ("PENDING".equals(request.status)) {
            TowHitchCore.RoundedButton approve = compactButton("Approve");
            TowHitchCore.RoundedButton reject = compactButton("Reject");
            approve.addActionListener(event -> approveStockRequest(request));
            reject.addActionListener(event -> rejectStockRequest(request));
            controls.add(approve);
            controls.add(reject);
        }
        addAlignedTableCell(row, controls, columnOffset + 5, widths, SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return row;
    }

    private JPanel transactionHeader(String[] labels, int[] widths) {
        JPanel header = new TowHitchCore.RoundedPanel(12);
        header.setLayout(new GridBagLayout());
        header.setOpaque(true);
        header.setBackground(theme.isDark() ? new Color(0x1E2026) : Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        for (int i = 0; i < labels.length; i++) {
            JLabel label = tableCell(labels[i]);
            label.setFont(new Font("SansSerif", Font.BOLD, 11));
            label.setForeground(theme.secondaryText());
            Component cell = label;
            addAlignedTableCell(header, cell, i, widths, transactionAlignment(i, widths));
        }
        return header;
    }

    private boolean allPendingStockRequestsSelected() {
        try {
            List<TowHitchCore.StockRequest> requests = TowHitchCore.loadStockRequests();
            boolean hasPending = false;
            for (TowHitchCore.StockRequest request : requests) {
                if ("PENDING".equals(request.status)) {
                    hasPending = true;
                    if (!selectedStockRequestIds.contains(request.requestId)) return false;
                }
            }
            return hasPending;
        } catch (IOException e) {
            showLoadError("stock_requests.txt", e);
            return false;
        }
    }

    private int transactionAlignment(int column, int[] widths) {
        if (widths == ACTIVITY_LOG_COLUMNS) {
            return column == 1 || column == 3
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == REQUEST_COLUMNS && (column == 3 || column == 4)) {
            return SwingConstants.CENTER;
        }
        if (widths == ORDER_COLUMNS) {
            return column == 0 || column == 1 || column == 3
                    || column == 8
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == CREW_COLUMNS) {
            return column == 0 || column == 2 || column == 4 || column == 5
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == TRASH_COLUMNS) {
            return column == 2 || column == 5 || column == 6
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == STOCK_LOG_COLUMNS) {
            return column == 0 || column == 2 || column == 4
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == CUSTOMER_LOG_COLUMNS) {
            return column == 0 || column == 1 || column == 3
                    || column == 5 || column == 6
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths.length == REQUEST_COLUMNS.length + 1) {
            return column == 2 || column == 4 ? SwingConstants.LEFT
                    : SwingConstants.CENTER;
        }
        return column == 0 || column == 2 || column == 5
                ? SwingConstants.CENTER : SwingConstants.LEFT;
    }

    private void addAlignedTableCell(JPanel panel, Component component, int column,
                                     int[] widths, int alignment) {
        double[] weights = new double[widths.length];
        for (int i = 0; i < widths.length; i++) {
            weights[i] = widths[i] < 0 ? 1.0 : 0.0;
        }
        if (widths == ORDER_COLUMNS) {
            weights = ORDER_COLUMN_WEIGHTS;
        }
        TowHitchCore.addAlignedTableCell(panel, component, column, widths, weights, alignment);
    }

    private JLabel tableCell(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        label.setForeground(theme.text());
        return label;
    }

    private JLabel tableNameCell(String text) {
        JLabel label = tableCell(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    private String formatTransactionDate(String timestamp) {
        return TowHitchCore.formatSmartDate(timestamp);
    }

    private void approveStockRequest(TowHitchCore.StockRequest request) {
        JDialog dialog = createThemedDialog("Approve Stock Request", 420, 230);
        JLabel detail = new JLabel("<html>Approve up to <b>" + request.quantity
                + " " + request.materialName + "</b> requested by "
                + request.requestedBy + ".</html>");
        detail.setForeground(theme.text());
        detail.setHorizontalAlignment(SwingConstants.CENTER);
        detail.setAlignmentX(Component.CENTER_ALIGNMENT);
        TowHitchCore.RoundedBorder.QuantityStepper approvalQuantity =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        request.quantity, 1, request.quantity, theme);
        approvalQuantity.setPreferredWidth(140);
        JPanel quantityRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        quantityRow.setOpaque(false);
        JLabel quantityLabel = new JLabel("Quantity");
        quantityLabel.setFont(TowHitchCore.FONT_BODY);
        quantityLabel.setForeground(theme.text());
        quantityRow.add(quantityLabel);
        quantityRow.add(approvalQuantity);
        JPanel content = (JPanel) dialog.getContentPane();
        content.add(detail);
        content.add(Box.createVerticalStrut(12));
        quantityRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(quantityRow);
        content.add(Box.createVerticalGlue());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = new TowHitchCore.RoundedButton(
                "Cancel", theme.input(), theme.text(), 12, theme);
        TowHitchCore.RoundedButton approve = new TowHitchCore.RoundedButton(
                "Approve", new Color(0x2E6F40), Color.WHITE, 12, theme);
        cancel.addActionListener(event -> dialog.dispose());
        approve.addActionListener(event -> {
            int amount;
            try {
                amount = approvalQuantity.getValue();
            } catch (IllegalArgumentException e) {
                showDialogError(dialog, e.getMessage());
                return;
            }
            dialog.dispose();
            approveStockRequests(java.util.Collections.singletonMap(
                    request.requestId, amount));
        });
        actions.add(cancel);
        actions.add(approve);
        content.add(actions);
        dialog.setVisible(true);
    }

    private void approveSelectedStockRequests() {
        Map<String, Integer> approvals = new LinkedHashMap<>();
        try {
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                if (selectedStockRequestIds.contains(request.requestId)
                        && "PENDING".equals(request.status)) {
                    approvals.put(request.requestId, request.quantity);
                }
            }
        } catch (IOException e) {
            showLoadError("stock_requests.txt", e);
            return;
        }
        if (approvals.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Select at least one pending request.",
                    "Approve Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (TowHitchCore.showModernConfirmDialog(frame,
                "Approve Selected Stock Requests",
                "Approve the full quantity for " + approvals.size() + " selected request(s)?",
                "Approve", false)) {
            approveStockRequests(approvals);
        }
    }

    private void approveStockRequests(Map<String, Integer> approvals) {
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            List<TowHitchCore.StockRequest> requests = TowHitchCore.loadStockRequests();
            List<String> history = new ArrayList<>();
            for (Map.Entry<String, Integer> approval : approvals.entrySet()) {
                TowHitchCore.StockRequest request = null;
                for (TowHitchCore.StockRequest current : requests) {
                    if (current.requestId.equals(approval.getKey())
                            && "PENDING".equals(current.status)) {
                        request = current;
                        break;
                    }
                }
                if (request == null) {
                    throw new IOException("A selected stock request is no longer pending.");
                }
                boolean found = false;
                List<TowHitchCore.InventoryItem> updatedInventory = new ArrayList<>();
                for (TowHitchCore.InventoryItem item : inventory) {
                    if (("U".equals(item.type) || "R".equals(item.type))
                            && item.itemName.equalsIgnoreCase(request.materialName)) {
                        long total = (long) item.quantity + approval.getValue();
                        if (total > Integer.MAX_VALUE) {
                            throw new IOException("Approved quantity exceeds inventory limits for "
                                    + request.materialName + ".");
                        }
                        updatedInventory.add(new TowHitchCore.InventoryItem(
                                "R", item.itemName, (int) total, item.minAlert));
                        found = true;
                    } else {
                        updatedInventory.add(item);
                    }
                }
                if (!found) {
                    throw new IOException("The requested material does not exist in inventory: "
                            + request.materialName + ".");
                }
                inventory = updatedInventory;
                requests = TowHitchCore.withStockRequestApproval(
                        requests, request.requestId, approval.getValue(),
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                history.add("Approved stock request: " + approval.getValue()
                        + " " + request.materialName + " requested by " + request.requestedBy
                        + " - Approved by Owner " + activeUser.fullName);
            }
            TowHitchCore.saveInventory(inventory);
            TowHitchCore.saveStockRequests(requests);
            for (String message : history) TowHitchCore.appendHistory(message);
            clearStockRequestSelection();
            refreshApplication();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(),
                    "Stock Request Error", JOptionPane.ERROR_MESSAGE);
        } catch (IOException e) {
            showLoadError("the stock request transaction", e);
        }
    }

    private void rejectSelectedStockRequests() {
        List<String> ids = new ArrayList<>(selectedStockRequestIds);
        if (ids.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Select at least one pending request.",
                    "Reject Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (!TowHitchCore.showModernConfirmDialog(frame,
                "Reject Selected Stock Requests",
                "Reject " + ids.size() + " selected request(s)?", "Reject", true)) return;
        try {
            List<TowHitchCore.StockRequest> requests = TowHitchCore.loadStockRequests();
            List<String> history = new ArrayList<>();
            for (TowHitchCore.StockRequest request : requests) {
                if (ids.contains(request.requestId) && "PENDING".equals(request.status)) {
                    request.setStatus("REJECTED");
                    history.add("Rejected stock request: " + request.quantity
                            + " " + request.materialName + " requested by " + request.requestedBy
                            + " - Rejected by Owner " + activeUser.fullName);
                }
            }
            TowHitchCore.saveStockRequests(requests);
            for (String message : history) TowHitchCore.appendHistory(message);
            clearStockRequestSelection();
            refreshApplication();
        } catch (IOException e) {
            showLoadError("the stock request transaction", e);
        }
    }

    private void rejectStockRequest(TowHitchCore.StockRequest request) {
        if (!TowHitchCore.showModernConfirmDialog(frame,
                "Reject Stock Request", "Reject this restock request for "
                        + request.quantity + " " + request.materialName + "?",
                "Reject", true)) {
            return;
        }
        try {
            List<TowHitchCore.StockRequest> requests = TowHitchCore.loadStockRequests();
            for (TowHitchCore.StockRequest current : requests) {
                if (current.requestId.equals(request.requestId)) {
                    current.setStatus("REJECTED");
                }
            }
            TowHitchCore.saveStockRequests(requests);
            TowHitchCore.appendHistory("Rejected stock request: " + request.quantity
                    + " " + request.materialName + " requested by " + request.requestedBy
                    + " - Rejected by Owner " + activeUser.fullName);
            refreshApplication();
        } catch (IOException e) {
            showLoadError("the stock request transaction", e);
        }
    }

    private JPanel buildCustomerOrdersPage() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        JLabel title = new JLabel("Customer Orders");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.add(title);
        titleBlock.add(pageSubtitle(
                "Client order queue for reviewing pending orders and confirming product releases."));
        JPanel pageHeader = new JPanel(new BorderLayout(10, 0));
        pageHeader.setOpaque(false);
        pageHeader.add(titleBlock, BorderLayout.CENTER);
        TowHitchCore.RoundedButton createOrder = ownerActionButton(
                "+ Customer Order", theme.primaryButton(), Color.WHITE);
        createOrder.addActionListener(event -> openCustomerOrderWizard());
        pageHeader.add(createOrder, BorderLayout.EAST);
        panel.add(pageHeader, BorderLayout.NORTH);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        List<TowHitchCore.CustomerOrder> orders;
        try {
            TowHitchCore.syncCustomerOrderReadiness();
            orders = TowHitchCore.loadCustomerOrders();
        } catch (IOException e) {
            orders = new ArrayList<>();
            showLoadError("customer_orders.txt", e);
        }
        orders.removeIf(order -> !"READY".equals(order.status)
                && !"PENDING".equals(order.status));
        orders.sort(Comparator.comparing((TowHitchCore.CustomerOrder order) ->
                !"READY".equals(order.status)).thenComparing(
                (left, right) -> right.timestamp.compareTo(left.timestamp)));
        for (TowHitchCore.CustomerOrder order : orders) {
            rows.add(buildCustomerOrderRow(order));
            rows.add(Box.createVerticalStrut(8));
        }
        if (orders.isEmpty()) {
            JLabel empty = new JLabel("No customer orders.");
            empty.setForeground(theme.secondaryText());
            rows.add(empty);
        }
        JPanel list = new JPanel(new BorderLayout(0, 6));
        list.setOpaque(false);
        JPanel header = transactionHeader(new String[] {
                "Order #", "Status", "Product", "Qty", "Customer", "Contact #",
                "Order Date", "Pickup Date", ""
        }, ORDER_COLUMNS);
        JScrollPane scroll = createInventoryScroll(rows);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        JPanel headerSlot = new JPanel(new BorderLayout());
        headerSlot.setOpaque(false);
        headerSlot.add(header, BorderLayout.CENTER);
        headerSlot.add(Box.createHorizontalStrut(
                scroll.getVerticalScrollBar().getPreferredSize().width), BorderLayout.EAST);
        list.add(headerSlot, BorderLayout.NORTH);
        list.add(scroll, BorderLayout.CENTER);
        list.add(archiveFooter(
                "Completed and cancelled orders are automatically archived under History / Archive \u2192 Customer Order Logs."),
                BorderLayout.SOUTH);
        panel.add(sectionContainer(list), BorderLayout.CENTER);
        return panel;
    }

    private void openCustomerOrderWizard() {
        try {
            TowHitchCore.showCustomerOrderWizard(frame, theme, createdOrders -> {
                try {
                    List<TowHitchCore.CustomerOrder> orders =
                            TowHitchCore.loadCustomerOrders();
                    orders.addAll(createdOrders);
                    TowHitchCore.saveCustomerOrders(orders);
                    TowHitchCore.syncCustomerOrderReadiness();
                    TowHitchCore.appendHistory("Placed customer order for "
                            + createdOrders.get(0).customerName + " ("
                            + createdOrders.get(0).orderItems.size()
                            + " item(s)) - Entered by "
                            + activeUser.fullName);
                    refreshApplication();
                    return true;
                } catch (IOException e) {
                    TowHitchCore.showModernConfirmDialog(frame, "Order Error",
                            "Unable to place order: " + e.getMessage(), "OK", false);
                    return false;
                }
            });
        } catch (IOException e) {
            showLoadError("inventory_data.txt", e);
        }
    }

    private JPanel buildCrewAccountsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Crew Accounts");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(3));
        titleBlock.add(pageSubtitle(
                "Review Staff account registrations and manage active crew access."));
        heading.add(titleBlock, BorderLayout.CENTER);
        TowHitchCore.RoundedButton register = ownerActionButton(
                "+ Register Staff", theme.primaryButton(), Color.WHITE);
        register.addActionListener(event -> openRegisterStaffDialog());
        heading.add(register, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);

        int[] widths = CREW_COLUMNS;
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        try {
            List<TowHitchCore.StaffAccount> accounts = TowHitchCore.loadStaffAccounts();
            accounts.sort((left, right) -> {
                int leftRank = "PENDING".equals(left.status) ? 0
                        : "APPROVED".equals(left.status) ? 1 : 2;
                int rightRank = "PENDING".equals(right.status) ? 0
                        : "APPROVED".equals(right.status) ? 1 : 2;
                return Integer.compare(leftRank, rightRank);
            });
            for (TowHitchCore.StaffAccount account : accounts) {
                rows.add(buildCrewAccountRow(account, widths));
                rows.add(Box.createVerticalStrut(8));
            }
        } catch (IOException e) {
            showLoadError("staff_accounts.txt", e);
        }
        if (rows.getComponentCount() == 0) {
            JLabel empty = new JLabel("No staff account registrations.");
            empty.setForeground(theme.secondaryText());
            rows.add(empty);
        }

        JPanel list = new JPanel(new BorderLayout(0, 7));
        list.setOpaque(false);
        JPanel tableHeader = transactionHeader(new String[] {
                "Status", "Crew Name", "Username", "Password", "Date Registered", ""
        }, widths);
        JScrollPane scroll = createInventoryScroll(rows);
        alignHeaderToTableViewport(tableHeader, scroll);
        list.add(tableHeader, BorderLayout.NORTH);
        list.add(scroll, BorderLayout.CENTER);
        page.add(sectionContainer(list), BorderLayout.CENTER);
        return page;
    }

    private void openRegisterStaffDialog() {
        JDialog dialog = createThemedDialog("Register Staff", 520, 375);
        JPanel content = (JPanel) dialog.getContentPane();
        JTextField display = new TowHitchCore.RoundedTextField(
                "Enter display name", 20, theme);
        JTextField username = new TowHitchCore.RoundedTextField(
                "Enter username", 20, theme);
        JPasswordField password = new TowHitchCore.RoundedPasswordField(
                "Enter password", 20, theme);
        JPasswordField confirm = new TowHitchCore.RoundedPasswordField(
                "Confirm password", 20, theme);
        for (JComponent input : new JComponent[] {display, username, password, confirm}) {
            input.setPreferredSize(new Dimension(270, 36));
            input.setMinimumSize(new Dimension(0, 36));
            input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        }
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        addStaffRegistrationFormRow(form, "Display Name", display, 0);
        addStaffRegistrationFormRow(form, "Username", username, 1);
        addStaffRegistrationFormRow(form, "Password", password, 2);
        addStaffRegistrationFormRow(form, "Confirm Password", confirm, 3);
        content.add(form);
        content.add(Box.createVerticalGlue());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        TowHitchCore.RoundedButton cancel = ownerActionButton(
                "Cancel", theme.input(), theme.text());
        TowHitchCore.RoundedButton submit = ownerActionButton(
                "Create Account", theme.primaryButton(), Color.WHITE);
        cancel.addActionListener(event -> dialog.dispose());
        submit.addActionListener(event -> {
            String displayName = display.getText().trim();
            String login = username.getText().trim();
            String secret = new String(password.getPassword());
            if (displayName.isEmpty() || login.isEmpty() || secret.isEmpty()) {
                showDialogError(dialog, "Enter a display name, username, and password.");
                return;
            }
            if (!secret.equals(new String(confirm.getPassword()))) {
                showDialogError(dialog, "Password and confirmation do not match.");
                return;
            }
            try {
                TowHitchCore.registerApprovedStaffAccount(
                        displayName, displayName, login, secret);
                dialog.dispose();
                refreshApplication();
            } catch (IOException e) {
                showDialogError(dialog, "Unable to register Staff account: " + e.getMessage());
            }
        });
        actions.add(cancel);
        actions.add(submit);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                actions.getPreferredSize().height));
        content.add(actions);
        dialog.setVisible(true);
    }

    private void addStaffRegistrationFormRow(JPanel form, String labelText,
                                             Component input, int row) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = row;
        label.anchor = GridBagConstraints.WEST;
        label.insets = new Insets(6, 0, 6, 12);
        JLabel caption = new JLabel(labelText);
        caption.setFont(new Font("SansSerif", Font.BOLD, 12));
        caption.setForeground(theme.text());
        form.add(caption, label);

        GridBagConstraints field = new GridBagConstraints();
        field.gridx = 1;
        field.gridy = row;
        field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.insets = new Insets(6, 0, 6, 0);
        form.add(input, field);
    }

    private JPanel buildCrewAccountRow(TowHitchCore.StaffAccount account, int[] widths) {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        addAlignedTableCell(row, statusPill(account.status), 0, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableNameCell(account.displayName), 1, widths, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(account.username), 2, widths, SwingConstants.CENTER);
        JLabel password = tableCell(account.password);
        password.setToolTipText(account.password);
        addAlignedTableCell(row, password, 3, widths, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(formatTransactionDate(account.createdAtIso)),
                4, widths, SwingConstants.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        actions.setOpaque(false);
        if ("PENDING".equals(account.status)) {
            TowHitchCore.RoundedButton accept = compactButton("Accept");
            TowHitchCore.RoundedButton cancel = compactButton("Cancel");
            accept.addActionListener(event -> updateCrewAccount(account.id, "APPROVED"));
            cancel.addActionListener(event -> updateCrewAccount(account.id, "REMOVED"));
            actions.add(accept);
            actions.add(cancel);
        } else if ("APPROVED".equals(account.status)) {
            TowHitchCore.MoreOptionsButton more = new TowHitchCore.MoreOptionsButton(theme);
            more.addActionListener(event -> showCrewAccountActions(more, account));
            actions.add(more);
        } else {
            actions.add(tableCell("\u2014"));
        }
        addAlignedTableCell(row, actions, 5, widths, SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        return row;
    }

    private void showCrewAccountActions(Component anchor,
                                        TowHitchCore.StaffAccount account) {
        javax.swing.JWindow popup = new javax.swing.JWindow(frame);
        popup.setBackground(new Color(0, 0, 0, 0));
        TowHitchCore.RoundedPanel menu = new TowHitchCore.RoundedPanel(14);
        menu.setBackground(theme.panel());
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(
                        theme.isDark() ? new Color(0x383C45) : new Color(0xDCD8CE),
                        14, false),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        menu.add(inventoryActionButton("Change Password", false, popup,
                () -> openCrewPasswordDialog(account)));
        JPanel divider = profileDivider();
        divider.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        menu.add(divider);
        menu.add(inventoryActionButton("Remove", true, popup, () -> {
            if (TowHitchCore.showModernConfirmDialog(frame, "Remove Crew Account",
                    "Remove Staff access for " + account.displayName + "?",
                    "Remove", true)) {
                updateCrewAccount(account.id, "REMOVED");
            }
        }));
        popup.setContentPane(menu);
        popup.pack();
        anchoredPopover.show(anchor, popup, false);
    }

    private void openCrewPasswordDialog(TowHitchCore.StaffAccount account) {
        JDialog dialog = createThemedDialog("Change Password", 380, 210);
        JPanel content = (JPanel) dialog.getContentPane();
        JPanel fieldRow = new JPanel(new BorderLayout(10, 0));
        fieldRow.setOpaque(false);
        JLabel label = dialogFieldLabel("New Password");
        label.setBorder(BorderFactory.createEmptyBorder());
        label.setPreferredSize(new Dimension(100, 36));
        JPasswordField password = new TowHitchCore.RoundedPasswordField(
                "Enter new password", 18, theme);
        password.setPreferredSize(new Dimension(220, 36));
        password.setMinimumSize(new Dimension(150, 36));
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        fieldRow.add(label, BorderLayout.WEST);
        fieldRow.add(password, BorderLayout.CENTER);
        fieldRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        content.add(fieldRow);
        content.add(Box.createVerticalStrut(18));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = ownerActionButton(
                "Cancel", theme.input(), theme.text());
        TowHitchCore.RoundedButton save = ownerActionButton(
                "Save Password", theme.primaryButton(), Color.WHITE);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            String nextPassword = new String(password.getPassword());
            if (nextPassword.trim().isEmpty()) {
                showDialogError(dialog, "Enter a new password.");
                return;
            }
            if (nextPassword.indexOf('\t') >= 0 || nextPassword.indexOf('\n') >= 0
                    || nextPassword.indexOf('\r') >= 0) {
                showDialogError(dialog, "Password cannot contain tabs or newlines.");
                return;
            }
            updateCrewPassword(account, nextPassword.trim(), dialog);
        });
        actions.add(cancel);
        actions.add(save);
        content.add(actions);
        dialog.setVisible(true);
    }

    private void updateCrewPassword(TowHitchCore.StaffAccount selected, String password,
                                   JDialog dialog) {
        try {
            List<TowHitchCore.StaffAccount> accounts = TowHitchCore.loadStaffAccounts();
            List<TowHitchCore.StaffAccount> updated = new ArrayList<>();
            boolean changed = false;
            for (TowHitchCore.StaffAccount account : accounts) {
                if (account.id.equals(selected.id)) {
                    updated.add(new TowHitchCore.StaffAccount(account.id, account.fullName,
                            account.displayName, account.username, password, account.status,
                            account.createdAtIso));
                    changed = true;
                } else {
                    updated.add(account);
                }
            }
            if (!changed) {
                showDialogError(dialog, "This crew account no longer exists.");
                return;
            }
            TowHitchCore.saveStaffAccounts(updated);
            dialog.dispose();
            refreshApplication();
        } catch (IOException e) {
            showDialogError(dialog, "Unable to update password: " + e.getMessage());
        }
    }

    private void updateCrewAccount(String accountId, String status) {
        try {
            List<TowHitchCore.StaffAccount> accounts = TowHitchCore.loadStaffAccounts();
            boolean changed = false;
            for (TowHitchCore.StaffAccount account : accounts) {
                if (account.id.equals(accountId)
                        && ("PENDING".equals(account.status) && ("APPROVED".equals(status)
                                || "REMOVED".equals(status))
                                || "APPROVED".equals(account.status)
                                        && "REMOVED".equals(status))) {
                    account.setStatus(status);
                    changed = true;
                    break;
                }
            }
            if (!changed) {
                JOptionPane.showMessageDialog(frame,
                        "This crew account has already changed or no longer exists.",
                        "Crew Account Updated", JOptionPane.INFORMATION_MESSAGE);
                refreshApplication();
                return;
            }
            TowHitchCore.saveStaffAccounts(accounts);
            refreshApplication();
        } catch (IOException e) {
            showLoadError("staff_accounts.txt", e);
        }
    }

    private JPanel buildCustomerOrderRow(TowHitchCore.CustomerOrder order) {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        addAlignedTableCell(row, tableCell(order.orderId), 0, ORDER_COLUMNS,
                SwingConstants.CENTER);
        addAlignedTableCell(row, statusPill(order.status), 1, ORDER_COLUMNS,
                SwingConstants.CENTER);
        JLabel productSummary = tableNameCell(order.productName);
        productSummary.setToolTipText(orderItemDetails(order));
        addAlignedTableCell(row, productSummary, 2, ORDER_COLUMNS, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(Integer.toString(order.quantity)), 3, ORDER_COLUMNS,
                SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(order.customerName), 4, ORDER_COLUMNS,
                SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(order.contactNumber.isEmpty()
                        ? "\u2014" : order.contactNumber), 5, ORDER_COLUMNS,
                SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(formatTransactionDate(order.timestamp)), 6,
                ORDER_COLUMNS, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(order.pickupDate.isEmpty()
                        ? "\u2014" : order.pickupDate), 7, ORDER_COLUMNS, SwingConstants.LEFT);

        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 2));
        controls.setOpaque(false);
        if ("READY".equals(order.status)) {
            TowHitchCore.RoundedButton confirm = compactButton("Confirm & Release");
            confirm.setPreferredSize(new Dimension(138, 30));
            confirm.addActionListener(event -> confirmCustomerOrder(order));
            controls.add(confirm);
        }
        if ("READY".equals(order.status) || "PENDING".equals(order.status)) {
            TowHitchCore.RoundedButton cancel = compactButton("Cancel Order");
            cancel.setPreferredSize(new Dimension(138, 30));
            cancel.addActionListener(event -> cancelCustomerOrder(order));
            controls.add(cancel);
        }
        addAlignedTableCell(row, controls, 8, ORDER_COLUMNS, SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        return row;
    }

    private void confirmCustomerOrder(TowHitchCore.CustomerOrder order) {
        try {
            Map<String, Integer> required = new LinkedHashMap<>();
            for (TowHitchCore.OrderItem orderItem : order.orderItems) {
                required.merge(orderItem.productName.toLowerCase(Locale.ROOT),
                        orderItem.quantity, Integer::sum);
            }
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            for (Map.Entry<String, Integer> entry : required.entrySet()) {
                TowHitchCore.InventoryItem product = null;
                for (TowHitchCore.InventoryItem item : inventory) {
                    if ("F".equals(item.type)
                            && item.itemName.toLowerCase(Locale.ROOT).equals(entry.getKey())) {
                        product = item;
                        break;
                    }
                }
                if (product == null || product.quantity < entry.getValue()) {
                    JOptionPane.showMessageDialog(frame,
                            "Insufficient Finished Goods stock to fulfill "
                                    + order.productName + ".",
                            "Insufficient Stock", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            if (!TowHitchCore.showCustomerOrderConfirmDialog(frame, order.customerName,
                    order.productName,
                    order.pickupDate)) {
                return;
            }
            List<TowHitchCore.InventoryItem> updated = new ArrayList<>();
            for (TowHitchCore.InventoryItem item : inventory) {
                Integer quantity = "F".equals(item.type)
                        ? required.get(item.itemName.toLowerCase(Locale.ROOT)) : null;
                if (quantity != null) {
                    updated.add(new TowHitchCore.InventoryItem(
                            "F", item.itemName, item.quantity - quantity,
                            item.minAlert, item.unitPrice));
                } else {
                    updated.add(item);
                }
            }
            List<TowHitchCore.CustomerOrder> orders = TowHitchCore.loadCustomerOrders();
            for (TowHitchCore.CustomerOrder current : orders) {
                if (current.orderId.equals(order.orderId)
                        && ("PENDING".equals(current.status) || "READY".equals(current.status))) {
                    current.setStatus("COMPLETED");
                }
            }
            TowHitchCore.saveInventory(updated);
            TowHitchCore.saveCustomerOrders(orders);
            TowHitchCore.syncCustomerOrderReadiness();
            TowHitchCore.appendHistory("Completed customer order: " + order.orderId
                    + " - " + order.productName
                    + " released to " + order.customerName
                    + " - Confirmed by Admin");
            refreshApplication();
        } catch (IOException e) {
            showLoadError("the customer order transaction", e);
        }
    }

    private String orderItemDetails(TowHitchCore.CustomerOrder order) {
        StringBuilder details = new StringBuilder("<html>");
        for (TowHitchCore.OrderItem item : order.orderItems) {
            if (details.length() > 6) details.append("<br>");
            details.append(item.quantity).append("x ")
                    .append(item.productName.replace("&", "&amp;")
                            .replace("<", "&lt;").replace(">", "&gt;"))
                    .append(" - ₱")
                    .append(item.getSubtotal().toPlainString());
        }
        return details.append("</html>").toString();
    }

    private void cancelCustomerOrder(TowHitchCore.CustomerOrder order) {
        if (!TowHitchCore.showModernConfirmDialog(frame, "Cancel Customer Order",
                "Cancel this order for " + order.productName
                        + " for " + order.customerName + "?", "Cancel", true)) {
            return;
        }
        try {
            List<TowHitchCore.CustomerOrder> orders = TowHitchCore.loadCustomerOrders();
            for (TowHitchCore.CustomerOrder current : orders) {
                if (current.orderId.equals(order.orderId)) {
                    current.setStatus("CANCELLED");
                }
            }
            TowHitchCore.saveCustomerOrders(orders);
            TowHitchCore.appendHistory("Cancelled customer order: " + order.orderId
                    + " - " + order.quantity + " " + order.productName
                    + " for " + order.customerName
                    + " - Cancelled by Owner " + activeUser.fullName);
            refreshApplication();
        } catch (IOException e) {
            showLoadError("the customer order transaction", e);
        }
    }

    private TowHitchCore.StatusPillBadge statusPill(String status) {
        return new TowHitchCore.StatusPillBadge(status, theme);
    }

    private JPanel buildHistoryPage(String initialFilter, String pageName) {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        String titleText = pageName;
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        String subtitleText = "Product Logs".equals(pageName)
                ? "Newest-first completed product assemblies."
                : "Stock Order Logs".equals(pageName)
                        ? "Newest-first completed stock requests and Admin restocks."
                        : "Customer Order Logs".equals(pageName)
                                ? "Newest-first released and cancelled customer orders."
                                : "Newest-first raw material deductions.";
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(theme.secondaryText());
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        header.add(heading, BorderLayout.CENTER);

        TowHitchCore.RoundedTextField search =
                new TowHitchCore.RoundedTextField(
                        "Search by item, action, or date...", 28, theme);
        TowHitchCore.configureSeamlessSearchField(search);
        RoundedSearchPanel searchContainer = new RoundedSearchPanel();
        searchContainer.setPreferredSize(new Dimension(350, 38));
        searchContainer.add(buildSearchLeading(), BorderLayout.WEST);
        searchContainer.add(search, BorderLayout.CENTER);
        search.setMargin(new Insets(0, 10, 0, 8));
        search.setText(initialFilter);
        header.add(searchContainer, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        JPanel results = new JPanel(new BorderLayout());
        results.setOpaque(false);
        panel.add(sectionContainer(results), BorderLayout.CENTER);
        Runnable refresh = () -> {
            List<HistoryLogRecord> filtered = new ArrayList<>();
            for (HistoryLogRecord record : readHistoryRecords()) {
                String query = search.getText().trim().toLowerCase(Locale.ROOT);
                String formattedDate = TowHitchCore.formatSmartDateOnly(record.date);
                if (!query.isEmpty()
                        && !record.message.toLowerCase(Locale.ROOT).contains(query)
                        && !record.display.toLowerCase(Locale.ROOT).contains(query)
                        && !record.date.toLowerCase(Locale.ROOT).contains(query)
                        && !formattedDate.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                boolean matchesSection = "Product Logs".equals(pageName)
                        ? isProductionRecord(record.message)
                        : "Stock Order Logs".equals(pageName)
                                ? isStockOrderRecord(record.message)
                                : "Customer Order Logs".equals(pageName)
                                        ? isCustomerOrderRecord(record.message)
                                        : isMaterialConsumptionRecord(record.message);
                if (matchesSection) {
                    filtered.add(record);
                }
            }
            results.removeAll();
            if ("Stock Order Logs".equals(pageName)) {
                results.add(buildStockOrderLogTable(filtered), BorderLayout.CENTER);
            } else if ("Customer Order Logs".equals(pageName)) {
                results.add(buildCustomerOrderLogTable(filtered), BorderLayout.CENTER);
            } else {
                results.add(buildHistoryLogCard(titleText, filtered), BorderLayout.CENTER);
            }
            results.revalidate();
            results.repaint();
        };
        search.addActionListener(event -> refresh.run());
        refresh.run();
        return panel;
    }

    private JPanel buildTrashPage() {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        JLabel title = new JLabel("Trash");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.add(title);
        titleBlock.add(pageSubtitle(
                "30-day recovery archive for recently deleted inventory items and records."));
        page.add(titleBlock, BorderLayout.NORTH);
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        int[] widths = TRASH_COLUMNS;
        JPanel header = transactionHeader(new String[] {
                "Item", "Category", "Qty", "Deleted By", "Deleted Date", "Expires In", ""
        }, widths);
        try {
            for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
                rows.add(buildTrashRow(entry, widths));
                rows.add(Box.createVerticalStrut(7));
            }
        } catch (IOException e) {
            showLoadError("trash_bin.txt", e);
        }
        if (rows.getComponentCount() == 0) {
            rows.add(new JLabel("Trash is empty."));
        }
        JPanel list = new JPanel(new BorderLayout(0, 7));
        list.setOpaque(false);
        JScrollPane scroll = createInventoryScroll(rows);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        JPanel headerSlot = new JPanel(new BorderLayout());
        headerSlot.setOpaque(false);
        headerSlot.add(header, BorderLayout.CENTER);
        headerSlot.add(Box.createHorizontalStrut(
                scroll.getVerticalScrollBar().getPreferredSize().width), BorderLayout.EAST);
        list.add(headerSlot, BorderLayout.NORTH);
        list.add(scroll, BorderLayout.CENTER);
        page.add(sectionContainer(list), BorderLayout.CENTER);
        return page;
    }

    private JPanel buildTrashRow(TowHitchCore.TrashEntry entry, int[] widths) {
        JPanel row = new TowHitchCore.RoundedPanel(12);
        row.setLayout(new GridBagLayout());
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        TowHitchCore.addAlignedTableCell(row, tableNameCell(entry.itemName), 0,
                widths, trashWeights(widths), SwingConstants.LEFT);
        TowHitchCore.addAlignedTableCell(row, tableCell(trashCategoryLabel(entry.category)), 1,
                widths, trashWeights(widths), SwingConstants.LEFT);
        TowHitchCore.addAlignedTableCell(row, tableCell(Integer.toString(entry.quantity)), 2,
                widths, trashWeights(widths), SwingConstants.CENTER);
        TowHitchCore.addAlignedTableCell(row, tableCell(trashDeletedByLabel(entry.deletedBy)), 3,
                widths, trashWeights(widths), SwingConstants.LEFT);
        String deletedDate = TowHitchCore.formatSmartDate(entry.deletedAtIso);
        TowHitchCore.addAlignedTableCell(row, tableCell(deletedDate), 4,
                widths, trashWeights(widths), SwingConstants.LEFT);
        long age;
        try {
            age = java.time.temporal.ChronoUnit.DAYS.between(
                    java.time.LocalDateTime.parse(entry.deletedAtIso),
                    java.time.LocalDateTime.now());
        } catch (RuntimeException e) {
            age = 30;
        }
        long daysRemaining = Math.min(30, Math.max(0, 30 - age));
        TowHitchCore.addAlignedTableCell(row, tableCell(daysRemaining + " days"), 5,
                widths, trashWeights(widths), SwingConstants.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton restore = new TowHitchCore.RoundedButton(
                "Restore", theme.success(), new Color(0xF8FAFC), 10, theme);
        TowHitchCore.RoundedButton delete = new TowHitchCore.RoundedButton(
                "Delete Permanently", new Color(0xA63A3A), new Color(0xFAF8F5), 10, theme);
        restore.addActionListener(event -> restoreTrashEntry(entry));
        delete.addActionListener(event -> permanentlyDeleteTrashEntry(entry));
        actions.add(restore);
        actions.add(delete);
        TowHitchCore.addAlignedTableCell(row, actions, 6, widths,
                trashWeights(widths), SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return row;
    }

    private double[] trashWeights(int[] widths) {
        double[] weights = new double[widths.length];
        weights[0] = 1.0;
        return weights;
    }

    private String trashCategoryLabel(String category) {
        return "F".equals(category) ? "Finished Goods" : "Raw Materials";
    }

    private String trashDeletedByLabel(String deletedBy) {
        if (deletedBy != null && (deletedBy.equalsIgnoreCase("Shop Owner")
                || deletedBy.equalsIgnoreCase("Owner Shop Owner"))) {
            return "Admin";
        }
        return deletedBy == null ? "" : deletedBy;
    }

    private void restoreTrashEntry(TowHitchCore.TrashEntry entry) {
        if (!TowHitchCore.showModernConfirmDialog(frame, "Restore Item",
                "Restore '" + entry.itemName + "' to inventory?", "Restore", false)) {
            return;
        }
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            String type = entry.category.equals("F") ? "F"
                    : entry.category.equals("U") ? "U" : "R";
            for (TowHitchCore.InventoryItem item : inventory) {
                if (item.itemName.equalsIgnoreCase(entry.itemName)
                        && item.type.equals(type)) {
                    JOptionPane.showMessageDialog(frame,
                            "An item with this name already exists in inventory.",
                            "Restore Not Available", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            java.math.BigDecimal restoredPrice = java.math.BigDecimal.ZERO;
            String[] lines = new String[0];
            if (!entry.extraData.isEmpty()) {
                byte[] decoded = java.util.Base64.getDecoder().decode(entry.extraData);
                lines = new String(decoded, StandardCharsets.UTF_8).split("\\n");
                if ("F".equals(type) && lines.length > 0
                        && lines[0].startsWith("PRODUCT\t")) {
                    restoredPrice = new java.math.BigDecimal(
                            lines[0].substring("PRODUCT\t".length()));
                }
            }
            inventory.add(new TowHitchCore.InventoryItem(type, entry.itemName,
                    entry.quantity, entry.minAlert, restoredPrice));
            TowHitchCore.saveInventory(inventory);
            if ("F".equals(type)) TowHitchCore.syncCustomerOrderReadiness();
            if (!entry.extraData.isEmpty()) {
                Map<String, List<TowHitchCore.BOMItem>> bom = TowHitchCore.loadBOM();
                if ("F".equals(type)) {
                    List<TowHitchCore.BOMItem> recipe = new ArrayList<>();
                    for (int i = 1; i < lines.length; i++) {
                        String[] fields = lines[i].split("\\t", -1);
                        if (fields.length == 2) {
                            recipe.add(new TowHitchCore.BOMItem(
                                    fields[0], Integer.parseInt(fields[1])));
                        }
                    }
                    bom.put(entry.itemName, recipe);
                } else if (lines.length > 0 && "RAW".equals(lines[0])) {
                    for (int i = 1; i < lines.length; i++) {
                        String[] fields = lines[i].split("\\t", -1);
                        if (fields.length == 2) {
                            bom.computeIfAbsent(fields[0], ignored -> new ArrayList<>())
                                    .add(new TowHitchCore.BOMItem(
                                            entry.itemName, Integer.parseInt(fields[1])));
                        }
                    }
                }
                TowHitchCore.saveBOM(bom);
            }
            TowHitchCore.removeFromTrash(entry.id);
            TowHitchCore.appendHistory("Restored from Trash: " + entry.itemName
                    + " by Admin");
            TowHitchCore.showToast(frame, entry.itemName + " restored", true);
            refreshApplication();
        } catch (IOException | RuntimeException e) {
            JOptionPane.showMessageDialog(frame, "Unable to restore item: " + e.getMessage(),
                    "Trash Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void permanentlyDeleteTrashEntry(TowHitchCore.TrashEntry entry) {
        if (confirmBeforeDeleting) {
            if (!TowHitchCore.showModernConfirmDialog(frame, "Delete Permanently",
                    "Permanently delete '" + entry.itemName
                            + "'? This cannot be undone.", "Delete", true)) {
                return;
            }
        }
        try {
            TowHitchCore.removeFromTrash(entry.id);
            TowHitchCore.appendHistory("Permanently deleted from Trash: " + entry.itemName
                    + " by Owner " + activeUser.fullName);
            refreshApplication();
        } catch (IOException e) {
            showLoadError("trash_bin.txt", e);
        }
    }

    private List<HistoryLogRecord> readHistoryRecords() {
        List<HistoryLogRecord> records = new ArrayList<>();
        Path historyFile = Paths.get("history_logs.txt").toAbsolutePath();
        if (!Files.isRegularFile(historyFile)) {
            return records;
        }
        try {
            List<String> lines = Files.readAllLines(historyFile, StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0; i--) {
                records.addAll(parseHistoryLogRecords(lines.get(i)));
            }
        } catch (IOException e) {
            showLoadError("history_logs.txt", e);
        }
        return records;
    }

    private List<HistoryLogRecord> parseHistoryLogRecords(String line) {
        List<HistoryLogRecord> records = new ArrayList<>();
        if (line == null || line.trim().isEmpty()) {
            return records;
        }
        String timestamp;
        String message;
        if (line.startsWith("[") && line.contains("] ")) {
            int end = line.indexOf("] ");
            timestamp = line.substring(1, end).trim();
            message = line.substring(end + 2).trim();
        } else {
            int separator = line.indexOf('\t');
            if (separator > 0) {
                timestamp = line.substring(0, separator).trim();
                message = line.substring(separator + 1).trim();
            } else {
                timestamp = "";
                message = line.trim();
            }
        }
        String date = "";
        String time = "";
        int space = timestamp.indexOf(' ');
        if (space > 0 && space < timestamp.length() - 1) {
            date = timestamp.substring(0, space);
            time = timestamp.substring(space + 1);
        } else {
            date = timestamp;
        }
        if (message.startsWith("Produced: ")) {
            String produced = message.substring("Produced: ".length());
            String producedWithActor = produced;
            int actor = produced.lastIndexOf(" (by ");
            if (actor >= 0 && produced.endsWith(")")) {
                produced = produced.substring(0, actor).trim();
            }
            int legacyActor = produced.indexOf(") by ");
            if (legacyActor >= 0) {
                produced = produced.substring(0, legacyActor + 1);
            }
            int firstSpace = produced.indexOf(' ');
            if (firstSpace > 0) {
                String quantity = produced.substring(0, firstSpace);
                if (quantity.chars().allMatch(Character::isDigit)) {
                    records.add(new HistoryLogRecord(message,
                            "Produced " + producedWithActor, date, time));
                    return records;
                }
            }
            int quantityStart = produced.lastIndexOf(" (");
            if (quantityStart > 0 && produced.endsWith(")")) {
                String quantity = produced.substring(quantityStart + 2, produced.length() - 1);
                String productName = produced.substring(0, quantityStart).trim();
                records.add(new HistoryLogRecord(message,
                        quantity + " " + productName + " produced", date, time));
                return records;
            }
        } else if (message.startsWith("Deducted: ")) {
            String deduction = message.substring("Deducted: ".length());
            records.add(new HistoryLogRecord(message, deduction, date, time));
            return records;
        } else if (message.startsWith("Consumed for ")) {
            int separator = message.indexOf(": ");
            if (separator >= 0 && separator + 2 < message.length()) {
                for (String material : message.substring(separator + 2).split(",\\s*")) {
                    String item = material.trim();
                    if (item.endsWith(")") && item.contains(" (")) {
                        int quantityStart = item.lastIndexOf(" (");
                        String quantity = item.substring(quantityStart + 2, item.length() - 1);
                        String materialName = item.substring(0, quantityStart).trim();
                        records.add(new HistoryLogRecord(message,
                                quantity + " " + materialName, date, time));
                    }
                }
                return records;
            }
        }
        records.add(new HistoryLogRecord(message, message, date, time));
        return records;
    }

    private boolean isProductionRecord(String message) {
        return message.startsWith("Produced:");
    }

    private boolean isStockOrderRecord(String message) {
        String normalized = message.toLowerCase();
        return normalized.contains("approved stock request")
                || normalized.contains("rejected stock request");
    }

    private boolean isCustomerOrderRecord(String message) {
        return message.startsWith("Completed customer order:")
                || message.startsWith("Cancelled customer order:");
    }

    private boolean isMaterialConsumptionRecord(String message) {
        String normalized = message.toLowerCase(Locale.ROOT);
        return normalized.startsWith("deducted:") || normalized.startsWith("consumed for ");
    }

    private JPanel buildStockOrderLogTable(List<HistoryLogRecord> records) {
        String[] headers = {"Status", "Material", "Qty", "Requested By", "Date", "Reviewed By"};
        JPanel content = buildStructuredHistoryTable(
                "Stock Order Logs", headers, STOCK_LOG_COLUMNS, records, false);
        return content;
    }

    private JPanel buildCustomerOrderLogTable(List<HistoryLogRecord> records) {
        String[] headers = {"Order #", "Status", "Product", "Qty", "Customer",
                "Order Type", "Date", "Processed By"};
        return buildStructuredHistoryTable(
                "Customer Order Logs", headers, CUSTOMER_LOG_COLUMNS, records, true);
    }

    private JPanel buildStructuredHistoryTable(String title, String[] headers, int[] widths,
                                               List<HistoryLogRecord> records,
                                               boolean customerOrders) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.isDark() ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(theme.text());
        card.add(heading, BorderLayout.NORTH);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        Map<String, TowHitchCore.CustomerOrder> orders = customerOrders
                ? customerOrderHistoryIndex() : new HashMap<>();
        for (HistoryLogRecord record : records) {
            if (customerOrders) {
                rows.add(customerOrderLogRow(record, widths, orders));
            } else {
                rows.add(stockOrderLogRow(record, widths));
            }
            rows.add(Box.createVerticalStrut(6));
        }
        if (records.isEmpty()) {
            JLabel empty = new JLabel("No history records yet.");
            empty.setForeground(theme.secondaryText());
            rows.add(empty);
        }

        JPanel table = new JPanel(new BorderLayout(0, 6));
        table.setOpaque(false);
        JPanel header = transactionHeader(headers, widths);
        JScrollPane scroll = createInventoryScroll(rows);
        alignHeaderToTableViewport(header, scroll);
        table.add(header, BorderLayout.NORTH);
        table.add(scroll, BorderLayout.CENTER);
        card.add(table, BorderLayout.CENTER);
        return card;
    }

    private JPanel stockOrderLogRow(HistoryLogRecord record, int[] widths) {
        boolean approved = record.message.startsWith("Approved stock request:");
        String status = approved ? "APPROVED" : "REJECTED";
        String body = record.message.substring(record.message.indexOf(":") + 1).trim();
        String requestedByMarker = " requested by ";
        int requestedByIndex = body.indexOf(requestedByMarker);
        String request = requestedByIndex >= 0 ? body.substring(0, requestedByIndex) : body;
        String requestedBy = "";
        String reviewer = "Admin";
        if (requestedByIndex >= 0) {
            String remainder = body.substring(requestedByIndex + requestedByMarker.length());
            int reviewerIndex = remainder.indexOf(" - ");
            requestedBy = reviewerIndex >= 0
                    ? remainder.substring(0, reviewerIndex) : remainder;
        }
        int quantityEnd = request.indexOf(' ');
        String quantity = quantityEnd > 0 ? request.substring(0, quantityEnd) : "";
        String material = quantityEnd > 0 ? request.substring(quantityEnd + 1) : request;

        JPanel row = historyTableRow();
        addAlignedTableCell(row, statusPill(status), 0, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableNameCell(material), 1, widths, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(quantity), 2, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(requestedBy), 3, widths, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(formatShortHistoryDate(record.date)),
                4, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(reviewer), 5, widths, SwingConstants.LEFT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private JPanel customerOrderLogRow(HistoryLogRecord record, int[] widths,
                                       Map<String, TowHitchCore.CustomerOrder> orders) {
        boolean released = record.message.startsWith("Completed customer order:");
        String status = released ? "RELEASED" : "CANCELLED";
        String id = historyOrderId(record.message);
        TowHitchCore.CustomerOrder order = orders.get(id);
        String product = order == null ? "" : order.productName;
        String quantity = order == null ? "" : Integer.toString(order.quantity);
        String customer = order == null ? "" : order.customerName;
        String orderType = order == null ? "" : order.orderType;
        String processedBy = historyActor(record.message);

        JPanel row = historyTableRow();
        addAlignedTableCell(row, tableCell(id), 0, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, statusPill(status), 1, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableNameCell(product), 2, widths, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(quantity), 3, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(customer), 4, widths, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(orderType), 5, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(formatShortHistoryDate(record.date)),
                6, widths, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(processedBy), 7, widths, SwingConstants.LEFT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private String formatShortHistoryDate(String date) {
        try {
            return java.time.LocalDate.parse(date).format(
                    java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH));
        } catch (java.time.format.DateTimeParseException e) {
            return date;
        }
    }

    private JPanel historyTableRow() {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        return row;
    }

    private Map<String, TowHitchCore.CustomerOrder> customerOrderHistoryIndex() {
        Map<String, TowHitchCore.CustomerOrder> result = new HashMap<>();
        try {
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                result.put(order.orderId, order);
            }
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
        }
        return result;
    }

    private String historyOrderId(String message) {
        int colon = message.indexOf(": ");
        int separator = message.indexOf(" - ", colon + 2);
        return colon >= 0 && separator > colon
                ? message.substring(colon + 2, separator) : "";
    }

    private String historyActor(String message) {
        int separator = message.lastIndexOf(" - ");
        if (separator < 0) return "";
        String action = message.substring(separator + 3);
        int by = action.indexOf(" by ");
        if (by >= 0) return action.substring(by + 4).replaceFirst("^(Owner|Customer) ", "");
        if (action.startsWith("Confirmed by ")) return action.substring("Confirmed by ".length());
        return action;
    }

    private TowHitchCore.RoundedPanel buildHistoryLogCard(
            String titleText, List<HistoryLogRecord> records) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.isDark() ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel heading = new JLabel(titleText);
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(theme.text());
        card.add(heading, BorderLayout.NORTH);
        boolean production = "Product Logs".equals(titleText);
        String[] columns = production
                ? new String[] {"Product", "Qty", "Produced By", "Date & Time"}
                : new String[] {"Material", "Qty", "Consumed By", "Date & Time"};
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        for (HistoryLogRecord record : records) {
            rows.add(buildActivityHistoryRow(record, production));
            rows.add(Box.createVerticalStrut(6));
        }
        if (rows.getComponentCount() == 0) {
            JLabel empty = new JLabel("No history records yet.");
            empty.setForeground(theme.secondaryText());
            rows.add(empty);
        }
        JPanel table = new JPanel(new BorderLayout(0, 6));
        table.setOpaque(false);
        JPanel tableHeader = transactionHeader(columns, ACTIVITY_LOG_COLUMNS);
        JScrollPane scroll = createInventoryScroll(rows);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        alignHeaderToTableViewport(tableHeader, scroll);
        table.add(tableHeader, BorderLayout.NORTH);
        table.add(scroll, BorderLayout.CENTER);
        card.add(table, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildActivityHistoryRow(HistoryLogRecord record, boolean production) {
        TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(12);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        String[] values = historyActivityValues(record, production);
        addAlignedTableCell(row, tableNameCell(values[0]), 0,
                ACTIVITY_LOG_COLUMNS, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(values[1]), 1,
                ACTIVITY_LOG_COLUMNS, SwingConstants.CENTER);
        addAlignedTableCell(row, tableCell(values[2]), 2,
                ACTIVITY_LOG_COLUMNS, SwingConstants.LEFT);
        addAlignedTableCell(row, tableCell(historyDateTime(record)), 3,
                ACTIVITY_LOG_COLUMNS, SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private String[] historyActivityValues(HistoryLogRecord record, boolean production) {
        String actor = "";
        String body;
        if (production) {
            body = record.message.substring("Produced: ".length()).trim();
        } else if (record.message.startsWith("Deducted: ")) {
            body = record.message.substring("Deducted: ".length()).trim();
        } else {
            body = record.display.trim();
        }
        int actorStart = body.lastIndexOf(" (by ");
        if (actorStart >= 0 && body.endsWith(")")) {
            actor = body.substring(actorStart + 5, body.length() - 1).trim();
            body = body.substring(0, actorStart).trim();
        } else {
            actorStart = record.message.lastIndexOf(" (by ");
            if (actorStart >= 0 && record.message.endsWith(")")) {
                actor = record.message.substring(actorStart + 5,
                        record.message.length() - 1).trim();
            }
        }
        String quantity = "";
        String itemName = body;
        if (production) {
            int legacyQuantity = body.lastIndexOf(" (");
            if (legacyQuantity > 0 && body.endsWith(")")) {
                String suffix = body.substring(legacyQuantity + 2, body.length() - 1);
                if (suffix.chars().allMatch(Character::isDigit)) {
                    quantity = suffix;
                    itemName = body.substring(0, legacyQuantity).trim();
                }
            }
        }
        if (quantity.isEmpty()) {
            int separator = body.indexOf(' ');
            if (separator > 0) {
                String first = body.substring(0, separator);
                if (first.chars().allMatch(Character::isDigit)) {
                    quantity = first;
                    itemName = body.substring(separator + 1).trim();
                }
            }
        }
        return new String[] {itemName, quantity, actor};
    }

    private String historyDateTime(HistoryLogRecord record) {
        String date = formatShortHistoryDate(record.date);
        String time = TowHitchCore.formatHistoryTime(record.time);
        if (date.isEmpty()) return time;
        return time.isEmpty() ? date : date + " | " + time;
    }

    private void showLoadError(String source, IOException e) {
        JOptionPane.showMessageDialog(frame,
                "Unable to access " + source + ": " + e.getMessage(),
                "Persistence Error", JOptionPane.ERROR_MESSAGE);
    }

    private JPanel buildPlaceholderPage(String titleText) {
        TowHitchCore.RoundedPanel panel = new TowHitchCore.RoundedPanel(18);
        panel.setBackground(theme.panel());
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(theme.text());
        panel.add(title, BorderLayout.NORTH);
        JLabel placeholder = new JLabel("This Owner Portal section is ready for implementation.");
        placeholder.setFont(new Font("SansSerif", Font.PLAIN, 14));
        placeholder.setForeground(theme.secondaryText());
        placeholder.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(placeholder, BorderLayout.CENTER);
        return panel;
    }

    private JLabel pageSubtitle(String text) {
        JLabel subtitle = new JLabel(text);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(theme.secondaryText());
        return subtitle;
    }

    private JPanel sectionContainer(Component content) {
        TowHitchCore.RoundedPanel section = TowHitchCore.createSectionPanel(theme);
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private void openMaterialDialog(TowHitchCore.InventoryItem existing) {
        JDialog dialog = createThemedDialog(
                existing == null ? "Add Material" : "Edit Material", 440, 280);
        JPanel content = (JPanel) dialog.getContentPane();
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField name = new TowHitchCore.RoundedTextField(
                "Enter material name", 24, theme);
        if (existing != null) name.setText(existing.itemName);
        name.setPreferredSize(new Dimension(240, 38));
        name.setMinimumSize(new Dimension(240, 38));
        TowHitchCore.RoundedBorder.QuantityStepper quantity =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        existing == null ? 0 : existing.quantity, 0,
                        Integer.MAX_VALUE, theme);
        TowHitchCore.RoundedBorder.QuantityStepper minAlert =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        existing == null ? 5 : existing.minAlert, 0,
                        Integer.MAX_VALUE, theme);
        quantity.setPreferredWidth(140);
        minAlert.setPreferredWidth(140);
        addMaterialFormRow(form, "Material Name", name, 0);
        addMaterialFormRow(form, "Initial Quantity", quantity, 1);
        addMaterialFormRow(form, "Minimum Alert Level", minAlert, 2);
        content.add(form);
        content.add(Box.createVerticalGlue());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = new TowHitchCore.RoundedButton(
                "Cancel", theme.input(), theme.text(), 12, theme);
        TowHitchCore.RoundedButton save = new TowHitchCore.RoundedButton(
                existing == null ? "Add" : "Save", theme.primaryButton(),
                Color.WHITE, 12, theme);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            String newName = name.getText().trim();
            if (newName.isEmpty()) {
                showDialogError(dialog, "Material name cannot be empty.");
                return;
            }
            if (newName.indexOf('\t') >= 0 || newName.indexOf('\n') >= 0
                    || newName.indexOf('\r') >= 0) {
                showDialogError(dialog, "Material name cannot contain tabs or newlines.");
                return;
            }
            int parsedQuantity;
            int parsedMin;
            try {
                parsedQuantity = quantity.getValue();
                parsedMin = minAlert.getValue();
            } catch (IllegalArgumentException e) {
                showDialogError(dialog, e.getMessage());
                return;
            }
            try {
                List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
                for (TowHitchCore.InventoryItem item : inventory) {
                    boolean isSameExisting = existing != null
                            && item.itemName.equalsIgnoreCase(existing.itemName);
                    if (!isSameExisting && item.itemName.equalsIgnoreCase(newName)
                            && ("U".equals(item.type) || "R".equals(item.type))) {
                        showDialogError(dialog, "A material with this name already exists.");
                        return;
                    }
                }
                if (existing == null) {
                    if (!TowHitchCore.showModernConfirmDialog(dialog, "Add Material",
                            "Add " + newName + " to Raw Materials?", "Add", false)) {
                        return;
                    }
                    inventory.add(new TowHitchCore.InventoryItem(
                            "R", newName, parsedQuantity, parsedMin));
                    TowHitchCore.saveInventory(inventory);
                    TowHitchCore.appendHistory("Added material: " + newName
                            + " (Qty: " + parsedQuantity + ", Min Alert: " + parsedMin + ")");
                } else {
                    renameAndReplaceMaterial(inventory, existing, newName, parsedQuantity, parsedMin);
                }
                dialog.dispose();
                refreshApplication();
            } catch (IOException e) {
                showDialogError(dialog, "Unable to save: " + e.getMessage());
            }
        });
        actions.add(cancel);
        actions.add(save);
        content.add(actions);
        dialog.setVisible(true);
    }

    private void addMaterialFormRow(JPanel form, String labelText,
                                    Component control, int row) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = row;
        label.weightx = 0;
        label.fill = GridBagConstraints.NONE;
        label.anchor = GridBagConstraints.WEST;
        label.insets = new Insets(6, 0, 6, 12);
        JLabel fieldLabel = dialogFieldLabel(labelText);
        fieldLabel.setPreferredSize(new Dimension(150, 34));
        form.add(fieldLabel, label);
        GridBagConstraints input = new GridBagConstraints();
        input.gridx = 1;
        input.gridy = row;
        input.weightx = 1;
        input.fill = GridBagConstraints.HORIZONTAL;
        input.anchor = GridBagConstraints.WEST;
        input.insets = new Insets(6, 0, 6, 0);
        form.add(control, input);
    }

    private JDialog createThemedDialog(String title, int width, int height) {
        JDialog dialog = new JDialog(frame, title, true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(frame);
        TowHitchCore.RoundedPanel content = new TowHitchCore.RoundedPanel(20);
        content.setBackground(theme.panel());
        content.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 20),
                BorderFactory.createEmptyBorder(12, 18, 18, 18)));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        heading.setForeground(theme.text());
        header.add(heading, BorderLayout.CENTER);
        JButton close = new JButton("\u2715");
        close.setFocusable(false);
        close.setContentAreaFilled(false);
        close.setBorderPainted(false);
        close.setForeground(theme.secondaryText());
        close.addActionListener(event -> dialog.dispose());
        header.add(close, BorderLayout.EAST);
        content.add(header);
        java.awt.event.MouseAdapter drag = new java.awt.event.MouseAdapter() {
            private java.awt.Point origin;
            @Override public void mousePressed(java.awt.event.MouseEvent event) {
                origin = event.getPoint();
            }
            @Override public void mouseDragged(java.awt.event.MouseEvent event) {
                java.awt.Point location = dialog.getLocation();
                dialog.setLocation(location.x + event.getX() - origin.x,
                        location.y + event.getY() - origin.y);
            }
        };
        header.addMouseListener(drag);
        header.addMouseMotionListener(drag);
        dialog.setContentPane(content);
        return dialog;
    }

    private JLabel dialogFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(theme.text());
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(8, 0, 5, 0));
        return label;
    }

    private void styleModalField(JTextField field, int width) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setForeground(theme.text());
        field.setBackground(theme.input());
        field.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.row(), 12),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        field.setPreferredSize(new Dimension(width, 38));
    }

    private void showDialogError(JDialog dialog, String message) {
        JOptionPane.showMessageDialog(dialog, message, "Validation Error",
                JOptionPane.WARNING_MESSAGE);
    }

    private void renameAndReplaceMaterial(List<TowHitchCore.InventoryItem> inventory,
                                          TowHitchCore.InventoryItem existing,
                                          String newName, int quantity, int minAlert)
            throws IOException {
        List<TowHitchCore.InventoryItem> updated = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : inventory) {
            if (item.itemName.equals(existing.itemName)
                    && ("U".equals(item.type) || "R".equals(item.type))) {
                updated.add(new TowHitchCore.InventoryItem(
                        "R", newName, quantity, minAlert));
            } else {
                updated.add(item);
            }
        }
        TowHitchCore.saveInventory(updated);
        if (!existing.itemName.equalsIgnoreCase(newName)) {
            Map<String, List<TowHitchCore.BOMItem>> bom = TowHitchCore.loadBOM();
            for (List<TowHitchCore.BOMItem> recipes : bom.values()) {
                for (int i = 0; i < recipes.size(); i++) {
                    TowHitchCore.BOMItem recipe = recipes.get(i);
                    if (recipe.materialName.equals(existing.itemName)) {
                        recipes.set(i, new TowHitchCore.BOMItem(newName,
                                recipe.quantityRequired));
                    }
                }
            }
            TowHitchCore.saveBOM(bom);
        }
        TowHitchCore.appendHistory("Edited material: " + existing.itemName
                + " -> " + newName + " (Qty: " + quantity + ", Min Alert: " + minAlert + ")");
    }

    private void showInventoryActions(Component anchor, TowHitchCore.InventoryItem item) {
        javax.swing.JWindow popup = new javax.swing.JWindow(frame);
        popup.setBackground(new Color(0, 0, 0, 0));
        TowHitchCore.RoundedPanel menu = new TowHitchCore.RoundedPanel(14);
        menu.setBackground(theme.panel());
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(
                        theme.isDark() ? new Color(0x383C45) : new Color(0xDCD8CE),
                        14, false),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        Runnable quickAdjustAction = () -> openQuickQuantityDialog(item);
        Runnable editAction = () -> {
            if ("F".equals(item.type)) {
                openProductDialog(item);
            } else {
                openMaterialDialog(item);
            }
        };
        Runnable deleteAction = () -> {
            if ("F".equals(item.type)) {
                confirmDeleteProduct(item);
            } else {
                confirmDeleteMaterial(item);
            }
        };
        menu.add(inventoryActionButton("Quick Adjust / Set Quantity", false,
                popup, quickAdjustAction));
        menu.add(Box.createVerticalStrut(4));
        menu.add(inventoryActionButton("Edit Item / Details", false, popup, editAction));
        JPanel divider = profileDivider();
        divider.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        menu.add(divider);
        menu.add(inventoryActionButton("Delete Item", true, popup, deleteAction));
        popup.setContentPane(menu);
        popup.pack();
        anchoredPopover.show(anchor, popup, false);
    }

    private TowHitchCore.RoundedButton inventoryActionButton(
            String text, boolean danger, javax.swing.JWindow popup, Runnable action) {
        Color fill = danger ? new Color(0xA63A3A) : theme.row();
        Color foreground = danger ? Color.WHITE : theme.text();
        TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(
                text, fill, foreground, 10, theme);
        button.setFont(new Font("SansSerif", Font.PLAIN, 13));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setPreferredSize(new Dimension(252, 38));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(event -> {
            anchoredPopover.close();
            action.run();
        });
        return button;
    }

    private void openQuickQuantityDialog(TowHitchCore.InventoryItem item) {
        JDialog dialog = createThemedDialog("Quick Adjust / Set Quantity", 380, 215);
        JLabel name = new JLabel(item.itemName);
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        name.setForeground(theme.text());
        TowHitchCore.RoundedBorder.QuantityStepper quantity =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        item.quantity, 0, Integer.MAX_VALUE, theme);
        quantity.setPreferredWidth(145);
        JPanel adjustment = new JPanel(new BorderLayout(12, 0));
        adjustment.setOpaque(false);
        adjustment.setBorder(BorderFactory.createEmptyBorder(18, 0, 18, 0));
        adjustment.add(name, BorderLayout.WEST);
        adjustment.add(quantity, BorderLayout.EAST);
        TowHitchCore.RoundedButton cancel = new TowHitchCore.RoundedButton(
                "Cancel", theme.input(), theme.text(), 12, theme);
        TowHitchCore.RoundedButton save = new TowHitchCore.RoundedButton(
                "Save", theme.primaryButton(), Color.WHITE, 12, theme);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            int next;
            try {
                next = quantity.getValue();
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(dialog, e.getMessage(),
                        "Invalid Quantity", JOptionPane.WARNING_MESSAGE);
                return;
            }
            dialog.dispose();
            setInventoryQuantity(item, next);
        });
        actions.add(cancel);
        actions.add(save);
        JPanel content = (JPanel) dialog.getContentPane();
        content.add(adjustment);
        content.add(Box.createVerticalGlue());
        content.add(actions);
        dialog.setVisible(true);
    }

    private void setInventoryQuantity(TowHitchCore.InventoryItem item, int next) {
        if (next < 0) {
            JOptionPane.showMessageDialog(frame, "Quantity cannot be negative.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            List<TowHitchCore.InventoryItem> updated = new ArrayList<>();
            boolean found = false;
            for (TowHitchCore.InventoryItem current : inventory) {
                if (current.itemName.equalsIgnoreCase(item.itemName)
                        && current.type.equals(item.type)) {
                    updated.add(new TowHitchCore.InventoryItem(
                            current.type, current.itemName, next, current.minAlert,
                            current.unitPrice));
                    found = true;
                } else {
                    updated.add(current);
                }
            }
            if (!found) {
                JOptionPane.showMessageDialog(frame, "Inventory item no longer exists.",
                        "Inventory Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            TowHitchCore.saveInventory(updated);
            if ("F".equals(item.type)) TowHitchCore.syncCustomerOrderReadiness();
            TowHitchCore.appendHistory("Adjusted inventory: " + item.itemName
                    + " to Qty: " + next);
            refreshApplication();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to update quantity: " + e.getMessage(),
                    "Inventory Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void confirmDeleteMaterial(TowHitchCore.InventoryItem item) {
        if (confirmBeforeDeleting) {
            if (!TowHitchCore.showModernConfirmDialog(frame, "Move Material to Trash",
                    "Move '" + item.itemName
                            + "' to Trash? It can be restored for 30 days.",
                    "Move to Trash", true)) {
                return;
            }
        }
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            Map<String, List<TowHitchCore.BOMItem>> bom = TowHitchCore.loadBOM();
            StringBuilder linkedRecipes = new StringBuilder("RAW\n");
            for (Map.Entry<String, List<TowHitchCore.BOMItem>> recipe : bom.entrySet()) {
                for (TowHitchCore.BOMItem component : recipe.getValue()) {
                    if (component.materialName.equalsIgnoreCase(item.itemName)) {
                        linkedRecipes.append(recipe.getKey()).append('\t')
                                .append(component.quantityRequired).append('\n');
                    }
                }
            }
            String extraData = java.util.Base64.getEncoder().encodeToString(
                    linkedRecipes.toString().getBytes(StandardCharsets.UTF_8));
            TowHitchCore.addToTrash(item.type, item.itemName,
                    item.quantity, item.minAlert, extraData, "Admin");
            inventory.removeIf(current -> current.itemName.equalsIgnoreCase(item.itemName)
                    && ("U".equals(current.type) || "R".equals(current.type)));
            TowHitchCore.saveInventory(inventory);
            for (List<TowHitchCore.BOMItem> recipes : bom.values()) {
                recipes.removeIf(recipe -> recipe.materialName.equalsIgnoreCase(item.itemName));
            }
            TowHitchCore.saveBOM(bom);
            TowHitchCore.appendHistory("Deleted material: " + item.itemName);
            refreshApplication();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to delete material: " + e.getMessage(),
                    "Inventory Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openProductDialog(TowHitchCore.InventoryItem existing) {
        JDialog dialog = createThemedDialog(
                existing == null ? "Add Product" : "Edit Product", 560, 560);
        JPanel surface = (JPanel) dialog.getContentPane();
        Component header = surface.getComponent(0);
        surface.removeAll();
        surface.setLayout(new BorderLayout());
        ((JPanel) header).setBorder(BorderFactory.createEmptyBorder());
        surface.add(header, BorderLayout.NORTH);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(14, 0, 16, 0));
        surface.add(form, BorderLayout.CENTER);

        JTextField name = new TowHitchCore.RoundedTextField(
                "Enter product name", 24, theme);
        if (existing != null) name.setText(existing.itemName);
        JTextField unitPrice = new TowHitchCore.RoundedTextField("0.00", 12, theme);
        unitPrice.setText(existing == null ? "0.00" : existing.unitPrice.toPlainString());
        unitPrice.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                SwingUtilities.invokeLater(() -> {
                    if (!unitPrice.isFocusOwner()) return;
                    String value = unitPrice.getText();
                    int decimalIndex = value.indexOf('.');
                    unitPrice.select(0, decimalIndex < 0 ? value.length() : decimalIndex);
                });
            }
        });
        name.setPreferredSize(new Dimension(230, 38));
        name.setMinimumSize(new Dimension(180, 38));
        unitPrice.setPreferredSize(new Dimension(180, 38));
        unitPrice.setMinimumSize(new Dimension(150, 38));
        JPanel productFields = new JPanel(new GridLayout(1, 2, 12, 0));
        productFields.setOpaque(false);
        productFields.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel nameColumn = new JPanel(new BorderLayout(0, 4));
        nameColumn.setOpaque(false);
        nameColumn.add(dialogFieldLabel("Product Name"), BorderLayout.NORTH);
        nameColumn.add(name, BorderLayout.CENTER);
        JPanel priceColumn = new JPanel(new BorderLayout(0, 4));
        priceColumn.setOpaque(false);
        priceColumn.add(dialogFieldLabel("Unit Price (₱)"), BorderLayout.NORTH);
        priceColumn.add(unitPrice, BorderLayout.CENTER);
        productFields.add(nameColumn);
        productFields.add(priceColumn);
        productFields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
        form.add(productFields);
        form.add(Box.createVerticalStrut(16));
        JLabel recipeHeading = dialogFieldLabel("Bill of Materials (Recipe)");
        recipeHeading.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        recipeHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(recipeHeading);

        Map<String, List<TowHitchCore.BOMItem>> bom;
        try {
            bom = TowHitchCore.loadBOM();
        } catch (IOException e) {
            bom = new LinkedHashMap<>();
        }
        Map<String, Integer> existingRecipe = new LinkedHashMap<>();
        if (existing != null) {
            for (TowHitchCore.BOMItem recipe : bom.getOrDefault(
                    existing.itemName, new ArrayList<TowHitchCore.BOMItem>())) {
                existingRecipe.put(recipe.materialName, recipe.quantityRequired);
            }
        }

        JPanel recipePanel = new JPanel();
        recipePanel.setOpaque(false);
        recipePanel.setLayout(new BoxLayout(recipePanel, BoxLayout.Y_AXIS));
        List<TowHitchCore.RoundedCheckBox> picks = new ArrayList<>();
        List<JTextField> customNames = new ArrayList<>();
        List<TowHitchCore.RoundedBorder.QuantityStepper> requiredQuantities =
                new ArrayList<>();
        for (TowHitchCore.InventoryItem material : loadInventorySafely()) {
            if ("U".equals(material.type) || "R".equals(material.type)) {
                JPanel recipeRow = new JPanel(new BorderLayout(8, 0));
                recipeRow.setOpaque(false);
                Integer required = existingRecipe.get(material.itemName);
                TowHitchCore.RoundedCheckBox check =
                        new TowHitchCore.RoundedCheckBox(material.itemName,
                                required != null, theme);
                check.setPreferredSize(new Dimension(250, 34));
                TowHitchCore.RoundedBorder.QuantityStepper requiredField =
                        new TowHitchCore.RoundedBorder.QuantityStepper(
                                required == null ? 1 : required, 0,
                                Integer.MAX_VALUE, theme);
                JLabel perUnit = new JLabel("per unit");
                perUnit.setForeground(theme.secondaryText());
                recipeRow.add(check, BorderLayout.CENTER);
                JPanel quantityArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
                quantityArea.setOpaque(false);
                quantityArea.add(requiredField);
                quantityArea.add(perUnit);
                recipeRow.add(quantityArea, BorderLayout.EAST);
                recipePanel.add(recipeRow);
                picks.add(check);
                customNames.add(null);
                requiredQuantities.add(requiredField);
            }
        }
        JScrollPane recipeScroll = new JScrollPane(recipePanel);
        TowHitchCore.configureSmoothScroll(recipeScroll);
        recipeScroll.setPreferredSize(new Dimension(500, 150));
        recipeScroll.setOpaque(false);
        recipeScroll.setBackground(theme.isDark()
                ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        recipeScroll.getViewport().setOpaque(false);
        recipeScroll.getViewport().setBackground(theme.isDark()
                ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        recipeScroll.setBorder(BorderFactory.createEmptyBorder());
        recipeScroll.setViewportBorder(null);
        recipeScroll.getVerticalScrollBar().setUI(
                new TowHitchCore.MinimalScrollBarUI(theme));
        recipeScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(recipeScroll);
        TowHitchCore.RoundedButton addIngredient = new TowHitchCore.RoundedButton(
                "+ Add Recipe Ingredient", theme.input(), theme.text(), 12, theme);
        addIngredient.setAlignmentX(Component.LEFT_ALIGNMENT);
        addIngredient.addActionListener(event -> addRecipeIngredientRow(
                recipeScroll, recipePanel, picks, customNames, requiredQuantities));
        form.add(addIngredient);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = new TowHitchCore.RoundedButton(
                "Cancel", theme.input(), theme.text(), 12, theme);
        TowHitchCore.RoundedButton save = new TowHitchCore.RoundedButton(
                existing == null ? "Add" : "Save", theme.primaryButton(),
                Color.WHITE, 12, theme);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            String newName = name.getText().trim();
            if (newName.isEmpty()) {
                showDialogError(dialog, "Product name cannot be empty.");
                return;
            }
            if (newName.indexOf('\t') >= 0 || newName.indexOf('\n') >= 0
                    || newName.indexOf('\r') >= 0) {
                showDialogError(dialog, "Product name cannot contain tabs or newlines.");
                return;
            }
            int parsedQuantity = existing == null ? 0 : existing.quantity;
            int parsedMin = existing == null ? 3 : existing.minAlert;
            java.math.BigDecimal parsedPrice;
            try {
                parsedPrice = new java.math.BigDecimal(unitPrice.getText().trim());
                if (parsedPrice.signum() < 0) throw new NumberFormatException();
            } catch (IllegalArgumentException e) {
                showDialogError(dialog, "Enter a valid non-negative unit price.");
                return;
            }
            List<TowHitchCore.BOMItem> recipe = new ArrayList<>();
            try {
                for (int i = 0; i < picks.size(); i++) {
                    if (picks.get(i).isSelected()) {
                        int required = requiredQuantities.get(i).getValue();
                        if (required < 1) {
                            showDialogError(dialog,
                                    "Each selected ingredient must require at least one unit.");
                            return;
                        }
                        String ingredientName = customNames.get(i) == null
                                ? picks.get(i).getText().trim()
                                : customNames.get(i).getText().trim();
                        if (ingredientName.isEmpty()) {
                            showDialogError(dialog, "Enter a name for each selected ingredient.");
                            return;
                        }
                        recipe.add(new TowHitchCore.BOMItem(
                                ingredientName, required));
                    }
                }
            } catch (IllegalArgumentException e) {
                showDialogError(dialog, e.getMessage());
                return;
            }

            try {
                List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
                for (TowHitchCore.InventoryItem item : inventory) {
                    boolean isSameExisting = existing != null
                            && item.itemName.equalsIgnoreCase(existing.itemName);
                    if ("F".equals(item.type) && !isSameExisting
                            && item.itemName.equalsIgnoreCase(newName)) {
                        showDialogError(dialog,
                                "A finished product with this name already exists.");
                        return;
                    }
                }
                Set<String> recipeMaterialNames = new HashSet<>();
                for (TowHitchCore.BOMItem component : recipe) {
                    if (!recipeMaterialNames.add(component.materialName.toLowerCase(Locale.ROOT))) {
                        showDialogError(dialog, "Each recipe ingredient can only be listed once.");
                        return;
                    }
                    boolean materialExists = false;
                    for (TowHitchCore.InventoryItem item : inventory) {
                        if (!"F".equals(item.type)
                                && item.itemName.equalsIgnoreCase(component.materialName)) {
                            materialExists = true;
                            break;
                        }
                    }
                    if (!materialExists) {
                        inventory.add(new TowHitchCore.InventoryItem(
                                "R", component.materialName, 0, TowHitchCore.DEFAULT_MIN_ALERT));
                    }
                }
                if (existing == null) {
                    inventory.add(new TowHitchCore.InventoryItem(
                            "F", newName, 0, 3, parsedPrice));
                    Map<String, List<TowHitchCore.BOMItem>> updatedBom =
                            TowHitchCore.loadBOM();
                    updatedBom.put(newName, recipe);
                    TowHitchCore.saveInventory(inventory);
                    TowHitchCore.saveBOM(updatedBom);
                    TowHitchCore.appendHistory("Added product: " + newName);
                } else {
                    List<TowHitchCore.InventoryItem> updated = new ArrayList<>();
                    for (TowHitchCore.InventoryItem item : inventory) {
                        if ("F".equals(item.type)
                                && item.itemName.equalsIgnoreCase(existing.itemName)) {
                            updated.add(new TowHitchCore.InventoryItem(
                                    "F", newName, parsedQuantity, parsedMin, parsedPrice));
                        } else {
                            updated.add(item);
                        }
                    }
                    Map<String, List<TowHitchCore.BOMItem>> updatedBom =
                            TowHitchCore.loadBOM();
                    updatedBom.remove(existing.itemName);
                    updatedBom.put(newName, recipe);
                    TowHitchCore.saveInventory(updated);
                    TowHitchCore.saveBOM(updatedBom);
                    TowHitchCore.appendHistory(
                            "Edited product: " + existing.itemName + " -> " + newName);
                }
                TowHitchCore.syncCustomerOrderReadiness();
                dialog.dispose();
                refreshApplication();
            } catch (IOException e) {
                showDialogError(dialog, "Unable to save: " + e.getMessage());
            }
        });
        actions.add(cancel);
        actions.add(save);
        actions.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        surface.add(actions, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addRecipeIngredientRow(
            JScrollPane recipeScroll, JPanel recipePanel,
            List<TowHitchCore.RoundedCheckBox> picks,
            List<JTextField> customNames,
            List<TowHitchCore.RoundedBorder.QuantityStepper> requiredQuantities) {
        JPanel recipeRow = new JPanel(new BorderLayout(8, 0));
        recipeRow.setOpaque(false);
        recipeRow.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        TowHitchCore.RoundedCheckBox check =
                new TowHitchCore.RoundedCheckBox("", true, theme);
        check.setPreferredSize(new Dimension(22, 34));
        JTextField customName = new TowHitchCore.RoundedTextField(
                "New raw material name", 18, theme);
        TowHitchCore.RoundedBorder.QuantityStepper requiredField =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        1, 1, Integer.MAX_VALUE, theme);
        requiredField.setPreferredWidth(110);
        JPanel ingredient = new JPanel(new BorderLayout(6, 0));
        ingredient.setOpaque(false);
        ingredient.add(check, BorderLayout.WEST);
        ingredient.add(customName, BorderLayout.CENTER);
        JPanel quantityArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        quantityArea.setOpaque(false);
        quantityArea.add(requiredField);
        JLabel perUnit = new JLabel("per unit");
        perUnit.setForeground(theme.secondaryText());
        quantityArea.add(perUnit);
        TowHitchCore.TrashIconButton delete =
                new TowHitchCore.TrashIconButton(theme, 28);
        delete.addActionListener(event -> {
            int index = customNames.indexOf(customName);
            if (index < 0) return;
            customNames.remove(index);
            picks.remove(index);
            requiredQuantities.remove(index);
            recipePanel.remove(recipeRow);
            recipePanel.revalidate();
            recipePanel.repaint();
        });
        quantityArea.add(delete);
        recipeRow.add(ingredient, BorderLayout.CENTER);
        recipeRow.add(quantityArea, BorderLayout.EAST);
        recipePanel.add(recipeRow, 0);
        picks.add(0, check);
        customNames.add(0, customName);
        requiredQuantities.add(0, requiredField);
        recipePanel.revalidate();
        recipePanel.repaint();
        SwingUtilities.invokeLater(() -> {
            recipeScroll.getVerticalScrollBar().setValue(0);
            recipePanel.scrollRectToVisible(new java.awt.Rectangle(0, 0, 1, 1));
            customName.requestFocusInWindow();
        });
    }

    private void confirmDeleteProduct(TowHitchCore.InventoryItem item) {
        if (confirmBeforeDeleting) {
            if (!TowHitchCore.showModernConfirmDialog(frame, "Move Product to Trash",
                    "Move '" + item.itemName
                            + "' to Trash? It can be restored for 30 days.",
                    "Move to Trash", true)) {
                return;
            }
        }
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            Map<String, List<TowHitchCore.BOMItem>> bom = TowHitchCore.loadBOM();
            List<TowHitchCore.BOMItem> recipe = bom.getOrDefault(
                    item.itemName, new ArrayList<>());
            StringBuilder serializedRecipe = new StringBuilder(
                    "PRODUCT\t").append(item.unitPrice.toPlainString()).append('\n');
            for (TowHitchCore.BOMItem component : recipe) {
                serializedRecipe.append(component.materialName).append('\t')
                        .append(component.quantityRequired).append('\n');
            }
            String extraData = java.util.Base64.getEncoder().encodeToString(
                    serializedRecipe.toString().getBytes(StandardCharsets.UTF_8));
            TowHitchCore.addToTrash("F", item.itemName,
                    item.quantity, item.minAlert, extraData, "Admin");
            inventory.removeIf(current -> "F".equals(current.type)
                    && current.itemName.equalsIgnoreCase(item.itemName));
            bom.remove(item.itemName);
            TowHitchCore.saveInventory(inventory);
            TowHitchCore.saveBOM(bom);
            TowHitchCore.appendHistory("Deleted product: " + item.itemName);
            refreshApplication();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to delete product: " + e.getMessage(),
                    "Inventory Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleBOMPreview(TowHitchCore.RoundedPanel row,
                                  TowHitchCore.InventoryItem item,
                                  TowHitchCore.ChevronButton toggle) {
        Component south = ((BorderLayout) row.getLayout()).getLayoutComponent(
                BorderLayout.SOUTH);
        if (!toggle.isExpanded()) {
            if (south != null) {
                row.remove(south);
            }
            row.revalidate();
            row.repaint();
            return;
        }
        if (south != null) {
            row.remove(south);
        }
        JPanel preview = new JPanel();
        preview.setOpaque(false);
        preview.setLayout(new BoxLayout(preview, BoxLayout.Y_AXIS));
        List<TowHitchCore.BOMItem> recipe;
        try {
            recipe = TowHitchCore.loadBOM().getOrDefault(
                    item.itemName, new ArrayList<TowHitchCore.BOMItem>());
        } catch (IOException e) {
            showLoadError("the product BOM", e);
            toggle.setExpanded(false);
            return;
        }
        if (recipe.isEmpty()) {
            JLabel empty = new JLabel("No BOM recipe configured.");
            empty.setForeground(theme.secondaryText());
            preview.add(empty);
        } else {
            List<TowHitchCore.InventoryItem> inventory = loadInventorySafely();
            TowHitchCore.RoundedPanel ingredients = new TowHitchCore.RoundedPanel(12);
            ingredients.setLayout(new GridLayout(0, 3, 8, 4));
            ingredients.setBackground(theme.isDark()
                    ? new Color(0x22252C) : new Color(0xF8F6F1));
            ingredients.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            for (TowHitchCore.BOMItem bomItem : recipe) {
                int matches = 0;
                int available = 0;
                TowHitchCore.InventoryItem matched = null;
                for (TowHitchCore.InventoryItem material : inventory) {
                    if (!"F".equals(material.type)
                            && material.itemName.equalsIgnoreCase(bomItem.materialName)) {
                        matches++;
                        available = material.quantity;
                        matched = material;
                    }
                }
                boolean insufficient = matches != 1 || matched == null
                        || available < bomItem.quantityRequired
                        || available <= matched.minAlert;
                JLabel line = new JLabel(bomItem.materialName + " \u00D7 "
                        + bomItem.quantityRequired);
                line.setForeground(insufficient ? theme.danger() : theme.secondaryText());
                ingredients.add(line);
            }
            preview.add(ingredients);
        }
        row.add(preview, BorderLayout.SOUTH);
        row.revalidate();
        row.repaint();
    }

    private List<TowHitchCore.SearchSuggestion> buildGlobalSearchSuggestions() {
        List<TowHitchCore.SearchSuggestion> suggestions = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : loadInventorySafely()) {
            String page = "F".equals(item.type) ? "Finished Goods" : "Raw Materials";
            suggestions.add(new TowHitchCore.SearchSuggestion(
                    item.itemName + "  \u00B7  " + page, item.itemName, page));
        }
        try {
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                String page = "PENDING".equals(order.status) || "READY".equals(order.status)
                        ? "Customer Orders" : "Customer Order Logs";
                suggestions.add(new TowHitchCore.SearchSuggestion(
                        order.orderId + "  \u00B7  " + order.customerName + " \u2014 "
                                + order.productName + "  \u00B7  " + page,
                        order.orderId, page));
            }
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
        }
        try {
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                String page = "PENDING".equals(request.status)
                        ? "Stock Requests" : "Stock Order Logs";
                suggestions.add(new TowHitchCore.SearchSuggestion(
                        request.requestId + "  \u00B7  " + request.materialName + " \u2014 "
                                + request.requestedBy + "  \u00B7  " + request.status
                                + " Stock Request",
                        request.materialName, page));
            }
        } catch (IOException e) {
            showLoadError("stock_requests.txt", e);
        }
        try {
            for (TowHitchCore.StaffAccount account : TowHitchCore.loadStaffAccounts()) {
                suggestions.add(new TowHitchCore.SearchSuggestion(
                        account.displayName + "  \u00B7  @" + account.username
                                + "  \u00B7  Crew Accounts",
                        account.displayName, "Crew Accounts"));
            }
        } catch (IOException e) {
            showLoadError("staff_accounts.txt", e);
        }
        try {
            for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
                suggestions.add(new TowHitchCore.SearchSuggestion(
                        entry.itemName + "  \u00B7  " + entry.deletedBy + "  \u00B7  Trash",
                        entry.itemName, "Trash"));
            }
        } catch (IOException e) {
            showLoadError("trash_bin.txt", e);
        }
        return suggestions;
    }

    private void performGlobalSearch(String query, String routeHint) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isEmpty()) return;
        searchHighlightName = normalized;
        String page = routeHint;
        if (page == null || page.isEmpty()) {
            page = detectGlobalSearchPage(normalized);
        }
        if (page == null) {
            JOptionPane.showMessageDialog(frame,
                    "No matching record was found for \"" + normalized + "\".",
                    "Search", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rowQuery = searchRowQuery(normalized, page);
        navigate(page);
        SwingUtilities.invokeLater(() -> TowHitchCore.scrollAndPulseSearchResult(
                frame.getContentPane(), rowQuery, theme));
    }

    private String searchRowQuery(String query, String page) {
        if ("Stock Requests".equals(page) || "Stock Order Logs".equals(page)) {
            try {
                for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                    if (request.requestId.toLowerCase(java.util.Locale.ROOT)
                            .contains(query.toLowerCase(java.util.Locale.ROOT))) {
                        return request.materialName;
                    }
                }
            } catch (IOException e) {
                showLoadError("stock_requests.txt", e);
            }
        }
        return query;
    }

    private String detectGlobalSearchPage(String query) {
        List<TowHitchCore.CustomerOrder> orders = new ArrayList<>();
        try {
            orders = TowHitchCore.loadCustomerOrders();
        } catch (IOException e) {
            showLoadError("customer_orders.txt", e);
        }
        for (TowHitchCore.CustomerOrder order : orders) {
            if (matchesSearchTerm(query, order.orderId, order.customerName, order.productName)) {
                return "PENDING".equals(order.status) || "READY".equals(order.status)
                        ? "Customer Orders" : "Customer Order Logs";
            }
        }

        try {
            for (TowHitchCore.StaffAccount account : TowHitchCore.loadStaffAccounts()) {
                if (matchesSearchTerm(query, account.displayName, account.username)) {
                    return "Crew Accounts";
                }
            }
        } catch (IOException e) {
            showLoadError("staff_accounts.txt", e);
        }

        for (TowHitchCore.InventoryItem item : loadInventorySafely()) {
            if (matchesSearchTerm(query, item.itemName)) {
                return "F".equals(item.type) ? "Finished Goods" : "Raw Materials";
            }
        }

        try {
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                if (matchesSearchTerm(query, request.requestId, request.materialName,
                        request.requestedBy)) {
                    return "PENDING".equals(request.status)
                            ? "Stock Requests" : "Stock Order Logs";
                }
            }
        } catch (IOException e) {
            showLoadError("stock_requests.txt", e);
        }

        try {
            for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
                if (matchesSearchTerm(query, entry.itemName, entry.deletedBy)) {
                    return "Trash";
                }
            }
        } catch (IOException e) {
            showLoadError("trash_bin.txt", e);
        }
        return null;
    }

    private boolean matchesSearchTerm(String query, String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase(java.util.Locale.ROOT)
                    .contains(query.toLowerCase(java.util.Locale.ROOT))) return true;
        }
        return false;
    }

    private void refreshApplication() {
        buildApplication();
    }

    private void createBackup() {
        try {
            String stamp = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path backupDirectory = Paths.get("backups").resolve(stamp).toAbsolutePath();
            Files.createDirectories(backupDirectory);
            String[] files = {
                    "users.txt",
                    "inventory_data.txt",
                    "stock_requests.txt",
                    "customer_orders.txt",
                    "history_logs.txt",
                    "production_logs.txt"
            };
            for (String fileName : files) {
                Path source = Paths.get(fileName).toAbsolutePath();
                if (Files.isRegularFile(source)) {
                    Files.copy(source, backupDirectory.resolve(fileName),
                            StandardCopyOption.REPLACE_EXISTING);
                }
            }
            JOptionPane.showMessageDialog(frame,
                    "Backup created at:\n" + backupDirectory,
                    "Data Backup", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to create backup: " + e.getMessage(),
                    "Data Backup", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void logout() {
        activeUser = null;
        currentPage = "Dashboard";
        showLogin();
    }

    private List<TowHitchCore.InventoryItem> loadInventorySafely() {
        try {
            return TowHitchCore.loadInventory();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to load inventory_data.txt: " + e.getMessage(),
                    "Inventory Error", JOptionPane.ERROR_MESSAGE);
            return new ArrayList<>();
        }
    }

    private List<String> inventoryNames(boolean finishedGoods) {
        List<String> names = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : loadInventorySafely()) {
            if (("F".equals(item.type)) == finishedGoods) names.add(item.itemName);
        }
        return names;
    }

    private int countPendingStockRequests() {
        try {
            int count = 0;
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                if ("PENDING".equals(request.status)) {
                    count++;
                }
            }
            return count;
        } catch (IOException e) {
            return 0;
        }
    }

    private int countPendingCustomerOrders() {
        try {
            int count = 0;
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                if ("PENDING".equals(order.status)) {
                    count++;
                }
            }
            return count;
        } catch (IOException e) {
            return 0;
        }
    }

    private int countPendingLines(String fileName) {
        Path file = Paths.get(fileName).toAbsolutePath();
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        try {
            int count = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    count++;
                }
            }
            return count;
        } catch (IOException e) {
            return 0;
        }
    }

    private static final class HistoryLogRecord {
        private final String message;
        private final String display;
        private final String date;
        private final String time;

        private HistoryLogRecord(String message, String display, String date, String time) {
            this.message = message;
            this.display = display;
            this.date = date;
            this.time = time;
        }
    }

}
