import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Dialog;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JScrollBar;
import javax.swing.JViewport;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class StaffApp {
    private static final Color GREEN = new Color(0x2E6F40);
    private static final Color GREEN_HOVER = new Color(0x245832);
    private static final Color RED = new Color(0xA63A3A);
    private static final Color RED_HOVER = new Color(0x8C2E2E);
    private static final int[] UNFINISHED_COLUMNS = {120, -1, 90};
    private static final int[] REQUEST_COLUMNS = {112, -1, 78, 126, 128, 166};
    private static final int[] ORDER_COLUMNS = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    private static final double[] ORDER_COLUMN_WEIGHTS = {
        .06, .06, .10, .04, .08, .08, .08, .07, .07, .36
    };
    private static final int[] TRASH_COLUMNS = {-1, 100, 50, 100, 110, 72, 240};
    private static final int[] STOCK_LOG_COLUMNS = {100, -1, 70, 150, 140, 180};
    private static final int[] CUSTOMER_LOG_COLUMNS = {90, 100, 65, 100, 150, 110, 150};
    private static final int[] ACTIVITY_LOG_COLUMNS = {-1, 80, 150, 180};
    private static final int[] MATERIAL_LOG_COLUMNS = {-1, 150, 80, 150, 180};
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TowHitchCore.ThemeController theme = new TowHitchCore.ThemeController();
    private final BufferedImage eyeUnhideIcon = loadPasswordEyeIcon("eyeunhide_icon");
    private final BufferedImage eyeHideIcon = loadPasswordEyeIcon("eyehide_icon");
    private final ImageIcon lightWallpaper = TowHitchCore.loadImageAsset("securitybg_light.jpg");
    private final ImageIcon darkWallpaper = TowHitchCore.loadImageAsset("securitybg_dark.jpg");
    private final ImageIcon loginLogo = TowHitchCore.loadScaledLoginLogo("logo_darknlight.png", 64);
    private final ImageIcon sidebarLogoLight = TowHitchCore.loadImageAsset("sidebar_logo_light.png");
    private final ImageIcon sidebarLogoDark = TowHitchCore.loadImageAsset("sidebar_logo_dark.png");
    private final ImageIcon dashboardIcon = TowHitchCore.loadScaledImageAsset("dashboard_icon.png", 20, 20);
    private final ImageIcon inventoryIcon = TowHitchCore.loadScaledImageAsset("inventory_icon.png", 20, 20);
    private final ImageIcon productionIcon = TowHitchCore.loadScaledImageAsset("production_icon.png", 20, 20);
    private final ImageIcon historyIcon = TowHitchCore.loadScaledImageAsset("history_icon.png", 20, 20);
    private final ImageIcon notificationIcon = TowHitchCore.loadScaledImageAsset("notification_icon.png", 18, 18);
    private final ImageIcon settingsIcon = TowHitchCore.loadScaledImageAsset("settings_icon.png", 18, 18);
    private final String[] pages = {"Dashboard", "Inventory", "Unfinished Goods",
            "Finished Goods", "Production", "Stock Requests", "Customer Orders",
            "History / Archive", "Product Logs", "Stock Order Logs",
            "Material Consumption", "Customer Order Logs", "Trash"};
    private JFrame frame;
    private JPanel pageHost;
    private JPanel sidebarPanel;
    private TowHitchCore.FlatIconButton headerMenuButton;
    private JPanel topBar;
    private Timer sidebarAnimation;
    private int sidebarWidth = 255;
    private TowHitchCore.UserAccount activeUser;
    private String currentStaffName = "";
    private String currentDisplayName = "";
    private String currentPage = "Dashboard";
    private String searchText = "";
    private boolean sidebarVisible = true;
    private boolean inventoryExpanded;
    private boolean inventoryParentSelected;
    private boolean historyExpanded;
    private boolean historyParentSelected;
    private boolean compactView;
    private boolean notificationAlerts = true;
    private boolean autoRefreshInventory = true;
    private boolean lowStockPopUpAlerts = true;
    private boolean orderRequestNotifications = true;
    private boolean confirmBeforeDeleting = true;
    private boolean trashSelectionMode;
    private String inventoryHighlightName = "";
    private final Set<String> selectedTrashEntryIds = new HashSet<>();
    private LoginBackgroundPanel loginRoot;
    private JLabel loginTitle;
    private JLabel loginSubtitle;
    private JLabel loginMessage;
    private JLabel loginUsernameError;
    private JLabel loginFooter;
    private JLabel loginBadge;
    private JButton registerStaffButton;
    private javax.swing.JWindow notificationPopup;
    private javax.swing.JWindow profilePopup;
    private TowHitchCore.AnchoredPopover anchoredPopover;
    private TowHitchCore.ProfileButton profileButton;
    private String profilePopupView = "main";
    private JPopupMenu notificationActionMenu;
    private JButton notificationActionAnchor;
    private java.awt.event.AWTEventListener notificationMenuToggleListener;
    private boolean suppressNotificationActionClick;
    private TowHitchCore.FlatIconButton notificationButton;
    private final Set<String> readNotificationIds = new HashSet<>();
    private boolean notificationsUnreadOnly;
    private static final class NotificationRowView {
        private final TowHitchCore.SystemNotification notification;
        private final JPanel row;
        private final JPanel card;
        private final JLabel dot;
        private final JLabel label;
        private final boolean newSection;

        private NotificationRowView(TowHitchCore.SystemNotification notification,
                                     JPanel row, JPanel card, JLabel dot, JLabel label,
                                     boolean newSection) {
            this.notification = notification;
            this.row = row;
            this.card = card;
            this.dot = dot;
            this.label = label;
            this.newSection = newSection;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StaffApp().start());
    }

    private JLabel customerOrderStockNote(String productName, int currentOnHand) {
        try {
            long totalActiveOrderedQty = 0;
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                if (TowHitchCore.isActiveCustomerOrderStatus(order.status)) {
                    for (TowHitchCore.OrderItem item : order.orderItems) {
                        if (item.productName.equalsIgnoreCase(productName)) {
                            totalActiveOrderedQty += item.quantity;
                        }
                    }
                }
            }
            long neededToProduce = Math.max(0L, totalActiveOrderedQty - currentOnHand);
            if (neededToProduce > 0) {
                return textLabel("\u2022 " + neededToProduce + "x customer order",
                        11, false, theme.isDark()
                                ? new Color(0xD18A82) : new Color(0xA63A3A));
            }
            if (currentOnHand > 0) {
                return textLabel("\u2022 " + currentOnHand + "x " + productName
                        + " on hand", 11, false, theme.isDark()
                                ? new Color(0xB6D1BB) : new Color(0x52785A));
            }
            return null;
        } catch (IOException e) {
            showDataError("Unable to load customer orders for production reminders", e);
            return null;
        }
    }

    private void start() {
        try {
            TowHitchCore.ensureUsersFile();
            TowHitchCore.loadInventory();
            TowHitchCore.loadStockRequests();
            TowHitchCore.loadCustomerOrders();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Unable to initialize portal data: "
                    + e.getMessage(), "Startup Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        frame = new JFrame("Staff Portal | Tow Hitch by 5-21");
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
        loginRoot = root;
        JPanel card = new GlassLoginCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(36, 36, 32, 36));
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        JLabel logo = new JLabel(loginLogoForTheme(), SwingConstants.CENTER);
        loginBadge = logo;
        logo.setPreferredSize(new Dimension(64, 64));
        loginRow(content, logo, 0, 0, 12);
        loginTitle = loginHeading("Welcome, Crew", 34, true);
        loginRow(content, loginTitle, 1, 0, 6);
        loginSubtitle = loginHeading(
                "Access production tools and submit restock requests.", 15, false);
        loginRow(content, loginSubtitle, 2, 0, 26);
        JTextField crewName = loginField("Enter your username");
        JPasswordField password = loginPassword("Enter password");
        JPanel passwordInput = wrapPasswordFieldWithEyeToggle(password);
        JCheckBox rememberMe = new JCheckBox("Remember me");
        rememberMe.setOpaque(false);
        rememberMe.setFont(new Font("SansSerif", Font.PLAIN, 13));
        rememberMe.setForeground(theme.isDark() ? new Color(0xE2DDD8) : new Color(0x625E5C));
        rememberMe.setFocusPainted(false);
        rememberMe.setContentAreaFilled(false);
        rememberMe.setBorderPainted(false);
        rememberMe.setRolloverEnabled(true);
        RememberMeCheckboxIcon rememberIcon = new RememberMeCheckboxIcon();
        rememberMe.setIcon(rememberIcon);
        rememberMe.setSelectedIcon(rememberIcon);
        rememberMe.setIconTextGap(8);
        loginRow(content, loginLabel("Username"), 3, 0, 6);
        loginRow(content, crewName, 4, 0, 2);
        loginUsernameError = loginValidationLabel();
        loginRow(content, loginUsernameError, 5, 0, 10);
        loginRow(content, loginLabel("Password"), 6, 0, 6);
        loginRow(content, passwordInput, 7, 0, 2);
        JPanel rememberRow = new JPanel(new BorderLayout());
        rememberRow.setOpaque(false);
        rememberRow.setPreferredSize(new Dimension(395, rememberMe.getPreferredSize().height));
        rememberRow.setMinimumSize(rememberRow.getPreferredSize());
        rememberRow.setMaximumSize(rememberRow.getPreferredSize());
        rememberRow.add(rememberMe, BorderLayout.WEST);
        JButton forgotPassword = new JButton("Forgot password?");
        forgotPassword.setFont(new Font("SansSerif", Font.PLAIN, 12));
        forgotPassword.setForeground(theme.isDark()
                ? new Color(0xD6C1A3) : new Color(0x7C5B32));
        forgotPassword.setOpaque(false);
        forgotPassword.setContentAreaFilled(false);
        forgotPassword.setBorderPainted(false);
        forgotPassword.setFocusPainted(false);
        forgotPassword.setMargin(new Insets(0, 0, 0, 0));
        forgotPassword.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        forgotPassword.addActionListener(event ->
                TowHitchCore.showPasswordResetDialog(frame, theme, "STAFF"));
        rememberRow.add(forgotPassword, BorderLayout.EAST);
        loginRow(content, rememberRow, 9, 0, 10);
        try {
            installRememberedLoginAutocomplete("STAFF", crewName, password, rememberMe);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to load saved accounts: " + e.getMessage(),
                    "Remember Me", JOptionPane.WARNING_MESSAGE);
        }
        loginMessage = loginValidationLabel();
        loginRow(content, loginMessage, 8, 0, 10);
        TowHitchCore.RoundedButton signIn = new TowHitchCore.RoundedButton(
                "Log in", theme.primaryButton(), Color.WHITE, 12, theme);
        signIn.setFont(new Font("SansSerif", Font.BOLD, 14));
        signIn.setPreferredSize(new Dimension(395, 44));
        signIn.setMinimumSize(new Dimension(395, 44));
        signIn.setMaximumSize(new Dimension(395, 44));
        signIn.addActionListener(event -> authenticate(crewName, password, rememberMe));
        password.addActionListener(event -> authenticate(crewName, password, rememberMe));
        loginRow(content, signIn, 10, 0, 14);
        JButton register = new JButton("Create Staff Account");
        register.setFont(new Font("SansSerif", Font.BOLD, 13));
        register.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
        register.setOpaque(false);
        register.setContentAreaFilled(false);
        register.setBorderPainted(false);
        register.setFocusPainted(false);
        register.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        register.setRolloverEnabled(true);
        registerStaffButton = register;
        updateRegisterStaffLinkColor(false);
        register.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) {
                updateRegisterStaffLinkColor(true);
            }

            @Override public void mouseExited(MouseEvent event) {
                updateRegisterStaffLinkColor(false);
            }
        });
        register.addActionListener(event -> openStaffRegistrationDialog());
        register.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        loginRow(content, register, 11, 0, 0);
        content.setPreferredSize(new Dimension(395, content.getPreferredSize().height));
        JPanel centeredContent = centerLoginContent(content);
        card.add(centeredContent);
        loginFooter = loginHeading("Tow Hitch by 5-21 | Staff Portal", 16, false);
        loginFooter.setHorizontalAlignment(SwingConstants.CENTER);
        loginFooter.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        loginFooter.setPreferredSize(new Dimension(394, 42));
        loginFooter.setMaximumSize(new Dimension(394, 42));
        card.add(Box.createVerticalStrut(24));
        card.add(loginFooter);
        card.setPreferredSize(new Dimension(468,
                centeredContent.getPreferredSize().height + 24 + 42 + 36 + 32 + 15));
        root.setContent(card, new ThemeSwitchButton());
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

    private void loginRow(JPanel panel, Component component, int row, int top, int bottom) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        boolean formLabel = component instanceof JLabel
                && ((JLabel) component).getHorizontalAlignment() == SwingConstants.LEFT;
        boolean fixedControl = component instanceof JTextField
                || component instanceof JPasswordField
                || component instanceof JButton
                        && component.getPreferredSize().width == 395;
        c.weightx = fixedControl || formLabel ? 0 : 1;
        c.fill = fixedControl || formLabel
                ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
        c.anchor = fixedControl || formLabel
                ? GridBagConstraints.WEST : GridBagConstraints.CENTER;
        c.insets = new Insets(top, 0, bottom, 0);
        panel.add(component, c);
    }

    private JLabel loginValidationLabel() {
        JLabel label = new JLabel(" ", SwingConstants.LEFT);
        label.setFont(new Font("SansSerif", Font.PLAIN, 11));
        label.setForeground(theme.danger());
        label.setPreferredSize(new Dimension(395, 16));
        label.setMinimumSize(new Dimension(395, 16));
        label.setMaximumSize(new Dimension(395, 16));
        return label;
    }

    private JLabel loginHeading(String text, int size, boolean bold) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
        return label;
    }

    private JLabel loginLabel(String text) {
        JLabel label = loginHeading(text, 21, true);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        label.setPreferredSize(new Dimension(395, 27));
        label.setMinimumSize(new Dimension(395, 27));
        label.setMaximumSize(new Dimension(395, 27));
        return label;
    }

    private JTextField loginField(String placeholder) {
        return new LoginTextField(placeholder);
    }

    private JPasswordField loginPassword(String placeholder) {
        return new LoginPasswordField(placeholder, true);
    }

    private ImageIcon loginLogoForTheme() {
        return TowHitchCore.loadTintedIcon(loginLogo, 64,
                theme.isDark() ? Color.WHITE : new Color(0x1C1B19));
    }

    private JPanel wrapPasswordFieldWithEyeToggle(JPasswordField pwdField) {
        return new PasswordEyeField(pwdField);
    }

    private void installRememberedLoginAutocomplete(String portal, JTextField usernameField,
                                                     JPasswordField passwordField,
                                                     JCheckBox rememberCheckbox)
            throws IOException {
        List<TowHitchCore.RememberedLogin> accounts =
                TowHitchCore.loadRememberedLogins(portal);
        if (accounts.isEmpty()) return;

        Map<String, TowHitchCore.RememberedLogin> accountByUsername = new HashMap<>();
        for (TowHitchCore.RememberedLogin account : accounts) {
            accountByUsername.put(account.username.toLowerCase(Locale.ROOT), account);
        }
        javax.swing.DefaultListModel<String> model = new javax.swing.DefaultListModel<>();
        javax.swing.JList<String> suggestions = new javax.swing.JList<>(model);
        suggestions.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        suggestions.setFont(new Font("SansSerif", Font.PLAIN, 13));
        suggestions.setBackground(new Color(0xFAF8F4));
        suggestions.setForeground(new Color(0x1C1B19));
        suggestions.setFixedCellHeight(32);
        suggestions.setCellRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, selected, focused);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
                label.setBackground(selected ? new Color(0xF4F0E8) : new Color(0xFAF8F4));
                label.setForeground(new Color(0x1C1B19));
                return label;
            }
        });
        JScrollPane scroll = new JScrollPane(suggestions);
        configureSlimScrollbars(scroll);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(new Color(0xFAF8F4));
        card.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(new Color(0xE2DDD3), 10),
                BorderFactory.createEmptyBorder(3, 3, 3, 3)));
        card.add(scroll, BorderLayout.CENTER);
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createEmptyBorder());
        popup.setOpaque(false);
        popup.setFocusable(false);
        popup.add(card);

        boolean[] updating = {false};
        boolean[] isSelectingSuggestion = {false};
        String[] typedUsername = {usernameField.getText()};
        int[] previewIndex = {-1};
        Runnable restorePreview = () -> {
            if (previewIndex[0] < 0) return;
            updating[0] = true;
            usernameField.putClientProperty("rememberedLoginPreview", Boolean.FALSE);
            passwordField.putClientProperty("rememberedLoginPreview", Boolean.FALSE);
            usernameField.setText(typedUsername[0]);
            usernameField.setForeground(new Color(0x1C1B19));
            passwordField.setText("");
            passwordField.setForeground(new Color(0x1C1B19));
            updating[0] = false;
            previewIndex[0] = -1;
            suggestions.clearSelection();
        };
        Runnable updateSuggestions = () -> {
            if (updating[0]) return;
            typedUsername[0] = usernameField.getText();
            String prefix = typedUsername[0].trim().toLowerCase(Locale.ROOT);
            model.clear();
            if (prefix.isEmpty()) {
                popup.setVisible(false);
                return;
            }
            for (TowHitchCore.RememberedLogin account : accounts) {
                if (account.username.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    model.addElement(account.username);
                }
            }
            if (model.isEmpty() || !usernameField.isShowing()) {
                popup.setVisible(false);
                return;
            }
            int height = Math.min(160, model.size() * suggestions.getFixedCellHeight() + 6);
            scroll.setPreferredSize(new Dimension(usernameField.getWidth(), height));
            popup.setPopupSize(usernameField.getWidth(), height + 8);
            if (!popup.isVisible()) popup.show(usernameField, 0, usernameField.getHeight());
        };
        usernameField.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                if (updating[0]) return;
                typedUsername[0] = usernameField.getText();
                usernameField.putClientProperty("rememberedLoginPreview", Boolean.FALSE);
                passwordField.putClientProperty("rememberedLoginPreview", Boolean.FALSE);
                usernameField.setForeground(new Color(0x1C1B19));
                passwordField.setForeground(new Color(0x1C1B19));
                passwordField.setText("");
                rememberCheckbox.setSelected(false);
                SwingUtilities.invokeLater(updateSuggestions);
            }

            @Override public void insertUpdate(DocumentEvent event) { changed(); }
            @Override public void removeUpdate(DocumentEvent event) { changed(); }
            @Override public void changedUpdate(DocumentEvent event) { changed(); }
        });
        suggestions.addMouseListener(new java.awt.event.MouseAdapter() {
            private void preview(java.awt.event.MouseEvent event) {
                int index = suggestions.locationToIndex(event.getPoint());
                java.awt.Rectangle bounds = index < 0 ? null
                        : suggestions.getCellBounds(index, index);
                if (bounds == null || !bounds.contains(event.getPoint())) {
                    restorePreview.run();
                    return;
                }
                if (previewIndex[0] == index) {
                    suggestions.setSelectedIndex(index);
                    return;
                }
                if (previewIndex[0] >= 0) restorePreview.run();
                suggestions.setSelectedIndex(index);
                typedUsername[0] = usernameField.getText();
                TowHitchCore.RememberedLogin account = accountByUsername.get(
                        model.getElementAt(index).toLowerCase(Locale.ROOT));
                if (account == null) return;
                updating[0] = true;
                usernameField.putClientProperty("rememberedLoginPreview", Boolean.TRUE);
                passwordField.putClientProperty("rememberedLoginPreview", Boolean.TRUE);
                usernameField.setText(account.username);
                passwordField.setText(account.password);
                usernameField.setForeground(new Color(0x78726A));
                passwordField.setForeground(new Color(0x78726A));
                updating[0] = false;
                previewIndex[0] = index;
            }

            @Override public void mouseEntered(java.awt.event.MouseEvent event) {
                preview(event);
            }
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                preview(event);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent event) {
                restorePreview.run();
            }
            @Override public void mousePressed(java.awt.event.MouseEvent event) {
                int index = suggestions.locationToIndex(event.getPoint());
                java.awt.Rectangle bounds = index < 0 ? null
                        : suggestions.getCellBounds(index, index);
                if (bounds == null || !bounds.contains(event.getPoint())) return;
                TowHitchCore.RememberedLogin account = accountByUsername.get(
                        model.getElementAt(index).toLowerCase(Locale.ROOT));
                if (account == null) return;
                isSelectingSuggestion[0] = true;
                updating[0] = true;
                usernameField.putClientProperty("rememberedLoginPreview", Boolean.FALSE);
                passwordField.putClientProperty("rememberedLoginPreview", Boolean.FALSE);
                usernameField.setText(account.username);
                passwordField.setText(account.password);
                usernameField.setForeground(new Color(0x1C1B19));
                passwordField.setForeground(new Color(0x1C1B19));
                rememberCheckbox.setSelected(true);
                updating[0] = false;
                previewIndex[0] = -1;
                popup.setVisible(false);
                typedUsername[0] = account.username;
                event.consume();
                SwingUtilities.invokeLater(() -> isSelectingSuggestion[0] = false);
            }
        });
        usernameField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusLost(java.awt.event.FocusEvent event) {
                Timer closePopup = new Timer(150, closeEvent -> {
                    if (!isSelectingSuggestion[0]) {
                        restorePreview.run();
                        popup.setVisible(false);
                    }
                });
                closePopup.setRepeats(false);
                closePopup.start();
            }
        });
    }

    private static BufferedImage loadPasswordEyeIcon(String iconName) {
        String[] extensions = {"", ".png", ".jpg", ".jpeg", ".webp"};
        File[] directories = {new File("."), new File("icons")};
        for (File directory : directories) {
            File[] files = directory.listFiles();
            if (files == null) continue;
            for (File file : files) {
                if (!file.isFile()) continue;
                boolean matches = false;
                for (String extension : extensions) {
                    if (file.getName().equalsIgnoreCase(iconName + extension)) {
                        matches = true;
                        break;
                    }
                }
                if (!matches) continue;
                try {
                    BufferedImage source = ImageIO.read(file);
                    if (source == null) {
                        System.err.println("Unable to decode password eye icon: "
                                + file.getPath());
                        continue;
                    }
                    BufferedImage transparent = new BufferedImage(
                            source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    for (int y = 0; y < source.getHeight(); y++) {
                        for (int x = 0; x < source.getWidth(); x++) {
                            int pixel = source.getRGB(x, y);
                            int red = (pixel >>> 16) & 0xFF;
                            int green = (pixel >>> 8) & 0xFF;
                            int blue = pixel & 0xFF;
                            transparent.setRGB(x, y,
                                    red > 230 && green > 230 && blue > 230
                                            ? 0 : pixel);
                        }
                    }
                    BufferedImage scaled = new BufferedImage(
                            18, 18, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = scaled.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.setRenderingHint(RenderingHints.KEY_RENDERING,
                            RenderingHints.VALUE_RENDER_QUALITY);
                    g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                            RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
                    g.drawImage(transparent, 0, 0, 18, 18, null);
                    g.dispose();
                    return scaled;
                } catch (IOException e) {
                    System.err.println("Unable to read password eye icon "
                            + file.getPath() + ": " + e.getMessage());
                }
            }
        }
        System.err.println("Password eye icon not found: " + iconName
                + " (searched workspace root and icons/)");
        return null;
    }

    private static BufferedImage tintPasswordEyeIcon(BufferedImage source, Color tint) {
        BufferedImage tinted = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        int rgb = tint.getRGB() & 0x00FFFFFF;
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 18; x++) {
                int alpha = (source.getRGB(x, y) >>> 24) & 0xFF;
                tinted.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return tinted;
    }

    private class PasswordEyeField extends JPanel {
        private static final long serialVersionUID = 1L;
        private final JPasswordField field;

        private PasswordEyeField(JPasswordField field) {
            this.field = field;
            setLayout(new BorderLayout(4, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 4));
            field.setEchoChar('\u2022');
            add(field, BorderLayout.CENTER);
            add(new PasswordEyeButton(field, theme, eyeUnhideIcon, eyeHideIcon),
                    BorderLayout.EAST);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            boolean loginStyle = Boolean.TRUE.equals(
                    field.getClientProperty("loginPasswordField"));
            Color fill = loginStyle
                    ? (theme.isDark() ? new Color(0xB6B1AA) : new Color(0xF4EFE6))
                    : theme.input();
            Color outline = theme.isDark()
                    ? new Color(0x383C45) : new Color(0xD6D0C4);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(outline);
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }

        @Override public Dimension getPreferredSize() {
            return field.getPreferredSize();
        }
        @Override public Dimension getMinimumSize() {
            return field.getMinimumSize();
        }
        @Override public Dimension getMaximumSize() {
            return field.getMaximumSize();
        }
    }

    private static final class PasswordEyeButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final JPasswordField field;
        private final TowHitchCore.ThemeController theme;
        private final BufferedImage eyeUnhideIcon;
        private final BufferedImage eyeHideIcon;

        private PasswordEyeButton(JPasswordField field, TowHitchCore.ThemeController theme,
                                  BufferedImage eyeUnhideIcon, BufferedImage eyeHideIcon) {
            this.field = field;
            this.theme = theme;
            this.eyeUnhideIcon = eyeUnhideIcon;
            this.eyeHideIcon = eyeHideIcon;
            setPreferredSize(new Dimension(38, 28));
            setMinimumSize(new Dimension(38, 28));
            setMaximumSize(new Dimension(38, 28));
            setToolTipText("Show password");
            setFocusable(false);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setMargin(new Insets(0, 0, 0, 0));
            setRolloverEnabled(true);
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            addActionListener(event -> {
                boolean isHidden = field.getEchoChar() != 0;
                field.setEchoChar(isHidden ? (char) 0 : '\u2022');
                setToolTipText(isHidden ? "Hide password" : "Show password");
                field.repaint();
                field.requestFocusInWindow();
                repaint();
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hidden = field.getEchoChar() != 0;
            boolean hover = getModel().isRollover();
            Color tint = theme.isDark()
                    ? (hover ? new Color(0xE8E3DA) : new Color(0xA8A298))
                    : (hover ? new Color(0x3D3934) : new Color(0x6E685F));
            BufferedImage icon = hidden ? eyeHideIcon : eyeUnhideIcon;
            int iconX = getWidth() - 20;
            int iconY = (getHeight() - 18) / 2;
            if (icon != null) {
                g.drawImage(tintPasswordEyeIcon(icon, tint), iconX, iconY, null);
            } else {
                paintFallbackPasswordEye(g, hidden, tint, iconX, iconY);
            }
            g.dispose();
        }

        private void paintFallbackPasswordEye(Graphics2D graphics, boolean hidden,
                                              Color tint, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create(x, y, 18, 18);
            g.setColor(tint);
            g.setStroke(new java.awt.BasicStroke(1.6f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            java.awt.geom.Path2D eye = new java.awt.geom.Path2D.Double();
            eye.moveTo(1, 9);
            eye.curveTo(5, 3, 13, 3, 17, 9);
            eye.curveTo(13, 15, 5, 15, 1, 9);
            g.draw(eye);
            if (hidden) {
                g.drawLine(2, 16, 16, 2);
            } else {
                g.fillOval(7, 7, 4, 4);
            }
            g.dispose();
        }
    }

    private void authenticate(JTextField crewNameField, JPasswordField password,
                              JCheckBox rememberMe) {
        try {
            loginMessage.setForeground(theme.danger());
            loginUsernameError.setForeground(theme.danger());
            loginMessage.setText(" ");
            loginUsernameError.setText(" ");
            String crewName = crewNameField.getText().trim();
            String secret = new String(password.getPassword());
            if (crewName.isEmpty() || secret.isEmpty()) {
                if (crewName.isEmpty()) {
                    loginUsernameError.setText("Username is required.");
                }
                if (secret.isEmpty()) {
                    loginMessage.setText("Password is required.");
                }
                loginMessage.getParent().revalidate();
                loginMessage.getParent().repaint();
                return;
            }

            for (TowHitchCore.StaffAccount account : TowHitchCore.loadStaffAccounts()) {
                if (account.username.equalsIgnoreCase(crewName)
                        && account.password.equals(secret)) {
                    if ("PENDING".equals(account.status)) {
                        showLoginMessage("Your staff account is still pending Admin approval.");
                        return;
                    }
                    if ("REMOVED".equals(account.status)) {
                        showLoginMessage(
                                "Your staff account access has been revoked or declined.");
                        return;
                    }
                    activeUser = new TowHitchCore.UserAccount(account.username, account.password,
                            account.displayName, "STAFF");
                    currentDisplayName = account.displayName;
                    currentStaffName = currentDisplayName;
                    rememberStaffLogin(account.username, rememberMe);
                    buildApplication();
                    return;
                }
            }
            for (TowHitchCore.UserAccount user : TowHitchCore.loadUsers()) {
                if ("STAFF".equals(user.role) && user.password.equals(secret)
                        && (user.username.equalsIgnoreCase(crewName)
                                || user.fullName.equalsIgnoreCase(crewName))) {
                    activeUser = user;
                    currentDisplayName = user.fullName;
                    currentStaffName = currentDisplayName;
                    rememberStaffLogin(user.username, rememberMe);
                    buildApplication();
                    return;
                }
            }

            showLoginMessage("Invalid username or password.");
        } catch (IOException e) {
            showLoginMessage("Unable to read staff accounts: " + e.getMessage());
        }
    }

    private void rememberStaffLogin(String username, JCheckBox rememberMe) {
        if (!rememberMe.isSelected()) return;
        try {
            TowHitchCore.rememberLogin("STAFF", username);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame,
                    "Login succeeded, but this account could not be remembered: "
                            + e.getMessage(),
                    "Remember Me", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showLoginMessage(String message) {
        loginMessage.setText(message == null || message.trim().isEmpty() ? " " : message);
        loginMessage.setVisible(true);
        java.awt.Container card = SwingUtilities.getAncestorOfClass(GlassLoginCard.class,
                loginMessage);
        if (card != null) {
            card.setPreferredSize(new Dimension(468,
                    card.getLayout().preferredLayoutSize(card).height + 15));
        }
        loginMessage.getParent().revalidate();
        loginMessage.getParent().repaint();
    }

    private void openStaffRegistrationDialog() {
        JDialog dialog = themedDialog("Create Staff Account", 460, 370, true);
        JPanel content = dialogContent();
        JTextField displayName = registrationTextField("Enter display name");
        JTextField username = registrationTextField("Enter username");
        JPasswordField password = registrationPasswordField("Enter password");
        JPasswordField confirmPassword = registrationPasswordField("Confirm password");
        addFormRow(content, "Display Name", displayName);
        addFormRow(content, "Username", username);
        addFormRow(content, "Password", wrapPasswordFieldWithEyeToggle(password));
        addFormRow(content, "Confirm Password",
                wrapPasswordFieldWithEyeToggle(confirmPassword));
        dialog.add(content, BorderLayout.CENTER);

        JPanel actions = dialogActions();
        TowHitchCore.RoundedButton cancel = actionButton(
                "Cancel", theme.sidebar(), theme.text());
        cancel.addActionListener(event -> dialog.dispose());
        TowHitchCore.RoundedButton submit = actionButton(
                "Submit Account", theme.primaryButton(), Color.WHITE);
        submit.addActionListener(event -> {
            String display = displayName.getText().trim();
            String login = username.getText().trim();
            String secret = new String(password.getPassword());
            String confirmation = new String(confirmPassword.getPassword());
            if (display.isEmpty() || login.isEmpty() || secret.isEmpty()) {
                error("Enter a display name, username, and password.");
                return;
            }
            if (!secret.equals(confirmation)) {
                error("Password and confirmation do not match.");
                return;
            }
            try {
                TowHitchCore.registerStaffAccount(display, display, login, secret);
                dialog.dispose();
                loginMessage.setForeground(theme.success());
                showLoginMessage(
                        "Account submitted! Waiting for Admin approval before you can log in.");
            } catch (IOException e) {
                showDataError("Unable to submit staff account", e);
            }
        });
        actions.add(cancel);
        actions.add(submit);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JTextField registrationTextField(String placeholder) {
        return new RegistrationTextField(placeholder);
    }

    private JPasswordField registrationPasswordField(String placeholder) {
        LoginPasswordField field = new LoginPasswordField(placeholder, false);
        field.setPreferredSize(new Dimension(220, 40));
        field.setMinimumSize(new Dimension(220, 40));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return field;
    }

    @SuppressWarnings("this-escape")
    private class RegistrationTextField extends TowHitchCore.RoundedTextField {
        private static final long serialVersionUID = 1L;

        private RegistrationTextField(String placeholder) {
            super(placeholder, 20, theme);
            setBorder(BorderFactory.createCompoundBorder(
                    new TowHitchCore.RoundedBorder(theme.isDark()
                            ? new Color(0x383C45) : new Color(0xDCD8CE), 12),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            setPreferredSize(new Dimension(220, 40));
            setMinimumSize(new Dimension(220, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.input());
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(theme.isDark()
                    ? new Color(0x383C45) : new Color(0xD6D0C4));
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private void buildApplication() {
        JPanel root = new GradientPanel();
        root.setLayout(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder());
        sidebarPanel = buildSidebar();
        sidebarPanel.setPreferredSize(new Dimension(sidebarVisible ? sidebarWidth : 0, 100));
        sidebarPanel.setVisible(sidebarVisible || sidebarWidth > 0);
        pageHost = new JPanel(new CardLayout());
        pageHost.setOpaque(false);
        pageHost.add(buildDashboard(), "Dashboard");
        pageHost.add(buildProductionPage(), "Production");
        pageHost.add(buildUnfinishedPage(), "Unfinished Goods");
        pageHost.add(buildFinishedGoodsReferencePage(), "Finished Goods");
        pageHost.add(buildStockRequestsPage(), "Stock Requests");
        pageHost.add(buildCustomerOrdersPage(), "Customer Orders");
        pageHost.add(buildHistoryPage("Product Logs"), "Product Logs");
        pageHost.add(buildHistoryPage("Stock Order Logs"), "Stock Order Logs");
        pageHost.add(buildHistoryPage("Material Consumption"), "Material Consumption");
        pageHost.add(buildHistoryPage("Customer Order Logs"), "Customer Order Logs");
        pageHost.add(buildTrashPage(), "Trash");
        root.add(sidebarPanel, BorderLayout.WEST);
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
        root.add(content, BorderLayout.CENTER);
        frame.setContentPane(root);
        ((CardLayout) pageHost.getLayout()).show(pageHost, currentPage);
        frame.revalidate();
        frame.repaint();
    }

    private JPanel buildSidebar() {
        TowHitchCore.RoundedPanel sidebar = new TowHitchCore.RoundedPanel(0);
        sidebar.setPreferredSize(new Dimension(255, 100));
        sidebar.setBackground(theme.sidebar());
        sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        sidebar.setLayout(new BorderLayout(0, 0));
        JPanel upper = new JPanel(new BorderLayout());
        upper.setOpaque(false);
        ImageIcon brandLogo = theme.isDark() ? sidebarLogoDark : sidebarLogoLight;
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
                searchText = "";
                currentPage = "Dashboard";
                historyParentSelected = false;
                buildApplication();
            }
        });
        if (brandLogo != null) {
            JLabel logo = new JLabel(TowHitchCore.loadScaledImageAssetFit(
                    theme.isDark() ? "sidebar_logo_dark.png" : "sidebar_logo_light.png",
                    210, 130));
            logo.setHorizontalAlignment(SwingConstants.CENTER);
            logo.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            logo.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent event) {
                    searchText = "";
                    currentPage = "Dashboard";
                    historyParentSelected = false;
                    buildApplication();
                }
            });
            logoHero.add(logo);
        }
        upper.add(logoHero, BorderLayout.NORTH);
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (String page : pages) {
            if ("Inventory".equals(page)) {
                addNavigationButton(nav, "Inventory",
                        inventoryParentSelected, inventoryIcon, 0, () -> {
                            inventoryExpanded = !inventoryExpanded;
                            inventoryParentSelected = true;
                            historyParentSelected = false;
                            buildApplication();
                        });
                continue;
            }
            if ("Unfinished Goods".equals(page) || "Finished Goods".equals(page)) {
                if (inventoryExpanded) {
                    addNavigationButton(nav, page,
                            !inventoryParentSelected && page.equals(currentPage),
                            inventoryIcon, 18, () -> navigate(page));
                }
                continue;
            }
            if ("History / Archive".equals(page)) {
                addNavigationButton(nav,
                        "History / Archive",
                        historyParentSelected, historyIcon, 0, () -> {
                            historyExpanded = !historyExpanded;
                            historyParentSelected = true;
                            inventoryParentSelected = false;
                            buildApplication();
                        });
                continue;
            }
            if ("Product Logs".equals(page)) {
                if (historyExpanded) {
                    addNavigationButton(nav, page,
                            !historyParentSelected && page.equals(currentPage), historyIcon, 18,
                            () -> navigate(page));
                }
                continue;
            }
            if ("Stock Order Logs".equals(page) || "Material Consumption".equals(page)
                    || "Customer Order Logs".equals(page)) {
                if (historyExpanded) {
                    addNavigationButton(nav, page,
                            !historyParentSelected && page.equals(currentPage), historyIcon, 18,
                            () -> navigate(page));
                }
                continue;
            }
            boolean selected = !historyParentSelected && !inventoryParentSelected
                    && page.equals(currentPage);
            Color foreground = selected ? Color.WHITE : theme.secondaryText();
            TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(page,
                    selected ? new Color(0x1C1B19) : theme.sidebar(), foreground, 12, theme);
            button.setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 13));
            button.setPreferredSize(new Dimension(231, 42));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            button.setMargin(new Insets(6, 14, 6, 14));
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            ImageIcon icon = iconFor(page);
            String customIcon = customNavigationIcon(page);
            if (customIcon != null) {
                button.setIcon(TowHitchCore.loadTintedIcon(customIcon, 20, foreground));
                button.setIconTextGap(9);
            } else if (icon != null) {
                button.setIcon(TowHitchCore.loadTintedIcon(icon, 20, foreground));
                button.setIconTextGap(9);
            }
            button.addActionListener(event -> navigate(page));
            nav.add(button);
            nav.add(Box.createVerticalStrut(6));
        }
        nav.setAlignmentX(Component.LEFT_ALIGNMENT);
        upper.add(nav, BorderLayout.CENTER);
        sidebar.add(upper, BorderLayout.CENTER);
        TowHitchCore.RoundedButton logout = new TowHitchCore.RoundedButton(
                "Logout", theme.sidebar(), theme.text(), 12, theme);
        logout.setPreferredSize(new Dimension(184, 42));
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        logout.setMargin(new Insets(6, 14, 6, 14));
        logout.setIcon(TowHitchCore.loadTintedIcon("logout_icon", 18,
                theme.isDark() ? Color.WHITE : new Color(0x3B3936)));
        logout.setIconTextGap(7);
        logout.setHorizontalAlignment(SwingConstants.CENTER);
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);
        logout.addActionListener(event -> {
            activeUser = null;
            currentStaffName = "";
            currentDisplayName = "";
            currentPage = "Dashboard";
            showLogin();
        });
        JPanel logoutHolder = new JPanel(new GridBagLayout());
        logoutHolder.setOpaque(false);
        GridBagConstraints logoutConstraints = new GridBagConstraints();
        logoutConstraints.anchor = GridBagConstraints.CENTER;
        logoutHolder.add(logout, logoutConstraints);
        sidebar.add(logoutHolder, BorderLayout.SOUTH);
        return sidebar;
    }

    private ImageIcon iconFor(String page) {
        if ("Dashboard".equals(page)) return dashboardIcon;
        if ("Production".equals(page) || "Stock Requests".equals(page)
                || "Customer Orders".equals(page)) return productionIcon;
        if ("History / Archive".equals(page)) return historyIcon;
        return inventoryIcon;
    }

    private String customNavigationIcon(String page) {
        if ("Customer Orders".equals(page)) return "customerorders_icon";
        if ("Stock Requests".equals(page)) return "stockreq_icon";
        if ("Trash".equals(page)) return "trash_icon";
        return null;
    }

    private void navigate(String page) {
        currentPage = page;
        historyParentSelected = false;
        inventoryParentSelected = false;
        buildApplication();
    }

    private void toggleSidebar() {
        sidebarVisible = !sidebarVisible;
        if (sidebarPanel == null) {
            return;
        }
        sidebarPanel.setVisible(true);
        if (sidebarAnimation != null) {
            sidebarAnimation.stop();
        }
        int target = sidebarVisible ? 255 : 0;
        int startWidth = sidebarWidth;
        long animationStart = System.nanoTime();
        int durationMillis = 170;
        topBar.revalidate();
        topBar.repaint();
        sidebarAnimation = new Timer(15, event -> {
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

    private void addNavigationButton(JPanel navigation, String text, boolean selected,
                                     ImageIcon icon, int indent, Runnable action) {
        boolean group = text.startsWith("Inventory") || text.startsWith("History / Archive");
        int rowHeight = group ? 40 : indent > 0 ? 38 : 42;
        Color foreground = selected ? Color.WHITE
                : indent > 0 ? new Color(0x78726A) : theme.secondaryText();
        TowHitchCore.RoundedButton button = group
                ? new TowHitchCore.ChevronNavigationButton(text,
                        selected ? new Color(0x1C1B19) : theme.sidebar(), foreground,
                        theme, text.startsWith("Inventory")
                                ? inventoryExpanded : historyExpanded)
                : new TowHitchCore.RoundedButton(text,
                        selected ? new Color(0x1C1B19) : theme.sidebar(),
                        foreground, 12, theme);
        button.setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 13));
        button.setPreferredSize(new Dimension(indent > 0 ? 213 : 231, rowHeight));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowHeight));
        button.setMargin(new Insets(6, 14, 6, 14));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        String submenuIcon = indent > 0 ? submenuNavigationIcon(text) : null;
        if (submenuIcon != null) {
            button.setIcon(TowHitchCore.loadTintedIcon(submenuIcon, 18, foreground));
            button.setIconTextGap(8);
        } else if (icon != null) {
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
                indent > 0 || group ? 4 : 6));
    }

    private String submenuNavigationIcon(String page) {
        if ("Unfinished Goods".equals(page)) return "unfinishedgoods_icon.png";
        if ("Finished Goods".equals(page)) return "finishedgoods_icon.png";
        if ("Product Logs".equals(page)) return "productlogs_icon.png";
        if ("Stock Order Logs".equals(page)) return "stockorderlogs_icon.png";
        if ("Material Consumption".equals(page)) return "materialconsumption_icon.png";
        if ("Customer Order Logs".equals(page)) return "customerorderlogs_icon.png";
        return null;
    }

    private boolean isHistoryPage(String page) {
        return "Product Logs".equals(page) || "Stock Order Logs".equals(page)
                || "Material Consumption".equals(page)
                || "Customer Order Logs".equals(page);
    }

    private JPanel buildTopBar() {
        TowHitchCore.RoundedPanel top = new TowHitchCore.RoundedPanel(0);
        top.setBackground(theme.panel());
        top.setLayout(new GridBagLayout());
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
        search.setPreferredSize(new Dimension(220, 32));
        search.setMinimumSize(new Dimension(100, 32));
        search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        search.setText(searchText);
        search.setOpaque(false);
        search.addActionListener(event -> performGlobalSearch(search.getText().trim(), ""));
        TowHitchCore.installSearchSuggestions(search, buildGlobalSearchSuggestions(), theme,
                suggestion -> performGlobalSearch(suggestion.query, suggestion.route));
        searchPanel.add(buildSearchLeading(), BorderLayout.WEST);
        searchPanel.add(search, BorderLayout.CENTER);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        top.add(searchPanel, constraints);

        notificationButton = new TowHitchCore.FlatIconButton(
                TowHitchCore.loadTintedIcon(notificationIcon, 18, theme.text()),
                "Notifications", theme);
        notificationButton.setIconButtonSize(24);
        notificationButton.setUnreadCount(notificationAlerts ? unreadNotificationCount() : 0);
        notificationButton.addActionListener(event -> showNotifications(notificationButton));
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

    private JPanel buildDashboard() {
        JPanel page = pageShell("Staff Dashboard",
                "Real-time overview of inventory levels, stock alerts, and active shop transactions.");
        List<TowHitchCore.InventoryItem> inventory = safeInventory();
        int lowMaterials = 0;
        int finished = 0;
        for (TowHitchCore.InventoryItem item : inventory) {
            if ("F".equals(item.type)) finished += item.quantity;
            else if (item.quantity <= item.minAlert) lowMaterials++;
        }
        int myRequests = 0;
        int pendingOrders = 0;
        try {
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                if ("PENDING".equals(request.status) && belongsToCurrentStaff(request)) {
                    myRequests++;
                }
            }
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                if (TowHitchCore.isPendingCustomerOrderStatus(order.status)) pendingOrders++;
            }
        } catch (IOException e) {
            showDataError("Unable to load dashboard transactions", e);
        }
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.add(summaryCard("Low-Stock Unfinished Goods", Integer.toString(lowMaterials)));
        cards.add(summaryCard("Finished Goods On Hand", Integer.toString(finished)));
        cards.add(summaryCard("My Pending Stock Requests", Integer.toString(myRequests)));
        cards.add(summaryCard("Pending Customer Orders", Integer.toString(pendingOrders)));
        body.add(cards, BorderLayout.NORTH);
        body.add(lowStocksCard(inventory), BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        return page;
    }

    private JPanel summaryCard(String title, String value) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.panel());
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel caption = textLabel(title, 12, false, theme.secondaryText());
        JLabel amount = textLabel(value, 28, true, theme.text());
        card.add(caption);
        card.add(Box.createVerticalStrut(12));
        card.add(amount);
        return card;
    }

    private TowHitchCore.RoundedPanel lowStocksCard(List<TowHitchCore.InventoryItem> inventory) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.panel());
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        card.setLayout(new BorderLayout(0, 10));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = textLabel("\u26A0  Low Stocks Alert", 18, true, theme.text());
        JLabel subtitle = textLabel("Items at or below their configured minimum alert level",
                12, false, theme.secondaryText());
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        card.add(heading, BorderLayout.NORTH);
        JPanel rows = verticalPanel();
        int count = 0;
        for (TowHitchCore.InventoryItem item : inventory) {
            if (!"F".equals(item.type) && item.quantity <= item.minAlert) {
                rows.add(alertRow(item));
                rows.add(Box.createVerticalStrut(5));
                count++;
            }
        }
        if (count == 0) rows.add(textLabel("No low-stock items.", 13, false, theme.success()));
        card.add(scroll(rows), BorderLayout.CENTER);
        return card;
    }

    private JPanel alertRow(TowHitchCore.InventoryItem item) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0,
                        theme.isDark() ? new Color(0x333740) : new Color(0xE5E2DC)),
                BorderFactory.createEmptyBorder(12, 4, 12, 4)));
        JLabel name = textLabel(item.itemName, 14, true, theme.text());
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        row.add(name, BorderLayout.WEST);
        JLabel quantity = textLabel(item.quantity + " stocks",
                14, true, theme.danger());
        quantity.setFont(new Font("SansSerif", Font.BOLD, 14));
        row.add(quantity, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private JPanel buildProductionPage() {
        return buildProductInventoryPage("Production", false);
    }

    private JPanel buildFinishedGoodsReferencePage() {
        return buildProductInventoryPage("Finished Goods", true);
    }

    private JPanel buildProductInventoryPage(String title, boolean readOnly) {
        JPanel panel = pageShell(title, readOnly
                ? "Finished goods inventory with live stock counts and Bill of Materials reference."
                : "Product assembly workspace with live Bill of Materials availability checks and batch production.");
        if (readOnly) {
            JPanel heading = (JPanel) panel.getComponent(0);
            TowHitchCore.RoundedButton addProduct = new TowHitchCore.RoundedButton(
                    "+ Add New Product", theme.primaryButton(), Color.WHITE, 12, theme);
            addProduct.setPreferredSize(new Dimension(190, 42));
            addProduct.addActionListener(event -> openProductDialog());
            heading.add(addProduct, BorderLayout.EAST);
        }
        JPanel rows = verticalPanel();
        try {
            TowHitchCore.syncCustomerOrderReadiness();
        } catch (IOException e) {
            showDataError("Unable to synchronize customer order readiness", e);
        }
        List<TowHitchCore.InventoryItem> inventory = safeInventory();
        Map<String, List<TowHitchCore.BOMItem>> bom;
        try {
            bom = TowHitchCore.loadBOM();
        } catch (IOException e) {
            showDataError("Unable to load BOM data", e);
            bom = new LinkedHashMap<>();
        }
        int count = 0;
        for (TowHitchCore.InventoryItem product : inventory) {
            if (!"F".equals(product.type)) continue;
            JPanel card = productionCard(product, inventory,
                    bom.getOrDefault(product.itemName, new ArrayList<>()), readOnly);
            card.setName(product.itemName);
            if (readOnly && isInventoryHighlight(product.itemName)) {
                card.setBackground(theme.isDark()
                        ? new Color(0x303A32) : new Color(0xFFF3D6));
                card.setBorder(BorderFactory.createCompoundBorder(
                        new TowHitchCore.RoundedBorder(theme.isDark()
                                ? new Color(0x65764E) : new Color(0xD6A94D), 16),
                        BorderFactory.createEmptyBorder(12, 18, 12, 18)));
            }
            rows.add(card);
            rows.add(Box.createVerticalStrut(10));
            count++;
        }
        if (count == 0) rows.add(textLabel(readOnly
                ? "No finished goods are available." : "No finished goods are available for production.", 14,
                false, theme.secondaryText()));
        JScrollPane inventoryScroll = scroll(rows);
        panel.add(sectionContainer(inventoryScroll), BorderLayout.CENTER);
        if (readOnly) scrollToInventoryHighlight(inventoryScroll, rows);
        return panel;
    }

    private JPanel productionCard(TowHitchCore.InventoryItem product,
                                  List<TowHitchCore.InventoryItem> inventory,
                                  List<TowHitchCore.BOMItem> recipe,
                                  boolean readOnly) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(16);
        card.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 16),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)));
        card.setLayout(new BorderLayout(12, 0));
        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        heading.setOpaque(false);
        heading.add(textLabel(product.itemName, 16, true, theme.text()));
        if (readOnly) {
            heading.add(textLabel("On Hand: " + product.quantity, 12, false,
                    theme.secondaryText()));
        }
        TowHitchCore.ChevronButton bomToggle = new TowHitchCore.ChevronButton(theme);
        heading.add(bomToggle);
        TowHitchCore.RoundedPanel recipeGrid = new TowHitchCore.RoundedPanel(12);
        recipeGrid.setLayout(new GridLayout(0, 3, 8, 4));
        recipeGrid.setBackground(theme.isDark() ? new Color(0x22252C) : new Color(0xF8F6F1));
        recipeGrid.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        recipeGrid.setVisible(false);
        if (recipe.isEmpty()) {
            recipeGrid.add(textLabel("No BOM recipe configured.", 12,
                    false, theme.secondaryText()));
        } else {
            for (TowHitchCore.BOMItem component : recipe) {
                boolean insufficient = true;
                for (TowHitchCore.InventoryItem material : inventory) {
                    if (!"F".equals(material.type)
                            && material.itemName.equalsIgnoreCase(component.materialName)) {
                        insufficient = material.quantity < component.quantityRequired
                                || material.quantity <= material.minAlert;
                    }
                }
                recipeGrid.add(textLabel(component.materialName + " \u00D7 "
                        + component.quantityRequired, 12, false,
                        insufficient ? theme.danger() : theme.secondaryText()));
            }
        }
        JPanel information = new JPanel(new BorderLayout(0, 8));
        information.setOpaque(false);
        information.add(heading, BorderLayout.NORTH);
        information.add(recipeGrid, BorderLayout.CENTER);
        JPanel orderNotes = new JPanel();
        orderNotes.setOpaque(false);
        orderNotes.setLayout(new BoxLayout(orderNotes, BoxLayout.Y_AXIS));
        if (!readOnly) {
            JLabel orderNote = customerOrderStockNote(product.itemName, product.quantity);
            if (orderNote != null) orderNotes.add(orderNote);
        }
        if (orderNotes.getComponentCount() > 0) information.add(orderNotes, BorderLayout.SOUTH);
        bomToggle.addActionListener(event -> {
            bomToggle.setExpanded(!bomToggle.isExpanded());
            recipeGrid.setVisible(bomToggle.isExpanded());
            card.revalidate();
            card.repaint();
        });
        card.add(information, BorderLayout.CENTER);
        JPanel statusColumn = new JPanel(new GridBagLayout());
        statusColumn.setOpaque(false);
        statusColumn.setPreferredSize(new Dimension(120, 42));
        statusColumn.setMinimumSize(new Dimension(120, 42));
        statusColumn.setMaximumSize(new Dimension(120, Integer.MAX_VALUE));
        String stockStatus = productStockStatus(product, inventory, recipe);
        statusColumn.add(new TowHitchCore.StatusPillBadge(
                stockStatus, theme));
        card.add(statusColumn, BorderLayout.WEST);
        if (!readOnly) {
            JPanel actions = new JPanel(new GridBagLayout());
            actions.setOpaque(false);
            TowHitchCore.RoundedButton produce = actionButton(
                    "Produce", GREEN, new Color(0xF8FAFC));
            produce.setPreferredSize(new Dimension(135, 34));
            boolean enough = canProduce(recipe, inventory, 1);
            produce.setText(enough ? "Produce" : "Insufficient Stock");
            produce.setEnabled(enough);
            produce.addActionListener(event -> openProductionDialog(product, recipe));
            GridBagConstraints actionConstraints = new GridBagConstraints();
            actionConstraints.anchor = GridBagConstraints.CENTER;
            actions.add(produce, actionConstraints);
            card.add(actions, BorderLayout.EAST);
        }
        return card;
    }

    private boolean canProduce(List<TowHitchCore.BOMItem> recipe,
                               List<TowHitchCore.InventoryItem> inventory, int quantity) {
        if (recipe.isEmpty() || quantity < 1) {
            return false;
        }

        Map<String, Long> needed = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        for (TowHitchCore.BOMItem component : recipe) {
            if (!validField(component.materialName) || component.quantityRequired < 1) {
                return false;
            }
            String key = component.materialName.toLowerCase(Locale.ROOT);
            needed.merge(key, (long) component.quantityRequired * quantity, Long::sum);
            names.putIfAbsent(key, component.materialName);
        }
        for (Map.Entry<String, Long> requirement : needed.entrySet()) {
            int matches = 0;
            int available = 0;
            for (TowHitchCore.InventoryItem item : inventory) {
                if (!"F".equals(item.type)
                        && item.itemName.equalsIgnoreCase(names.get(requirement.getKey()))) {
                    matches++;
                    available = item.quantity;
                }
            }
            if (matches != 1 || available < requirement.getValue()) {
                return false;
            }
        }
        return true;
    }

    private String productStockStatus(TowHitchCore.InventoryItem product,
                                      List<TowHitchCore.InventoryItem> inventory,
                                      List<TowHitchCore.BOMItem> recipe) {
        return TowHitchCore.finishedGoodsStockStatus(product, inventory, recipe);
    }

    private void openProductionDialog(TowHitchCore.InventoryItem product,
                                      List<TowHitchCore.BOMItem> recipe) {
        JDialog dialog = themedDialog("Produce " + product.itemName, 560, 500);
        JPanel content = dialogContent();
        content.setLayout(new BorderLayout(0, 14));
        JPanel quantityRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        quantityRow.setOpaque(false);
        quantityRow.add(textLabel("Quantity", 14, true, theme.text()));
        TowHitchCore.RoundedBorder.QuantityStepper quantity =
                new TowHitchCore.RoundedBorder.QuantityStepper(1, 1, 9999, theme);
        quantity.setPreferredWidth(140);
        JTextField quantityField = quantity.getTextField();
        quantityRow.add(quantity);
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(quantityRow, BorderLayout.NORTH);
        content.add(top, BorderLayout.NORTH);
        JPanel previewRows = verticalPanel();
        JScrollPane previewScroll = scroll(previewRows);
        content.add(previewScroll, BorderLayout.CENTER);
        JLabel warning = textLabel("", 12, true, theme.danger());
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(warning, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        TowHitchCore.RoundedButton cancel = actionButton("Cancel", theme.input(), theme.text());
        TowHitchCore.RoundedButton confirm = actionButton(
                "Confirm Production", GREEN, new Color(0xF8FAFC));
        buttons.add(cancel);
        buttons.add(confirm);
        bottom.add(buttons, BorderLayout.SOUTH);
        content.add(bottom, BorderLayout.SOUTH);

        Runnable refreshPreview = () -> {
            int amount = parseBatchQuantity(quantityField.getText());
            previewRows.removeAll();
            boolean sufficient = amount > 0;
            List<TowHitchCore.InventoryItem> latest;
            try {
                latest = TowHitchCore.loadInventory();
            } catch (IOException e) {
                showDataError("Unable to load current inventory", e);
                latest = new ArrayList<>();
                sufficient = false;
            }
            Map<String, Long> required = new LinkedHashMap<>();
            Map<String, String> names = new LinkedHashMap<>();
            for (TowHitchCore.BOMItem component : recipe) {
                String key = component.materialName.toLowerCase(Locale.ROOT);
                required.merge(key, (long) component.quantityRequired * Math.max(1, amount),
                        Long::sum);
                names.putIfAbsent(key, component.materialName);
            }
            for (Map.Entry<String, Long> line : required.entrySet()) {
                int matches = 0;
                int available = 0;
                for (TowHitchCore.InventoryItem item : latest) {
                    if (!"F".equals(item.type)
                            && item.itemName.equalsIgnoreCase(names.get(line.getKey()))) {
                        matches++;
                        available = item.quantity;
                    }
                }
                boolean enough = matches == 1 && available >= line.getValue();
                sufficient &= enough;
                TowHitchCore.RoundedPanel row = new TowHitchCore.RoundedPanel(10);
                row.setBackground(theme.row());
                row.setBorder(BorderFactory.createCompoundBorder(
                        new TowHitchCore.RoundedBorder(theme.isDark()
                                ? new Color(0x383C45) : new Color(0xECEAE4), 10),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10)));
                row.setLayout(new BorderLayout(10, 0));
                JLabel materialName = textLabel(names.get(line.getKey()), 13, true, theme.text());
                row.add(materialName, BorderLayout.CENTER);
                JPanel readout = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                readout.setOpaque(false);
                String stockText = matches == 1 ? "In Stock: " + available
                        : matches == 0 ? "In Stock: Missing" : "In Stock: Duplicate";
                JLabel quantities = textLabel("Required: " + line.getValue()
                        + "  \u2022  " + stockText, 12, false,
                        enough ? theme.success() : theme.danger());
                readout.add(quantities);
                row.add(readout, BorderLayout.EAST);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
                previewRows.add(row);
                previewRows.add(Box.createVerticalStrut(6));
            }
            confirm.setEnabled(sufficient && !recipe.isEmpty());
            warning.setText(sufficient ? " " : "Insufficient Unfinished Goods for this batch.");
            previewRows.revalidate();
            previewRows.repaint();
        };
        quantityField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { refreshPreview.run(); }
            @Override public void removeUpdate(DocumentEvent event) { refreshPreview.run(); }
            @Override public void changedUpdate(DocumentEvent event) { refreshPreview.run(); }
        });
        cancel.addActionListener(event -> dialog.dispose());
        confirm.addActionListener(event -> {
            int amount = parseBatchQuantity(quantityField.getText());
            if (amount < 1) {
                warning.setText("Enter a quantity of at least 1.");
                return;
            }
            if (!TowHitchCore.showModernConfirmDialog(dialog, "Confirm Production",
                    "Produce " + amount + " " + product.itemName
                            + " unit(s) and deduct the required Unfinished Goods?",
                    "Produce", false)) {
                return;
            }
            produce(product.itemName, amount);
            dialog.dispose();
        });
        refreshPreview.run();
        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private int parseBatchQuantity(String value) {
        try {
            int quantity = Integer.parseInt(value.trim());
            return quantity >= 1 && quantity <= 9999 ? quantity : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void produce(String productName, int batchQuantity) {
        if (batchQuantity < 1) return;
        try {
            TowHitchCore.produceFinishedGoods(productName, batchQuantity,
                    currentStaffName, activeUser.username);
            currentPage = "Production";
            TowHitchCore.showToast(frame, batchQuantity + " " + productName
                    + " unit(s) produced", true);
            buildApplication();
        } catch (IOException e) {
            showDataError("Unable to save production batch", e);
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
        }
    }

    private JPanel buildUnfinishedPage() {
        JPanel page = pageShell("Unfinished Goods",
                "Unfinished Goods inventory with live stock availability.");
        JPanel heading = (JPanel) page.getComponent(0);
        TowHitchCore.RoundedButton addMaterial = new TowHitchCore.RoundedButton(
                "+ Add New Material", theme.primaryButton(), Color.WHITE, 12, theme);
        addMaterial.setPreferredSize(new Dimension(190, 42));
        addMaterial.addActionListener(event -> openMaterialDialog());
        heading.add(addMaterial, BorderLayout.EAST);
        JPanel rows = verticalPanel();
        JPanel list = new JPanel(new BorderLayout(0, 7));
        list.setOpaque(false);
        JPanel columnHeader = tableHeader(new String[] {
                "Status", "Material Name", "On Hand"
        }, UNFINISHED_COLUMNS);
        JPanel data = verticalPanel();
        for (TowHitchCore.InventoryItem item : safeInventory()) {
            if ("F".equals(item.type)) continue;
            data.add(materialRow(item));
            data.add(Box.createVerticalStrut(7));
        }
        if (data.getComponentCount() == 0) data.add(textLabel("No unfinished goods found.", 13,
                false, theme.secondaryText()));
        JScrollPane dataScroll = scroll(data);
        alignHeaderToTableViewport(columnHeader, dataScroll);
        list.add(columnHeader, BorderLayout.NORTH);
        list.add(dataScroll, BorderLayout.CENTER);
        scrollToInventoryHighlight(dataScroll, data);
        rows.add(list);
        page.add(sectionContainer(rows), BorderLayout.CENTER);
        return page;
    }

    private void openMaterialDialog() {
        JDialog dialog = themedDialog("Add Material", 440, 280);
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JTextField name = new TowHitchCore.RoundedTextField(
                "Enter material name", 24, theme);
        name.setPreferredSize(new Dimension(240, 38));
        name.setMinimumSize(new Dimension(240, 38));
        TowHitchCore.RoundedBorder.QuantityStepper quantity =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        0, 0, Integer.MAX_VALUE, theme);
        TowHitchCore.RoundedBorder.QuantityStepper minAlert =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        TowHitchCore.DEFAULT_MIN_ALERT, 0, Integer.MAX_VALUE, theme);
        quantity.setPreferredWidth(140);
        minAlert.setPreferredWidth(140);
        addStaffMaterialFormRow(content, "Material Name", name, 0);
        addStaffMaterialFormRow(content, "Initial Quantity", quantity, 1);
        addStaffMaterialFormRow(content, "Minimum Alert Level", minAlert, 2);
        dialog.add(content, BorderLayout.CENTER);

        JPanel actions = dialogActions();
        actions.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        TowHitchCore.RoundedButton cancel = actionButton(
                "Cancel", theme.input(), theme.text());
        cancel.addActionListener(event -> dialog.dispose());
        TowHitchCore.RoundedButton add = actionButton(
                "Add", theme.primaryButton(), Color.WHITE);
        add.addActionListener(event -> {
            String materialName = name.getText().trim();
            if (materialName.isEmpty() || materialName.indexOf('\t') >= 0
                    || materialName.indexOf('\n') >= 0
                    || materialName.indexOf('\r') >= 0) {
                error("Enter a material name without tabs or newlines.");
                return;
            }
            int initialQuantity;
            int minimumAlert;
            try {
                initialQuantity = quantity.getValue();
                minimumAlert = minAlert.getValue();
            } catch (IllegalArgumentException e) {
                error(e.getMessage());
                return;
            }
            try {
                List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
                for (TowHitchCore.InventoryItem item : inventory) {
                    if (!"F".equals(item.type)
                            && item.itemName.equalsIgnoreCase(materialName)) {
                        error("A material with this name already exists.");
                        return;
                    }
                }
                if (!TowHitchCore.showModernConfirmDialog(dialog, "Add Material",
                        "Add " + materialName + " to Unfinished Goods?", "Add", false)) {
                    return;
                }
                inventory.add(0, new TowHitchCore.InventoryItem(
                        "R", materialName, initialQuantity, minimumAlert));
                TowHitchCore.saveInventory(inventory);
                TowHitchCore.appendHistory("Added material: " + materialName
                        + " (Qty: " + initialQuantity + ", Min Alert: "
                        + minimumAlert + ")");
                dialog.dispose();
                currentPage = "Unfinished Goods";
                inventoryHighlightName = materialName;
                buildApplication();
            } catch (IOException e) {
                showDataError("Unable to save material", e);
            }
        });
        actions.add(cancel);
        actions.add(add);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addStaffMaterialFormRow(JPanel form, String labelText,
                                         Component control, int row) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = row;
        label.anchor = GridBagConstraints.WEST;
        label.insets = new Insets(6, 0, 6, 12);
        JLabel fieldLabel = textLabel(labelText, 12, true, theme.text());
        fieldLabel.setPreferredSize(new Dimension(150, 34));
        form.add(fieldLabel, label);
        GridBagConstraints input = new GridBagConstraints();
        input.gridx = 1;
        input.gridy = row;
        input.weightx = 1;
        input.fill = GridBagConstraints.HORIZONTAL;
        input.insets = new Insets(6, 0, 6, 0);
        form.add(control, input);
    }

    private void openProductDialog() {
        JDialog dialog = themedDialog("Add Product", 560, 560);
        JPanel surface = (JPanel) dialog.getContentPane();
        Component header = surface.getComponent(0);
        surface.removeAll();
        surface.setLayout(new BorderLayout());
        ((JPanel) header).setBorder(BorderFactory.createEmptyBorder());
        surface.add(header, BorderLayout.NORTH);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(14, 8, 16, 8));
        surface.add(form, BorderLayout.CENTER);

        JTextField name = new TowHitchCore.RoundedTextField(
                "Enter product name", 24, theme);
        JTextField unitPrice = new TowHitchCore.RoundedTextField("0.00", 12, theme);
        unitPrice.setText("0.00");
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
        JPanel nameColumn = new JPanel(new BorderLayout(0, 4));
        nameColumn.setOpaque(false);
        nameColumn.add(productDialogFieldLabel("Product Name"), BorderLayout.NORTH);
        nameColumn.add(name, BorderLayout.CENTER);
        JPanel priceColumn = new JPanel(new BorderLayout(0, 4));
        priceColumn.setOpaque(false);
        priceColumn.add(productDialogFieldLabel("Unit Price (\u20B1)"), BorderLayout.NORTH);
        priceColumn.add(unitPrice, BorderLayout.CENTER);
        productFields.add(nameColumn);
        productFields.add(priceColumn);
        productFields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
        productFields.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(productFields);
        form.add(Box.createVerticalStrut(16));
        JLabel recipeHeading = textLabel("Bill of Materials (Recipe)", 12, true, theme.text());
        recipeHeading.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        recipeHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(recipeHeading);

        JPanel recipePanel = new JPanel();
        recipePanel.setOpaque(false);
        recipePanel.setLayout(new BoxLayout(recipePanel, BoxLayout.Y_AXIS));
        List<TowHitchCore.RoundedCheckBox> picks = new ArrayList<>();
        List<JTextField> customNames = new ArrayList<>();
        List<TowHitchCore.RoundedBorder.QuantityStepper> requiredQuantities =
                new ArrayList<>();
        for (TowHitchCore.InventoryItem material : safeInventory()) {
            if ("U".equals(material.type) || "R".equals(material.type)) {
                JPanel recipeRow = new JPanel(new BorderLayout(8, 0));
                recipeRow.setOpaque(false);
                TowHitchCore.RoundedCheckBox check =
                        new TowHitchCore.RoundedCheckBox(material.itemName, false, theme);
                check.setPreferredSize(new Dimension(250, 34));
                TowHitchCore.RoundedBorder.QuantityStepper required =
                        new TowHitchCore.RoundedBorder.QuantityStepper(
                                1, 1, Integer.MAX_VALUE, theme);
                JLabel perUnit = textLabel("per unit", 12, false, theme.secondaryText());
                recipeRow.add(check, BorderLayout.CENTER);
                JPanel quantityArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
                quantityArea.setOpaque(false);
                quantityArea.add(required);
                quantityArea.add(perUnit);
                recipeRow.add(quantityArea, BorderLayout.EAST);
                recipePanel.add(recipeRow);
                picks.add(check);
                customNames.add(null);
                requiredQuantities.add(required);
            }
        }
        JScrollPane recipeScroll = new JScrollPane(recipePanel);
        TowHitchCore.configureSmoothScroll(recipeScroll);
        recipeScroll.setPreferredSize(new Dimension(500, 150));
        recipeScroll.setOpaque(false);
        recipeScroll.setBackground(theme.panel());
        recipeScroll.getViewport().setOpaque(false);
        recipeScroll.getViewport().setBackground(theme.panel());
        recipeScroll.setBorder(BorderFactory.createEmptyBorder());
        recipeScroll.setViewportBorder(null);
        configureSlimScrollbars(recipeScroll);
        recipeScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(recipeScroll);
        TowHitchCore.RoundedButton addIngredient = new TowHitchCore.RoundedButton(
                "+ Add Recipe Ingredient", theme.input(), theme.text(), 12, theme);
        addIngredient.setAlignmentX(Component.LEFT_ALIGNMENT);
        addIngredient.addActionListener(event -> addStaffRecipeIngredientRow(
                recipeScroll, recipePanel, picks, customNames, requiredQuantities));
        form.add(addIngredient);

        JPanel actions = dialogActions();
        actions.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        TowHitchCore.RoundedButton cancel = actionButton(
                "Cancel", theme.input(), theme.text());
        cancel.addActionListener(event -> dialog.dispose());
        TowHitchCore.RoundedButton add = actionButton(
                "Add", theme.primaryButton(), Color.WHITE);
        add.addActionListener(event -> {
            String productName = name.getText().trim();
            if (productName.isEmpty() || productName.indexOf('\t') >= 0
                    || productName.indexOf('\n') >= 0
                    || productName.indexOf('\r') >= 0) {
                error("Enter a product name without tabs or newlines.");
                return;
            }
            java.math.BigDecimal price;
            try {
                price = new java.math.BigDecimal(unitPrice.getText().trim());
                if (price.signum() < 0) throw new NumberFormatException();
            } catch (IllegalArgumentException e) {
                error("Enter a valid non-negative unit price.");
                return;
            }
            List<TowHitchCore.BOMItem> recipe = new ArrayList<>();
            Set<String> recipeNames = new HashSet<>();
            try {
                for (int i = 0; i < picks.size(); i++) {
                    if (!picks.get(i).isSelected()) continue;
                    int amount = requiredQuantities.get(i).getValue();
                    String ingredientName = customNames.get(i) == null
                            ? picks.get(i).getText().trim()
                            : customNames.get(i).getText().trim();
                    if (amount < 1 || ingredientName.isEmpty()) {
                        error("Each selected ingredient needs a name and quantity of at least one.");
                        return;
                    }
                    if (!recipeNames.add(ingredientName.toLowerCase(Locale.ROOT))) {
                        error("Each recipe ingredient can only be listed once.");
                        return;
                    }
                    recipe.add(new TowHitchCore.BOMItem(ingredientName, amount));
                }
            } catch (IllegalArgumentException e) {
                error(e.getMessage());
                return;
            }
            try {
                List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
                for (TowHitchCore.InventoryItem item : inventory) {
                    if ("F".equals(item.type)
                            && item.itemName.equalsIgnoreCase(productName)) {
                        error("A finished product with this name already exists.");
                        return;
                    }
                }
                for (TowHitchCore.BOMItem component : recipe) {
                    boolean materialExists = false;
                    for (TowHitchCore.InventoryItem item : inventory) {
                        if (!"F".equals(item.type)
                                && item.itemName.equalsIgnoreCase(component.materialName)) {
                            materialExists = true;
                            break;
                        }
                    }
                    if (!materialExists) {
                        inventory.add(0, new TowHitchCore.InventoryItem(
                                "R", component.materialName, 0,
                                TowHitchCore.DEFAULT_MIN_ALERT));
                    }
                }
                if (!TowHitchCore.showModernConfirmDialog(dialog, "Add Product",
                        "Add " + productName + " to Finished Goods?", "Add", false)) {
                    return;
                }
                inventory.add(0, new TowHitchCore.InventoryItem(
                        "F", productName, 0, 3, price));
                Map<String, List<TowHitchCore.BOMItem>> bom = TowHitchCore.loadBOM();
                bom.put(productName, recipe);
                TowHitchCore.saveInventory(inventory);
                TowHitchCore.saveBOM(bom);
                TowHitchCore.appendHistory("Added product: " + productName);
                TowHitchCore.syncCustomerOrderReadiness();
                dialog.dispose();
                currentPage = "Finished Goods";
                inventoryHighlightName = productName;
                buildApplication();
            } catch (IOException e) {
                showDataError("Unable to save product", e);
            }
        });
        actions.add(cancel);
        actions.add(add);
        surface.add(actions, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JLabel productDialogFieldLabel(String text) {
        JLabel label = textLabel(text, 12, true, theme.text());
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(8, 0, 5, 0));
        return label;
    }

    private void addStaffRecipeIngredientRow(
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
                "New Unfinished Good name", 18, theme);
        TowHitchCore.RoundedBorder.QuantityStepper required =
                new TowHitchCore.RoundedBorder.QuantityStepper(
                        1, 1, Integer.MAX_VALUE, theme);
        required.setPreferredWidth(110);
        JPanel ingredient = new JPanel(new BorderLayout(6, 0));
        ingredient.setOpaque(false);
        ingredient.add(check, BorderLayout.WEST);
        ingredient.add(customName, BorderLayout.CENTER);
        JPanel quantityArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        quantityArea.setOpaque(false);
        quantityArea.add(required);
        quantityArea.add(textLabel("per unit", 12, false, theme.secondaryText()));
        TowHitchCore.TrashIconButton delete = new TowHitchCore.TrashIconButton(theme, 28);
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
        requiredQuantities.add(0, required);
        recipePanel.revalidate();
        recipePanel.repaint();
        SwingUtilities.invokeLater(() -> {
            recipeScroll.getVerticalScrollBar().setValue(0);
            customName.requestFocusInWindow();
        });
    }

    private JPanel materialRow(TowHitchCore.InventoryItem item) {
        JPanel row = rowPanel();
        row.setName(item.itemName);
        if (isInventoryHighlight(item.itemName)) {
            row.setBackground(theme.isDark()
                    ? new Color(0x303A32) : new Color(0xFFF3D6));
            row.setBorder(BorderFactory.createCompoundBorder(
                    new TowHitchCore.RoundedBorder(theme.isDark()
                            ? new Color(0x65764E) : new Color(0xD6A94D), 12),
                    BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        }
        addCell(row, new TowHitchCore.StatusPillBadge(stockStatus(item), theme), 0,
                UNFINISHED_COLUMNS, SwingConstants.CENTER);
        addCell(row, tableNameCell(item.itemName), 1,
                UNFINISHED_COLUMNS, SwingConstants.LEFT);
        addCell(row, tableCell(Integer.toString(item.quantity)), 2,
                UNFINISHED_COLUMNS, SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private void openRequestDialog(String materialName) {
        JDialog dialog = themedDialog("Request Stock", 500, 294);
        JPanel dialogSurface = (JPanel) dialog.getContentPane();
        JPanel heading = (JPanel) ((BorderLayout) dialogSurface.getLayout())
                .getLayoutComponent(BorderLayout.NORTH);
        JLabel dialogTitle = (JLabel) heading.getComponent(0);
        JPanel content = dialogContent();
        TowHitchCore.SearchableItemDropdown material =
                new TowHitchCore.SearchableItemDropdown(inventoryNames(false),
                        materialName, theme);
        JPanel quantityHolder = new JPanel(new BorderLayout());
        quantityHolder.setOpaque(false);
        TowHitchCore.RoundedBorder.QuantityStepper[] quantity = {
            new TowHitchCore.RoundedBorder.QuantityStepper(1, 1, 1000000, theme)
        };
        quantity[0].setPreferredWidth(150);
        quantityHolder.add(quantity[0], BorderLayout.CENTER);
        addFormRow(content, "Material Name", material);
        addFormRow(content, "Quantity", quantityHolder);
        JLabel ownershipNote = textLabel("", 11, true, RED);
        ownershipNote.setVisible(false);
        GridBagConstraints noteConstraints = new GridBagConstraints();
        noteConstraints.gridx = 0;
        noteConstraints.gridy = 2;
        noteConstraints.gridwidth = 2;
        noteConstraints.anchor = GridBagConstraints.WEST;
        noteConstraints.fill = GridBagConstraints.HORIZONTAL;
        noteConstraints.insets = new Insets(0, 0, 4, 0);
        content.add(ownershipNote, noteConstraints);
        dialog.add(content, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 16, 14, 16));
        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftActions.setOpaque(false);
        TowHitchCore.RoundedButton cancelRequest = actionButton(
                "Cancel Request", RED, Color.WHITE);
        cancelRequest.setPreferredSize(new Dimension(140, 36));
        cancelRequest.setMinimumSize(new Dimension(140, 36));
        cancelRequest.setVisible(false);
        leftActions.add(cancelRequest);
        leftActions.setVisible(false);
        actions.add(leftActions, BorderLayout.WEST);
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        TowHitchCore.RoundedButton close = actionButton(
                "Close", theme.sidebar(), theme.text());
        close.setPreferredSize(new Dimension(88, 36));
        close.setMinimumSize(new Dimension(88, 36));
        close.addActionListener(event -> dialog.dispose());
        rightActions.add(close);
        TowHitchCore.RoundedButton submit = actionButton(
                "Submit Request", theme.primaryButton(), Color.WHITE);
        submit.setPreferredSize(new Dimension(150, 36));
        submit.setMinimumSize(new Dimension(150, 36));
        rightActions.add(submit);
        actions.add(rightActions, BorderLayout.EAST);
        dialog.add(actions, BorderLayout.SOUTH);

        TowHitchCore.StockRequest[] selectedRequest = {null};
        TowHitchCore.StockRequest[] otherPendingRequest = {null};
        String[] resolvedMaterial = {null};
        boolean[] selectionError = {false};
        List<String> availableMaterials = inventoryNames(false);
        Runnable refreshSelection = () -> {
            selectionError[0] = false;
            String name = material.getText().trim();
            boolean available = false;
            for (String availableMaterial : availableMaterials) {
                if (availableMaterial.equalsIgnoreCase(name)) {
                    available = true;
                    break;
                }
            }
            if (!available) {
                selectedRequest[0] = null;
                otherPendingRequest[0] = null;
                resolvedMaterial[0] = null;
                dialogTitle.setText("Request Stock");
                cancelRequest.setVisible(false);
                leftActions.setVisible(false);
                submit.setText("Request Stock");
                ownershipNote.setText("");
                ownershipNote.setVisible(false);
                submit.setEnabled(true);
                return;
            }
            if (name.equalsIgnoreCase(resolvedMaterial[0] == null
                    ? "" : resolvedMaterial[0])) {
                return;
            }
            try {
                TowHitchCore.StockRequest pending =
                        TowHitchCore.findPendingStockRequest(name, activeUser.username);
                TowHitchCore.StockRequest shopPending =
                        TowHitchCore.findActivePendingStockRequest(name);
                resolvedMaterial[0] = name;
                selectedRequest[0] = pending;
                otherPendingRequest[0] = pending == null ? shopPending : null;
                boolean editing = pending != null;
                dialogTitle.setText(editing ? "Edit Stock Request" : "Request Stock");
                ownershipNote.setText(otherPendingRequest[0] == null ? ""
                        : "Already requested by "
                                + stockRequestDisplayName(otherPendingRequest[0])
                                + " (Pending Admin review)");
                ownershipNote.setVisible(otherPendingRequest[0] != null);
                submit.setEnabled(otherPendingRequest[0] == null);
                if (otherPendingRequest[0] != null) {
                    submit.setText("Requested");
                }
                cancelRequest.setVisible(editing);
                leftActions.setVisible(editing);
                if (otherPendingRequest[0] == null) {
                    submit.setText(editing ? "Update Request" : "Submit Request");
                }
                quantityHolder.removeAll();
                quantity[0] = new TowHitchCore.RoundedBorder.QuantityStepper(
                        editing ? pending.quantity : 1, editing ? 0 : 1, 1000000, theme);
                quantity[0].setPreferredWidth(150);
                quantityHolder.add(quantity[0], BorderLayout.CENTER);
                quantityHolder.revalidate();
                quantityHolder.repaint();
                dialog.revalidate();
            } catch (IOException e) {
                selectionError[0] = true;
                showDataError("Unable to load pending stock requests", e);
            }
        };
        material.getTextField().getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                SwingUtilities.invokeLater(refreshSelection);
            }

            @Override
            public void insertUpdate(DocumentEvent event) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                changed();
            }
        });

        Runnable cancelCurrentRequest = () -> {
            refreshSelection.run();
            if (selectionError[0]) return;
            TowHitchCore.StockRequest pending = selectedRequest[0];
            if (pending == null) return;
            if (!pending.materialName.equalsIgnoreCase(material.getText().trim())) {
                error("Select the material associated with this pending request.");
                return;
            }
            if (!TowHitchCore.showModernConfirmDialog(frame, "Cancel Stock Request",
                    "Cancel the pending request for " + pending.materialName + "?",
                    "Cancel Request", true)) {
                return;
            }
            try {
                TowHitchCore.cancelPendingStockRequest(
                        pending.requestId, activeUser.username);
                dialog.dispose();
                currentPage = "Stock Requests";
                buildApplication();
            } catch (IOException e) {
                showDataError("Unable to cancel stock request", e);
            } catch (IllegalArgumentException e) {
                error(e.getMessage());
            }
        };
        cancelRequest.addActionListener(event -> cancelCurrentRequest.run());
        submit.addActionListener(event -> {
            refreshSelection.run();
            if (selectionError[0]) return;
            String name = material.getText().trim();
            int requestedQuantity;
            try {
                requestedQuantity = quantity[0].getValue();
            } catch (IllegalArgumentException e) {
                error(e.getMessage());
                return;
            }
            if (!validField(name)) {
                error("Select a material from the list.");
                return;
            }
            if (resolvedMaterial[0] == null
                    || !name.equalsIgnoreCase(resolvedMaterial[0])) {
                error("Select a material from the list.");
                return;
            }
            if (selectedRequest[0] != null && requestedQuantity == 0) {
                cancelCurrentRequest.run();
                return;
            }
            if (otherPendingRequest[0] != null) {
                error("Already requested by "
                        + stockRequestDisplayName(otherPendingRequest[0])
                        + " (Pending Admin review).");
                return;
            }
            if (requestedQuantity < 1) {
                error("Enter a quantity greater than zero.");
                return;
            }
            try {
                if (selectedRequest[0] != null) {
                    TowHitchCore.updatePendingStockRequest(
                            selectedRequest[0].requestId, requestedQuantity,
                            activeUser.username);
                } else {
                    TowHitchCore.StockRequest existing =
                            TowHitchCore.findActivePendingStockRequest(name);
                    if (existing != null) {
                        ownershipNote.setText("Already requested by "
                                + stockRequestDisplayName(existing)
                                + " (Pending Admin review)");
                        ownershipNote.setVisible(true);
                        submit.setText("Requested");
                        submit.setEnabled(false);
                        dialog.revalidate();
                        return;
                    }
                    boolean exists = false;
                    for (TowHitchCore.InventoryItem item : TowHitchCore.loadInventory()) {
                        if (!"F".equals(item.type) && item.itemName.equalsIgnoreCase(name)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        error("That unfinished good does not exist.");
                        return;
                    }
                    List<TowHitchCore.StockRequest> requests =
                            TowHitchCore.loadStockRequests();
                    String id = "SR-" + System.currentTimeMillis();
                    requests.add(new TowHitchCore.StockRequest(id, now(), currentStaffName,
                            name, requestedQuantity, "PENDING", "", activeUser.username));
                    TowHitchCore.saveStockRequests(requests);
                    TowHitchCore.appendHistoryForAccount("Requested restock: "
                            + requestedQuantity + " " + name
                            + " - Requested by " + currentStaffName,
                            activeUser.username, currentStaffName);
                }
                dialog.dispose();
                currentPage = "Stock Requests";
                buildApplication();
            } catch (IOException e) {
                showDataError("Unable to save stock request", e);
            } catch (IllegalArgumentException e) {
                error(e.getMessage());
            }
        });
        refreshSelection.run();
        dialog.setVisible(true);
    }

    private JPanel buildStockRequestsPage() {
        JPanel page = pageShell("Stock Requests",
                "Restock request ledger tracking material replenishment approvals between Staff and Owner.");
        JPanel pageHeading = (JPanel) page.getComponent(0);
        Map<String, TowHitchCore.StockRequest> pendingByMaterial = new HashMap<>();
        List<TowHitchCore.StaffAccount> staffAccounts = new ArrayList<>();
        int pendingCount = 0;
        try {
            List<TowHitchCore.StockRequest> requests = TowHitchCore.loadStockRequests();
            staffAccounts = TowHitchCore.loadStaffAccounts();
            for (TowHitchCore.StockRequest request : requests) {
                if (!"PENDING".equals(request.status)) continue;
                pendingCount++;
                String key = request.materialName.toLowerCase(Locale.ROOT);
                TowHitchCore.StockRequest current = pendingByMaterial.get(key);
                String requestTime = request.statusChangedAt == null
                        ? request.timestamp : request.statusChangedAt;
                String currentTime = current == null ? ""
                        : current.statusChangedAt == null
                                ? current.timestamp : current.statusChangedAt;
                if (current == null || requestTime.compareTo(currentTime) > 0) {
                    pendingByMaterial.put(key, request);
                }
            }
        } catch (IOException e) {
            showDataError("Unable to load stock requests and staff accounts", e);
        }
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerActions.setOpaque(false);
        headerActions.add(pendingRequestsPill(pendingCount));
        TowHitchCore.RoundedButton create = actionButton(
                "+ New Stock Request", theme.primaryButton(), Color.WHITE);
        create.addActionListener(event -> openRequestDialog(null));
        headerActions.add(create);
        pageHeading.add(headerActions, BorderLayout.EAST);
        JPanel list = new JPanel(new BorderLayout(0, 7));
        list.setOpaque(false);
        JPanel header = tableHeader(new String[] {
                "Status", "Material Name", "On Hand", "Pending Request",
                "Requested By", ""
        }, REQUEST_COLUMNS);
        JPanel rows = verticalPanel();
        List<TowHitchCore.InventoryItem> materials = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : safeInventory()) {
            if (!"F".equals(item.type)) materials.add(item);
        }
        materials.sort((left, right) -> {
            String leftKey = left.itemName.toLowerCase(Locale.ROOT);
            String rightKey = right.itemName.toLowerCase(Locale.ROOT);
            boolean leftHasPending = pendingByMaterial.containsKey(leftKey);
            boolean rightHasPending = pendingByMaterial.containsKey(rightKey);
            int leftTier = leftHasPending ? 0
                    : 1;
            int rightTier = rightHasPending ? 0
                    : 1;
            if (leftTier != rightTier) {
                return Integer.compare(leftTier, rightTier);
            }
            if (leftHasPending) {
                int statusOrder = Integer.compare(
                        stockStatusRank(stockStatus(left)),
                        stockStatusRank(stockStatus(right)));
                if (statusOrder != 0) return statusOrder;
            }
            int onHandOrder = Integer.compare(left.quantity, right.quantity);
            if (onHandOrder != 0) return onHandOrder;
            return left.itemName.compareToIgnoreCase(right.itemName);
        });
        for (TowHitchCore.InventoryItem item : materials) {
            JPanel row = rowPanel();
            addCell(row, new TowHitchCore.StatusPillBadge(stockStatus(item), theme),
                    0, REQUEST_COLUMNS, SwingConstants.CENTER);
            addCell(row, tableNameCell(item.itemName), 1, REQUEST_COLUMNS,
                    SwingConstants.LEFT);
            addCell(row, tableCell(Integer.toString(item.quantity)), 2, REQUEST_COLUMNS,
                    SwingConstants.CENTER);
            TowHitchCore.StockRequest pending = pendingByMaterial.get(
                    item.itemName.toLowerCase(Locale.ROOT));
            JLabel pendingCell = new JLabel(pending != null
                    ? "+" + pending.quantity + " Stock Request" : "\u2014");
            pendingCell.setFont(new Font("SansSerif",
                    pending != null ? Font.BOLD : Font.PLAIN, 12));
            pendingCell.setForeground(pending != null
                    ? new Color(139, 90, 43) : new Color(0x78726A));
            pendingCell.setHorizontalAlignment(SwingConstants.CENTER);
            addCell(row, pendingCell,
                    3, REQUEST_COLUMNS, SwingConstants.CENTER);
            addCell(row, tableCell(pending == null ? "\u2014"
                    : stockRequestDisplayName(pending, staffAccounts)),
                    4, REQUEST_COLUMNS, SwingConstants.CENTER);
            boolean ownedByCurrentStaff = pending != null
                    && belongsToCurrentStaff(pending);
            String actionText = pending == null ? "Request Stock"
                    : ownedByCurrentStaff ? "Edit Stock Request" : "Requested";
            TowHitchCore.RoundedButton requestStock = actionButton(actionText,
                    pending != null && !ownedByCurrentStaff
                            ? theme.sidebar() : new Color(0x181715),
                    pending != null && !ownedByCurrentStaff
                            ? theme.secondaryText() : Color.WHITE);
            requestStock.setPreferredSize(new Dimension(165, 32));
            requestStock.setMinimumSize(new Dimension(165, 32));
            if (pending != null && !ownedByCurrentStaff) {
                requestStock.setEnabled(false);
                requestStock.setToolTipText("Already requested by "
                        + stockRequestDisplayName(pending, staffAccounts));
            } else {
                requestStock.addActionListener(event -> openRequestDialog(item.itemName));
            }
            addCell(row, requestStock, 5, REQUEST_COLUMNS, SwingConstants.CENTER);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            rows.add(row);
            rows.add(Box.createVerticalStrut(7));
        }
        if (rows.getComponentCount() == 0) rows.add(textLabel("No unfinished goods found.", 13,
                false, theme.secondaryText()));
        JScrollPane dataScroll = scroll(rows);
        alignHeaderToTableViewport(header, dataScroll);
        list.add(header, BorderLayout.NORTH);
        list.add(dataScroll, BorderLayout.CENTER);
        page.add(sectionContainer(list), BorderLayout.CENTER);
        return page;
    }

    private int stockStatusRank(String status) {
        return "OUT OF STOCK".equals(status) ? 0
                : "LOW STOCK".equals(status) ? 1 : 2;
    }

    private long stockRequestEpochMillis(String timestamp) {
        try {
            return LocalDateTime.parse(timestamp, TIMESTAMP)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (java.time.format.DateTimeParseException firstFormatFailure) {
            try {
                return LocalDateTime.parse(timestamp, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            } catch (java.time.format.DateTimeParseException secondFormatFailure) {
                return Long.MIN_VALUE;
            }
        }
    }

    private boolean belongsToCurrentStaff(TowHitchCore.StockRequest request) {
        String username = activeUser == null ? "" : activeUser.username;
        if (request.requestedByUsername != null
                && !request.requestedByUsername.trim().isEmpty()) {
            return request.requestedByUsername.equalsIgnoreCase(username);
        }
        return request.requestedBy.equalsIgnoreCase(currentStaffName)
                || request.requestedBy.equalsIgnoreCase(currentDisplayName)
                || request.requestedBy.equalsIgnoreCase(username)
                || activeUser != null
                        && request.requestedBy.equalsIgnoreCase(activeUser.fullName);
    }

    private String stockRequestDisplayName(TowHitchCore.StockRequest request) {
        try {
            return stockRequestDisplayName(request, TowHitchCore.loadStaffAccounts());
        } catch (IOException e) {
            showDataError("Unable to load staff accounts", e);
            return request.requestedBy;
        }
    }

    private String stockRequestDisplayName(
            TowHitchCore.StockRequest request,
            List<TowHitchCore.StaffAccount> staffAccounts) {
        String username = request.requestedByUsername == null
                ? "" : request.requestedByUsername.trim();
        for (TowHitchCore.StaffAccount account : staffAccounts) {
            if (!username.isEmpty() && account.username.equalsIgnoreCase(username)
                    || account.username.equalsIgnoreCase(request.requestedBy)) {
                return account.displayName;
            }
        }
        return request.requestedBy == null || request.requestedBy.trim().isEmpty()
                ? "\u2014" : request.requestedBy;
    }

    private JPanel pendingRequestsPill(int count) {
        TowHitchCore.RoundedPanel pill = new TowHitchCore.RoundedPanel(20);
        pill.setBackground(theme.isDark() ? new Color(0x51483B) : new Color(0xF4ECE1));
        pill.setBorder(BorderFactory.createEmptyBorder(5, 11, 5, 11));
        JLabel label = textLabel("Pending Requests \u2022 " + count, 11, true,
                theme.isDark() ? new Color(0xD5BD94) : new Color(0x7C5324));
        pill.add(label);
        pill.setPreferredSize(new Dimension(label.getPreferredSize().width + 22, 32));
        return pill;
    }

    private JLabel archiveFooter(String text) {
        JLabel footer = textLabel(text, 11, false, theme.secondaryText());
        footer.setBorder(BorderFactory.createEmptyBorder(7, 4, 0, 4));
        return footer;
    }

    private JPanel buildCustomerOrdersPage() {
        JPanel page = pageShell("Customer Orders",
                "Client order queue for reviewing pending orders and confirming product releases.");
        JPanel pageHeading = (JPanel) page.getComponent(0);
        TowHitchCore.RoundedButton createOrder = actionButton(
                "+ Customer Order", theme.primaryButton(), Color.WHITE);
        createOrder.addActionListener(event -> openCustomerOrderWizard());
        pageHeading.add(createOrder, BorderLayout.EAST);
        JPanel list = new JPanel(new BorderLayout(0, 7));
        list.setOpaque(false);
        JPanel header = tableHeader(new String[] {
                "Order #", "Status", "Product", "Qty", "Total Price", "Customer",
                "Contact #", "Order Date", "Pickup Date", "Actions"
        }, ORDER_COLUMNS);
        JPanel rows = verticalPanel();
        try {
            TowHitchCore.syncCustomerOrderReadiness();
            List<TowHitchCore.CustomerOrder> orders = TowHitchCore.loadCustomerOrders();
            orders.removeIf(order ->
                    !TowHitchCore.isActiveCustomerOrderStatus(order.status));
            orders.sort(Comparator.comparing((TowHitchCore.CustomerOrder o) ->
                    !"READY".equalsIgnoreCase(o.status)).thenComparing((a, b) ->
                    b.timestamp.compareTo(a.timestamp)));
            for (TowHitchCore.CustomerOrder order : orders) {
                rows.add(orderRow(order));
                rows.add(Box.createVerticalStrut(7));
            }
        } catch (IOException e) {
            showDataError("Unable to load customer orders", e);
        }
        if (rows.getComponentCount() == 0) rows.add(textLabel("No customer orders.", 13,
                false, theme.secondaryText()));
        JScrollPane dataScroll = scroll(rows);
        dataScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        dataScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        JPanel headerSlot = new JPanel(new BorderLayout());
        headerSlot.setOpaque(false);
        headerSlot.add(header, BorderLayout.CENTER);
        headerSlot.add(Box.createHorizontalStrut(
                dataScroll.getVerticalScrollBar().getPreferredSize().width), BorderLayout.EAST);
        list.add(headerSlot, BorderLayout.NORTH);
        list.add(dataScroll, BorderLayout.CENTER);
        list.add(archiveFooter(
                "Completed and cancelled orders are automatically archived under History / Archive \u2192 Customer Order Logs."),
                BorderLayout.SOUTH);
        page.add(sectionContainer(list), BorderLayout.CENTER);
        return page;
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
                    TowHitchCore.appendHistoryForAccount("Placed customer order for "
                            + createdOrders.get(0).customerName + " ("
                            + createdOrders.get(0).orderItems.size()
                            + " item(s)) - Entered by "
                            + currentStaffName, activeUser.username, currentStaffName);
                    buildApplication();
                    return true;
                } catch (IOException e) {
                    error("Unable to place order: " + e.getMessage());
                    return false;
                }
            });
        } catch (IOException e) {
            showDataError("Unable to load products for customer order", e);
        }
    }

    private JPanel orderRow(TowHitchCore.CustomerOrder order) {
        JPanel row = rowPanel();
        addCell(row, tableCell(order.orderId), 0, ORDER_COLUMNS, SwingConstants.CENTER);
        addCell(row, new TowHitchCore.StatusPillBadge(order.status, theme), 1,
                ORDER_COLUMNS, SwingConstants.CENTER);
        JLabel productSummary = tableNameCell(orderItemsHtml(order));
        productSummary.setToolTipText(orderItemDetails(order));
        addCell(row, productSummary, 2, ORDER_COLUMNS, SwingConstants.LEFT);
        addCell(row, tableCell(Integer.toString(order.quantity)), 3,
                ORDER_COLUMNS, SwingConstants.CENTER);
        addCell(row, tableCell(TowHitchCore.formatPrice(order.getTotalAmount())),
                4, ORDER_COLUMNS, SwingConstants.CENTER);
        addCell(row, tableCell(order.customerName), 5, ORDER_COLUMNS, SwingConstants.LEFT);
        addCell(row, tableCell(order.contactNumber.isEmpty()
                        ? "\u2014" : order.contactNumber), 6, ORDER_COLUMNS, SwingConstants.LEFT);
        addCell(row, tableCell(TowHitchCore.formatSmartDate(order.timestamp)),
                7, ORDER_COLUMNS, SwingConstants.LEFT);
        addCell(row, tableCell(formatPickupDate(order.pickupDate)),
                8, ORDER_COLUMNS, SwingConstants.LEFT);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(260, 34));
        actions.setMinimumSize(new Dimension(260, 34));
        if ("READY".equalsIgnoreCase(order.status)) {
            TowHitchCore.RoundedButton release = new TowHitchCore.RoundedButton(
                    "Release Order", new Color(22, 163, 74),
                    Color.WHITE, 10, theme);
            release.setFont(new Font("SansSerif", Font.BOLD, 12));
            release.setMargin(new Insets(4, 7, 4, 7));
            release.setPreferredSize(new Dimension(132, 30));
            release.addActionListener(event -> releaseOrder(order));
            actions.add(release);
        }
        if ("READY".equalsIgnoreCase(order.status)
                || TowHitchCore.isPendingCustomerOrderStatus(order.status)) {
            TowHitchCore.RoundedButton cancel = actionButton(
                    "Cancel Order", RED, new Color(0xFAF8F5));
            cancel.setPreferredSize(new Dimension(110, 30));
            cancel.addActionListener(event -> cancelOrder(order));
            actions.add(cancel);
        }
        addCell(row, actions, 9, ORDER_COLUMNS, SwingConstants.CENTER);
        setOrderRowHeight(row, order);
        makeOrderRowClickable(row, order);
        return row;
    }

    private String formatPickupDate(String pickupDate) {
        if (pickupDate == null || pickupDate.trim().isEmpty()) return "\u2014";
        try {
            return java.time.LocalDate.parse(pickupDate.trim()).format(
                    java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH));
        } catch (java.time.format.DateTimeParseException e) {
            return pickupDate;
        }
    }

    private void makeOrderRowClickable(JPanel row, TowHitchCore.CustomerOrder order) {
        addOrderPreviewListener(row, order);
        for (Component child : row.getComponents()) {
            addOrderPreviewListenerRecursively(child, order);
        }
    }

    private void addOrderPreviewListenerRecursively(Component component,
                                                    TowHitchCore.CustomerOrder order) {
        if (component instanceof javax.swing.AbstractButton) return;
        addOrderPreviewListener(component, order);
        if (component instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) component).getComponents()) {
                addOrderPreviewListenerRecursively(child, order);
            }
        }
    }

    private void addOrderPreviewListener(Component component,
                                         TowHitchCore.CustomerOrder order) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getButton() == java.awt.event.MouseEvent.BUTTON1) {
                    TowHitchCore.showCustomerOrderSlipPreview(frame, order, theme);
                }
            }
        });
    }

    private void setOrderRowHeight(JPanel row, TowHitchCore.CustomerOrder order) {
        int itemLines = Math.max(1, order.orderItems.size());
        int height = itemLines > 1
                ? Math.max(96, 36 * itemLines + 24) : 82;
        if (itemLines > 1 && row.getLayout() instanceof GridBagLayout) {
            GridBagLayout layout = (GridBagLayout) row.getLayout();
            for (Component cell : row.getComponents()) {
                GridBagConstraints constraints = layout.getConstraints(cell);
                constraints.insets = new Insets(4, constraints.insets.left,
                        4, constraints.insets.right);
                layout.setConstraints(cell, constraints);
            }
        }
        row.setPreferredSize(new Dimension(1, height));
        row.setMinimumSize(new Dimension(1, height));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    private void releaseOrder(TowHitchCore.CustomerOrder selected) {
        if (!TowHitchCore.showCustomerOrderConfirmDialog(frame, selected.customerName,
                selected.productName,
                selected.pickupDate)) return;
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            Map<String, Integer> required = new LinkedHashMap<>();
            for (TowHitchCore.OrderItem orderItem : selected.orderItems) {
                required.merge(orderItem.productName.toLowerCase(Locale.ROOT),
                        orderItem.quantity, Integer::sum);
            }
            List<TowHitchCore.InventoryItem> updated = new ArrayList<>();
            Set<String> found = new HashSet<>();
            for (TowHitchCore.InventoryItem item : inventory) {
                Integer quantity = "F".equals(item.type)
                        ? required.get(item.itemName.toLowerCase(Locale.ROOT)) : null;
                if (quantity != null) {
                    if (item.quantity < quantity) {
                        error("Insufficient Finished Goods stock to fulfill this order.");
                        return;
                    }
                    updated.add(new TowHitchCore.InventoryItem(item.type, item.itemName,
                            item.quantity - quantity, item.minAlert, item.unitPrice));
                    found.add(item.itemName.toLowerCase(Locale.ROOT));
                } else updated.add(item);
            }
            if (!found.containsAll(required.keySet())) {
                error("One or more ordered Finished Goods no longer exist.");
                return;
            }
            List<TowHitchCore.CustomerOrder> orders = TowHitchCore.loadCustomerOrders();
            boolean orderReady = false;
            for (TowHitchCore.CustomerOrder order : orders) {
                if (order.orderId.equals(selected.orderId)
                        && "READY".equalsIgnoreCase(order.status)) {
                    orderReady = true;
                    break;
                }
            }
            if (!orderReady) {
                error("This order is no longer ready for release.");
                return;
            }
            TowHitchCore.saveInventory(updated);
            orders = TowHitchCore.loadCustomerOrders();
            boolean orderFound = false;
            for (TowHitchCore.CustomerOrder order : orders) {
                if (order.orderId.equals(selected.orderId)
                        && TowHitchCore.isActiveCustomerOrderStatus(order.status)) {
                    order.setStatus("RELEASED");
                    orderFound = true;
                    break;
                }
            }
            if (!orderFound) {
                throw new IOException("This order is no longer active after inventory update.");
            }
            TowHitchCore.saveCustomerOrders(orders);
            TowHitchCore.syncCustomerOrderReadiness();
            TowHitchCore.appendHistoryForAccount("Completed customer order: "
                    + selected.orderId + " - "
                    + selected.productName + " for "
                    + selected.customerName + " - Released by " + currentStaffName,
                    activeUser.username, currentStaffName);
            TowHitchCore.showToast(frame, "Order released to " + selected.customerName, true);
            buildApplication();
        } catch (IOException e) {
            showDataError("Unable to release customer order", e);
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

    private String orderItemsHtml(TowHitchCore.CustomerOrder order) {
        StringBuilder html = new StringBuilder("<html>");
        for (TowHitchCore.OrderItem item : order.orderItems) {
            if (html.length() > 6) html.append("<br>");
            html.append(item.quantity).append("x ")
                    .append(item.productName.replace("&", "&amp;")
                            .replace("<", "&lt;").replace(">", "&gt;"));
        }
        return html.append("</html>").toString();
    }

    private void cancelOrder(TowHitchCore.CustomerOrder selected) {
        if (!TowHitchCore.showModernConfirmDialog(frame, "Cancel Order",
                "Cancel customer order " + selected.orderId + "?", "Cancel", true)) return;
        try {
            List<TowHitchCore.CustomerOrder> orders = TowHitchCore.loadCustomerOrders();
            boolean found = false;
            for (TowHitchCore.CustomerOrder order : orders) {
                if (order.orderId.equals(selected.orderId)
                        && TowHitchCore.isActiveCustomerOrderStatus(order.status)) {
                    order.setStatus("CANCELLED");
                    found = true;
                }
            }
            if (!found) {
                error("This order is no longer pending.");
                return;
            }
            TowHitchCore.saveCustomerOrders(orders);
            TowHitchCore.appendHistoryForAccount("Cancelled customer order: " + selected.orderId
                    + " - Cancelled by " + currentStaffName,
                    activeUser.username, currentStaffName);
            buildApplication();
        } catch (IOException e) {
            showDataError("Unable to cancel customer order", e);
        }
    }

    private JPanel buildHistoryPage(String title) {
        String subtitle = "Product Logs".equals(title)
                ? "Newest-first completed product assemblies."
                : "Stock Order Logs".equals(title)
                        ? "Newest-first approved and rejected stock requests."
                        : "Customer Order Logs".equals(title)
                                ? "Newest-first released and cancelled customer orders."
                                : "Newest-first Unfinished Goods deductions.";
        JPanel page = pageShell(title, subtitle);
        JPanel header = (JPanel) page.getComponent(0);
        TowHitchCore.RoundedTextField search = new TowHitchCore.RoundedTextField(
                "Search by item, action, or date...", 28, theme);
        TowHitchCore.configureSeamlessSearchField(search);
        search.setMargin(new Insets(0, 10, 0, 8));
        RoundedSearchPanel searchContainer = new RoundedSearchPanel();
        searchContainer.setPreferredSize(new Dimension(350, 38));
        searchContainer.add(buildSearchLeading(), BorderLayout.WEST);
        searchContainer.add(search, BorderLayout.CENTER);
        header.add(searchContainer, BorderLayout.EAST);
        JPanel result = new JPanel(new BorderLayout());
        result.setOpaque(false);
        JPanel filterStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        filterStrip.setOpaque(true);
        filterStrip.setBackground(theme.panel());
        filterStrip.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        JComboBox<String> dateFilter = historyPillDropdown(new String[] {
                "All Dates", "Today", "Last 7 Days", "This Month"
        });
        JComboBox<String> categoryFilter = historyPillDropdown(
                historyCategoryFilterOptions(title));
        addHistoryFilterControl(filterStrip, "Date Range", dateFilter);
        addHistoryFilterControl(filterStrip,
                "Stock Order Logs".equals(title) || "Customer Order Logs".equals(title)
                        ? "Status" : "Product", categoryFilter);
        TowHitchCore.RoundedButton resetFilters = filterResetButton();
        resetFilters.addActionListener(event -> {
            dateFilter.setSelectedIndex(0);
            categoryFilter.setSelectedIndex(0);
        });
        filterStrip.add(resetFilters);
        filterStrip.setVisible(false);
        JPanel resultContent = new JPanel(new BorderLayout(0, 8));
        resultContent.setOpaque(false);
        resultContent.add(filterStrip, BorderLayout.NORTH);
        resultContent.add(result, BorderLayout.CENTER);
        page.add(sectionContainer(resultContent), BorderLayout.CENTER);
        Runnable[] refreshReference = new Runnable[1];
        java.awt.event.ActionListener filterChanged = event -> {
            if (refreshReference[0] != null) refreshReference[0].run();
        };
        dateFilter.addActionListener(filterChanged);
        categoryFilter.addActionListener(filterChanged);
        Runnable refresh = () -> {
            List<HistoryRecord> filtered = new ArrayList<>();
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            for (HistoryRecord record : readHistory()) {
                String formattedDate = TowHitchCore.formatSmartDateOnly(record.date);
                if (!query.isEmpty() && !record.message.toLowerCase(Locale.ROOT).contains(query)
                        && !record.display.toLowerCase(Locale.ROOT).contains(query)
                        && !record.date.toLowerCase(Locale.ROOT).contains(query)
                        && !formattedDate.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                boolean matchesSection = "Product Logs".equals(title)
                        ? isProductionRecord(record.message)
                        : "Stock Order Logs".equals(title)
                                ? isStockOrderRecord(record.message)
                                : "Customer Order Logs".equals(title)
                                        ? isCustomerOrderRecord(record.message)
                                        : isMaterialConsumptionRecord(record.message);
                boolean ownedArchive = activeUser != null
                        && TowHitchCore.historyEntryBelongsToAccount(
                                record.message, activeUser.username, currentStaffName);
                if (matchesSection && ownedArchive
                        && historyDateMatches(record.date,
                                (String) dateFilter.getSelectedItem())
                        && historyCategoryMatches(title, record,
                                (String) categoryFilter.getSelectedItem())) {
                    filtered.add(record);
                }
            }
            Runnable toggleFilter = () -> {
                filterStrip.setVisible(!filterStrip.isVisible());
                page.revalidate();
                page.repaint();
            };
            Runnable export = () -> showHistoryExportChoice(title, filtered);
            result.removeAll();
            if ("Stock Order Logs".equals(title)) {
                result.add(buildStockOrderLogTable(filtered, toggleFilter, export),
                        BorderLayout.CENTER);
            } else if ("Customer Order Logs".equals(title)) {
                result.add(buildCustomerOrderLogTable(filtered, toggleFilter, export),
                        BorderLayout.CENTER);
            } else {
                result.add(historyCard(title, filtered, toggleFilter, export),
                        BorderLayout.CENTER);
            }
            result.revalidate();
            result.repaint();
        };
        refreshReference[0] = refresh;
        search.addActionListener(event -> refresh.run());
        refresh.run();
        return page;
    }

    private boolean isProductionRecord(String message) {
        return message.startsWith("Produced:");
    }

    private boolean isStockOrderRecord(String message) {
        String value = message.toLowerCase(Locale.ROOT);
        return value.contains("approved stock request")
                || value.contains("rejected stock request")
                || value.contains("cancelled stock request");
    }

    private boolean isCustomerOrderRecord(String message) {
        return message.startsWith("Completed customer order:")
                || message.startsWith("Cancelled customer order:");
    }

    private boolean isMaterialConsumptionRecord(String message) {
        String value = message.toLowerCase(Locale.ROOT);
        return value.startsWith("deducted:") || value.startsWith("consumed for ");
    }

    private JButton historyOverflowButton(
            Runnable toggleFilter, Runnable export) {
        JButton button = compactOverflowButton();
        button.addActionListener(event -> {
            JPopupMenu popup = modernOverflowPopup();
            JMenuItem filter = modernMenuItem("Filter Logs");
            JMenuItem exportPrint = modernMenuItem("Export / Print");
            filter.addActionListener(action -> toggleFilter.run());
            exportPrint.addActionListener(action -> export.run());
            for (JMenuItem item : new JMenuItem[] {filter, exportPrint}) {
                item.setPreferredSize(new Dimension(198, 34));
                popup.add(item);
            }
            popup.setPopupSize(210, 80);
            popup.show(button, button.getWidth() - 210, button.getHeight());
        });
        return button;
    }

    private JButton compactOverflowButton() {
        JButton button = new JButton() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isRollover()
                        ? (theme.isDark() ? new Color(0x383C45) : new Color(0xF3F0EA))
                        : (theme.isDark() ? new Color(0x252832) : Color.WHITE));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
                g.setColor(theme.isDark()
                        ? new Color(0x4A4E58) : new Color(0xDDD7CC));
                g.setStroke(new java.awt.BasicStroke(1.0f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
                g.setColor(theme.text());
                for (int x : new int[] {getWidth() / 2 - 6, getWidth() / 2,
                        getWidth() / 2 + 6}) {
                    g.fillOval(x - 1, getHeight() / 2 - 1, 3, 3);
                }
                g.dispose();
            }
        };
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setPreferredSize(new Dimension(30, 30));
        button.setMinimumSize(new Dimension(30, 30));
        button.setMaximumSize(new Dimension(30, 30));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        button.setToolTipText("More options");
        return button;
    }

    private JComboBox<String> historyPillDropdown(String[] options) {
        JComboBox<String> filter = new JComboBox<String>(options) {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xF4F0E8));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.dispose();
                super.paintComponent(graphics);
                g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xDDD7CC));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.dispose();
            }
        };
        filter.setUI(new BasicComboBoxUI() {
            @Override
            public void paintCurrentValueBackground(Graphics graphics,
                                                    java.awt.Rectangle bounds,
                                                    boolean hasFocus) { }
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    private static final long serialVersionUID = 1L;
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(new Color(0x78726A));
                        g.setStroke(new java.awt.BasicStroke(1.6f,
                                java.awt.BasicStroke.CAP_ROUND,
                                java.awt.BasicStroke.JOIN_ROUND));
                        int x = getWidth() / 2;
                        int y = getHeight() / 2 - 1;
                        g.drawLine(x - 4, y - 2, x, y + 2);
                        g.drawLine(x, y + 2, x + 4, y - 2);
                        g.dispose();
                    }
                };
                arrow.setOpaque(false);
                arrow.setContentAreaFilled(false);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setPreferredSize(new Dimension(30, 30));
                return arrow;
            }

            @Override
            protected BasicComboPopup createPopup() {
                final boolean dark = theme.isDark();
                final Color card = dark ? new Color(0x211F1C) : Color.WHITE;
                final Color border = dark ? new Color(0x38342F) : new Color(0xDDD7CC);
                return new BasicComboPopup(comboBox) {
                    private static final long serialVersionUID = 1L;
                    @Override
                    protected JScrollPane createScroller() {
                        JScrollPane popupScroller = super.createScroller();
                        JScrollBar verticalBar = popupScroller.getVerticalScrollBar();
                        if (verticalBar != null) {
                            verticalBar.setUI(new TowHitchCore.MinimalScrollBarUI(theme));
                            verticalBar.setPreferredSize(new Dimension(6, 0));
                        }
                        JScrollBar horizontalBar = popupScroller.getHorizontalScrollBar();
                        if (horizontalBar != null) {
                            horizontalBar.setUI(new TowHitchCore.MinimalScrollBarUI(theme));
                            horizontalBar.setPreferredSize(new Dimension(0, 6));
                        }
                        return popupScroller;
                    }
                    @Override
                    protected void configurePopup() {
                        super.configurePopup();
                        setOpaque(false);
                        setBackground(card);
                        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
                        scroller.setOpaque(false);
                        scroller.setBorder(BorderFactory.createEmptyBorder());
                        scroller.getViewport().setOpaque(false);
                        scroller.getViewport().setBackground(card);
                        configureSlimScrollbars(scroller);
                    }
                    @Override
                    protected void configureList() {
                        super.configureList();
                        list.setOpaque(false);
                        list.setFixedCellHeight(34);
                        list.setBorder(BorderFactory.createEmptyBorder());
                        list.setCellRenderer(new DropdownPopupCellRenderer(
                                card, border, dark ? new Color(0x34302B)
                                        : new Color(0xF4F0E8),
                                dark ? new Color(0xF4F0E8) : new Color(0x1C1B19)));
                    }
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(card);
                        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                        g.setColor(border);
                        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                        g.dispose();
                    }
                    @Override
                    public void show(Component invoker, int x, int y) {
                        super.show(invoker, x, y + 4);
                    }
                };
            }
        });
        filter.setOpaque(false);
        filter.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 4));
        filter.setFont(new Font("SansSerif", Font.PLAIN, 12));
        filter.setForeground(new Color(0x1C1B19));
        filter.setBackground(new Color(0xF4F0E8));
        filter.setPreferredSize(new Dimension(148, 32));
        filter.setRenderer(new DropdownPopupCellRenderer(Color.WHITE,
                new Color(0xDDD7CC), new Color(0xF4F0E8), new Color(0x1C1B19)));
        return filter;
    }

    private static final class DropdownPopupCellRenderer extends JLabel
            implements javax.swing.ListCellRenderer<Object> {
        private static final long serialVersionUID = 1L;
        private final Color card;
        private final Color highlight;
        private final Color foreground;
        private boolean selected;
        private boolean popupCell;

        private DropdownPopupCellRenderer(Color card, Color border,
                                          Color highlight, Color foreground) {
            this.card = card;
            this.highlight = highlight;
            this.foreground = foreground;
            setOpaque(false);
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focus) {
            this.selected = selected;
            this.popupCell = index >= 0;
            setText(value == null ? "" : value.toString());
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setForeground(foreground);
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (popupCell) {
                g.setColor(selected ? highlight : card);
                g.fillRoundRect(4, 1, getWidth() - 8, getHeight() - 2, 8, 8);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private TowHitchCore.RoundedButton filterResetButton() {
        TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(
                "Reset", theme.isDark() ? new Color(0x2C2824) : Color.WHITE,
                theme.isDark() ? new Color(0xEAE6DF) : new Color(0x2A2723), 16, theme);
        button.setFont(new Font("SansSerif", Font.BOLD, 11));
        button.setPreferredSize(new Dimension(76, 32));
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics graphics, JComponent component) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                boolean dark = theme.isDark();
                Color fill = dark ? new Color(0x2C2824) : Color.WHITE;
                if (button.getModel().isRollover()) {
                    fill = dark ? new Color(0x38342F) : new Color(0xEFECE6);
                }
                g.setColor(fill);
                g.fillRoundRect(0, 0, button.getWidth() - 1,
                        button.getHeight() - 1, 16, 16);
                g.setColor(dark ? new Color(0x4A453E) : new Color(0xC4BDB0));
                g.drawRoundRect(0, 0, button.getWidth() - 1,
                        button.getHeight() - 1, 16, 16);
                g.setFont(button.getFont());
                g.setColor(dark ? new Color(0xEAE6DF) : new Color(0x2A2723));
                FontMetrics metrics = g.getFontMetrics();
                g.drawString(button.getText(),
                        (button.getWidth() - metrics.stringWidth(button.getText())) / 2,
                        (button.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
                g.dispose();
            }
        });
        return button;
    }

    private JPopupMenu modernOverflowPopup() {
        JPopupMenu popup = new JPopupMenu() {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.WHITE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.setColor(new Color(0xDDD7CC));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.dispose();
            }
        };
        popup.setOpaque(false);
        popup.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        return popup;
    }

    private JMenuItem modernMenuItem(String text) {
        JMenuItem item = new JMenuItem(text);
        item.setOpaque(false);
        item.setFont(new Font("SansSerif", Font.PLAIN, 12));
        item.setForeground(new Color(0x1C1B19));
        item.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        item.setUI(new BasicMenuItemUI() {
            @Override
            protected void paintBackground(Graphics graphics, JMenuItem menuItem,
                                           Color background) {
                if (menuItem.getModel().isArmed() || menuItem.getModel().isSelected()) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(new Color(0xF4F0E8));
                    g.fillRoundRect(2, 1, menuItem.getWidth() - 4,
                            menuItem.getHeight() - 2, 9, 9);
                    g.dispose();
                }
            }
        });
        return item;
    }

    private void addHistoryFilterControl(JPanel strip, String labelText,
                                         JComboBox<String> control) {
        JLabel label = textLabel(labelText, 11, true, theme.secondaryText());
        strip.add(label);
        strip.add(control);
    }

    private String[] historyCategoryFilterOptions(String title) {
        if ("Stock Order Logs".equals(title)) {
            return new String[] {"All Status", "Approved", "Rejected", "Cancelled"};
        }
        if ("Customer Order Logs".equals(title)) {
            return new String[] {"All Status", "Completed / Released", "Cancelled"};
        }
        List<String> options = new ArrayList<>();
        options.add("All Products");
        try {
            for (TowHitchCore.InventoryItem item : TowHitchCore.loadInventory()) {
                if ("F".equals(item.type) && !options.contains(item.itemName)) {
                    options.add(item.itemName);
                }
            }
        } catch (IOException e) {
            showDataError("Unable to load inventory_data.txt", e);
        }
        return options.toArray(new String[0]);
    }

    private boolean historyDateMatches(String date, String filter) {
        if (filter == null || "All Dates".equals(filter)) return true;
        try {
            LocalDate value = LocalDate.parse(date);
            LocalDate today = LocalDate.now();
            if ("Today".equals(filter)) return value.equals(today);
            if ("Last 7 Days".equals(filter)) {
                return !value.isBefore(today.minusDays(6)) && !value.isAfter(today);
            }
            return YearMonth.from(value).equals(YearMonth.from(today));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private boolean historyCategoryMatches(String title, HistoryRecord record,
                                           String filter) {
        if (filter == null || filter.startsWith("All ")) return true;
        String message = TowHitchCore.stripHistoryAccountMetadata(record.message);
        if ("Stock Order Logs".equals(title)) {
            return filter.equalsIgnoreCase(message.startsWith("Approved stock request:")
                    ? "Approved" : message.startsWith("Rejected stock request:")
                            ? "Rejected" : message.startsWith("Cancelled stock request:")
                                    ? "Cancelled" : "");
        }
        if ("Customer Order Logs".equals(title)) {
            return filter.equals("Cancelled")
                    ? message.startsWith("Cancelled customer order:")
                    : message.startsWith("Completed customer order:");
        }
        String product = "Product Logs".equals(title)
                ? historyActivityValues(record, true)[0]
                : historyActivityValues(record, false)[1];
        return product.equalsIgnoreCase(filter);
    }

    private void showHistoryExportChoice(String title, List<HistoryRecord> records) {
        JDialog dialog = reportDialog("Export / Print", 440, 190);
        JPanel content = reportContent();
        content.add(reportHeading(dialog, "Export / Print"), BorderLayout.NORTH);
        JLabel description = textLabel("Choose an action for " + title + ".",
                13, false, new Color(0x78726A));
        description.setBorder(BorderFactory.createEmptyBorder(20, 2, 18, 2));
        content.add(description, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = reportSecondaryButton("Cancel");
        TowHitchCore.RoundedButton print = reportSecondaryButton("Print Report");
        print.setIcon(new PrinterReportIcon());
        print.setIconTextGap(7);
        TowHitchCore.RoundedButton export = reportPrimaryButton("Export CSV");
        cancel.addActionListener(event -> dialog.dispose());
        print.addActionListener(event -> {
            dialog.dispose();
            showPrintPreview(title, records);
        });
        export.addActionListener(event -> {
            dialog.dispose();
            showSaveCsvDialog(title, records);
        });
        actions.add(cancel);
        actions.add(print);
        actions.add(export);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        showReportDialog(dialog);
    }

    private List<String[]> historyExportRows(String title, List<HistoryRecord> records) {
        List<String[]> rows = new ArrayList<>();
        if ("Product Logs".equals(title)) {
            rows.add(new String[] {"Product", "Qty", "Produced By", "Date & Time"});
            for (HistoryRecord record : records) {
                String[] values = historyActivityValues(record, true);
                rows.add(new String[] {values[0], values[1], values[2], historyDateTime(record)});
            }
        } else if ("Material Consumption".equals(title)) {
            rows.add(new String[] {"Material", "Used For", "Qty", "Consumed By", "Date & Time"});
            for (HistoryRecord record : records) {
                String[] values = historyActivityValues(record, false);
                rows.add(new String[] {values[0], values[1], values[2], values[3],
                        historyDateTime(record)});
            }
        } else if ("Stock Order Logs".equals(title)) {
            rows.add(new String[] {"Status", "Material", "Qty", "Requested By", "Date", "Reviewed By"});
            for (HistoryRecord record : records) {
                String message = TowHitchCore.stripHistoryAccountMetadata(record.message);
                String status = message.startsWith("Approved stock request:") ? "APPROVED"
                        : message.startsWith("Cancelled stock request:") ? "CANCELLED" : "REJECTED";
                String body = message.substring(message.indexOf(':') + 1).trim();
                int requesterIndex = body.indexOf(" requested by ");
                String request = requesterIndex < 0 ? body : body.substring(0, requesterIndex);
                String requestedBy = "";
                if (requesterIndex >= 0) {
                    String rest = body.substring(requesterIndex + " requested by ".length());
                    int separator = rest.indexOf(" - ");
                    requestedBy = separator < 0 ? rest : rest.substring(0, separator);
                }
                int quantityEnd = request.indexOf(' ');
                String quantity = quantityEnd < 0 ? "" : request.substring(0, quantityEnd);
                String material = quantityEnd < 0 ? request : request.substring(quantityEnd + 1);
                rows.add(new String[] {status, material, quantity, requestedBy,
                        formatShortHistoryDate(record.date), "Admin"});
            }
        } else {
            rows.add(new String[] {"Order #", "Status", "Qty", "Total Price",
                    "Customer", "Date", "Processed By"});
            Map<String, TowHitchCore.CustomerOrder> orders = customerOrderHistoryIndex();
            for (HistoryRecord record : records) {
                boolean released = record.message.startsWith("Completed customer order:");
                String id = historyOrderId(record.message);
                TowHitchCore.CustomerOrder order = orders.get(id);
                rows.add(new String[] {id, released ? "RELEASED" : "CANCELLED",
                        order == null ? "" : Integer.toString(order.quantity),
                        order == null ? "" : TowHitchCore.formatPrice(order.getTotalAmount()),
                        order == null ? "" : order.customerName,
                        formatShortHistoryDate(record.date), historyActor(record.message)});
            }
        }
        return rows;
    }

    private void showSaveCsvDialog(String title, List<HistoryRecord> records) {
        String fileName = "TowHitch_" + title.replaceAll("[^A-Za-z0-9]", "")
                + "_" + LocalDate.now() + ".csv";
        JDialog dialog = reportDialog("Save CSV Report", 520, 285);
        JPanel content = reportContent();
        content.add(reportHeading(dialog, "Save CSV Report"), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(14, 2, 12, 2));
        JTextField nameField = reportTextField(fileName);
        JComboBox<String> location = historyPillDropdown(reportLocationOptions());
        addReportFormRow(form, "File Name", nameField, 0);
        JButton browse = reportSecondaryButton("Browse...");
        browse.addActionListener(event -> {
            FileDialog chooser = new FileDialog(frame, "Choose Save Location", FileDialog.SAVE);
            chooser.setFile(nameField.getText().trim());
            chooser.setVisible(true);
            if (chooser.getFile() != null && chooser.getDirectory() != null) {
                String custom = "Custom — " + chooser.getDirectory();
                if (((javax.swing.DefaultComboBoxModel<String>) location.getModel())
                        .getIndexOf(custom) < 0) location.addItem(custom);
                location.setSelectedItem(custom);
            }
        });
        JPanel locationRow = new JPanel(new BorderLayout(8, 0));
        locationRow.setOpaque(false);
        locationRow.add(location, BorderLayout.CENTER);
        locationRow.add(browse, BorderLayout.EAST);
        addReportFormRow(form, "Save Location", locationRow, 1);
        content.add(form, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = reportSecondaryButton("Cancel");
        TowHitchCore.RoundedButton save = reportPrimaryButton("Save CSV");
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            String enteredName = nameField.getText().trim();
            if (enteredName.isEmpty()) {
                nameField.requestFocusInWindow();
                return;
            }
            if (!enteredName.toLowerCase(Locale.ROOT).endsWith(".csv")) {
                enteredName += ".csv";
            }
            Path selected = reportLocationPath((String) location.getSelectedItem())
                    .resolve(enteredName);
            try (java.io.BufferedWriter writer = Files.newBufferedWriter(
                    selected, StandardCharsets.UTF_8)) {
                for (String[] row : historyExportRows(title, records)) {
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) writer.write(',');
                        writer.write(csvEscape(row[i]));
                    }
                    writer.newLine();
                }
                dialog.dispose();
                showReportNotice("Report saved", selected.toAbsolutePath().toString());
            } catch (IOException e) {
                showReportNotice("Unable to save report", e.getMessage());
            }
        });
        actions.add(cancel);
        actions.add(save);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        showReportDialog(dialog);
    }

    private String[] reportLocationOptions() {
        return new String[] {"Documents", "Desktop", "Downloads"};
    }

    private Path reportLocationPath(String location) {
        Path home = Paths.get(System.getProperty("user.home", "."));
        if (location != null && location.startsWith("Custom — ")) {
            return Paths.get(location.substring("Custom — ".length()));
        }
        String folder = "Downloads".equals(location) ? "Downloads"
                : "Desktop".equals(location) ? "Desktop" : "Documents";
        return home.resolve(folder);
    }

    private void showPrintPreview(String title, List<HistoryRecord> records) {
        List<String[]> rows = historyExportRows(title, records);
        JTextArea preview = new JTextArea(reportPreviewText(title, rows));
        preview.setEditable(false);
        preview.setFont(new Font("Monospaced", Font.PLAIN, 11));
        preview.setForeground(new Color(0x1C1B19));
        preview.setBackground(Color.WHITE);
        preview.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        preview.setLineWrap(false);
        JScrollPane paper = new JScrollPane(preview);
        configureSlimScrollbars(paper);
        paper.setBorder(BorderFactory.createLineBorder(new Color(0xDDD7CC)));
        paper.getViewport().setBackground(Color.WHITE);
        JDialog dialog = reportDialog("Print Preview", 790, 610);
        JPanel content = reportContent();
        content.add(reportHeading(dialog, "Print Preview"), BorderLayout.NORTH);
        content.add(paper, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = reportSecondaryButton("Cancel");
        TowHitchCore.RoundedButton print = reportPrimaryButton("Print Now");
        cancel.addActionListener(event -> dialog.dispose());
        print.addActionListener(event -> {
            dialog.dispose();
            printHistoryReport(title, records);
        });
        actions.add(cancel);
        actions.add(print);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        showReportDialog(dialog);
    }

    private String reportPreviewText(String title, List<String[]> rows) {
        StringBuilder text = new StringBuilder("TOW HITCH BY 5-21\n")
                .append(title).append("\n")
                .append("Generated ").append(LocalDate.now()).append("\n\n");
        for (String[] row : rows) text.append(String.join("   |   ", row)).append('\n');
        return text.toString();
    }

    private JDialog reportDialog(String title, int width, int height) {
        JDialog dialog = new JDialog(frame, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(frame);
        return dialog;
    }

    private JPanel reportContent() {
        TowHitchCore.RoundedPanel content = new TowHitchCore.RoundedPanel(18);
        content.setBackground(Color.WHITE);
        content.setLayout(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(new Color(0xDDD7CC), 18),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        return content;
    }

    private JPanel reportHeading(JDialog dialog, String title) {
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(textLabel(title, 18, true, new Color(0x1C1B19)),
                BorderLayout.CENTER);
        JButton close = reportCloseButton();
        close.addActionListener(event -> dialog.dispose());
        heading.add(close, BorderLayout.EAST);
        return heading;
    }

    private JButton reportCloseButton() {
        JButton close = new JButton("×");
        close.setFont(new Font("SansSerif", Font.PLAIN, 20));
        close.setForeground(new Color(0x78726A));
        close.setPreferredSize(new Dimension(32, 30));
        close.setOpaque(false);
        close.setContentAreaFilled(false);
        close.setBorder(BorderFactory.createEmptyBorder());
        close.setFocusPainted(false);
        return close;
    }

    private TowHitchCore.RoundedButton reportPrimaryButton(String text) {
        TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(
                text, new Color(0x181715), Color.WHITE, 18, theme);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(116, 38));
        return button;
    }

    private TowHitchCore.RoundedButton reportSecondaryButton(String text) {
        TowHitchCore.RoundedButton button = new TowHitchCore.RoundedButton(
                text, new Color(0xF4F0E8), new Color(0x1C1B19), 18, theme) {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xDDD7CC));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.dispose();
            }
        };
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(text.startsWith("Print") ? 132 : 100, 38));
        return button;
    }

    private JTextField reportTextField(String value) {
        JTextField field = new JTextField(value);
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setForeground(new Color(0x1C1B19));
        field.setBackground(new Color(0xF4F0E8));
        field.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(new Color(0xDDD7CC), 10),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        field.setPreferredSize(new Dimension(280, 36));
        return field;
    }

    private void addReportFormRow(JPanel form, String label, Component field, int row) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(7, 0, 7, 12);
        form.add(textLabel(label, 12, true, new Color(0x78726A)), labelConstraints);
        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(7, 0, 7, 0);
        form.add(field, fieldConstraints);
    }

    private void showReportDialog(JDialog dialog) {
        dialog.setBackground(new Color(0, 0, 0, 0));
        dialog.setVisible(true);
    }

    private void showReportNotice(String title, String message) {
        JDialog dialog = reportDialog(title, 430, 175);
        JPanel content = reportContent();
        content.add(reportHeading(dialog, title), BorderLayout.NORTH);
        String escaped = message == null ? "" : message.replace("&", "&amp;")
                .replace("<", "&lt;").replace(">", "&gt;");
        JLabel text = new JLabel("<html><div style='width:350px'>" + escaped + "</div></html>");
        text.setFont(new Font("SansSerif", Font.PLAIN, 12));
        text.setForeground(new Color(0x78726A));
        content.add(text, BorderLayout.CENTER);
        TowHitchCore.RoundedButton okay = reportPrimaryButton("Okay");
        okay.addActionListener(event -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(okay);
        content.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        showReportDialog(dialog);
    }

    private boolean showBulkConfirmation(String title, String message,
                                         String confirmLabel) {
        return showBulkActionDialog(title, message, confirmLabel);
    }

    private boolean showBulkActionDialog(String title, String message,
                                         String confirmLabel) {
        JDialog dialog = reportDialog(title, 460, 205);
        JPanel content = reportContent();
        content.add(reportHeading(dialog, title), BorderLayout.NORTH);
        String escaped = message == null ? "" : message.replace("&", "&amp;")
                .replace("<", "&lt;").replace(">", "&gt;");
        JLabel detail = new JLabel("<html><div style='width:380px'>"
                + escaped + "</div></html>");
        detail.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detail.setForeground(new Color(0x4B4640));
        content.add(detail, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = reportSecondaryButton("Cancel");
        TowHitchCore.RoundedButton confirm = reportPrimaryButton(confirmLabel);
        boolean[] confirmed = {false};
        cancel.addActionListener(event -> dialog.dispose());
        confirm.addActionListener(event -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        actions.add(cancel);
        actions.add(confirm);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(confirm);
        showReportDialog(dialog);
        return confirmed[0];
    }

    private static final class PrinterReportIcon implements javax.swing.Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x78726A));
            g.drawRoundRect(x + 3, y + 5, 12, 7, 2, 2);
            g.drawRect(x + 5, y + 2, 8, 5);
            g.drawRect(x + 5, y + 10, 8, 5);
            g.drawLine(x + 7, y + 12, x + 11, y + 12);
            g.dispose();
        }
    }

    private String csvEscape(String value) {
        return "\"" + (value == null ? "" : value).replace("\"", "\"\"") + "\"";
    }

    private void printHistoryReport(String title, List<HistoryRecord> records) {
        List<String[]> rows = historyExportRows(title, records);
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Tow Hitch " + title);
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            int rowsPerPage = Math.max(1,
                    (int) ((pageFormat.getImageableHeight() - 54) / 16));
            int first = 1 + pageIndex * rowsPerPage;
            if (pageIndex > 0 && first >= rows.size()) return Printable.NO_SUCH_PAGE;
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.drawString("Tow Hitch - " + title, 0, 18);
            g.setFont(new Font("SansSerif", Font.PLAIN, 9));
            int y = 38;
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(printableHistoryRow(rows.get(0), metrics,
                    (int) pageFormat.getImageableWidth()), 0, y);
            y += 16;
            int end = Math.min(rows.size(), first + rowsPerPage);
            for (int i = first; i < end; i++, y += 16) {
                g.drawString(printableHistoryRow(rows.get(i), metrics,
                        (int) pageFormat.getImageableWidth()), 0, y);
            }
            g.dispose();
            return Printable.PAGE_EXISTS;
        });
        if (!job.printDialog()) return;
        try {
            job.print();
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(frame, "Unable to print report: " + e.getMessage(),
                    "Print Report", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String printableHistoryRow(String[] values, FontMetrics metrics, int maxWidth) {
        String line = String.join(" | ", values);
        while (!line.isEmpty() && metrics.stringWidth(line) > maxWidth - 8) {
            line = line.substring(0, line.length() - 1);
        }
        return line;
    }

    private JPanel buildStockOrderLogTable(List<HistoryRecord> records,
                                          Runnable toggleFilter, Runnable export) {
        return buildStructuredHistoryTable("Stock Order Logs",
                new String[] {"Status", "Material", "Qty", "Requested By", "Date", "Reviewed By"},
                STOCK_LOG_COLUMNS, records, false, toggleFilter, export);
    }

    private JPanel buildCustomerOrderLogTable(List<HistoryRecord> records,
                                              Runnable toggleFilter, Runnable export) {
        return buildStructuredHistoryTable("Customer Order Logs",
                new String[] {"Order #", "Status", "Qty", "Total Price",
                        "Customer", "Date", "Processed By"},
                CUSTOMER_LOG_COLUMNS, records, true, toggleFilter, export);
    }

    private JPanel buildStructuredHistoryTable(String title, String[] headers, int[] widths,
                                               List<HistoryRecord> records,
                                               boolean customerOrders, Runnable toggleFilter,
                                               Runnable export) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.isDark() ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel cardHeading = new JPanel(new BorderLayout(8, 0));
        cardHeading.setOpaque(false);
        cardHeading.add(textLabel(title, 16, true, theme.text()), BorderLayout.CENTER);
        cardHeading.add(historyOverflowButton(toggleFilter, export), BorderLayout.EAST);
        card.add(cardHeading, BorderLayout.NORTH);
        JPanel rows = verticalPanel();
        Map<String, TowHitchCore.CustomerOrder> orders = customerOrders
                ? customerOrderHistoryIndex() : new HashMap<>();
        for (HistoryRecord record : records) {
            rows.add(customerOrders
                    ? customerOrderLogRow(record, widths, orders)
                    : stockOrderLogRow(record, widths));
            rows.add(Box.createVerticalStrut(6));
        }
        if (records.isEmpty()) {
            rows.add(textLabel("No history records yet.", 12, false,
                    theme.secondaryText()));
        }
        JPanel table = new JPanel(new BorderLayout(0, 6));
        table.setOpaque(false);
        JPanel header = tableHeader(headers, widths);
        JScrollPane scroll = scroll(rows);
        alignHeaderToTableViewport(header, scroll);
        table.add(header, BorderLayout.NORTH);
        table.add(scroll, BorderLayout.CENTER);
        card.add(table, BorderLayout.CENTER);
        return card;
    }

    private JPanel stockOrderLogRow(HistoryRecord record, int[] widths) {
        String message = TowHitchCore.stripHistoryAccountMetadata(record.message);
        boolean approved = message.startsWith("Approved stock request:");
        boolean cancelled = message.startsWith("Cancelled stock request:");
        String status = approved ? "APPROVED" : cancelled ? "CANCELLED" : "REJECTED";
        String body = message.substring(message.indexOf(":") + 1).trim();
        String requestedByMarker = " requested by ";
        int requestedByIndex = body.indexOf(requestedByMarker);
        String request = requestedByIndex >= 0 ? body.substring(0, requestedByIndex) : body;
        String requestedBy = "";
        String reviewer = "Admin";
        if (requestedByIndex >= 0) {
            String remainder = body.substring(requestedByIndex + requestedByMarker.length());
            int reviewerIndex = remainder.indexOf(" - ");
            if (reviewerIndex >= 0) {
                requestedBy = remainder.substring(0, reviewerIndex);
                if (cancelled) {
                    reviewer = remainder.substring(reviewerIndex + 3);
                }
            } else {
                requestedBy = remainder;
            }
        }
        int quantityEnd = request.indexOf(' ');
        String quantity = quantityEnd > 0 ? request.substring(0, quantityEnd) : "";
        String material = quantityEnd > 0 ? request.substring(quantityEnd + 1) : request;

        JPanel row = rowPanel();
        addCell(row, new TowHitchCore.StatusPillBadge(status, theme), 0, widths,
                SwingConstants.CENTER);
        addCell(row, tableNameCell(material), 1, widths, SwingConstants.LEFT);
        addCell(row, tableCell(quantity), 2, widths, SwingConstants.CENTER);
        addCell(row, tableCell(requestedBy), 3, widths, SwingConstants.LEFT);
        addCell(row, tableCell(formatShortHistoryDate(record.date)),
                4, widths, SwingConstants.CENTER);
        addCell(row, tableCell(reviewer), 5, widths, SwingConstants.LEFT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private JPanel customerOrderLogRow(HistoryRecord record, int[] widths,
                                       Map<String, TowHitchCore.CustomerOrder> orders) {
        boolean released = record.message.startsWith("Completed customer order:");
        String status = released ? "RELEASED" : "CANCELLED";
        String id = historyOrderId(record.message);
        TowHitchCore.CustomerOrder order = orders.get(id);
        String quantity = order == null ? "" : Integer.toString(order.quantity);
        String customer = order == null ? "" : order.customerName;

        JPanel row = rowPanel();
        addCell(row, tableCell(id), 0, widths, SwingConstants.CENTER);
        addCell(row, new TowHitchCore.StatusPillBadge(status, theme), 1, widths,
                SwingConstants.CENTER);
        addCell(row, tableCell(quantity), 2, widths, SwingConstants.CENTER);
        addCell(row, tableCell(order == null ? "" :
                        TowHitchCore.formatPrice(order.getTotalAmount())),
                3, widths, SwingConstants.CENTER);
        addCell(row, tableCell(customer), 4, widths, SwingConstants.LEFT);
        addCell(row, tableCell(formatShortHistoryDate(record.date)),
                5, widths, SwingConstants.CENTER);
        addCell(row, tableCell(historyActor(record.message)), 6, widths, SwingConstants.LEFT);
        if (order != null) {
            setOrderRowHeight(row, order);
            makeOrderRowClickable(row, order);
        } else {
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        }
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

    private Map<String, TowHitchCore.CustomerOrder> customerOrderHistoryIndex() {
        Map<String, TowHitchCore.CustomerOrder> result = new HashMap<>();
        try {
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                result.put(order.orderId, order);
            }
        } catch (IOException e) {
            showDataError("Unable to load customer_orders.txt", e);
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
        message = TowHitchCore.stripHistoryAccountMetadata(message);
        int separator = message.lastIndexOf(" - ");
        if (separator < 0) return "";
        String action = message.substring(separator + 3);
        int by = action.indexOf(" by ");
        if (by >= 0) return action.substring(by + 4).replaceFirst("^(Owner|Customer) ", "");
        if (action.startsWith("Confirmed by ")) return action.substring("Confirmed by ".length());
        return action;
    }

    private JPanel buildTrashPage() {
        JPanel page = pageShell("Trash",
                "30-day recovery archive for recently deleted inventory items and records.");
        JPanel pageHeader = (JPanel) page.getComponent(0);
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerActions.setOpaque(false);
        JButton menuButton = compactOverflowButton();
        menuButton.addActionListener(event -> showTrashActions(menuButton));
        headerActions.add(menuButton);
        pageHeader.add(headerActions, BorderLayout.EAST);
        JPanel list = new JPanel(new BorderLayout(0, 7));
        list.setOpaque(false);
        int[] widths = TRASH_COLUMNS;
        JPanel header = tableHeader(new String[] {
                "Item", "Category", "Qty", "Deleted By", "Deleted Date", "Expires In", ""
        }, widths);
        JPanel rows = verticalPanel();
        List<TowHitchCore.TrashEntry> entries = new ArrayList<>();
        try {
            for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
                if (isVisibleTrashEntry(entry)) entries.add(entry);
            }
        } catch (IOException e) {
            showDataError("Unable to load trash_bin.txt", e);
        }
        Set<String> visibleIds = new HashSet<>();
        for (TowHitchCore.TrashEntry entry : entries) visibleIds.add(entry.id);
        selectedTrashEntryIds.retainAll(visibleIds);
        for (TowHitchCore.TrashEntry entry : entries) {
            rows.add(trashRow(entry, widths));
            rows.add(Box.createVerticalStrut(7));
        }
        if (rows.getComponentCount() == 0) {
            rows.add(textLabel("Trash is empty.", 13, false, theme.secondaryText()));
        }
        JScrollPane data = scroll(rows);
        data.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        data.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        JPanel headerSlot = new JPanel(new BorderLayout());
        headerSlot.setOpaque(false);
        headerSlot.add(header, BorderLayout.CENTER);
        headerSlot.add(Box.createHorizontalStrut(
                data.getVerticalScrollBar().getPreferredSize().width), BorderLayout.EAST);
        JPanel tableTop = new JPanel(new BorderLayout(0, 8));
        tableTop.setOpaque(false);
        if (trashSelectionMode) tableTop.add(trashBulkActionBar(), BorderLayout.NORTH);
        tableTop.add(headerSlot, BorderLayout.CENTER);
        list.add(tableTop, BorderLayout.NORTH);
        list.add(data, BorderLayout.CENTER);
        page.add(sectionContainer(list), BorderLayout.CENTER);
        return page;
    }

    private JPanel trashRow(TowHitchCore.TrashEntry entry, int[] widths) {
        JPanel row = rowPanel();
        Component itemCell = tableNameCell(entry.itemName);
        if (trashSelectionMode) {
            JCheckBox select = new JCheckBox();
            select.setOpaque(false);
            select.setFocusPainted(false);
            select.setSelected(selectedTrashEntryIds.contains(entry.id));
            select.addActionListener(event -> {
                if (select.isSelected()) selectedTrashEntryIds.add(entry.id);
                else selectedTrashEntryIds.remove(entry.id);
                buildApplication();
            });
            JPanel selectionCell = new JPanel(new BorderLayout(8, 0));
            selectionCell.setOpaque(false);
            selectionCell.add(select, BorderLayout.WEST);
            selectionCell.add(itemCell, BorderLayout.CENTER);
            itemCell = selectionCell;
        }
        addCell(row, itemCell, 0, widths, SwingConstants.LEFT);
        addCell(row, tableCell(trashCategoryLabel(entry.category)), 1, widths, SwingConstants.LEFT);
        addCell(row, tableCell(Integer.toString(entry.quantity)), 2, widths, SwingConstants.CENTER);
        addCell(row, tableCell(entry.deletedBy), 3, widths, SwingConstants.LEFT);
        addCell(row, tableCell(TowHitchCore.formatSmartDate(entry.deletedAtIso)),
                4, widths, SwingConstants.LEFT);
        long age;
        try {
            age = java.time.temporal.ChronoUnit.DAYS.between(
                    java.time.LocalDateTime.parse(entry.deletedAtIso),
                    java.time.LocalDateTime.now());
        } catch (RuntimeException e) {
            age = 30;
        }
        long daysRemaining = Math.min(30, Math.max(0, 30 - age));
        addCell(row, tableCell(daysRemaining + " days"), 5, widths,
                SwingConstants.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        actions.setOpaque(false);
        if (trashSelectionMode) {
            actions.add(tableCell("\u2014"));
        } else {
            TowHitchCore.RoundedButton restore = actionButton(
                    "Restore", GREEN, new Color(0xF8FAFC));
            TowHitchCore.RoundedButton delete = actionButton(
                    "Delete Permanently", RED, new Color(0xFAF8F5));
            restore.addActionListener(event -> restoreTrashEntry(entry));
            delete.addActionListener(event -> permanentlyDeleteTrashEntry(entry));
            actions.add(restore);
            actions.add(delete);
        }
        addCell(row, actions, 6, widths, SwingConstants.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return row;
    }

    private void showTrashActions(Component anchor) {
        JPopupMenu popup = modernOverflowPopup();
        JMenuItem selectItem = modernMenuItem("Select Item");
        selectItem.addActionListener(event -> {
            trashSelectionMode = true;
            buildApplication();
        });
        JMenuItem selectAll = modernMenuItem("Select All");
        selectAll.addActionListener(event -> {
            try {
                List<TowHitchCore.TrashEntry> entries = TowHitchCore.loadTrash();
                List<TowHitchCore.TrashEntry> visible = new ArrayList<>();
                for (TowHitchCore.TrashEntry entry : entries) {
                    if (isVisibleTrashEntry(entry)) visible.add(entry);
                }
                boolean allSelected = !visible.isEmpty()
                        && selectedTrashEntryIds.size() == visible.size();
                trashSelectionMode = true;
                selectedTrashEntryIds.clear();
                if (!allSelected) {
                    for (TowHitchCore.TrashEntry entry : visible) {
                        selectedTrashEntryIds.add(entry.id);
                    }
                }
                buildApplication();
            } catch (IOException e) {
                showDataError("Unable to load trash_bin.txt", e);
            }
        });
        for (JMenuItem item : new JMenuItem[] {selectItem, selectAll}) {
            item.setPreferredSize(new Dimension(198, 34));
            popup.add(item);
        }
        popup.setPopupSize(210, 80);
        popup.show(anchor, anchor.getWidth() - 210, anchor.getHeight());
    }

    private JPanel trashBulkActionBar() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JLabel count = textLabel(selectedTrashEntryIds.size() + " selected",
                12, true, theme.secondaryText());
        TowHitchCore.RoundedButton restore = actionButton(
                "Restore Selected", GREEN, new Color(0xF8FAFC));
        TowHitchCore.RoundedButton delete = actionButton(
                "Delete Permanently", RED, new Color(0xFAF8F5));
        TowHitchCore.RoundedButton cancel = actionButton(
                "Cancel", theme.input(), theme.text());
        restore.setEnabled(!selectedTrashEntryIds.isEmpty());
        delete.setEnabled(!selectedTrashEntryIds.isEmpty());
        restore.addActionListener(event -> restoreSelectedTrashEntries());
        delete.addActionListener(event -> permanentlyDeleteSelectedTrashEntries());
        cancel.addActionListener(event -> {
            trashSelectionMode = false;
            selectedTrashEntryIds.clear();
            buildApplication();
        });
        actions.add(count);
        actions.add(restore);
        actions.add(delete);
        actions.add(cancel);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        return actions;
    }

    private void restoreSelectedTrashEntries() {
        if (selectedTrashEntryIds.isEmpty()) return;
        if (!showBulkConfirmation("Restore Items",
                "Restore " + selectedTrashEntryIds.size() + " selected item(s)?",
                "Confirm")) return;
        try {
            TowHitchCore.restoreTrashEntries(new HashSet<>(selectedTrashEntryIds),
                    activeUser.username, currentStaffName);
            selectedTrashEntryIds.clear();
            trashSelectionMode = false;
            buildApplication();
        } catch (IOException | RuntimeException e) {
            showBulkActionDialog("Unable to Restore Items",
                    "Unable to restore selected trash items: " + e.getMessage(), "OK");
        }
    }

    private void permanentlyDeleteSelectedTrashEntries() {
        if (selectedTrashEntryIds.isEmpty()) return;
        if (!showBulkConfirmation("Delete Permanently",
                "Permanently delete " + selectedTrashEntryIds.size()
                        + " selected item(s)? This cannot be undone.",
                "Confirm")) return;
        try {
            TowHitchCore.permanentlyDeleteTrashEntries(
                    new HashSet<>(selectedTrashEntryIds),
                    activeUser.username, currentStaffName);
            selectedTrashEntryIds.clear();
            trashSelectionMode = false;
            buildApplication();
        } catch (IOException | RuntimeException e) {
            showBulkActionDialog("Unable to Delete Items",
                    "Unable to delete selected trash items: " + e.getMessage(), "OK");
        }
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
                if (item.type.equals(type) && item.itemName.equalsIgnoreCase(entry.itemName)) {
                    error("An item with this name already exists in inventory.");
                    return;
                }

            }
            inventory.add(new TowHitchCore.InventoryItem(type, entry.itemName,
                    entry.quantity, entry.minAlert));
            TowHitchCore.saveInventory(inventory);
            if (!entry.extraData.isEmpty()) {
                byte[] decoded = java.util.Base64.getDecoder().decode(entry.extraData);
                Map<String, List<TowHitchCore.BOMItem>> bom = TowHitchCore.loadBOM();
                String[] lines = new String(decoded, StandardCharsets.UTF_8).split("\\n");
                if ("F".equals(type)) {
                    List<TowHitchCore.BOMItem> recipe = new ArrayList<>();
                    for (int i = 1; i < lines.length; i++) {
                        String[] fields = lines[i].split("\\t", -1);
                        if (fields.length == 2) {
                            recipe.add(new TowHitchCore.BOMItem(fields[0],
                                    Integer.parseInt(fields[1])));
                        }
                    }
                    bom.put(entry.itemName, recipe);
                } else if (lines.length > 0 && "RAW".equals(lines[0])) {
                    for (int i = 1; i < lines.length; i++) {
                        String[] fields = lines[i].split("\\t", -1);
                        if (fields.length == 2) {
                            bom.computeIfAbsent(fields[0], ignored -> new ArrayList<>())
                                    .add(new TowHitchCore.BOMItem(entry.itemName,
                                            Integer.parseInt(fields[1])));
                        }
                    }
                }
                TowHitchCore.saveBOM(bom);
            }
            TowHitchCore.removeFromTrash(entry.id);
            TowHitchCore.appendHistory("Restored from Trash: " + entry.itemName
                    + " by " + currentStaffName);
            TowHitchCore.showToast(frame, entry.itemName + " restored", true);
            buildApplication();
        } catch (IOException | RuntimeException e) {
            showDataError("Unable to restore trash item",
                    e instanceof IOException ? (IOException) e : new IOException(e));
        }
    }

    private void permanentlyDeleteTrashEntry(TowHitchCore.TrashEntry entry) {
        if (confirmBeforeDeleting && !TowHitchCore.showModernConfirmDialog(frame,
                "Delete Permanently", "Permanently delete '" + entry.itemName
                        + "'? This cannot be undone.", "Delete", true)) {
            return;
        }
        try {
            TowHitchCore.removeFromTrash(entry.id);
            TowHitchCore.appendHistory("Permanently deleted from Trash: " + entry.itemName
                    + " by " + currentStaffName);
            buildApplication();
        } catch (IOException e) {
            showDataError("Unable to delete trash item", e);
        }
    }

    private String trashCategoryLabel(String category) {
        return "F".equals(category) ? "Finished Goods" : "Unfinished Goods";
    }

    private List<HistoryRecord> readHistory() {
        List<HistoryRecord> result = new ArrayList<>();
        Path file = Paths.get("history_logs.txt").toAbsolutePath();
        if (!Files.isRegularFile(file)) return result;
        try {
            TowHitchCore.backfillMaterialConsumptionUsedFor();
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0; i--) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) continue;
                int tab = line.indexOf('\t');
                String stamp = tab > 0 ? line.substring(0, tab) : "";
                String message = tab > 0 ? line.substring(tab + 1) : line;
                if (line.startsWith("[") && line.contains("] ")) {
                    int end = line.indexOf("] ");
                    stamp = line.substring(1, end);
                    message = line.substring(end + 2);
                }
                String date = stamp;
                String time = "";
                int space = stamp.indexOf(' ');
                if (space > 0) {
                    date = stamp.substring(0, space);
                    time = stamp.substring(space + 1);
                }
                if (message.startsWith("Deducted: ")) {
                    result.add(new HistoryRecord(message, formatHistoryDisplay(message), date, time));
                    continue;
                }
                if (message.startsWith("Consumed for ")) {
                    int separator = message.indexOf(": ");
                    if (separator >= 0) {
                        for (String part : message.substring(separator + 2).split(",\\s*")) {
                            int open = part.lastIndexOf(" (");
                            if (open > 0 && part.endsWith(")")) {
                                result.add(new HistoryRecord(message,
                                        part.substring(open + 2, part.length() - 1)
                                                + " " + part.substring(0, open), date, time));
                            }
                        }
                        continue;
                    }
                }
                result.add(new HistoryRecord(message, formatHistoryDisplay(message), date, time));
            }

        } catch (IOException e) {
            showDataError("Unable to load history_logs.txt", e);
        }
        return result;
    }

    private String formatHistoryDisplay(String message) {
        message = TowHitchCore.stripHistoryAccountMetadata(message);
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
                    return "Produced " + producedWithActor;
                }
            }
            int open = produced.lastIndexOf(" (");
            if (open > 0 && produced.endsWith(")")) {
                return produced.substring(open + 2, produced.length() - 1) + " "
                        + produced.substring(0, open) + " produced";
            }
        }
        if (message.startsWith("Deducted: ")) {
            return message.substring("Deducted: ".length());
        }
        if (message.startsWith("Approved stock request: ")) {
            String request = message.substring("Approved stock request: ".length());
            int by = request.indexOf(" requested by ");
            if (by > 0) return request.substring(0, by) + " restocked";
        }
        if (message.startsWith("Completed customer order: ")) {
            String order = message.substring("Completed customer order: ".length());
            int separator = order.indexOf(" - ");
            if (separator >= 0) {
                int forCustomer = order.indexOf(" for ", separator + 3);
                String productAndQuantity = forCustomer > separator
                        ? order.substring(separator + 3, forCustomer)
                        : order.substring(separator + 3);
                return productAndQuantity + " completed";
            }
        }
        return message;
    }

    private JPanel historyCard(String title, List<HistoryRecord> records,
                               Runnable toggleFilter, Runnable export) {
        TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(18);
        card.setBackground(theme.isDark() ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setLayout(new BorderLayout(0, 10));
        JPanel cardHeading = new JPanel(new BorderLayout(8, 0));
        cardHeading.setOpaque(false);
        cardHeading.add(textLabel(title, 16, true, theme.text()), BorderLayout.CENTER);
        cardHeading.add(historyOverflowButton(toggleFilter, export), BorderLayout.EAST);
        card.add(cardHeading, BorderLayout.NORTH);
        boolean production = "Product Logs".equals(title);
        boolean materialConsumption = "Material Consumption".equals(title);
        String[] headers = production
                ? new String[] {"Product", "Qty", "Produced By", "Date & Time"}
                : materialConsumption
                        ? new String[] {"Material", "Used For", "Qty", "Consumed By",
                                "Date & Time"}
                        : new String[] {"Material", "Qty", "Consumed By", "Date & Time"};
        int[] columns = materialConsumption ? MATERIAL_LOG_COLUMNS : ACTIVITY_LOG_COLUMNS;
        JPanel rows = verticalPanel();
        for (HistoryRecord record : records) {
            rows.add(activityHistoryRow(record, production, materialConsumption));
            rows.add(Box.createVerticalStrut(6));
        }
        if (records.isEmpty()) rows.add(textLabel("No records yet.", 12, false, theme.secondaryText()));
        JPanel table = new JPanel(new BorderLayout(0, 6));
        table.setOpaque(false);
        JPanel header = tableHeader(headers, columns);
        JScrollPane data = scroll(rows);
        data.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        alignHeaderToTableViewport(header, data);
        table.add(header, BorderLayout.NORTH);
        table.add(data, BorderLayout.CENTER);
        card.add(table, BorderLayout.CENTER);
        return card;
    }

    private JPanel activityHistoryRow(HistoryRecord record, boolean production,
                                      boolean materialConsumption) {
        JPanel row = rowPanel();
        String[] values = historyActivityValues(record, production);
        if (materialConsumption) {
            addCell(row, tableNameCell(values[0]), 0,
                    MATERIAL_LOG_COLUMNS, SwingConstants.LEFT);
            addCell(row, tableCell(values[1]), 1,
                    MATERIAL_LOG_COLUMNS, SwingConstants.LEFT);
            addCell(row, tableCell(values[2]), 2,
                    MATERIAL_LOG_COLUMNS, SwingConstants.CENTER);
            addCell(row, tableCell(values[3]), 3,
                    MATERIAL_LOG_COLUMNS, SwingConstants.LEFT);
            addCell(row, tableCell(historyDateTime(record)), 4,
                    MATERIAL_LOG_COLUMNS, SwingConstants.CENTER);
        } else {
            addCell(row, tableNameCell(values[0]), 0,
                    ACTIVITY_LOG_COLUMNS, SwingConstants.LEFT);
            addCell(row, tableCell(values[1]), 1,
                    ACTIVITY_LOG_COLUMNS, SwingConstants.CENTER);
            addCell(row, tableCell(values[2]), 2,
                    ACTIVITY_LOG_COLUMNS, SwingConstants.LEFT);
            addCell(row, tableCell(historyDateTime(record)), 3,
                    ACTIVITY_LOG_COLUMNS, SwingConstants.CENTER);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private String[] historyActivityValues(HistoryRecord record, boolean production) {
        String actor = "";
        String body;
        String message = TowHitchCore.stripHistoryAccountMetadata(record.message);
        if (production) {
            body = message.substring("Produced: ".length()).trim();
        } else if (message.startsWith("Deducted: ")) {
            body = message.substring("Deducted: ".length()).trim();
        } else {
            body = TowHitchCore.stripHistoryAccountMetadata(record.display).trim();
        }
        String usedFor = "\u2014";
        if (!production && message.startsWith("Consumed for ")) {
            int colon = message.indexOf(": ");
            if (colon > "Consumed for ".length()) {
                usedFor = message.substring("Consumed for ".length(), colon).trim();
            }
        }
        int actorStart = body.lastIndexOf(" (by ");
        if (actorStart >= 0 && body.endsWith(")")) {
            actor = body.substring(actorStart + 5, body.length() - 1).trim();
            body = body.substring(0, actorStart).trim();
        } else {
            actorStart = message.lastIndexOf(" (by ");
            if (actorStart >= 0 && message.endsWith(")")) {
                actor = message.substring(actorStart + 5,
                        message.length() - 1).trim();
            }
        }
        String quantity = "";
        String itemName = body;
        if (!production) {
            int usedForMarker = body.indexOf(" - for ");
            if (usedForMarker >= 0) {
                usedFor = body.substring(usedForMarker + " - for ".length()).trim();
                body = body.substring(0, usedForMarker).trim();
                itemName = body;
            }
        }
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
        return production
                ? new String[] {itemName, quantity, actor}
                : new String[] {itemName, usedFor, quantity, actor};
    }

    private String historyDateTime(HistoryRecord record) {
        String date = formatShortHistoryDate(record.date);
        String time = TowHitchCore.formatHistoryTime(record.time);
        if (date.isEmpty()) return time;
        return time.isEmpty() ? date : date + " | " + time;
    }

    private JPanel pageShell(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        labels.add(textLabel(title, 24, true, theme.text()));
        labels.add(Box.createVerticalStrut(3));
        labels.add(textLabel(subtitle, 12, false, theme.secondaryText()));
        heading.add(labels, BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);
        return page;
    }

    private JPanel tableHeader(String[] labels, int[] widths) {
        JPanel header = new TowHitchCore.RoundedPanel(12);
        header.setLayout(new GridBagLayout());
        header.setBackground(theme.isDark() ? new Color(0x1E2026) : Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        for (int i = 0; i < labels.length; i++) {
            JLabel label = tableCell(labels[i]);
            label.setFont(new Font("SansSerif", Font.BOLD, 11));
            label.setForeground(theme.secondaryText());
            addCell(header, label, i, widths, tableAlignment(i, widths));
        }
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

    private JPanel rowPanel() {
        JPanel row = new TowHitchCore.RoundedPanel(12);
        row.setBackground(theme.isDark() ? new Color(0x252832) : Color.WHITE);
        row.setLayout(new GridBagLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xECEAE4), 12),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return row;
    }

    private int tableAlignment(int column, int[] widths) {
        if (widths == MATERIAL_LOG_COLUMNS) {
            return column == 2 || column == 4
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == ACTIVITY_LOG_COLUMNS) {
            return column == 1 || column == 3
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        if (widths == REQUEST_COLUMNS) {
            return column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER;
        }
        if (widths == ORDER_COLUMNS) {
            return column == 0 || column == 1 || column == 3
                    || column == 4 || column == 9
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
            return column == 0 || column == 1 || column == 2
                    || column == 3 || column == 5
                    ? SwingConstants.CENTER : SwingConstants.LEFT;
        }
        return column == 0 || column == 2 || column == 3 || column == 5
                || widths == UNFINISHED_COLUMNS && column == 4
                ? SwingConstants.CENTER : SwingConstants.LEFT;
    }

    private void addCell(JPanel row, Component component, int column, int[] widths,
                         int alignment) {
        double[] weights = new double[widths.length];
        for (int i = 0; i < widths.length; i++) {
            weights[i] = widths[i] < 0 ? 1.0 : 0.0;
        }
        if (widths == ORDER_COLUMNS) {
            weights = ORDER_COLUMN_WEIGHTS;
        }
        TowHitchCore.addAlignedTableCell(row, component, column, widths, weights, alignment);
    }

    private JLabel tableCell(String text) {
        JLabel label = textLabel(text, 12, false, theme.text());
        label.setToolTipText(text);
        return label;
    }

    private JLabel tableNameCell(String text) {
        JLabel label = textLabel(text, 12, true, theme.text());
        label.setToolTipText(text);
        return label;
    }

    private JLabel textLabel(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private JPanel verticalPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private JPanel sectionContainer(Component content) {
        TowHitchCore.RoundedPanel section = TowHitchCore.createSectionPanel(theme);
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private JScrollPane scroll(Component component) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        configureSlimScrollbars(pane);
        pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        TowHitchCore.configureSmoothScroll(pane);
        return pane;
    }

    private void configureSlimScrollbars(JScrollPane pane) {
        JScrollBar verticalBar = pane.getVerticalScrollBar();
        if (verticalBar != null) {
            verticalBar.setUI(new TowHitchCore.MinimalScrollBarUI(theme));
            verticalBar.setPreferredSize(new Dimension(6, 0));
        }
        JScrollBar horizontalBar = pane.getHorizontalScrollBar();
        if (horizontalBar != null) {
            horizontalBar.setUI(new TowHitchCore.MinimalScrollBarUI(theme));
            horizontalBar.setPreferredSize(new Dimension(0, 6));
        }
    }

    private boolean isInventoryHighlight(String itemName) {
        return inventoryHighlightName != null
                && inventoryHighlightName.equalsIgnoreCase(itemName);
    }

    private void scrollToInventoryHighlight(JScrollPane scroll, JPanel rows) {
        if (inventoryHighlightName == null || inventoryHighlightName.isEmpty()) return;
        String itemName = inventoryHighlightName;
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            Component target = null;
            for (Component component : rows.getComponents()) {
                if (itemName.equalsIgnoreCase(component.getName())) {
                    target = component;
                    break;
                }
            }
            if (target == null) return;
            int extentHeight = scroll.getViewport().getExtentSize().height;
            int maxY = Math.max(0, rows.getHeight() - extentHeight);
            int targetY = Math.max(0, Math.min(maxY, target.getY() - 80));
            int contextHeight = Math.min(rows.getHeight() - targetY,
                    Math.max(extentHeight, target.getHeight() + 160));
            rows.scrollRectToVisible(new java.awt.Rectangle(
                    0, targetY, Math.max(1, rows.getWidth()),
                    Math.max(1, contextHeight)));
            scroll.getVerticalScrollBar().setValue(targetY);
        }));
    }

    private TowHitchCore.RoundedButton actionButton(String text, Color fill, Color foreground) {
        Color hover = fill.equals(GREEN) ? GREEN_HOVER : fill.equals(RED) ? RED_HOVER : null;
        TowHitchCore.RoundedButton button = hover == null
                ? new TowHitchCore.RoundedButton(text, fill, foreground, 12, theme)
                : new TowHitchCore.RoundedButton(text, fill, foreground, 12, theme) {
                    private static final long serialVersionUID = 1L;
                    @Override public Color getBackground() {
                        return getModel().isRollover() ? hover : fill;
                    }
                };
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setMargin(new Insets(5, 10, 5, 10));
        return button;
    }

    private void styleNotificationFilters(
            javax.swing.JToggleButton all, javax.swing.JToggleButton unread) {
        for (javax.swing.JToggleButton button : new javax.swing.JToggleButton[] {all, unread}) {
            boolean selected = button.isSelected();
            button.setForeground(selected ? Color.WHITE : theme.text());
            button.setBorder(new TowHitchCore.RoundedBorder(
                    selected ? new Color(24, 119, 242) : new Color(0xDDD7CC), 14));
            button.setBorder(BorderFactory.createCompoundBorder(button.getBorder(),
                    BorderFactory.createEmptyBorder(5, 12, 5, 12)));
            button.repaint();
        }
    }

    private JDialog themedDialog(String title, int width, int height) {
        return themedDialog(title, width, height, false);
    }

    private JDialog themedDialog(String title, int width, int height, boolean borderless) {
        JDialog dialog = new JDialog(frame, title, true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(frame);
        TowHitchCore.RoundedPanel surface = new TowHitchCore.RoundedPanel(
                borderless ? 22 : 20);
        surface.setBackground(theme.panel());
        surface.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE),
                        borderless ? 22 : 20, !borderless),
                BorderFactory.createEmptyBorder(8, 10, 10, 10)));
        surface.setLayout(new BorderLayout(0, 12));
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(4, 8, 0, 8));
        heading.add(textLabel(title, 18, true, theme.text()));
        JButton close = new JButton("\u2715");
        close.setFocusable(false);
        close.setContentAreaFilled(false);
        close.setBorderPainted(false);
        close.setForeground(theme.secondaryText());
        close.addActionListener(event -> dialog.dispose());
        heading.add(close, BorderLayout.EAST);
        surface.add(heading, BorderLayout.NORTH);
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
        heading.addMouseListener(drag);
        heading.addMouseMotionListener(drag);
        dialog.setContentPane(surface);
        return dialog;
    }

    private JPanel dialogContent() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(6, 18, 6, 18));
        return panel;
    }

    private JTextField dialogField(String value) {
        JTextField field = new JTextField(value);
        TowHitchCore.configureTextField(field);
        if (value != null && value.matches("\\d+")) {
            TowHitchCore.selectAllOnFocus(field);
        }
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setForeground(theme.text());
        field.setBackground(theme.input());
        field.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(theme.row(), 10),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        field.setPreferredSize(new Dimension(value != null && value.matches("\\d+")
                ? 120 : 220, 38));
        return field;
    }

    private void addFormRow(JPanel panel, String label, Component field) {
        int row = panel.getComponentCount() / 2;
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = row;
        left.anchor = GridBagConstraints.WEST;
        left.insets = new Insets(6, 0, 6, 12);
        panel.add(textLabel(label, 12, true, theme.text()), left);
        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = row;
        right.weightx = 1;
        right.fill = GridBagConstraints.HORIZONTAL;
        right.insets = new Insets(6, 0, 6, 0);
        panel.add(field, right);
    }

    private JPanel dialogActions() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 16, 14, 16));
        return panel;
    }

    private String stockStatus(TowHitchCore.InventoryItem item) {
        if (item.quantity <= 0) return "OUT OF STOCK";
        return item.quantity <= item.minAlert ? "LOW STOCK" : "IN STOCK";
    }

    private TowHitchCore.InventoryItem findInventory(List<TowHitchCore.InventoryItem> items,
                                                       String name, boolean finished) {
        for (TowHitchCore.InventoryItem item : items) {
            boolean isFinished = "F".equals(item.type);
            if (isFinished == finished && item.itemName.equalsIgnoreCase(name)) return item;
        }
        return null;
    }

    private List<TowHitchCore.SearchSuggestion> buildGlobalSearchSuggestions() {
        List<TowHitchCore.SearchSuggestion> suggestions = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : safeInventory()) {
            String page = "F".equals(item.type) ? "Finished Goods" : "Unfinished Goods";
            suggestions.add(new TowHitchCore.SearchSuggestion(
                    item.itemName + "  \u00B7  " + page, item.itemName, page));
        }
        try {
            for (TowHitchCore.CustomerOrder order : TowHitchCore.loadCustomerOrders()) {
                String page = TowHitchCore.isActiveCustomerOrderStatus(order.status)
                        ? "Customer Orders" : "Customer Order Logs";
                suggestions.add(new TowHitchCore.SearchSuggestion(
                        order.orderId + "  \u00B7  " + order.customerName + " \u2014 "
                                + order.productName + "  \u00B7  " + page,
                        order.orderId, page));
            }
        } catch (IOException e) {
            showDataError("Unable to load customer orders", e);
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
            showDataError("Unable to load stock requests", e);
        }
        try {
            for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
                if (!isVisibleTrashEntry(entry)) continue;
                suggestions.add(new TowHitchCore.SearchSuggestion(
                        entry.itemName + "  \u00B7  " + entry.deletedBy + "  \u00B7  Trash",
                        entry.itemName, "Trash"));
            }
        } catch (IOException e) {
            showDataError("Unable to load trash", e);
        }
        return suggestions;
    }

    private boolean isVisibleTrashEntry(TowHitchCore.TrashEntry entry) {
        return activeUser != null && TowHitchCore.trashEntryBelongsToAccount(
                entry, activeUser.username, currentStaffName);
    }

    private void performGlobalSearch(String query, String routeHint) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isEmpty()) return;
        searchText = normalized;
        String page = routeHint == null || routeHint.isEmpty()
                ? detectGlobalSearchPage(normalized) : routeHint;
        if (page == null) {
            JOptionPane.showMessageDialog(frame,
                    "No matching record was found for \"" + normalized + "\".",
                    "Search", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rowQuery = searchRowQuery(normalized, page);
        navigate(page);
        SwingUtilities.invokeLater(() -> {
            TowHitchCore.scrollAndPulseSearchResult(
                    frame.getContentPane(), rowQuery, theme);
            SwingUtilities.invokeLater(() -> scrollGlobalSearchMatch(
                    frame.getContentPane(), rowQuery));
        });
    }

    private boolean scrollGlobalSearchMatch(Component component, String query) {
        if (component == null || !component.isVisible()) return false;
        if (component instanceof JScrollPane) {
            JScrollPane scroll = (JScrollPane) component;
            Component view = scroll.getViewport().getView();
            if (view instanceof JComponent && view instanceof Container) {
                for (Component row : ((Container) view).getComponents()) {
                    if (!(row instanceof JComponent) || !row.isVisible()
                            || !containsGlobalSearchText(row, query)) continue;
                    JViewport viewport = scroll.getViewport();
                    java.awt.Rectangle bounds = SwingUtilities.convertRectangle(
                            row.getParent(), row.getBounds(), view);
                    int maxY = Math.max(0, view.getHeight()
                            - viewport.getExtentSize().height);
                    int y = Math.max(0, Math.min(maxY, bounds.y - 80));
                    int height = Math.max(viewport.getExtentSize().height,
                            bounds.height + 160);
                    height = Math.max(1, Math.min(height, view.getHeight() - y));
                    ((JComponent) view).scrollRectToVisible(new java.awt.Rectangle(
                            0, y, Math.max(1, viewport.getExtentSize().width), height));
                    return true;
                }
            }
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (scrollGlobalSearchMatch(child, query)) return true;
            }
        }
        return false;
    }

    private boolean containsGlobalSearchText(Component component, String query) {
        if (!component.isVisible()) return false;
        String normalizedQuery = query.toLowerCase(Locale.ROOT);
        if (component instanceof JLabel) {
            String text = ((JLabel) component).getText();
            if (text != null && text.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                return true;
            }
        } else if (component instanceof JTextField) {
            String text = ((JTextField) component).getText();
            if (text != null && text.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                return true;
            }
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (containsGlobalSearchText(child, query)) return true;
            }
        }
        return false;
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
                showDataError("Unable to load stock requests", e);
            }
        }
        return query;
    }

    private String detectGlobalSearchPage(String query) {
        List<TowHitchCore.CustomerOrder> orders = new ArrayList<>();
        try {
            orders = TowHitchCore.loadCustomerOrders();
        } catch (IOException e) {
            showDataError("Unable to load customer orders", e);
        }
        for (TowHitchCore.CustomerOrder order : orders) {
            if (matchesGlobalSearch(query, order.orderId, order.customerName,
                    order.productName)) {
                return TowHitchCore.isActiveCustomerOrderStatus(order.status)
                        ? "Customer Orders" : "Customer Order Logs";
            }
        }
        for (TowHitchCore.InventoryItem item : safeInventory()) {
            if (matchesGlobalSearch(query, item.itemName)) {
                return "F".equals(item.type) ? "Finished Goods" : "Unfinished Goods";
            }
        }
        try {
            for (TowHitchCore.StockRequest request : TowHitchCore.loadStockRequests()) {
                if (matchesGlobalSearch(query, request.requestId, request.materialName,
                        request.requestedBy)) {
                    return "PENDING".equals(request.status)
                            ? "Stock Requests" : "Stock Order Logs";
                }
            }
        } catch (IOException e) {
            showDataError("Unable to load stock requests", e);
        }
        try {
            for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
                if (isVisibleTrashEntry(entry)
                        && matchesGlobalSearch(query, entry.itemName, entry.deletedBy)) {
                    return "Trash";
                }
            }
        } catch (IOException e) {
            showDataError("Unable to load trash", e);
        }
        return null;
    }

    private boolean matchesGlobalSearch(String query, String... values) {
        String normalized = query.toLowerCase(java.util.Locale.ROOT);
        for (String value : values) {
            if (value != null && value.toLowerCase(java.util.Locale.ROOT)
                    .contains(normalized)) return true;
        }
        return false;
    }

    private boolean validField(String value) {
        return value != null && !value.trim().isEmpty()
                && value.indexOf('\t') < 0 && value.indexOf('\n') < 0 && value.indexOf('\r') < 0;
    }

    private String now() {
        return LocalDateTime.now().format(TIMESTAMP);
    }

    private List<TowHitchCore.InventoryItem> safeInventory() {
        try {
            return TowHitchCore.loadInventory();
        } catch (IOException e) {
            showDataError("Unable to load inventory_data.txt", e);
            return new ArrayList<>();
        }
    }

    private List<String> inventoryNames(boolean finishedGoods) {
        List<String> names = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : safeInventory()) {
            if (("F".equals(item.type)) == finishedGoods) names.add(item.itemName);
        }
        return names;
    }

    private void showNotifications(Component invoker) {
        if (notificationPopup != null && notificationPopup.isVisible()) {
            anchoredPopover.close();
            return;
        }
        javax.swing.JWindow popup = new javax.swing.JWindow(frame);
        popup.setBackground(new Color(0, 0, 0, 0));
        JPanel content = verticalPanel();
        List<TowHitchCore.SystemNotification> feed = loadNotifications();
        feed.sort(Comparator.comparingLong(
                (TowHitchCore.SystemNotification notification) ->
                        notification.createdAtEpochMillis).reversed());
        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
        heading.add(textLabel("Notifications", 15, true, theme.text()), BorderLayout.WEST);
        JButton markAll = notificationLink("Mark all as read");
        heading.add(markAll, BorderLayout.EAST);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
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
        final Runnable[] refreshRows = new Runnable[1];
        all.addActionListener(event -> {
            if (notificationsUnreadOnly) {
                notificationsUnreadOnly = false;
                styleNotificationFilters(all, unread);
                if (refreshRows[0] != null) refreshRows[0].run();
            }
        });
        unread.addActionListener(event -> {
            if (!notificationsUnreadOnly) {
                notificationsUnreadOnly = true;
                styleNotificationFilters(all, unread);
                if (refreshRows[0] != null) refreshRows[0].run();
            }
        });

        JPanel items = verticalPanel();
        items.setAlignmentX(Component.LEFT_ALIGNMENT);
        items.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        items.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        JPanel dividerSpace = new JPanel();
        dividerSpace.setOpaque(false);
        dividerSpace.setLayout(new BoxLayout(dividerSpace, BoxLayout.Y_AXIS));
        dividerSpace.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        JPanel headerDivider = new JPanel();
        headerDivider.setOpaque(true);
        headerDivider.setBackground(theme.isDark()
                ? new Color(0x32363F) : new Color(0xECEAE4));
        headerDivider.setPreferredSize(new Dimension(1, 1));
        headerDivider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        dividerSpace.add(headerDivider);
        items.add(dividerSpace);
        JPanel newItems = verticalPanel();
        JPanel earlierItems = verticalPanel();
        newItems.setAlignmentX(Component.LEFT_ALIGNMENT);
        earlierItems.setAlignmentX(Component.LEFT_ALIGNMENT);
        List<JLabel> labels = new ArrayList<>();
        List<TowHitchCore.SystemNotification> visibleFeed = new ArrayList<>(feed);
        List<NotificationRowView> rowViews = new ArrayList<>();
        JLabel newHeader = notificationSectionHeader("New");
        newHeader.setBorder(BorderFactory.createEmptyBorder(0, 8, 5, 4));
        JLabel earlierHeader = notificationSectionHeader("Earlier");
        JLabel emptyMessage = textLabel(notificationsUnreadOnly
                ? "No unread notifications." : "You're all caught up.",
                13, false, theme.secondaryText());
        emptyMessage.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (TowHitchCore.SystemNotification notification : visibleFeed) {
            TowHitchCore.RoundedPanel card = new TowHitchCore.RoundedPanel(12);
            card.setLayout(new BorderLayout(9, 0));
            card.setOpaque(true);
            card.setBorder(BorderFactory.createCompoundBorder(
                    new TowHitchCore.RoundedBorder(theme.isDark()
                            ? new Color(0x32363F) : new Color(0xECEAE4), 12),
                    BorderFactory.createEmptyBorder(10, 14, 10, 14)));
            JLabel dot = new JLabel(new TowHitchCore.NotificationUnreadDotIcon());
            dot.setPreferredSize(new Dimension(9, 9));
            dot.setMinimumSize(new Dimension(9, 9));
            dot.setMaximumSize(new Dimension(9, 9));
            JPanel leading = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            leading.setOpaque(false);
            JLabel categoryIcon = notificationCategoryIcon(notification.category);
            leading.add(categoryIcon);
            JPanel message = verticalPanel();
            JLabel label = new JLabel(notificationHtml(notification, 260));
            label.setOpaque(false);
            label.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            label.setFont(new Font("SansSerif", Font.PLAIN, 13));
            label.setToolTipText(notification.text);
            JLabel timestamp = textLabel(relativeNotificationTime(
                    notification.createdAtEpochMillis),
                    10, false, theme.secondaryText());
            message.add(label);
            message.add(Box.createVerticalStrut(3));
            message.add(timestamp);
            card.add(leading, BorderLayout.WEST);
            card.add(message, BorderLayout.CENTER);
            JButton actionButton = compactOverflowButton();
            actionButton.setVisible(false);
            JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            trailing.setOpaque(false);
            trailing.add(actionButton);
            trailing.add(dot);
            card.add(trailing, BorderLayout.EAST);
            dot.setHorizontalAlignment(SwingConstants.RIGHT);
            styleNotificationCard(notification, card, dot, label);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setPreferredSize(new Dimension(1, 68));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            boolean newSection = isNewNotification(notification);
            JPanel row = verticalPanel();
            MouseAdapter click = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (!markNotificationRead(notification)) return;
                    refreshRows[0].run();
                    updateNotificationBadge();
                }
            };
            card.addMouseListener(click);
            dot.addMouseListener(click);
            label.addMouseListener(click);
            categoryIcon.addMouseListener(click);
            leading.addMouseListener(click);
            message.addMouseListener(click);
            timestamp.addMouseListener(click);
            installNotificationHover(card, actionButton);
            installNotificationActionToggle(actionButton, notification,
                    () -> refreshRows[0].run());
            labels.add(label);
            row.add(Box.createVerticalStrut(4));
            row.add(card);
            JPanel divider = new JPanel();
            divider.setOpaque(true);
            divider.setBackground(theme.isDark()
                    ? new Color(0x32363F) : new Color(0xECEAE4));
            divider.setPreferredSize(new Dimension(1, 1));
            divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            row.add(divider);
            row.setPreferredSize(new Dimension(1, 73));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 73));
            JPanel target = newSection ? newItems : earlierItems;
            target.add(row);
            rowViews.add(new NotificationRowView(
                    notification, row, card, dot, label, newSection));
        }
        items.add(newHeader);
        items.add(newItems);
        items.add(earlierHeader);
        items.add(earlierItems);
        items.add(emptyMessage);
        items.add(Box.createVerticalGlue());
        refreshRows[0] = () -> refreshNotificationRows(items, rowViews, newItems,
                earlierItems, newHeader, earlierHeader, emptyMessage);
        refreshRows[0].run();
        markAll.addActionListener(event -> {
            try {
                TowHitchCore.markSystemNotificationsRead(activeUser.username, feed);
            } catch (IOException e) {
                showDataError("Unable to persist notification read state", e);
                return;
            }
            for (TowHitchCore.SystemNotification notification : feed) {
                readNotificationIds.add(notificationReadKey(notification));
            }
            refreshRows[0].run();
            updateNotificationBadge();
        });
        JScrollPane pane = scroll(items);
        pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        pane.setPreferredSize(new Dimension(420,
                Math.min(360, Math.max(90, visibleFeed.size() * 90 + 20))));
        pane.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                resizeNotificationText(pane, labels, visibleFeed);
            }
        });
        SwingUtilities.invokeLater(() ->
                resizeNotificationText(pane, labels, visibleFeed));
        content.add(pane);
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
            showDataError("Unable to persist notification read state", e);
            return false;
        }
    }

    private boolean setNotificationRead(TowHitchCore.SystemNotification notification,
                                        boolean read) {
        try {
            TowHitchCore.setSystemNotificationRead(
                    activeUser.username, notification.id, read);
            String readKey = notificationReadKey(notification);
            if (read) readNotificationIds.add(readKey);
            else readNotificationIds.remove(readKey);
            return true;
        } catch (IOException e) {
            showDataError("Unable to persist notification read state", e);
            return false;
        }
    }

    private void refreshNotificationRows(
            JPanel items, List<NotificationRowView> rows,
            JPanel newItems, JPanel earlierItems, JLabel newHeader,
            JLabel earlierHeader, JLabel emptyMessage) {
        int newCount = 0;
        int earlierCount = 0;
        String username = activeUser.username.toLowerCase(Locale.ROOT);
        for (NotificationRowView view : rows) {
            boolean unread = !readNotificationIds.contains(
                    notificationReadKey(view.notification));
            boolean dismissed = view.notification.deletedByUsernames.contains(username);
            boolean visible = !dismissed && (!notificationsUnreadOnly || unread);
            view.row.setVisible(visible);
            styleNotificationCard(view.notification, view.card, view.dot, view.label);
            if (visible && view.newSection) newCount++;
            else if (visible) earlierCount++;
        }
        newHeader.setVisible(newCount > 0);
        newItems.setVisible(newCount > 0);
        earlierHeader.setVisible(earlierCount > 0);
        earlierItems.setVisible(earlierCount > 0);
        emptyMessage.setVisible(newCount + earlierCount == 0);
        newItems.setPreferredSize(new Dimension(1, newCount * 73));
        newItems.setMaximumSize(new Dimension(Integer.MAX_VALUE, newCount * 73));
        earlierItems.setPreferredSize(new Dimension(1, earlierCount * 73));
        earlierItems.setMaximumSize(new Dimension(Integer.MAX_VALUE, earlierCount * 73));
        emptyMessage.setText(notificationsUnreadOnly
                ? "No unread notifications." : "You're all caught up.");
        items.revalidate();
        items.repaint();
    }

    private void showNotificationActionMenu(
            JButton anchor, TowHitchCore.SystemNotification notification, Runnable refresh) {
        if (notificationActionMenu != null && notificationActionMenu.isVisible()) {
            if (notificationActionAnchor == anchor) {
                notificationActionMenu.setVisible(false);
                notificationActionMenu = null;
                notificationActionAnchor = null;
                return;
            }
            notificationActionMenu.setVisible(false);
        }
        JPopupMenu menu = new RoundedPopup();
        notificationActionMenu = menu;
        notificationActionAnchor = anchor;
        menu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            private void clearActiveMenu() {
                if (notificationActionMenu == menu) {
                    notificationActionMenu = null;
                    notificationActionAnchor = null;
                    if (notificationMenuToggleListener != null) {
                        java.awt.Toolkit.getDefaultToolkit().removeAWTEventListener(
                                notificationMenuToggleListener);
                        notificationMenuToggleListener = null;
                    }
                }
            }

            @Override
            public void popupMenuWillBecomeVisible(
                    javax.swing.event.PopupMenuEvent event) {
            }

            @Override
            public void popupMenuWillBecomeInvisible(
                    javax.swing.event.PopupMenuEvent event) {
                clearActiveMenu();
            }

            @Override
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) {
                clearActiveMenu();
            }
        });
        notificationMenuToggleListener = awtEvent -> {
            if (awtEvent instanceof MouseEvent) {
                MouseEvent mouse = (MouseEvent) awtEvent;
                if (mouse.getID() == MouseEvent.MOUSE_PRESSED
                        && mouse.getSource() == anchor
                        && notificationActionAnchor == anchor
                        && notificationActionMenu == menu
                        && menu.isVisible()) {
                    suppressNotificationActionClick = true;
                    menu.setVisible(false);
                }
            }
        };
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(
                notificationMenuToggleListener, java.awt.AWTEvent.MOUSE_EVENT_MASK);
        menu.setOpaque(false);
        menu.setBackground(new Color(0, 0, 0, 0));
        menu.setBorder(BorderFactory.createEmptyBorder());
        boolean unread = !readNotificationIds.contains(notificationReadKey(notification));
        JMenuItem read = new JMenuItem(unread ? "\u2713 Mark as read" : "\u2713 Mark as unread");
        styleNotificationMenuItem(read);
        read.addActionListener(event -> {
            if (setNotificationRead(notification, unread)) {
                refresh.run();
                updateNotificationBadge();
            }
        });
        JMenuItem delete = new JMenuItem("\u2612 Delete notification");
        styleNotificationMenuItem(delete);
        delete.addActionListener(event -> {
            try {
                TowHitchCore.deleteSystemNotification(activeUser.username, notification.id);
                notification.deletedByUsernames.add(
                        activeUser.username.toLowerCase(Locale.ROOT));
                refresh.run();
                updateNotificationBadge();
            } catch (IOException e) {
                showDataError("Unable to persist notification dismissal", e);
            }
        });
        menu.add(read);
        menu.add(delete);
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void installNotificationActionToggle(
            JButton anchor, TowHitchCore.SystemNotification notification, Runnable refresh) {
        anchor.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (notificationActionAnchor == anchor
                        && notificationActionMenu != null
                        && notificationActionMenu.isVisible()) {
                    notificationActionMenu.setVisible(false);
                    suppressNotificationActionClick = true;
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                SwingUtilities.invokeLater(() -> suppressNotificationActionClick = false);
            }
        });
        anchor.addActionListener(event -> {
            if (suppressNotificationActionClick) {
                suppressNotificationActionClick = false;
                return;
            }
            showNotificationActionMenu(anchor, notification, refresh);
        });
    }

    private void styleNotificationMenuItem(JMenuItem item) {
        item.setOpaque(false);
        item.setBackground(theme.dashboardPanel());
        item.setForeground(theme.text());
        item.setFont(new Font("SansSerif", Font.PLAIN, 13));
        item.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    private javax.swing.JToggleButton notificationFilterButton(String text, boolean selected) {
        javax.swing.JToggleButton button = new javax.swing.JToggleButton(text, selected) {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D copy = (Graphics2D) graphics.create();
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                copy.setColor(isSelected() ? new Color(24, 119, 242) : theme.input());
                copy.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                copy.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(new Font("SansSerif", Font.BOLD, 11));
        button.setForeground(selected ? Color.WHITE : theme.text());
        button.setBackground(new Color(0, 0, 0, 0));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new TowHitchCore.RoundedBorder(
                selected ? new Color(24, 119, 242) : new Color(0xDDD7CC), 14));
        button.setBorder(BorderFactory.createCompoundBorder(button.getBorder(),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private JLabel notificationCategoryIcon(String category) {
        if ("inventory".equals(category)) {
            JLabel warning = new JLabel(
                    new TowHitchCore.WarningIcon(new Color(180, 123, 43)));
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
        JLabel header = textLabel(text, 12, true, theme.secondaryText());
        header.setBorder(BorderFactory.createEmptyBorder(10, 8, 5, 4));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                header.getPreferredSize().height));
        return header;
    }

    private String notificationHtml(TowHitchCore.SystemNotification notification,
                                    int width) {
        String message = notificationMessage(notification)
                .replace("<b>", "").replace("</b>", "");
        if (notificationIsUnread(notification)) {
            message = "<b>" + message + "</b>";
        }
        return "<html><div style='width:" + width + "px'>"
                + message + "</div></html>";
    }

    private void resizeNotificationText(
            JScrollPane pane, List<JLabel> labels,
            List<TowHitchCore.SystemNotification> notifications) {
        int panelWidth = pane.getWidth() > 0
                ? pane.getWidth() : pane.getPreferredSize().width;
        int leftIconArea = 36;
        int rightDotAndScrollbarArea = 47
                + pane.getVerticalScrollBar().getPreferredSize().width;
        int textWidth = Math.max(1,
                panelWidth - leftIconArea - rightDotAndScrollbarArea - 24);
        for (int i = 0; i < labels.size() && i < notifications.size(); i++) {
            labels.get(i).putClientProperty("notificationTextWidth", textWidth);
            labels.get(i).setText(notificationHtml(notifications.get(i), textWidth));
        }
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

    private List<TowHitchCore.SystemNotification> loadNotifications() {
        try {
            List<TowHitchCore.SystemNotification> feed =
                    TowHitchCore.loadSystemNotifications(
                            "STAFF", currentStaffName, activeUser.username);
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
                            && !orderRequestNotifications
                    || notification.deletedByUsernames.contains(
                            activeUser.username.toLowerCase(Locale.ROOT)));
            return feed;
        } catch (IOException e) {
            showDataError("Unable to load system notifications", e);
            return new ArrayList<>();
        }
    }

    private int countUnreadNotifications(List<TowHitchCore.SystemNotification> feed) {
        int unread = 0;
        for (TowHitchCore.SystemNotification notification : feed) {
            if (!readNotificationIds.contains(notificationReadKey(notification))) unread++;
        }
        return unread;
    }

    private int unreadNotificationCount() {
        return countUnreadNotifications(loadNotifications());
    }

    private String notificationReadKey(TowHitchCore.SystemNotification notification) {
        return activeUser.username + "\t" + notification.id;
    }

    private void styleNotificationCard(TowHitchCore.SystemNotification notification,
                                       JPanel card, JLabel dot, JLabel label) {
        boolean unread = notificationIsUnread(notification);
        card.setBackground(unread
                ? (theme.isDark() ? new Color(0x282B33) : new Color(0xF7F5F0))
                : (theme.isDark() ? new Color(0x1E2026) : Color.WHITE));
        Object widthProperty = label.getClientProperty("notificationTextWidth");
        int width = widthProperty instanceof Integer
                ? (Integer) widthProperty : 260;
        label.setText(notificationHtml(notification, width));
        label.setFont(new Font("SansSerif", unread ? Font.BOLD : Font.PLAIN, 13));
        label.setForeground(unread ? theme.text() : new Color(0x7A746B));
        dot.setVisible(unread);
    }

    private boolean notificationIsUnread(TowHitchCore.SystemNotification notification) {
        return !readNotificationIds.contains(notificationReadKey(notification));
    }

    private void installNotificationHover(JPanel card, JButton actionButton) {
        MouseAdapter hover = new MouseAdapter() {
            private void updateHover(MouseEvent event) {
                java.awt.Container parent = card.getParent();
                if (parent == null) return;
                java.awt.Point pointer = SwingUtilities.convertPoint(
                        (Component) event.getSource(), event.getPoint(), parent);
                boolean inside = card.getBounds().contains(pointer);
                if (actionButton.isVisible() != inside) {
                    actionButton.setVisible(inside);
                    card.revalidate();
                    card.repaint();
                }
            }

            @Override public void mouseEntered(MouseEvent event) {
                updateHover(event);
            }

            @Override public void mouseExited(MouseEvent event) {
                updateHover(event);
            }

            @Override public void mouseMoved(MouseEvent event) {
                updateHover(event);
            }
        };
        attachNotificationHoverListeners(card, hover);
    }

    private void attachNotificationHoverListeners(Component component,
                                                  MouseAdapter hover) {
        component.addMouseListener(hover);
        component.addMouseMotionListener(hover);
        if (component instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) component).getComponents()) {
                attachNotificationHoverListeners(child, hover);
            }
        }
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

    private void showSettings(Component invoker) {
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
            identityLeft.setAlignmentX(Component.LEFT_ALIGNMENT);
            identityLeft.add(new TowHitchCore.ProfileButton(theme));
            JPanel identityText = new JPanel();
            identityText.setOpaque(false);
            identityText.setLayout(new BoxLayout(identityText, BoxLayout.Y_AXIS));
            JLabel displayName = textLabel(currentDisplayName, 13, true, theme.text());
            displayName.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel username = textLabel("@" + activeUser.username, 13, false,
                    theme.secondaryText());
            username.setAlignmentX(Component.LEFT_ALIGNMENT);
            identityText.add(displayName);
            identityText.add(username);
            identityLeft.add(identityText);
            identity.add(identityLeft, BorderLayout.WEST);
            account.add(identity);
            account.add(Box.createVerticalStrut(8));
            addProfileDetail(account, "Role", "Crew");
            addProfileDetail(account, "Shop Branch", "Tow Hitch by 5-21");
            card.add(account);
            card.add(Box.createVerticalStrut(8));
            card.add(profileMenuButton("Change Password", true, this::changePassword));
        } else if ("settings".equals(view)) {
            card.add(profileMenuButton("\u2190 Back",
                    () -> showProfilePopover(anchor, "main")));
            card.add(Box.createVerticalStrut(10));
            JPanel settings = profileGroupCard();
            settings.setAlignmentX(Component.LEFT_ALIGNMENT);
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
            display.add(textLabel("Theme Mode", 13, true, theme.text()));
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
            identity.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
            identity.setAlignmentX(Component.LEFT_ALIGNMENT);
            JPanel identityLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            identityLeft.setOpaque(false);
            identityLeft.add(new TowHitchCore.ProfileButton(theme));
            JPanel labels = new JPanel();
            labels.setOpaque(false);
            labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
            labels.add(textLabel(currentDisplayName, 13, true, theme.text()));
            labels.add(Box.createVerticalStrut(3));
            labels.add(textLabel("Crew \u2022 @" + activeUser.username,
                    12, false, theme.secondaryText()));
            identityLeft.add(labels);
            identity.add(identityLeft, BorderLayout.WEST);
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
        Dimension profileSize = card.getPreferredSize();
        card.setPreferredSize(new Dimension(Math.max(315, profileSize.width),
                profileSize.height));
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
        row.add(textLabel(key, 12, false, theme.secondaryText()), BorderLayout.WEST);
        if ("Role".equals(key)) {
            TowHitchCore.RoundedPanel badge = new TowHitchCore.RoundedPanel(10);
            badge.setBackground(theme.isDark() ? new Color(0x34312F) : new Color(0xEDE7DD));
            badge.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
            badge.add(textLabel(value.toUpperCase(Locale.ROOT), 10, true, theme.text()));
            row.add(badge, BorderLayout.EAST);
        } else {
            row.add(textLabel(value, 12, false, theme.text()), BorderLayout.EAST);
        }
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        parent.add(row);
    }

    private JPanel profilePreference(String label, boolean selected,
                                     java.util.function.Consumer<Boolean> update) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 12, 0));
        JLabel settingLabel = textLabel(label, 13, false, theme.text());
        settingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(settingLabel, BorderLayout.WEST);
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
            notificationButton.setUnreadCount(
                    notificationAlerts ? unreadNotificationCount() : 0);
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
        TowHitchCore.showChangePasswordDialog(frame, theme, currentDisplayName,
                activeUser.username, activeUser.password, updated -> {
                    try {
                        List<TowHitchCore.StaffAccount> accounts =
                                TowHitchCore.loadStaffAccounts();
                        List<TowHitchCore.StaffAccount> updatedAccounts = new ArrayList<>();
                        boolean staffAccountFound = false;
                        for (TowHitchCore.StaffAccount account : accounts) {
                            if (account.username.equalsIgnoreCase(activeUser.username)) {
                                staffAccountFound = true;
                                updatedAccounts.add(new TowHitchCore.StaffAccount(account.id,
                                        account.fullName, account.displayName, account.username,
                                        updated, account.status, account.createdAtIso));
                            } else {
                                updatedAccounts.add(account);
                            }
                        }
                        if (staffAccountFound) {
                            TowHitchCore.saveStaffAccounts(updatedAccounts);
                        } else {
                            List<TowHitchCore.UserAccount> users = TowHitchCore.loadUsers();
                            boolean userAccountFound = false;
                            for (TowHitchCore.UserAccount user : users) {
                                if (user.username.equalsIgnoreCase(activeUser.username)) {
                                    user.setPassword(updated);
                                    userAccountFound = true;
                                }
                            }
                            if (!userAccountFound) {
                                throw new IOException(
                                        "The signed-in account could not be found.");
                            }
                            TowHitchCore.saveUsers(users);
                        }
                        activeUser.setPassword(updated);
                        return true;
                    } catch (IOException e) {
                        showDataError("Unable to update account password", e);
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
        JOptionPane.showMessageDialog(frame,
                "Display name: " + currentDisplayName + "\nUsername: " + activeUser.username
                        + "\nRole: Crew",
                "Settings", JOptionPane.INFORMATION_MESSAGE);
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

    private void logout() {
        activeUser = null;
        currentStaffName = "";
        currentDisplayName = "";
        currentPage = "Dashboard";
        if (anchoredPopover != null) anchoredPopover.close();
        showLogin();
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(frame, message, "Action Required", JOptionPane.ERROR_MESSAGE);
    }

    private void showDataError(String context, IOException e) {
        JOptionPane.showMessageDialog(frame, context + ": " + e.getMessage(),
                "Data Error", JOptionPane.ERROR_MESSAGE);
    }

    private void updateRegisterStaffLinkColor(boolean hover) {
        if (registerStaffButton == null) return;
        Color color = theme.isDark()
                ? (hover ? new Color(0xE8E3DA) : new Color(0xA8A298))
                : (hover ? new Color(0x1C1B19) : new Color(0x3A3534));
        registerStaffButton.setForeground(color);
    }

    private class ThemeSwitchButton extends JButton {
        private static final long serialVersionUID = 1L;
        private float position = theme.isDark() ? 1f : 0f;
        private Timer timer;

        private ThemeSwitchButton() {
            setPreferredSize(new Dimension(60, 30));
            setMinimumSize(new Dimension(60, 30));
            setMaximumSize(new Dimension(60, 30));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setToolTipText("Toggle light and dark themes");
            addActionListener(event -> {
                    if (timer != null) timer.stop();
                    float start = position;
                    float end = theme.isDark() ? 0f : 1f;
                    long started = System.currentTimeMillis();
                    timer = new Timer(15, tick -> {
                        float progress = Math.min(1f, (System.currentTimeMillis() - started) / 180f);
                        position = start + (end - start) * progress;
                        repaint();
                        if (progress >= 1f) {
                            ((Timer) tick.getSource()).stop();
                            theme.toggle();
                            if (activeUser == null) refreshLoginTheme();
                            else buildApplication();
                        }
                    });
                    timer.start();
            });
        }

        private void refreshLoginTheme() {
            loginTitle.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
            loginSubtitle.setForeground(theme.isDark() ? new Color(0xC6BFBA) : new Color(0x625E5C));
            loginFooter.setForeground(theme.isDark() ? new Color(0xC6BFBA) : new Color(0x686361));
            if (loginBadge != null) loginBadge.setIcon(loginLogoForTheme());
            loginMessage.setForeground(theme.danger());
            loginUsernameError.setForeground(theme.danger());
            updateLoginLabels(loginRoot);
            updateRegisterStaffLinkColor(registerStaffButton != null
                    && registerStaffButton.getModel().isRollover());
            loginRoot.repaint();
        }

        private void updateLoginLabels(Component component) {
            if (component instanceof JLabel && component != loginTitle && component != loginSubtitle
                    && component != loginFooter && component != loginMessage
                    && component != loginUsernameError) {
                component.setForeground(theme.isDark() ? new Color(0xF5F1ED) : new Color(0x3A3534));
            }
            if (component instanceof java.awt.Container) {
                for (Component child : ((java.awt.Container) component).getComponents()) {
                    updateLoginLabels(child);
                }
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            TowHitchCore.paintThemeSwitch(g, getWidth(), getHeight(), position,
                    theme.isDark());
            g.dispose();
        }
    }

    private class LoginBackgroundPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private JPanel card;
        private JButton switchButton;

        private LoginBackgroundPanel() {
            setOpaque(true);
            setLayout(null);
        }

        private void setContent(JPanel card, JButton button) {
            this.card = card;
            this.switchButton = button;
            add(card);
            add(button);
        }

        @Override
        public void doLayout() {
            if (card != null) {
                int width = Math.min(468, getWidth() - 32);
                int height = Math.min(card.getPreferredSize().height, getHeight() - 32);
                card.setBounds((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
            }
            if (switchButton != null) switchButton.setBounds(getWidth() - 106, 16, 84, 40);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            ImageIcon wallpaper = theme.isDark() ? darkWallpaper : lightWallpaper;
            if (wallpaper != null) g.drawImage(wallpaper.getImage(), 0, 0, getWidth(), getHeight(), this);
            else {
                g.setPaint(new GradientPaint(0, 0,
                        theme.isDark() ? new Color(0x1F1C1A) : new Color(0xF2E3CE),
                        getWidth(), getHeight(),
                        theme.isDark() ? new Color(0x4A2E2B) : new Color(0xD9C5B2)));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            g.dispose();
        }
    }

    private class GlassLoginCard extends JPanel {
        private static final long serialVersionUID = 1L;
        private GlassLoginCard() {
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.isDark() ? new Color(45, 42, 38, 195) : new Color(255, 255, 255, 175));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g.setColor(theme.isDark() ? new Color(255, 255, 255, 32) : new Color(255, 255, 255, 115));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 28, 28);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RememberMeCheckboxIcon implements javax.swing.Icon {
        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            boolean checked = component instanceof javax.swing.AbstractButton
                    && ((javax.swing.AbstractButton) component).isSelected();
            boolean hovered = component instanceof javax.swing.AbstractButton
                    && ((javax.swing.AbstractButton) component).getModel().isRollover();
            Color fill = checked ? new Color(0x1C1B19) : Color.WHITE;
            Color outline = checked ? new Color(0x1C1B19)
                    : hovered ? new Color(0x1C1B19) : new Color(0xC7BFA9);
            g.setColor(fill);
            g.fillRoundRect(x + 1, y + 1, 14, 14, 5, 5);
            g.setColor(outline);
            g.setStroke(new java.awt.BasicStroke(1.5f));
            g.drawRoundRect(x + 1, y + 1, 14, 14, 5, 5);
            if (checked) {
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(1.8f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, y + 8, x + 7, y + 11);
                g.drawLine(x + 7, y + 11, x + 12, y + 5);
            }
            g.dispose();
        }
    }

    private class LoginTextField extends JTextField {
            private static final long serialVersionUID = 1L;
            private final String placeholder;

            private LoginTextField(String placeholder) {
                this.placeholder = placeholder;
                TowHitchCore.configureTextField(this);
                setFont(new Font("SansSerif", Font.PLAIN, 14));
                setOpaque(false);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 4));
                setPreferredSize(new Dimension(395, 42));
                setMinimumSize(new Dimension(395, 42));
                setMaximumSize(new Dimension(395, 42));
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(theme.isDark() ? new Color(0xB6B1AA) : new Color(0xF4EFE6));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.setColor(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xD6D0C4));
                g.setStroke(new java.awt.BasicStroke(1.0f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.dispose();
                Color textColor = Boolean.TRUE.equals(
                        getClientProperty("rememberedLoginPreview"))
                        ? new Color(0x78726A) : new Color(0x242221);
                setForeground(textColor);
                setCaretColor(textColor);
                super.paintComponent(graphics);
                if (getText().isEmpty()) paintPlaceholder(graphics, placeholder, this);
            }
        }

    private class LoginPasswordField extends JPasswordField {
            private static final long serialVersionUID = 1L;
            private final String placeholder;

            private LoginPasswordField(String placeholder) {
                this(placeholder, true);
            }

            private LoginPasswordField(String placeholder, boolean loginStyle) {
                this.placeholder = placeholder;
                setFont(new Font("SansSerif", Font.PLAIN, 14));
                setOpaque(false);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 4));
                setPreferredSize(new Dimension(395, 42));
                setMinimumSize(new Dimension(395, 42));
                setMaximumSize(new Dimension(395, 42));
                putClientProperty("loginPasswordField", loginStyle);
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Color textColor = Boolean.TRUE.equals(
                        getClientProperty("rememberedLoginPreview"))
                        ? new Color(0x78726A) : new Color(0x242221);
                setForeground(textColor);
                setCaretColor(textColor);
                super.paintComponent(graphics);
                if (getPassword().length == 0) paintPlaceholder(graphics, placeholder, this);
            }
        }

    private void paintPlaceholder(Graphics graphics, String placeholder, Component field) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.setColor(theme.isDark() ? new Color(0x5D5954) : new Color(0x77716C));
            java.awt.FontMetrics metrics = g.getFontMetrics();
            int baseline = (field.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            int left = field instanceof JComponent
                    ? ((JComponent) field).getInsets().left : 0;
            g.drawString(placeholder, left, baseline);
            g.dispose();
    }

    private class GradientPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            graphics.setColor(theme.workspaceCanvas());
            graphics.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    private class RoundedPopup extends JPopupMenu {
        private static final long serialVersionUID = 1L;
        @Override protected void paintComponent(Graphics graphics) {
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

    private JPanel buildSearchLeading() {
            JPanel leading = new JPanel(new GridBagLayout());
            leading.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = 0;
            c.anchor = GridBagConstraints.CENTER;
            c.insets = new Insets(0, 0, 0, 10);
            leading.add(new SearchGlass(), c);
            c.gridx = 1;
            c.insets = new Insets(0, 0, 0, 0);
            leading.add(new SearchDivider(), c);
            return leading;
        }

    private class RoundedSearchPanel extends JPanel {
            private static final long serialVersionUID = 1L;
            private RoundedSearchPanel() {
                setOpaque(false);
                setLayout(new BorderLayout());
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            }
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(theme.isDark()
                        ? new Color(0x1C1F26) : new Color(0xFAF8F4));
                g.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                g.setColor(theme.isDark() ? new Color(0x383C45) : new Color(0xE2DDD3));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                g.dispose();
            }
        }

    private class SearchGlass extends JComponent {
            private static final long serialVersionUID = 1L;
            private SearchGlass() { setOpaque(false); setPreferredSize(new Dimension(24, 24)); }
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(theme.isDark() ? new Color(0xF4EFE6) : theme.secondaryText());
                g.setStroke(new java.awt.BasicStroke(1.8f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int x = (getWidth() - 15) / 2;
                int y = (getHeight() - 15) / 2;
                g.drawOval(x, y, 10, 10);
                g.drawLine(x + 8, y + 8, x + 14, y + 14);
                g.dispose();
            }
        }

    private class SearchDivider extends JComponent {
            private static final long serialVersionUID = 1L;
            private SearchDivider() { setOpaque(false); setPreferredSize(new Dimension(1, 22)); }
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(theme.isDark() ? new Color(244, 239, 230, 45)
                        : new Color(127, 122, 117, 45));
                int x = getWidth() / 2;
                g.drawLine(x, 2, x, getHeight() - 2);
                g.dispose();
        }
    }

    private static final class HistoryRecord {
        private final String message;
        private final String display;
        private final String date;
        private final String time;
        private HistoryRecord(String message, String display, String date, String time) {
            this.message = message;
            this.display = display;
            this.date = date;
            this.time = time;
        }
    }
}
