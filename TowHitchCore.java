import java.awt.Color;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.AWTEvent;
import java.awt.Dimension;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.Path2D;
import java.awt.event.AWTEventListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowFocusListener;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.border.CompoundBorder;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JPanel;
import javax.swing.JList;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JScrollBar;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.JLabel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.JFrame;
import javax.swing.JWindow;
import javax.swing.WindowConstants;
import javax.swing.Timer;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;

public final class TowHitchCore {
    private static final CopyOnWriteArrayList<Runnable> stockRequestListeners =
            new CopyOnWriteArrayList<>();
    public static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    private static final DateTimeFormatter SMART_DATE_CURRENT =
            DateTimeFormatter.ofPattern("MMM d '|' h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter SMART_DATE_PAST =
            DateTimeFormatter.ofPattern("MMM d, yyyy '|' h:mm a", Locale.ENGLISH);

    public static final Path USERS_FILE = Paths.get("users.txt");
    public static final Path STAFF_ACCOUNTS_FILE = Paths.get("staff_accounts.txt");
    public static final Path REMEMBERED_LOGIN_FILE = Paths.get("remembered_logins.txt");
    public static final Path INVENTORY_FILE = Paths.get("inventory_data.txt");
    public static final Path TRASH_FILE = Paths.get("trash_bin.txt");
    public static final Path INVENTORY_ALERTS_FILE = Paths.get("inventory_alerts.txt");
    public static final Path NOTIFICATION_READS_FILE = Paths.get("notification_reads.txt");
    public static final Path NOTIFICATION_DELETIONS_FILE =
            Paths.get("notification_deletions.txt");
    public static final int DEFAULT_MIN_ALERT = 5;
    private static final String[] DEFAULT_RAW_MATERIALS = {
            "Mild steel plates", "Square steel tubing", "Steel flat bars", "Steel rods",
            "Bolts", "Nuts", "Washers", "Welding rods", "Metal primer", "Paint",
            "Round steel tubing", "Rubber straps", "Steel plates", "Trailer axle",
            "Wheels and tires", "Trailer hitch coupler", "Safety chains", "Electrical wires",
            "Trailer signal lights", "Wheel chock", "Tie-down rings", "Steel bars",
            "Steel hitch ball", "Steel mounting plate", "Expanded metal mesh"
    };
    private static boolean defaultCatalogSeeded;
    private static AnchoredPopover activeAnchoredPopover;
    private static boolean globalMouseHandlingInstalled;

    public static boolean isPendingCustomerOrderStatus(String status) {
        if (status == null) return false;
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return "PENDING".equals(normalized)
                || normalized.matches("[1-9][0-9]* PENDING");
    }

    public static boolean isActiveCustomerOrderStatus(String status) {
        return "READY".equalsIgnoreCase(status == null ? "" : status.trim())
                || isPendingCustomerOrderStatus(status);
    }

    static {
        applyToolTipTheme(false);
        try {
            ensureUsersFile();
            ensureStaffAccountsFile();
            ensureStockRequestsFile();
            ensureCustomerOrdersFile();
            ensureDefaultCatalogData();
            ensureTrashFile();
            loadTrash();
            syncCustomerOrderReadiness();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private TowHitchCore() {
    }

    public static void configureTextField(JTextField field) {
        if (field instanceof JComponent && Boolean.TRUE.equals(
                ((JComponent) field).getClientProperty("towHitchTextFieldConfigured"))) {
            return;
        }
        if (field instanceof JComponent) {
            ((JComponent) field).putClientProperty(
                    "towHitchTextFieldConfigured", Boolean.TRUE);
        }
        if (!Boolean.TRUE.equals(field.getClientProperty("towHitchPreserveAlignment"))) {
            field.setHorizontalAlignment(SwingConstants.LEFT);
        }
        field.setMargin(new Insets(0, 8, 0, 4));
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                if (field.getText().isEmpty()) {
                    field.setCaretPosition(0);
                }
            }

            @Override
            public void focusLost(FocusEvent event) {
                if (!Boolean.TRUE.equals(
                        field.getClientProperty("towHitchPreserveAlignment"))) {
                    field.setHorizontalAlignment(SwingConstants.LEFT);
                }
                field.setCaretPosition(0);
            }
        });
    }

    public static void configureSeamlessSearchField(JTextField field) {
        field.putClientProperty("towHitchSeamlessSearchField", Boolean.TRUE);
        field.setOpaque(false);
        field.setBorder(null);
    }

    public static final class SearchSuggestion {
        public final String label;
        public final String query;
        public final String route;

        public SearchSuggestion(String label, String query, String route) {
            this.label = label == null ? "" : label;
            this.query = query == null ? "" : query;
            this.route = route == null ? "" : route;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static void installSearchSuggestions(
            JTextField field, List<SearchSuggestion> options, ThemeController theme,
            java.util.function.Consumer<SearchSuggestion> onSelect) {
        DefaultListModel<SearchSuggestion> model = new DefaultListModel<>();
        JList<SearchSuggestion> list = new JList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFocusable(false);
        list.setFont(FONT_BODY);
        list.setFixedCellHeight(34);
        list.setBackground(theme.panel());
        list.setForeground(theme.text());
        list.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(
                    JList<?> source, Object value, int index, boolean selected,
                    boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                label.setText(value instanceof SearchSuggestion
                        ? ((SearchSuggestion) value).label : String.valueOf(value));
                label.setFont(FONT_BODY);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                label.setBackground(selected
                        ? (theme.isDark() ? new Color(0x34312F) : new Color(0xF1ECE3))
                        : theme.panel());
                label.setForeground(theme.text());
                return label;
            }
        });
        JPopupMenu popup = new JPopupMenu();
        popup.setFocusable(false);
        popup.setOpaque(false);
        popup.setBorder(BorderFactory.createEmptyBorder());
        RoundedPanel popupSurface = new RoundedPanel(12);
        popupSurface.setBackground(theme.panel());
        popupSurface.setLayout(new BorderLayout());
        popupSurface.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xE2DDD4), 12),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(theme.panel());
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUI(new MinimalScrollBarUI(theme));
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 6));
        configureSmoothScroll(scroll);
        popupSurface.add(scroll, BorderLayout.CENTER);
        popup.add(popupSurface);
        boolean[] selecting = {false};

        Runnable refresh = () -> {
            if (selecting[0]) return;
            String query = field.getText().trim().toLowerCase(Locale.ROOT);
            model.clear();
            if (query.isEmpty() || !field.isFocusOwner()) {
                popup.setVisible(false);
                return;
            }
            int count = 0;
            for (SearchSuggestion option : options) {
                if (!option.label.toLowerCase(Locale.ROOT).contains(query)
                        && !option.query.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                model.addElement(option);
                if (++count == 7) break;
            }
            if (model.isEmpty()) {
                popup.setVisible(false);
                return;
            }
            int popupHeight = Math.min(238, model.size() * list.getFixedCellHeight() + 16);
            popup.setPopupSize(Math.max(field.getWidth(), 220), popupHeight);
            scroll.setPreferredSize(new Dimension(Math.max(field.getWidth(), 220),
                    popupHeight - 16));
            if (!popup.isVisible()) popup.show(field, 0, field.getHeight());
        };
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { refresh.run(); }
            @Override public void removeUpdate(DocumentEvent event) { refresh.run(); }
            @Override public void changedUpdate(DocumentEvent event) { refresh.run(); }
        });
        field.addActionListener(event -> popup.setVisible(false));
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseReleased(java.awt.event.MouseEvent event) {
                int index = list.locationToIndex(event.getPoint());
                if (index < 0 || !list.getCellBounds(index, index).contains(event.getPoint())) {
                    return;
                }
                SearchSuggestion selected = model.getElementAt(index);
                popup.setVisible(false);
                selecting[0] = true;
                field.setText(selected.query);
                field.setCaretPosition(field.getText().length());
                selecting[0] = false;
                onSelect.accept(selected);
            }
        });
    }

    public static boolean scrollAndPulseSearchResult(
            Component root, String query, ThemeController theme) {
        if (root == null || query == null || query.trim().isEmpty()) return false;
        return findSearchResult(root, query.trim().toLowerCase(Locale.ROOT), theme);
    }

    private static boolean findSearchResult(
            Component component, String query, ThemeController theme) {
        if (!component.isVisible()) return false;
        if (component instanceof JScrollPane) {
            JScrollPane scroll = (JScrollPane) component;
            Component view = scroll.getViewport().getView();
            if (view instanceof JComponent) {
                Container rows = (Container) view;
                for (Component row : rows.getComponents()) {
                    if (!(row instanceof JComponent) || !row.isVisible()
                            || !containsSearchText(row, query)) continue;
                    JComponent target = (JComponent) row;
                    JComponent rowsComponent = (JComponent) view;
                    SwingUtilities.invokeLater(() -> {
                        rowsComponent.scrollRectToVisible(target.getBounds());
                        pulseSearchHighlight(target, theme);
                    });
                    return true;
                }
            }
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (findSearchResult(child, query, theme)) return true;
            }
        }
        return false;
    }

    private static boolean containsSearchText(Component component, String query) {
        if (!component.isVisible()) return false;
        if (component instanceof JLabel) {
            String text = ((JLabel) component).getText();
            if (text != null && text.toLowerCase(Locale.ROOT).contains(query)) return true;
        }
        if (component instanceof JTextField) {
            String text = ((JTextField) component).getText();
            if (text != null && text.toLowerCase(Locale.ROOT).contains(query)) return true;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (containsSearchText(child, query)) return true;
            }
        }
        return false;
    }

    private static void pulseSearchHighlight(JComponent component, ThemeController theme) {
        Color originalBackground = component.getBackground();
        Border originalBorder = component.getBorder();
        Color pulseFill = theme.isDark() ? new Color(0x4A3B22) : new Color(0xFFF3D6);
        Color pulseBorder = new Color(0xD6A74D);
        long start = System.currentTimeMillis();
        Timer timer = new Timer(24, null);
        timer.addActionListener(event -> {
            double progress = Math.min(1.0,
                    (System.currentTimeMillis() - start) / 1800.0);
            if (progress >= 1.0) {
                timer.stop();
                component.setBackground(originalBackground);
                component.setBorder(originalBorder);
                component.repaint();
                return;
            }
            double intensity = progress < 0.18
                    ? progress / 0.18 : (1.0 - progress) / 0.82;
            intensity = Math.max(0.0, Math.min(0.58, intensity * 0.58));
            component.setBackground(blendColors(originalBackground, pulseFill, intensity));
            component.setBorder(new SearchPulseBorder(originalBorder,
                    new Color(pulseBorder.getRed(), pulseBorder.getGreen(),
                            pulseBorder.getBlue(), (int) (210 * intensity))));
            component.repaint();
        });
        timer.start();
    }

    private static Color blendColors(Color base, Color overlay, double alpha) {
        if (base == null) base = Color.WHITE;
        double inverse = 1.0 - alpha;
        return new Color(
                (int) (base.getRed() * inverse + overlay.getRed() * alpha),
                (int) (base.getGreen() * inverse + overlay.getGreen() * alpha),
                (int) (base.getBlue() * inverse + overlay.getBlue() * alpha),
                base.getAlpha());
    }

    private static final class SearchPulseBorder extends AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final Border delegate;
        private final Color pulseColor;

        SearchPulseBorder(Border delegate, Color pulseColor) {
            this.delegate = delegate;
            this.pulseColor = pulseColor;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            if (delegate != null) {
                Insets originalInsets = delegate.getBorderInsets(component);
                insets.set(originalInsets.top, originalInsets.left,
                        originalInsets.bottom, originalInsets.right);
                return insets;
            }
            insets.set(1, 1, 1, 1);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics,
                                int x, int y, int width, int height) {
            if (delegate != null) {
                delegate.paintBorder(component, graphics, x, y, width, height);
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(pulseColor);
            g.setStroke(new java.awt.BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(x + 1, y + 1,
                    Math.max(0, width - 3), Math.max(0, height - 3), 18, 18));
            g.dispose();
        }
    }

    public static boolean showChangePasswordDialog(
            Component parent, ThemeController theme, String displayName, String username,
            String currentPassword, java.util.function.Predicate<String> savePassword) {
        java.awt.Window owner = parent instanceof java.awt.Window
                ? (java.awt.Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Change Password",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        RoundedPanel surface = new RoundedPanel(18);
        surface.setBackground(theme.panel());
        surface.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 18, false),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        surface.setLayout(new BoxLayout(surface, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Change Password");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(theme.text());
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(heading);
        surface.add(javax.swing.Box.createVerticalStrut(8));
        JPanel identity = new JPanel(new BorderLayout(10, 0));
        identity.setOpaque(false);
        JLabel icon = new JLabel(loadTintedIcon("profile_icon", 20, theme.text()));
        identity.add(icon, BorderLayout.WEST);
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(displayName == null ? "" : displayName);
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        name.setForeground(theme.text());
        JLabel login = new JLabel("@" + (username == null ? "" : username));
        login.setFont(FONT_BODY);
        login.setForeground(theme.secondaryText());
        names.add(name);
        names.add(login);
        identity.add(names, BorderLayout.CENTER);
        surface.add(identity);
        surface.add(javax.swing.Box.createVerticalStrut(12));

        JPasswordField current = new RoundedPasswordField("Current password", 18, theme);
        JPasswordField replacement = new RoundedPasswordField("Enter new password", 18, theme);
        JPasswordField confirmation = new RoundedPasswordField("Re-type new password", 18, theme);
        JLabel currentError = passwordErrorLabel(theme);
        JLabel replacementError = passwordErrorLabel(theme);
        JLabel confirmationError = passwordErrorLabel(theme);
        clearValidationOnChange(current, currentError);
        clearValidationOnChange(replacement, replacementError);
        clearValidationOnChange(confirmation, confirmationError);
        replacement.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) {
                clearValidation(confirmationError);
            }
            @Override public void removeUpdate(DocumentEvent event) {
                clearValidation(confirmationError);
            }
            @Override public void changedUpdate(DocumentEvent event) {
                clearValidation(confirmationError);
            }
        });
        addPasswordField(surface, current, currentError, theme);
        addPasswordField(surface, replacement, replacementError, theme);
        addPasswordField(surface, confirmation, confirmationError, theme);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        RoundedButton cancel = new RoundedButton("Cancel", theme.input(), theme.text(), 12, theme);
        RoundedButton save = new RoundedButton("Save", theme.primaryButton(), Color.WHITE, 12, theme);
        boolean[] saved = {false};
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            clearValidation(currentError);
            clearValidation(replacementError);
            clearValidation(confirmationError);
            String currentValue = new String(current.getPassword());
            String newValue = new String(replacement.getPassword());
            String confirmationValue = new String(confirmation.getPassword());
            boolean valid = true;
            if (!currentValue.equals(currentPassword == null ? "" : currentPassword)) {
                showValidation(currentError, "Current password is incorrect");
                valid = false;
            }
            if (newValue.trim().isEmpty()) {
                showValidation(replacementError, "Please enter a new password");
                valid = false;
            }
            if (confirmationValue.isEmpty() || !newValue.equals(confirmationValue)) {
                showValidation(confirmationError, confirmationValue.isEmpty()
                        ? "Please re-type the new password" : "Passwords do not match");
                valid = false;
            }
            if (valid && savePassword.test(newValue)) {
                saved[0] = true;
                dialog.dispose();
            }
        });
        actions.add(cancel);
        actions.add(save);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(javax.swing.Box.createVerticalStrut(8));
        surface.add(actions);

        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(surface, BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setSize(new Dimension(400, Math.max(350, dialog.getPreferredSize().height)));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return saved[0];
    }

    private static JLabel passwordErrorLabel(ThemeController theme) {
        JLabel label = createWizardValidationLabel();
        label.setForeground(new Color(0xB84A4A));
        label.setPreferredSize(new Dimension(336, 15));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));
        return label;
    }

    private static void addPasswordField(JPanel parent, JPasswordField field,
                                         JLabel error, ThemeController theme) {
        field.setPreferredSize(new Dimension(336, 34));
        field.setMinimumSize(new Dimension(336, 34));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.add(passwordFieldWithEye(field));
        group.add(error);
        group.setPreferredSize(new Dimension(336, 51));
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, 51));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(group);
        parent.add(javax.swing.Box.createVerticalStrut(5));
    }

    private static JPanel passwordFieldWithEye(JPasswordField field) {
        return new JPanel(null) {
            private static final long serialVersionUID = 1L;
            private final JButton eye;

            {
                setOpaque(false);
                field.setBorder(BorderFactory.createCompoundBorder(field.getBorder(),
                        BorderFactory.createEmptyBorder(0, 0, 0, 34)));
                field.setEchoChar('\u2022');
                eye = new JButton() {
                    private static final long serialVersionUID = 1L;

                    {
                        setPreferredSize(new Dimension(28, 28));
                        setMinimumSize(new Dimension(28, 28));
                        setMaximumSize(new Dimension(28, 28));
                        setToolTipText("Show password");
                        setFocusable(false);
                        setOpaque(false);
                        setContentAreaFilled(false);
                        setBorderPainted(false);
                        setFocusPainted(false);
                        setRolloverEnabled(true);
                        addActionListener(event -> {
                            boolean visible = field.getEchoChar() != 0;
                            field.setEchoChar(visible ? (char) 0 : '\u2022');
                            setToolTipText(visible ? "Hide password" : "Show password");
                            field.repaint();
                            repaint();
                        });
                    }

                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(getModel().isRollover()
                                ? new Color(0x1C1B19) : new Color(0x78726A));
                        g.setStroke(new BasicStroke(1.5f,
                                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        java.awt.geom.Path2D eyeShape = new java.awt.geom.Path2D.Double();
                        eyeShape.moveTo(3, 14);
                        eyeShape.curveTo(7, 7, 21, 7, 25, 14);
                        eyeShape.curveTo(21, 21, 7, 21, 3, 14);
                        g.draw(eyeShape);
                        if (field.getEchoChar() == 0) {
                            g.drawLine(5, 23, 23, 5);
                        } else {
                            g.drawOval(11, 10, 6, 8);
                        }
                        g.dispose();
                    }
                };
                add(field);
                add(eye);
            }

            @Override
            public void doLayout() {
                field.setBounds(0, 0, getWidth(), getHeight());
                eye.setBounds(Math.max(0, getWidth() - 31),
                        Math.max(0, (getHeight() - 28) / 2), 28, 28);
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
        };
    }

    public static void selectAllOnFocus(JTextField field) {
        if (Boolean.TRUE.equals(field.getClientProperty("towHitchSelectAllOnFocus"))) {
            return;
        }
        field.putClientProperty("towHitchSelectAllOnFocus", Boolean.TRUE);
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                SwingUtilities.invokeLater(() -> {
                    if (field.isFocusOwner()) {
                        field.selectAll();
                    }
                });
            }
        });
    }

    public static ImageIcon loadTintedIcon(String baseName, int size, Color tintColor) {
        if (baseName == null || baseName.trim().isEmpty()) {
            throw new IllegalArgumentException("Icon base name must not be empty.");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("Icon size must be greater than zero.");
        }
        String stem = baseName.trim();
        String lowerName = stem.toLowerCase(Locale.ROOT);
        String[] extensions = {".png", ".jpg", ".jpeg", ".webp"};
        for (String extension : extensions) {
            if (lowerName.endsWith(extension)) {
                stem = stem.substring(0, stem.length() - extension.length());
                break;
            }
        }

        BufferedImage source = loadIconImage(stem, extensions);
        BufferedImage tinted = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        if (source == null) {
            System.err.println("Unable to load UI icon " + baseName
                    + "; using its vector fallback.");
            Graphics2D graphics = tinted.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            paintFallbackIcon(graphics, stem.toLowerCase(Locale.ROOT), size);
            graphics.dispose();
            applyIconTint(tinted, tintColor, false);
            return new ImageIcon(tinted);
        }

        BufferedImage tintedSource = new BufferedImage(
                source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D sourceGraphics = tintedSource.createGraphics();
        sourceGraphics.drawImage(source, 0, 0, null);
        sourceGraphics.dispose();
        applyIconTint(tintedSource, tintColor, true);

        Graphics2D graphics = tinted.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.drawImage(tintedSource, 0, 0, size, size, null);
        graphics.dispose();
        return new ImageIcon(tinted);
    }

    private static BufferedImage loadIconImage(String stem, String[] extensions) {
        Path workspace = Paths.get("").toAbsolutePath();
        Path[] directories = {workspace, workspace.resolve("icons")};
        for (Path directory : directories) {
            for (String extension : extensions) {
                BufferedImage image = readIconFile(
                        findCaseInsensitiveFile(directory, stem + extension));
                if (image != null) {
                    return image;
                }
            }
            BufferedImage image = readIconFile(findCaseInsensitiveFile(directory, stem));
            if (image != null) {
                return image;
            }
        }

        String[] resourceDirectories = {"", "icons/"};
        ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
        ClassLoader classLoader = TowHitchCore.class.getClassLoader();
        for (String resourceDirectory : resourceDirectories) {
            for (String extension : extensions) {
                String resourceName = resourceDirectory + stem + extension;
                BufferedImage image = readClasspathIcon(contextLoader, resourceName);
                if (image == null && classLoader != contextLoader) {
                    image = readClasspathIcon(classLoader, resourceName);
                }
                if (image != null) {
                    return image;
                }
            }
            String resourceName = resourceDirectory + stem;
            BufferedImage image = readClasspathIcon(contextLoader, resourceName);
            if (image == null && classLoader != contextLoader) {
                image = readClasspathIcon(classLoader, resourceName);
            }
            if (image != null) {
                return image;
            }
        }
        return null;
    }

    private static Path findCaseInsensitiveFile(Path directory, String fileName) {
        if (!Files.isDirectory(directory)) {
            return null;
        }
        try (java.nio.file.DirectoryStream<Path> entries =
                     Files.newDirectoryStream(directory)) {
            for (Path entry : entries) {
                if (Files.isRegularFile(entry)
                        && entry.getFileName().toString().equalsIgnoreCase(fileName)) {
                    return entry;
                }
            }
        } catch (IOException e) {
            System.err.println("Unable to search UI icon directory " + directory + ": "
                    + e.getMessage());
        }
        return null;
    }

    private static BufferedImage readIconFile(Path file) {
        if (file == null) {
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null) {
                System.err.println("Unsupported or invalid UI icon: " + file);
            }
            return image;
        } catch (IOException e) {
            System.err.println("Unable to decode UI icon " + file + ": " + e.getMessage());
            return null;
        }
    }

    private static BufferedImage readClasspathIcon(ClassLoader loader, String resourceName) {
        if (loader == null) {
            return null;
        }
        java.net.URL resource = loader.getResource(resourceName);
        if (resource == null) {
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(resource);
            if (image == null) {
                System.err.println("Unsupported or invalid classpath UI icon: " + resource);
            }
            return image;
        } catch (IOException e) {
            System.err.println("Unable to decode classpath UI icon " + resource + ": "
                    + e.getMessage());
            return null;
        }
    }

            private static void applyIconTint(BufferedImage image, Color tintColor,
                                              boolean removeWhiteBackground) {
                int tintRgb = tintColor.getRGB() & 0x00FFFFFF;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int pixel = image.getRGB(x, y);
                        int alpha = pixel >>> 24;
                        if (removeWhiteBackground) {
                            int red = (pixel >>> 16) & 0xFF;
                            int green = (pixel >>> 8) & 0xFF;
                            int blue = pixel & 0xFF;
                            if (red > 230 && green > 230 && blue > 230) {
                                alpha = 0;
                            }
                        }
                        image.setRGB(x, y, (alpha << 24) | tintRgb);
                    }
                }
            }

            private static void paintFallbackIcon(Graphics2D g, String name, int size) {
                float unit = size / 24.0f;
                g.scale(unit, unit);
                g.setStroke(new java.awt.BasicStroke(1.8f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                if (name.contains("trash")) {
                    g.drawRoundRect(7, 8, 10, 12, 1, 1);
                    g.drawLine(5, 6, 19, 6);
                    g.drawLine(9, 4, 15, 4);
                    g.drawLine(10, 11, 10, 17);
                    g.drawLine(14, 11, 14, 17);
                } else if (name.contains("setting")) {
                    g.drawOval(8, 8, 8, 8);
                    for (int angle = 0; angle < 360; angle += 45) {
                        double radians = Math.toRadians(angle);
                        g.drawLine((int) Math.round(12 + 6 * Math.cos(radians)),
                                (int) Math.round(12 + 6 * Math.sin(radians)),
                                (int) Math.round(12 + 9 * Math.cos(radians)),
                                (int) Math.round(12 + 9 * Math.sin(radians)));
                    }
                } else if (name.contains("display") || name.contains("accessibility")) {
                    g.drawOval(8, 8, 8, 8);
                    for (int angle = 0; angle < 360; angle += 45) {
                        double radians = Math.toRadians(angle);
                        g.drawLine((int) Math.round(12 + 7 * Math.cos(radians)),
                                (int) Math.round(12 + 7 * Math.sin(radians)),
                                (int) Math.round(12 + 10 * Math.cos(radians)),
                                (int) Math.round(12 + 10 * Math.sin(radians)));
                    }
                } else if (name.contains("logout")) {
                    g.drawRoundRect(4, 4, 10, 16, 2, 2);
                    g.drawLine(10, 12, 21, 12);
                    g.drawLine(17, 8, 21, 12);
                    g.drawLine(17, 16, 21, 12);
                } else if (name.contains("order") || name.contains("stockreq")) {
                    g.drawRoundRect(4, 4, 16, 16, 2, 2);
                    g.drawLine(8, 9, 16, 9);
                    g.drawLine(8, 13, 16, 13);
                    g.drawLine(8, 17, 13, 17);
                } else {
                    g.drawOval(8, 4, 8, 8);
                    g.draw(new RoundRectangle2D.Double(4, 14, 16, 9, 7, 7));
                }
    }

    public static void installGlobalMouseHandling() {
        if (globalMouseHandlingInstalled) {
            return;
        }
        globalMouseHandlingInstalled = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (!(event instanceof java.awt.event.MouseEvent)
                    || event.getID() != java.awt.event.MouseEvent.MOUSE_PRESSED) {
                return;
            }
            Object source = event.getSource();
            if (!(source instanceof Component)) {
                return;
            }
            Component clicked = (Component) source;
            boolean textTarget = false;
            for (Component current = clicked; current != null; current = current.getParent()) {
                if (current instanceof JTextField || current instanceof JTextArea) {
                    textTarget = true;
                    if (current instanceof JTextField) {
                        JTextField textField = (JTextField) current;
                        configureTextField(textField);
                    }
                    break;
                }
            }
            if (!textTarget) {
                Component focusOwner = java.awt.KeyboardFocusManager
                        .getCurrentKeyboardFocusManager().getFocusOwner();
                if (focusOwner instanceof JTextField || focusOwner instanceof JTextArea) {
                    java.awt.Window window = SwingUtilities.getWindowAncestor(focusOwner);
                    if (window instanceof JFrame) {
                        javax.swing.JRootPane root = ((JFrame) window).getRootPane();
                        root.setFocusable(true);
                        root.requestFocusInWindow();
                    } else if (window instanceof javax.swing.JDialog) {
                        javax.swing.JRootPane root = ((javax.swing.JDialog) window).getRootPane();
                        root.setFocusable(true);
                        root.requestFocusInWindow();
                    }
                }
            }
            AnchoredPopover active = activeAnchoredPopover;
            if (active != null && !active.contains(clicked)) {
                active.close();
            }
        }, AWTEvent.MOUSE_EVENT_MASK);
    }

    public static final class AnchoredPopover {
        private final JFrame parent;
        private Component anchor;
        private JWindow window;
        private boolean alignRight;
        private final ComponentAdapter movementListener = new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent event) {
                reposition();
            }

            @Override
            public void componentResized(ComponentEvent event) {
                reposition();
            }
        };
        private final WindowFocusListener focusListener = new WindowFocusListener() {
            @Override
            public void windowGainedFocus(java.awt.event.WindowEvent event) {
            }

            @Override
            public void windowLostFocus(java.awt.event.WindowEvent event) {
                if (event.getOppositeWindow() != window) {
                    close();
                }
            }
        };

        public AnchoredPopover(JFrame parent) {
            this.parent = parent;
        }

        public boolean show(Component anchor, JWindow window, boolean alignRight) {
            installGlobalMouseHandling();
            if (activeAnchoredPopover != null) {
                if (activeAnchoredPopover == this && this.anchor == anchor) {
                    window.dispose();
                    close();
                    return false;
                }
                activeAnchoredPopover.close();
            }
            this.anchor = anchor;
            this.window = window;
            this.alignRight = alignRight;
            activeAnchoredPopover = this;
            parent.addComponentListener(movementListener);
            parent.addWindowFocusListener(focusListener);
            reposition();
            window.setVisible(true);
            return true;
        }

        public void close() {
            if (window == null) {
                return;
            }
            parent.removeComponentListener(movementListener);
            parent.removeWindowFocusListener(focusListener);
            JWindow closingWindow = window;
            window = null;
            anchor = null;
            if (activeAnchoredPopover == this) {
                activeAnchoredPopover = null;
            }
            closingWindow.dispose();
        }

        public void updateAnchor(Component anchor) {
            if (window != null && anchor != null) {
                this.anchor = anchor;
            }
        }

        private boolean contains(Component component) {
            return window != null
                    && (SwingUtilities.isDescendingFrom(component, window)
                            || component == window
                            || SwingUtilities.isDescendingFrom(component, anchor)
                            || component == anchor);
        }

        private void reposition() {
            if (window == null || anchor == null || !anchor.isShowing()) {
                return;
            }
            try {
                java.awt.Point point = anchor.getLocationOnScreen();
                java.awt.Rectangle bounds = java.awt.GraphicsEnvironment
                        .getLocalGraphicsEnvironment().getMaximumWindowBounds();
                int x = alignRight ? point.x + anchor.getWidth() - window.getWidth() : point.x;
                x = Math.max(bounds.x + 8,
                        Math.min(x, bounds.x + bounds.width - window.getWidth() - 8));
                int y = point.y + anchor.getHeight() + 6;
                if (y + window.getHeight() > bounds.y + bounds.height - 8) {
                    y = point.y - window.getHeight() - 6;
                }
                window.setLocation(x, y);
            } catch (java.awt.IllegalComponentStateException ignored) {
                close();
            }
        }
    }

    public static void applyToolTipTheme(boolean darkMode) {
        Color background = darkMode ? new Color(0x262930) : new Color(0xFBF9F5);
        Color foreground = darkMode ? new Color(0xF3F4F6) : new Color(0x2B2926);
        Color border = darkMode ? new Color(0x3A3E47) : new Color(0xE2DDD3);
        UIManager.put("TowHitch.darkMode", darkMode);
        UIManager.put("ToolTip.background", background);
        UIManager.put("ToolTip.foreground", foreground);
        UIManager.put("ToolTip.font", new Font("SansSerif", Font.PLAIN, 12));
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    public static boolean showModernConfirmDialog(Component parent, String title,
                                                   String message, String confirmLabel,
                                                   boolean isDestructive) {
        return showModernDialog(parent, title, message, null, confirmLabel, isDestructive);
    }

    public static boolean showCustomerOrderConfirmDialog(Component parent, String customerName,
                                                          String orderSummary,
                                                          String pickupSchedule) {
        boolean dark = UIManager.getBoolean("TowHitch.darkMode");
        ThemeController theme = new ThemeController();
        theme.setDark(dark);
        java.awt.Window owner = parent instanceof java.awt.Window
                ? (java.awt.Window) parent : SwingUtilities.getWindowAncestor(parent);
        javax.swing.JDialog dialog = new javax.swing.JDialog(owner, "Confirm Order",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel surface = new RoundedPanel(18);
        surface.setBackground(theme.panel());
        surface.setPreferredSize(new Dimension(336, 240));
        surface.setLayout(new BoxLayout(surface, BoxLayout.Y_AXIS));
        surface.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 18, false),
                BorderFactory.createEmptyBorder(18, 18, 16, 18)));
        JLabel heading = new JLabel("Confirm Order");
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        heading.setForeground(theme.text());
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(heading);
        surface.add(javax.swing.Box.createVerticalStrut(12));

        RoundedPanel summary = new RoundedPanel(12);
        summary.setBackground(theme.row());
        summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
        summary.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        addOrderSummaryRow(summary, "Customer Name", customerName, theme);
        addOrderSummaryRow(summary, "Order", orderSummary, theme);
        addOrderSummaryRow(summary, "Pickup Schedule", pickupSchedule, theme);
        summary.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(summary);
        surface.add(javax.swing.Box.createVerticalGlue());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        TowHitchCore.RoundedButton cancel = new RoundedButton(
                "Cancel", theme.input(), theme.text(), 12, theme);
        TowHitchCore.RoundedButton confirm = new RoundedButton(
                "Confirm & Release", theme.primaryButton(), Color.WHITE, 12, theme);
        boolean[] confirmed = {false};
        cancel.addActionListener(event -> dialog.dispose());
        confirm.addActionListener(event -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        actions.add(cancel);
        actions.add(confirm);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(javax.swing.Box.createVerticalStrut(12));
        surface.add(actions);

        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(surface, BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return confirmed[0];
    }

    public static void showCustomerOrderSlipPreview(Component parent, CustomerOrder order,
                                                    ThemeController theme) {
        if (order == null || theme == null) {
            throw new IllegalArgumentException("An order and theme are required.");
        }
        java.awt.Window owner = parent instanceof java.awt.Window
                ? (java.awt.Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Order Slip",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel surface = new RoundedPanel(18);
        surface.setBackground(Color.WHITE);
        surface.setLayout(new BorderLayout(0, 10));
        surface.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 18, false),
                BorderFactory.createEmptyBorder(18, 28, 14, 28)));

        JPanel receipt = new JPanel();
        receipt.setBackground(Color.WHITE);
        receipt.setOpaque(true);
        receipt.setLayout(new BoxLayout(receipt, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("TOW HITCH BY 5-21");
        brand.setFont(new Font("SansSerif", Font.BOLD, 14));
        brand.setForeground(new Color(0x1C1B19));
        brand.setHorizontalAlignment(SwingConstants.CENTER);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                brand.getPreferredSize().height));
        receipt.add(brand);
        JLabel address = new JLabel("12, 170 Sampaguita, Deparo 2, Caloocan, 1420 Metro Manila");
        address.setFont(new Font("SansSerif", Font.PLAIN, 12));
        address.setForeground(new Color(0x7F7A75));
        address.setHorizontalAlignment(SwingConstants.CENTER);
        address.setAlignmentX(Component.LEFT_ALIGNMENT);
        address.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                address.getPreferredSize().height));
        receipt.add(address);
        JLabel contact = new JLabel("Contact: 0905 702 9806");
        contact.setFont(new Font("SansSerif", Font.PLAIN, 12));
        contact.setForeground(new Color(0x7F7A75));
        contact.setHorizontalAlignment(SwingConstants.CENTER);
        contact.setAlignmentX(Component.LEFT_ALIGNMENT);
        contact.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                contact.getPreferredSize().height));
        receipt.add(contact);
        receipt.add(Box.createVerticalStrut(10));

        JPanel orderHeading = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        orderHeading.setOpaque(false);
        JLabel orderNumber = new JLabel("Order #" + order.orderId);
        orderNumber.setFont(new Font("SansSerif", Font.BOLD, 34));
        orderNumber.setForeground(new Color(0x1C1B19));
        orderHeading.add(orderNumber);
        String displayStatus = "COMPLETED".equals(order.status)
                ? "RELEASED" : order.status;
        orderHeading.add(new StatusPillBadge(displayStatus, theme));
        orderHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        orderHeading.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                orderHeading.getPreferredSize().height));
        receipt.add(orderHeading);
        JLabel reference = new JLabel("Please take a photo of this order slip for pickup reference");
        reference.setFont(new Font("SansSerif", Font.PLAIN, 11));
        reference.setForeground(new Color(0x7F7A75));
        reference.setHorizontalAlignment(SwingConstants.CENTER);
        reference.setAlignmentX(Component.LEFT_ALIGNMENT);
        reference.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                reference.getPreferredSize().height));
        receipt.add(reference);
        receipt.add(Box.createVerticalStrut(12));

        RoundedPanel metadata = new RoundedPanel(12);
        metadata.setBackground(Color.WHITE);
        metadata.setLayout(new BoxLayout(metadata, BoxLayout.Y_AXIS));
        metadata.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        addOrderSlipSummaryRow(metadata, "Customer Name", order.customerName);
        addOrderSlipSummaryRow(metadata, "Contact Number", order.contactNumber);
        if (!order.vehicleNotes.trim().isEmpty()) {
            addOrderSlipSummaryRow(metadata, "Vehicle Model / Notes", order.vehicleNotes);
        }
        addOrderSlipSummaryRow(metadata, "Date Ordered", formatSmartDate(order.timestamp));
        addOrderSlipSummaryRow(metadata, "Preferred Pickup Date", order.pickupDate);
        addOrderSlipSummaryRow(metadata, "Payment Method", "Cash (Pay on Pickup)");
        metadata.setAlignmentX(Component.LEFT_ALIGNMENT);
        metadata.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                metadata.getPreferredSize().height));
        receipt.add(metadata);
        receipt.add(Box.createVerticalStrut(12));

        JPanel items = new JPanel();
        items.setOpaque(false);
        items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
        items.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        for (OrderItem item : order.orderItems) {
            JPanel itemRow = new JPanel(new BorderLayout(12, 0));
            itemRow.setOpaque(false);
            itemRow.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
            JLabel name = new JLabel(item.quantity + " \u00D7 " + item.productName);
            name.setFont(new Font("SansSerif", Font.PLAIN, 12));
            name.setForeground(new Color(0x1C1B19));
            JLabel subtotal = new JLabel(formatPrice(item.getSubtotal()));
            subtotal.setFont(new Font("SansSerif", Font.BOLD, 12));
            subtotal.setForeground(new Color(0x1C1B19));
            itemRow.add(name, BorderLayout.CENTER);
            itemRow.add(subtotal, BorderLayout.EAST);
            itemRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            itemRow.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    itemRow.getPreferredSize().height));
            items.add(itemRow);
        }
        items.setAlignmentX(Component.LEFT_ALIGNMENT);
        items.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                items.getPreferredSize().height));
        receipt.add(items);

        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.setBorder(BorderFactory.createMatteBorder(
                1, 0, 0, 0, theme.isDark()
                        ? new Color(0x454954) : new Color(0xDDD7CC)));
        totalRow.setBorder(BorderFactory.createCompoundBorder(totalRow.getBorder(),
                BorderFactory.createEmptyBorder(10, 0, 4, 0)));
        JLabel totalLabel = new JLabel("Total Amount");
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        totalLabel.setForeground(new Color(22, 163, 74));
        JLabel totalAmount = new JLabel(formatPrice(order.getTotalAmount()));
        totalAmount.setFont(new Font("SansSerif", Font.BOLD, 18));
        totalAmount.setForeground(new Color(22, 163, 74));
        totalRow.add(totalLabel, BorderLayout.WEST);
        totalRow.add(totalAmount, BorderLayout.EAST);
        totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        totalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                totalRow.getPreferredSize().height));
        receipt.add(totalRow);

        JLabel footer = new JLabel(
                "Please present this order slip upon pickup. Valid for order reference only.");
        footer.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.setForeground(new Color(0x7F7A75));
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                footer.getPreferredSize().height));
        receipt.add(Box.createVerticalStrut(8));
        receipt.add(footer);
        Dimension receiptPreferredSize = receipt.getPreferredSize();
        receipt.setPreferredSize(new Dimension(620, receiptPreferredSize.height));

        JScrollPane scroll = new JScrollPane(receipt);
        scroll.setBorder(null);
        scroll.setOpaque(true);
        scroll.setBackground(Color.WHITE);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(620, 570));
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                int width = scroll.getViewport().getExtentSize().width;
                if (width > 0 && receipt.getPreferredSize().width != width) {
                    Dimension preferred = receipt.getPreferredSize();
                    receipt.setPreferredSize(new Dimension(width, preferred.height));
                    receipt.revalidate();
                }
            }
        });
        surface.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        RoundedButton close = new RoundedButton(
                "Close", theme.primaryButton(), Color.WHITE, 12, theme);
        close.addActionListener(event -> dialog.dispose());
        actions.add(close);
        surface.add(actions, BorderLayout.SOUTH);

        surface.setPreferredSize(new Dimension(700, 660));
        JPanel root = new JPanel(new GridBagLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(new Color(0x1C1B19));
                g.setComposite(AlphaComposite.SrcOver.derive(0.52f));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
        root.setOpaque(false);
        root.add(surface);
        MouseAdapter dismissOnBackdrop = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                Point point = SwingUtilities.convertPoint(
                        (Component) event.getSource(), event.getPoint(), root);
                Shape card = new java.awt.geom.RoundRectangle2D.Float(
                        surface.getX(), surface.getY(), surface.getWidth(),
                        surface.getHeight(), 36, 36);
                if (!card.contains(point)) {
                    dialog.dispose();
                }
            }
        };
        root.addMouseListener(dismissOnBackdrop);
        surface.addMouseListener(dismissOnBackdrop);
        dialog.setContentPane(root);
        if (owner != null && owner.isShowing()) {
            Point location = owner.getLocationOnScreen();
            dialog.setBounds(location.x, location.y, owner.getWidth(), owner.getHeight());
        } else {
            dialog.setSize(900, 760);
            dialog.setLocationRelativeTo(parent);
        }
        dialog.setVisible(true);
    }

    public static void showCustomerOrderWizard(Component parent, ThemeController theme,
                                               Predicate<List<CustomerOrder>> onSubmit)
            throws IOException {
        List<TrashEntry> trash = loadTrash();
        Set<String> trashedProducts = new HashSet<>();
        for (TrashEntry entry : trash) {
            if ("F".equalsIgnoreCase(entry.category)
                    || "Finished Goods".equalsIgnoreCase(entry.category)) {
                trashedProducts.add(entry.itemName.toLowerCase(Locale.ROOT));
            }
        }
        List<InventoryItem> products = new ArrayList<>();
        for (InventoryItem item : loadInventory()) {
            if ("F".equals(item.type)
                    && !trashedProducts.contains(item.itemName.toLowerCase(Locale.ROOT))) {
                products.add(item);
            }
        }
        products.sort(Comparator.comparing(
                item -> item.itemName.toLowerCase(Locale.ROOT)));
        new CustomerOrderWizard(parent, onSubmit, products).show();
    }

    private static final class CustomerOrderWizard {
        private static final Color CANVAS = new Color(0xF4F0E8);
        private static final Color CARD = new Color(0xFAF8F4);
        private static final Color PRIMARY = new Color(0x1C1B19);
        private static final Color MUTED = new Color(0x6E6962);
        private static final Color BORDER = new Color(0xE2DDD3);
        private static final Color EMERALD = new Color(22, 163, 74);
        private static final int MAX_QUANTITY = 1_000_000;

        private final ThemeController componentTheme = new ThemeController();
        private final Predicate<List<CustomerOrder>> onSubmit;
        private final List<InventoryItem> products;
        private final Map<String, InventoryItem> productsByKey = new LinkedHashMap<>();
        private final Map<String, Integer> cart = new LinkedHashMap<>();
        private final Map<String, BufferedImage> productImages = new HashMap<>();
        private final JDialog dialog;
        private final JLabel pageTitle = new JLabel();
        private final JLabel pageSubtitle = new JLabel();
        private final JLabel stepLabel = new JLabel();
        private final JPanel pages = new JPanel(new java.awt.CardLayout());
        private final JPanel catalogGrid = new JPanel(
                new java.awt.GridLayout(0, 3, 12, 12));
        private final JPanel reviewItems = new JPanel();
        private CustomerOrder submittedOrder;
        private final JLabel catalogSummary = new JLabel();
        private final JLabel reviewTotal = new JLabel();
        private final JLabel detailsSummary = new JLabel();
        private final JLabel detailsTotal = new JLabel();
        private final JLabel nameError = createWizardValidationLabel();
        private final JLabel contactError = createWizardValidationLabel();
        private final JLabel pickupError = createWizardValidationLabel();
        private final RoundedTextField customerName =
                new RoundedTextField("Enter customer name", 24, componentTheme);
        private final RoundedTextField contactNumber =
                new RoundedTextField("+63 9", 24, componentTheme);
        private final RoundedTextField vehicleNotes =
                new RoundedTextField("Vehicle model or consultation notes", 24, componentTheme);
        private final RoundedTextField pickupDate =
                new RoundedTextField(LocalDate.now().plusDays(1).toString(),
                        16, componentTheme);
        private final JPanel calendarPanel = new RoundedPanel(14);
        private final JPanel calendarGrid = new JPanel(new GridLayout(0, 7, 3, 3));
        private final JComboBox<String> calendarMonthSelector = new JComboBox<>();
        private final JComboBox<Integer> calendarYearSelector = new JComboBox<>();
        private java.time.YearMonth calendarMonth = java.time.YearMonth.now();
        private boolean updatingCalendarSelectors;
        private RoundedButton reviewButton;
        private RoundedButton proceedButton;

        private CustomerOrderWizard(Component parent, Predicate<List<CustomerOrder>> onSubmit,
                                    List<InventoryItem> products) {
            this.onSubmit = onSubmit;
            this.products = products;
            contactNumber.setText("+63 9");
            for (InventoryItem item : products) {
                productsByKey.put(item.itemName.toLowerCase(Locale.ROOT), item);
            }
            java.awt.Window owner = parent instanceof java.awt.Window
                    ? (java.awt.Window) parent : SwingUtilities.getWindowAncestor(parent);
            dialog = new JDialog(owner, "New Customer Order",
                    java.awt.Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setUndecorated(true);
            dialog.setBackground(new Color(0, 0, 0, 0));
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        }

        private void show() {
            RoundedPanel surface = new RoundedPanel(22);
            surface.setBackground(CANVAS);
            surface.setLayout(new BorderLayout(0, 12));
            surface.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder.RoundedShadowBorder(new Color(0xD2CCC1), 22, false),
                    BorderFactory.createEmptyBorder(17, 19, 16, 19)));
            surface.add(buildHeader(), BorderLayout.NORTH);
            surface.add(buildPages(), BorderLayout.CENTER);

            JPanel root = new JPanel(new BorderLayout());
            root.setOpaque(false);
            root.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
            root.add(surface, BorderLayout.CENTER);
            dialog.setContentPane(root);
            dialog.setSize(820, 600);
            dialog.setMinimumSize(new Dimension(820, 600));
            dialog.setLocationRelativeTo(dialog.getOwner());
            setPage(0);
            refreshCartViews();
            dialog.setVisible(true);
        }

        private JPanel buildHeader() {
            JPanel header = new JPanel(new BorderLayout(12, 0));
            header.setOpaque(false);
            JPanel titles = new JPanel();
            titles.setOpaque(false);
            titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
            pageTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
            pageTitle.setForeground(PRIMARY);
            pageSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
            pageSubtitle.setForeground(MUTED);
            titles.add(pageTitle);
            titles.add(Box.createVerticalStrut(4));
            titles.add(pageSubtitle);
            header.add(titles, BorderLayout.CENTER);

            JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            trailing.setOpaque(false);
            stepLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
            stepLabel.setForeground(MUTED);
            trailing.add(stepLabel);
            JButton close = new JButton("\u2715");
            close.setFont(new Font("SansSerif", Font.PLAIN, 16));
            close.setForeground(MUTED);
            close.setContentAreaFilled(false);
            close.setBorderPainted(false);
            close.setFocusPainted(false);
            close.setMargin(new Insets(0, 0, 0, 0));
            close.setPreferredSize(new Dimension(28, 28));
            close.setMinimumSize(new Dimension(28, 28));
            close.setMaximumSize(new Dimension(28, 28));
            close.addActionListener(event -> dialog.dispose());
            trailing.add(close);
            header.add(trailing, BorderLayout.EAST);
            return header;
        }

        private JPanel buildPages() {
            pages.setOpaque(false);
            pages.add(buildCatalogPage(), "CATALOG");
            pages.add(buildReviewPage(), "REVIEW");
            pages.add(buildDetailsPage(), "DETAILS");
            return pages;
        }

        private JPanel buildCatalogPage() {
            JPanel page = new JPanel(new BorderLayout(0, 10));
            page.setOpaque(false);
            catalogGrid.setOpaque(false);
            JScrollPane scroll = new JScrollPane(catalogGrid);
            styleScrollPane(scroll);
            page.add(scroll, BorderLayout.CENTER);

            JPanel footer = wizardFooter(page);
            RoundedButton cancel = wizardButton("Cancel Order", CANVAS, PRIMARY, 150);
            cancel.addActionListener(event -> dialog.dispose());
            footer.add(cancel, BorderLayout.WEST);
            catalogSummary.setFont(new Font("SansSerif", Font.BOLD, 14));
            catalogSummary.setForeground(PRIMARY);
            catalogSummary.setHorizontalAlignment(SwingConstants.CENTER);
            footer.add(catalogSummary, BorderLayout.CENTER);
            reviewButton = wizardButton("Review Order \u2192", PRIMARY, Color.WHITE, 170);
            reviewButton.addActionListener(event -> {
                if (!cart.isEmpty()) {
                    refreshReviewItems();
                    setPage(1);
                }
            });
            footer.add(reviewButton, BorderLayout.EAST);
            refreshCatalog();
            return page;
        }

        private JPanel buildReviewPage() {
            JPanel page = new JPanel(new BorderLayout(0, 10));
            page.setOpaque(false);
            reviewItems.setOpaque(false);
            reviewItems.setLayout(new BoxLayout(reviewItems, BoxLayout.Y_AXIS));
            JScrollPane scroll = new JScrollPane(reviewItems);
            styleScrollPane(scroll);
            page.add(scroll, BorderLayout.CENTER);

            JPanel footer = wizardFooter(page);
            RoundedButton back = wizardButton("\u2190 Back to Catalog", CANVAS, PRIMARY, 175);
            back.addActionListener(event -> setPage(0));
            footer.add(back, BorderLayout.WEST);
            reviewTotal.setFont(new Font("SansSerif", Font.BOLD, 15));
            reviewTotal.setForeground(PRIMARY);
            reviewTotal.setHorizontalAlignment(SwingConstants.CENTER);
            footer.add(reviewTotal, BorderLayout.CENTER);
            proceedButton = wizardButton("Proceed to Details \u2192", PRIMARY,
                    Color.WHITE, 190);
            proceedButton.addActionListener(event -> {
                if (!cart.isEmpty()) setPage(2);
            });
            footer.add(proceedButton, BorderLayout.EAST);
            return page;
        }

        private JPanel buildDetailsPage() {
            JPanel page = new JPanel(new BorderLayout(0, 8));
            page.setOpaque(false);
            RoundedPanel form = new RoundedPanel(16);
            form.setBackground(CARD);
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            form.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(BORDER, 16),
                    BorderFactory.createEmptyBorder(18, 22, 16, 22)));
            form.setMaximumSize(new Dimension(700, Integer.MAX_VALUE));
            form.setMinimumSize(new Dimension(600, 0));

            configureWizardInput(customerName);
            configureWizardInput(contactNumber);
            configureWizardInput(vehicleNotes);
            configureWizardInput(pickupDate);
            nameError.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            contactError.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            pickupError.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            addWizardField(form, "Full Name", customerName, nameError);
            addWizardField(form, "Contact Number", contactNumber, contactError);
            addWizardField(form, "Vehicle Model / Consultation Notes (Optional)",
                    vehicleNotes, null);
            JPanel dateInput = new JPanel(new BorderLayout(6, 0));
            dateInput.setOpaque(false);
            dateInput.add(pickupDate, BorderLayout.CENTER);
            JButton calendarToggle = new JButton(new WizardCalendarIcon());
            calendarToggle.setToolTipText("Choose pickup date");
            calendarToggle.setPreferredSize(new Dimension(38, 36));
            calendarToggle.setMinimumSize(new Dimension(38, 36));
            calendarToggle.setMaximumSize(new Dimension(38, 36));
            calendarToggle.setMargin(new Insets(0, 0, 0, 0));
            calendarToggle.setBackground(CARD);
            calendarToggle.setBorder(new RoundedBorder(BORDER, 9));
            calendarToggle.setFocusPainted(false);
            calendarToggle.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            calendarToggle.addActionListener(event -> {
                try {
                    calendarMonth = java.time.YearMonth.from(
                            LocalDate.parse(pickupDate.getText().trim()));
                } catch (java.time.format.DateTimeParseException ignored) {
                    calendarMonth = java.time.YearMonth.now();
                }
                refreshWizardCalendar();
                calendarPanel.setVisible(!calendarPanel.isVisible());
                form.revalidate();
                form.repaint();
            });
            dateInput.add(calendarToggle, BorderLayout.EAST);
            addWizardField(form, "Preferred Pickup Date", dateInput, pickupError);
            calendarPanel.setLayout(new BorderLayout(0, 7));
            calendarPanel.setOpaque(false);
            calendarPanel.setBackground(Color.WHITE);
            calendarPanel.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(new Color(0xE2DCD0), 14),
                    BorderFactory.createEmptyBorder(16, 16, 16, 16)));
            calendarPanel.add(buildCalendarHeader(), BorderLayout.NORTH);
            calendarGrid.setOpaque(false);
            JPanel calendarDays = new JPanel(new BorderLayout(0, 4));
            calendarDays.setOpaque(false);
            JPanel weekdays = new JPanel(new GridLayout(1, 7, 3, 3));
            weekdays.setOpaque(false);
            for (String day : new String[] {
                    "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
                JLabel weekday = new JLabel(day, SwingConstants.CENTER);
                weekday.setFont(new Font("SansSerif", Font.BOLD, 11));
                weekday.setForeground(new Color(0x8C857B));
                weekdays.add(weekday);
            }
            calendarDays.add(weekdays, BorderLayout.NORTH);
            calendarDays.add(calendarGrid, BorderLayout.CENTER);
            calendarPanel.add(calendarDays, BorderLayout.CENTER);
            calendarPanel.setVisible(false);
            calendarPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            form.add(calendarPanel);
            refreshWizardCalendar();
            form.add(Box.createVerticalStrut(6));

            RoundedPanel summary = new RoundedPanel(12);
            summary.setBackground(new Color(0xEDF4EB));
            summary.setLayout(new BorderLayout(12, 0));
            summary.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
            detailsSummary.setFont(new Font("SansSerif", Font.BOLD, 12));
            detailsSummary.setForeground(PRIMARY);
            detailsTotal.setFont(new Font("SansSerif", Font.BOLD, 15));
            detailsTotal.setForeground(EMERALD);
            detailsTotal.setHorizontalAlignment(SwingConstants.RIGHT);
            summary.add(detailsSummary, BorderLayout.WEST);
            summary.add(detailsTotal, BorderLayout.EAST);
            summary.setAlignmentX(Component.LEFT_ALIGNMENT);
            form.add(summary);

            JPanel holder = new JPanel(new java.awt.GridBagLayout());
            holder.setOpaque(false);
            java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = 0;
            constraints.weightx = 1;
            constraints.weighty = 1;
            constraints.anchor = java.awt.GridBagConstraints.CENTER;
            holder.add(form, constraints);
            JScrollPane formScroll = new JScrollPane(holder);
            styleScrollPane(formScroll);
            page.add(formScroll, BorderLayout.CENTER);

            JPanel footer = wizardFooter(page);
            RoundedButton back = wizardButton("\u2190 Back to Review", CANVAS, PRIMARY, 175);
            back.addActionListener(event -> {
                refreshReviewItems();
                setPage(1);
            });
            footer.add(back, BorderLayout.WEST);
            footer.add(new JLabel(), BorderLayout.CENTER);
            RoundedButton place = wizardButton("Place Order", new Color(0x181715),
                    new Color(0x2E2C28), Color.WHITE, 160);
            place.addActionListener(event -> placeOrder());
            footer.add(place, BorderLayout.EAST);

            clearValidationOnChange(customerName, nameError);
            clearValidationOnChange(contactNumber, contactError);
            clearValidationOnChange(pickupDate, pickupError);
            return page;
        }

        private void configureWizardInput(RoundedTextField input) {
            input.setPreferredSize(new Dimension(350, 36));
            input.setMinimumSize(new Dimension(200, 36));
            input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        }

        private void addWizardField(JPanel form, String label, JComponent input,
                                    JLabel validation) {
            JPanel row = new JPanel();
            row.setOpaque(false);
            row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setPreferredSize(new Dimension(600, validation == null ? 68 : 82));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    validation == null ? 68 : 82));
            JLabel caption = new JLabel(label);
            caption.setFont(new Font("SansSerif", Font.BOLD, 12));
            caption.setForeground(MUTED);
            caption.setAlignmentX(Component.LEFT_ALIGNMENT);
            caption.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
            row.add(caption);
            input.setAlignmentX(Component.LEFT_ALIGNMENT);
            input.setPreferredSize(new Dimension(600, 36));
            input.setMinimumSize(new Dimension(200, 36));
            input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            row.add(input);
            form.add(row);
            if (validation != null) {
                validation.setAlignmentX(Component.LEFT_ALIGNMENT);
                validation.setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));
                row.add(validation);
            }
        }

        private JPanel buildCalendarHeader() {
            JPanel header = new JPanel(new FlowLayout(FlowLayout.CENTER, 7, 0));
            header.setOpaque(false);
            String[] months = new String[12];
            for (int month = 1; month <= 12; month++) {
                months[month - 1] = java.time.Month.of(month).getDisplayName(
                        java.time.format.TextStyle.FULL, Locale.ENGLISH);
            }
            calendarMonthSelector.setModel(new javax.swing.DefaultComboBoxModel<>(months));
            calendarMonthSelector.setPreferredSize(new Dimension(125, 28));
            calendarYearSelector.setModel(new javax.swing.DefaultComboBoxModel<>(
                    new Integer[] {LocalDate.now().getYear(), LocalDate.now().getYear() + 1,
                            LocalDate.now().getYear() + 2, LocalDate.now().getYear() + 3,
                            LocalDate.now().getYear() + 4}));
            calendarYearSelector.setPreferredSize(new Dimension(78, 28));
            configureCalendarSelector(calendarMonthSelector);
            configureCalendarSelector(calendarYearSelector);
            JButton previous = calendarNavButton("\u2039", -1);
            JButton next = calendarNavButton("\u203A", 1);
            calendarMonthSelector.addActionListener(event -> {
                if (!updatingCalendarSelectors && calendarMonthSelector.getSelectedIndex() >= 0) {
                    calendarMonth = java.time.YearMonth.of(calendarMonth.getYear(),
                            calendarMonthSelector.getSelectedIndex() + 1);
                    refreshWizardCalendar();
                }
            });
            calendarYearSelector.addActionListener(event -> {
                if (!updatingCalendarSelectors && calendarYearSelector.getSelectedItem() != null) {
                    calendarMonth = java.time.YearMonth.of(
                            (Integer) calendarYearSelector.getSelectedItem(),
                            calendarMonth.getMonthValue());
                    refreshWizardCalendar();
                }
            });
            header.add(previous);
            header.add(calendarSelectorPill(calendarMonthSelector, 125));
            header.add(calendarSelectorPill(calendarYearSelector, 78));
            header.add(next);
            return header;
        }

        private void configureCalendarSelector(JComboBox<?> selector) {
            selector.setFont(new Font("SansSerif", Font.PLAIN, 11));
            selector.setForeground(PRIMARY);
            selector.setBackground(new Color(0xF4F0E8));
            selector.setOpaque(false);
            selector.setUI(new BasicComboBoxUI() {
                @Override
                protected JButton createArrowButton() {
                    JButton arrow = new JButton() {
                        private static final long serialVersionUID = 1L;

                        @Override
                        protected void paintComponent(Graphics graphics) {
                            Graphics2D g = (Graphics2D) graphics.create();
                            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                            g.setColor(PRIMARY);
                            g.setStroke(new BasicStroke(1.5f,
                                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            int centerX = getWidth() / 2;
                            int centerY = getHeight() / 2 - 1;
                            g.drawLine(centerX - 3, centerY, centerX, centerY + 3);
                            g.drawLine(centerX, centerY + 3, centerX + 3, centerY);
                            g.dispose();
                        }
                    };
                    arrow.setPreferredSize(new Dimension(20, 24));
                    arrow.setMinimumSize(new Dimension(20, 24));
                    arrow.setMaximumSize(new Dimension(20, 24));
                    arrow.setOpaque(false);
                    arrow.setContentAreaFilled(false);
                    arrow.setBorderPainted(false);
                    arrow.setFocusPainted(false);
                    arrow.setBorder(BorderFactory.createEmptyBorder());
                    arrow.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
                    return arrow;
                }

                @Override
                public void paintCurrentValueBackground(Graphics graphics,
                        Rectangle bounds, boolean hasFocus) {
                }

                @Override
                protected BasicComboPopup createPopup() {
                    final boolean dark = UIManager.getBoolean("TowHitch.darkMode");
                    final Color card = dark ? new Color(0x211F1C) : Color.WHITE;
                    final Color border = dark ? new Color(0x38342F) : new Color(0xDDD7CC);
                    return new BasicComboPopup(comboBox) {
                        private static final long serialVersionUID = 1L;

                        @Override
                        protected void configurePopup() {
                            super.configurePopup();
                            setOpaque(false);
                            setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
                            scroller.setOpaque(false);
                            scroller.setBorder(BorderFactory.createEmptyBorder());
                            scroller.getViewport().setOpaque(false);
                            scroller.getViewport().setBackground(card);
                            ThemeController popupTheme = new ThemeController();
                            popupTheme.setDark(dark);
                            JScrollBar scrollBar = scroller.getVerticalScrollBar();
                            scrollBar.setUI(new MinimalScrollBarUI(popupTheme));
                            scrollBar.setPreferredSize(new Dimension(6, 0));
                        }

                        @Override
                        protected void configureList() {
                            super.configureList();
                            list.setOpaque(false);
                            list.setBackground(card);
                            list.setFixedCellHeight(34);
                            list.setBorder(BorderFactory.createEmptyBorder());
                            list.setCellRenderer(new DefaultListCellRenderer() {
                                private static final long serialVersionUID = 1L;

                                @Override
                                public Component getListCellRendererComponent(JList<?> popupList,
                                        Object value, int index, boolean selected,
                                        boolean focused) {
                                    JLabel label = (JLabel) super.getListCellRendererComponent(
                                            popupList, value, index, selected, focused);
                                    label.setOpaque(false);
                                    label.setForeground(dark
                                            ? new Color(0xF4F0E8) : PRIMARY);
                                    label.setBorder(BorderFactory.createEmptyBorder(
                                            8, 14, 8, 14));
                                    return label;
                                }
                            });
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
            selector.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 6));
            selector.setRenderer(new DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;

                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value,
                        int index, boolean selected, boolean focused) {
                    JLabel label = (JLabel) super.getListCellRendererComponent(
                            list, value, index, selected, focused);
                    label.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    label.setForeground(PRIMARY);
                    label.setBackground(new Color(0xF4F0E8));
                    label.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 4));
                    return label;
                }
            });
        }

        private JPanel calendarSelectorPill(JComboBox<?> selector, int width) {
            RoundedPanel pill = new RoundedPanel(10);
            pill.setBackground(new Color(0xF4F0E8));
            pill.setLayout(new BorderLayout());
            pill.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(new Color(0xDDD7CC), 10),
                    BorderFactory.createEmptyBorder(0, 5, 0, 5)));
            selector.setPreferredSize(new Dimension(width, 28));
            pill.add(selector, BorderLayout.CENTER);
            pill.setPreferredSize(new Dimension(width + 12, 30));
            return pill;
        }

        private JButton calendarNavButton(String text, int monthOffset) {
            JButton button = new JButton(text) {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(getModel().isRollover()
                            ? new Color(0xEFECE6) : new Color(0xF4F0E8));
                    g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                    g.setFont(getFont());
                    g.setColor(PRIMARY);
                    java.awt.FontMetrics metrics = g.getFontMetrics();
                    int x = (getWidth() - metrics.stringWidth(getText())) / 2;
                    int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                    g.drawString(getText(), x, y);
                    g.dispose();
                }
            };
            button.setFont(new Font("SansSerif", Font.BOLD, 18));
            button.setPreferredSize(new Dimension(30, 28));
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setMargin(new Insets(0, 0, 0, 0));
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.addActionListener(event -> {
                calendarMonth = calendarMonth.plusMonths(monthOffset);
                refreshWizardCalendar();
            });
            return button;
        }

        private static final class WizardCalendarIcon implements Icon {
            @Override
            public int getIconWidth() {
                return 18;
            }

            @Override
            public int getIconHeight() {
                return 18;
            }

            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(PRIMARY);
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.drawRoundRect(2, 3, 14, 13, 3, 3);
                g.drawLine(2, 7, 16, 7);
                g.drawLine(6, 1, 6, 5);
                g.drawLine(12, 1, 12, 5);
                g.fillOval(5, 9, 2, 2);
                g.fillOval(10, 9, 2, 2);
                g.fillOval(5, 13, 2, 2);
                g.fillOval(10, 13, 2, 2);
                g.dispose();
            }
        }

        private static final class WizardDateButton extends JButton {
            private static final long serialVersionUID = 1L;
            private final String day;
            private final boolean selected;
            private final boolean today;

            private WizardDateButton(LocalDate date, boolean selected, boolean enabled) {
                super("");
                day = Integer.toString(date.getDayOfMonth());
                this.selected = selected;
                today = date.equals(LocalDate.now());
                setEnabled(enabled);
                setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 11));
                setPreferredSize(new Dimension(34, 26));
                setOpaque(false);
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setToolTipText(date.toString());
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth() - 1;
                int height = getHeight() - 1;
                if (selected) {
                    g.setColor(PRIMARY);
                    g.fillRoundRect(0, 0, width, height, 10, 10);
                } else if (isEnabled() && getModel().isRollover()) {
                    g.setColor(new Color(0xEFECE6));
                    g.fillRoundRect(0, 0, width, height, 10, 10);
                }
                if (today && !selected) {
                    g.setColor(PRIMARY);
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawRoundRect(1, 1, Math.max(0, width - 2),
                            Math.max(0, height - 2), 10, 10);
                }
                g.setFont(getFont());
                g.setColor(!isEnabled() ? new Color(0xC4BEB4)
                        : selected ? Color.WHITE : PRIMARY);
                java.awt.FontMetrics metrics = g.getFontMetrics();
                int x = (getWidth() - metrics.stringWidth(day)) / 2;
                int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                g.drawString(day, x, y);
                g.dispose();
            }
        }

        private void refreshWizardCalendar() {
            if (calendarMonthSelector.getItemCount() == 0) return;
            updatingCalendarSelectors = true;
            calendarMonthSelector.setSelectedIndex(calendarMonth.getMonthValue() - 1);
            calendarYearSelector.setSelectedItem(calendarMonth.getYear());
            updatingCalendarSelectors = false;
            calendarGrid.removeAll();
            LocalDate first = calendarMonth.atDay(1);
            int offset = first.getDayOfWeek().getValue() % 7;
            for (int index = 0; index < offset; index++) calendarGrid.add(new JLabel());
            LocalDate today = LocalDate.now();
            LocalDate selectedDate = null;
            try {
                selectedDate = LocalDate.parse(pickupDate.getText().trim());
            } catch (java.time.format.DateTimeParseException ignored) {
                // Keep the calendar usable while the date field is being edited.
            }
            for (int day = 1; day <= calendarMonth.lengthOfMonth(); day++) {
                LocalDate date = calendarMonth.atDay(day);
                boolean selected = date.equals(selectedDate);
                JButton dateButton = new WizardDateButton(
                        date, selected, !date.isBefore(today));
                dateButton.addActionListener(event -> {
                    pickupDate.setText(date.toString());
                    calendarMonth = java.time.YearMonth.from(date);
                    calendarPanel.setVisible(false);
                    refreshWizardCalendar();
                });
                calendarGrid.add(dateButton);
            }
            calendarGrid.revalidate();
            calendarGrid.repaint();
        }

        private JPanel wizardFooter(JPanel page) {
            JPanel outerMargin = new JPanel(new BorderLayout());
            outerMargin.setOpaque(false);
            outerMargin.setBorder(BorderFactory.createEmptyBorder(0, 24, 20, 24));
            JPanel footer = new JPanel(new BorderLayout(12, 0));
            footer.setBackground(CARD);
            footer.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                    BorderFactory.createEmptyBorder(14, 18, 14, 18)));
            outerMargin.add(footer, BorderLayout.CENTER);
            page.add(outerMargin, BorderLayout.SOUTH);
            return footer;
        }

        private RoundedButton wizardButton(String text, Color fill,
                                           Color foreground, int width) {
            RoundedButton button = new RoundedButton(
                    text, fill, foreground, 10, componentTheme);
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            button.setPreferredSize(new Dimension(width, 38));
            button.setMinimumSize(new Dimension(width, 38));
            return button;
        }

        private RoundedButton wizardButton(String text, Color fill, Color hoverFill,
                                           Color foreground, int width) {
            RoundedButton button = new RoundedButton(
                    text, fill, foreground, 10, componentTheme) {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(!isEnabled() ? componentTheme.input()
                            : getModel().isRollover() ? hoverFill : fill);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g.setFont(getFont());
                    g.setColor(isEnabled() ? foreground : componentTheme.secondaryText());
                    java.awt.FontMetrics metrics = g.getFontMetrics();
                    int x = (getWidth() - metrics.stringWidth(getText())) / 2;
                    int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                    g.drawString(getText(), x, y);
                    g.dispose();
                }
            };
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            button.setPreferredSize(new Dimension(width, 38));
            button.setMinimumSize(new Dimension(width, 38));
            return button;
        }

        private void styleScrollPane(JScrollPane scroll) {
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            JScrollBar vertical = scroll.getVerticalScrollBar();
            vertical.setUnitIncrement(16);
            vertical.setPreferredSize(new Dimension(7, 0));
            vertical.setBorder(BorderFactory.createEmptyBorder());
            vertical.setOpaque(false);
            vertical.setUI(new BasicScrollBarUI() {
                @Override
                protected void configureScrollBarColors() {
                    thumbColor = new Color(0xC7BFA9);
                    trackColor = new Color(0, 0, 0, 0);
                }

                @Override
                protected JButton createDecreaseButton(int orientation) {
                    return zeroSizeScrollButton();
                }

                @Override
                protected JButton createIncreaseButton(int orientation) {
                    return zeroSizeScrollButton();
                }

                @Override
                protected void paintThumb(Graphics graphics, JComponent component,
                                          Rectangle bounds) {
                    if (bounds.isEmpty() || !scrollbar.isEnabled()) return;
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(isThumbRollover() ? new Color(0xA89F8A)
                            : new Color(0xC7BFA9));
                    g.fillRoundRect(bounds.x + 1, bounds.y + 1,
                            Math.max(1, bounds.width - 2), Math.max(1, bounds.height - 2),
                            7, 7);
                    g.dispose();
                }
            });
        }

        private JButton zeroSizeScrollButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }

        private void setPage(int index) {
            String[] cards = {"CATALOG", "REVIEW", "DETAILS", "RECEIPT"};
            String[] titles = {"Choose Your Accessories", "Review Your Order",
                    "Customer & Pickup Details", submittedOrder == null
                            ? "Official Receipt Slip" : "Order #" + submittedOrder.orderId};
            String[] subtitles = {
                "Browse the Finished Goods catalog and add items to your order.",
                "Verify selected items and quantities before entering customer details.",
                "Enter customer information and preferred pickup schedule.",
                "Official Receipt Slip — TOW HITCH BY 5-21"
            };
            pageTitle.setText(titles[index]);
            pageSubtitle.setText(subtitles[index]);
            stepLabel.setText("STEP " + (index + 1) + " OF " + (index == 3 ? 4 : 3));
            ((java.awt.CardLayout) pages.getLayout()).show(pages, cards[index]);
        }

        private void refreshCatalog() {
            catalogGrid.removeAll();
            for (InventoryItem item : products) {
                catalogGrid.add(productCard(item));
            }
            if (products.isEmpty()) {
                JLabel empty = new JLabel("No active Finished Goods are available.");
                empty.setFont(new Font("SansSerif", Font.PLAIN, 13));
                empty.setForeground(MUTED);
                catalogGrid.add(empty);
            }
            catalogGrid.revalidate();
            catalogGrid.repaint();
        }

        private JPanel productCard(InventoryItem item) {
            String key = item.itemName.toLowerCase(Locale.ROOT);
            RoundedPanel card = new RoundedPanel(14);
            card.setBackground(CARD);
            card.setLayout(new BorderLayout(0, 7));
            card.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(BORDER, 14),
                    BorderFactory.createEmptyBorder(9, 10, 10, 10)));
            card.add(new OrderProductPhotoPanel(productImage(item.itemName),
                    item.itemName, 76), BorderLayout.NORTH);

            JPanel details = new JPanel();
            details.setOpaque(false);
            details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(item.itemName);
            name.setFont(new Font("SansSerif", Font.BOLD, 13));
            name.setForeground(PRIMARY);
            name.setToolTipText(item.itemName);
            name.setAlignmentX(Component.LEFT_ALIGNMENT);
            details.add(name);
            details.add(Box.createVerticalStrut(2));
            JLabel description = new JLabel("<html><div style='width:210px'>"
                    + escapeHtml(orderProductDescription(item.itemName))
                    + "</div></html>");
            description.setFont(new Font("SansSerif", Font.PLAIN, 10));
            description.setForeground(MUTED);
            description.setPreferredSize(new Dimension(215, 30));
            description.setMinimumSize(new Dimension(0, 30));
            description.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            description.setToolTipText(orderProductDescription(item.itemName));
            description.setAlignmentX(Component.LEFT_ALIGNMENT);
            details.add(description);
            JLabel price = new JLabel(formatPrice(item.unitPrice));
            price.setFont(new Font("SansSerif", Font.BOLD, 13));
            price.setForeground(PRIMARY);
            price.setAlignmentX(Component.LEFT_ALIGNMENT);
            details.add(price);
            details.add(Box.createVerticalStrut(5));

            Integer quantity = cart.get(key);
            if (quantity == null) {
                RoundedButton add = wizardButton(
                        "+ Add to Order", PRIMARY, Color.WHITE, 220);
                add.setPreferredSize(new Dimension(220, 36));
                add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
                add.setAlignmentX(Component.LEFT_ALIGNMENT);
                add.addActionListener(event -> changeQuantity(key, 1));
                details.add(add);
            } else {
                details.add(quantityControls(key, quantity, 220, 32));
            }
            card.add(details, BorderLayout.CENTER);
            card.setPreferredSize(new Dimension(236, 220));
            return card;
        }

        private JPanel quantityControls(String key, int quantity, int width, int height) {
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            controls.setOpaque(false);
            controls.setPreferredSize(new Dimension(width, height));
            controls.setMinimumSize(new Dimension(width, height));
            controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            controls.setAlignmentX(Component.LEFT_ALIGNMENT);
            controls.add(quantityButton("\u2212",
                    event -> changeQuantity(key, -1)));
            JLabel count = new JLabel(Integer.toString(quantity));
            count.setFont(new Font("SansSerif", Font.BOLD, 13));
            count.setForeground(PRIMARY);
            count.setHorizontalAlignment(SwingConstants.CENTER);
            count.setPreferredSize(new Dimension(38, height));
            controls.add(count);
            controls.add(quantityButton("+", event -> changeQuantity(key, 1)));
            return controls;
        }

        private RoundedButton quantityButton(String text,
                                             java.awt.event.ActionListener listener) {
            RoundedButton button = new RoundedButton(
                    "", PRIMARY, Color.WHITE, 8, componentTheme) {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics);
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    int centerX = getWidth() / 2;
                    int centerY = getHeight() / 2;
                    g.drawLine(centerX - 5, centerY, centerX + 5, centerY);
                    if ("+".equals(text)) {
                        g.drawLine(centerX, centerY - 5, centerX, centerY + 5);
                    }
                    g.dispose();
                }
            };
            button.setText("");
            button.setMargin(new Insets(0, 0, 0, 0));
            button.setPreferredSize(new Dimension(32, 30));
            button.setMinimumSize(new Dimension(32, 30));
            button.addActionListener(listener);
            return button;
        }

        private JPanel reviewItem(InventoryItem item, int quantity) {
            String key = item.itemName.toLowerCase(Locale.ROOT);
            RoundedPanel row = new RoundedPanel(12);
            row.setBackground(CARD);
            row.setLayout(new BorderLayout(12, 0));
            row.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(BORDER, 12),
                    BorderFactory.createEmptyBorder(8, 9, 8, 10)));
            row.add(new OrderProductPhotoPanel(productImage(item.itemName),
                    item.itemName, 62), BorderLayout.WEST);

            JPanel description = new JPanel();
            description.setOpaque(false);
            description.setLayout(new BoxLayout(description, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(item.itemName);
            name.setFont(new Font("SansSerif", Font.BOLD, 13));
            name.setForeground(PRIMARY);
            description.add(name);
            JLabel unitPrice = new JLabel(formatPrice(item.unitPrice) + " each");
            unitPrice.setFont(new Font("SansSerif", Font.PLAIN, 11));
            unitPrice.setForeground(MUTED);
            description.add(unitPrice);
            description.add(Box.createVerticalStrut(5));
            description.add(quantityControls(key, quantity, 150, 30));
            row.add(description, BorderLayout.CENTER);

            JPanel trailing = new JPanel();
            trailing.setOpaque(false);
            trailing.setLayout(new BoxLayout(trailing, BoxLayout.Y_AXIS));
            JLabel subtotal = new JLabel(formatPrice(
                    item.unitPrice.multiply(BigDecimal.valueOf(quantity))));
            subtotal.setFont(new Font("SansSerif", Font.BOLD, 13));
            subtotal.setForeground(PRIMARY);
            subtotal.setAlignmentX(Component.RIGHT_ALIGNMENT);
            JButton remove = new JButton("Remove");
            remove.setFont(new Font("SansSerif", Font.PLAIN, 11));
            remove.setForeground(new Color(0xA63A3A));
            remove.setContentAreaFilled(false);
            remove.setBorderPainted(false);
            remove.setFocusPainted(false);
            remove.setAlignmentX(Component.RIGHT_ALIGNMENT);
            remove.addActionListener(event -> {
                cart.remove(key);
                refreshCartViews();
            });
            trailing.add(subtotal);
            trailing.add(Box.createVerticalStrut(7));
            trailing.add(remove);
            row.add(trailing, BorderLayout.EAST);
            row.setPreferredSize(new Dimension(750, 88));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            return row;
        }

        private void refreshCartViews() {
            refreshCatalog();
            refreshReviewItems();
            BigDecimal total = cartTotal();
            int count = cartUnitCount();
            String itemText = count + (count == 1 ? " Item" : " Items");
            catalogSummary.setText("Order Total: " + formatPrice(total)
                    + " \u2022 " + itemText);
            reviewTotal.setText("Order Total: " + formatPrice(total));
            detailsSummary.setText(itemText);
            detailsTotal.setText("Total Amount: " + formatPrice(total));
            if (reviewButton != null) reviewButton.setEnabled(count > 0);
            if (proceedButton != null) proceedButton.setEnabled(count > 0);
        }

        private void refreshReviewItems() {
            reviewItems.removeAll();
            if (cart.isEmpty()) {
                JLabel empty = new JLabel("Your order is empty. Add items from the catalog.");
                empty.setFont(new Font("SansSerif", Font.PLAIN, 13));
                empty.setForeground(MUTED);
                reviewItems.add(empty);
            } else {
                for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                    InventoryItem item = productsByKey.get(entry.getKey());
                    if (item != null) {
                        reviewItems.add(reviewItem(item, entry.getValue()));
                        reviewItems.add(Box.createVerticalStrut(8));
                    }
                }
            }
            reviewItems.revalidate();
            reviewItems.repaint();
        }

        private void changeQuantity(String key, int delta) {
            int current = cart.getOrDefault(key, 0);
            if (delta < 0 && current <= 1) {
                cart.remove(key);
            } else if (delta > 0 && current < MAX_QUANTITY) {
                cart.put(key, current + 1);
            } else if (delta < 0) {
                cart.put(key, current - 1);
            }
            refreshCartViews();
        }

        private BigDecimal cartTotal() {
            BigDecimal total = BigDecimal.ZERO;
            for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                InventoryItem item = productsByKey.get(entry.getKey());
                if (item != null) {
                    total = total.add(item.unitPrice.multiply(
                            BigDecimal.valueOf(entry.getValue())));
                }
            }
            return total;
        }

        private int cartUnitCount() {
            long count = 0;
            for (int quantity : cart.values()) count += quantity;
            return (int) Math.min(Integer.MAX_VALUE, count);
        }

        private void showOrderConfirmation(CustomerOrder order) {
            JDialog confirmation = new JDialog(dialog, "Confirm Your Order",
                    java.awt.Dialog.ModalityType.APPLICATION_MODAL);
            confirmation.setUndecorated(true);
            confirmation.setBackground(new Color(0, 0, 0, 0));

            RoundedPanel card = new RoundedPanel(18);
            card.setBackground(Color.WHITE);
            card.setLayout(new BorderLayout(0, 12));
            card.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(new Color(0xDDD7CC), 18),
                    BorderFactory.createEmptyBorder(22, 24, 20, 24)));
            JLabel title = new JLabel("Confirm Your Order");
            title.setFont(new Font("SansSerif", Font.BOLD, 22));
            title.setForeground(PRIMARY);
            card.add(title, BorderLayout.NORTH);

            JPanel summary = new JPanel();
            summary.setOpaque(false);
            summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
            addWizardSummaryRow(summary, "Customer Name", order.customerName, PRIMARY);
            addWizardSummaryRow(summary, "Contact Number", order.contactNumber, PRIMARY);
            addWizardSummaryRow(summary, "Preferred Pickup Date", order.pickupDate, PRIMARY);
            addWizardSummaryRow(summary, "Payment Method", "Cash (Pay on Pickup)", PRIMARY);
            JLabel itemsTitle = new JLabel("Order Items");
            itemsTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
            itemsTitle.setForeground(PRIMARY);
            itemsTitle.setBorder(BorderFactory.createEmptyBorder(10, 0, 5, 0));
            summary.add(itemsTitle);
            JPanel items = new JPanel();
            items.setOpaque(false);
            items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
            for (OrderItem item : order.orderItems) {
                JPanel row = new JPanel(new BorderLayout(12, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
                JLabel name = new JLabel(item.quantity + " × " + item.productName);
                name.setFont(new Font("SansSerif", Font.PLAIN, 12));
                name.setForeground(PRIMARY);
                JLabel amount = new JLabel(formatPrice(item.getSubtotal()));
                amount.setFont(new Font("SansSerif", Font.BOLD, 12));
                amount.setForeground(PRIMARY);
                row.add(name, BorderLayout.CENTER);
                row.add(amount, BorderLayout.EAST);
                items.add(row);
            }
            JScrollPane itemScroll = new JScrollPane(items);
            styleScrollPane(itemScroll);
            itemScroll.setPreferredSize(new Dimension(470, 140));
            itemScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
            itemScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
            summary.add(itemScroll);
            JPanel total = new JPanel(new BorderLayout());
            total.setOpaque(false);
            total.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                    BorderFactory.createEmptyBorder(10, 0, 2, 0)));
            JLabel totalLabel = new JLabel("Total Amount");
            totalLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
            totalLabel.setForeground(EMERALD);
            JLabel totalAmount = new JLabel(formatPrice(order.getTotalAmount()));
            totalAmount.setFont(new Font("SansSerif", Font.BOLD, 16));
            totalAmount.setForeground(EMERALD);
            total.add(totalLabel, BorderLayout.WEST);
            total.add(totalAmount, BorderLayout.EAST);
            summary.add(total);
            card.add(summary, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);
            RoundedButton cancel = wizardButton("Cancel", CANVAS, PRIMARY, 120);
            cancel.addActionListener(event -> confirmation.dispose());
            RoundedButton confirm = wizardButton(
                    "Confirm Order", PRIMARY, Color.WHITE, 150);
            confirm.addActionListener(event -> {
                if (onSubmit.test(Collections.singletonList(order))) {
                    submittedOrder = order;
                    pages.add(buildReceiptPage(order), "RECEIPT");
                    setPage(3);
                    confirmation.dispose();
                }
            });
            actions.add(cancel);
            actions.add(confirm);
            card.add(actions, BorderLayout.SOUTH);

            JPanel root = new JPanel(new GridBagLayout());
            root.setOpaque(false);
            root.add(card);
            confirmation.setContentPane(root);
            confirmation.setSize(560, 560);
            confirmation.setLocationRelativeTo(dialog);
            confirmation.getRootPane().setDefaultButton(confirm);
            confirmation.setVisible(true);
        }

        private void addWizardSummaryRow(JPanel parent, String label, String value,
                                         Color valueColor) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
            JLabel caption = new JLabel(label);
            caption.setFont(new Font("SansSerif", Font.PLAIN, 12));
            caption.setForeground(MUTED);
            JLabel content = new JLabel(value);
            content.setFont(new Font("SansSerif", Font.BOLD, 12));
            content.setForeground(valueColor);
            row.add(caption, BorderLayout.WEST);
            row.add(content, BorderLayout.EAST);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            parent.add(row);
        }

        private JPanel buildReceiptPage(CustomerOrder order) {
            JPanel page = new JPanel(new BorderLayout(0, 10));
            page.setOpaque(false);
            RoundedPanel slip = new RoundedPanel(14);
            slip.setBackground(Color.WHITE);
            slip.setLayout(new BoxLayout(slip, BoxLayout.Y_AXIS));
            slip.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(BORDER, 14),
                    BorderFactory.createEmptyBorder(18, 36, 16, 36)));
            JLabel brand = new JLabel("TOW HITCH BY 5-21", SwingConstants.CENTER);
            brand.setFont(new Font("SansSerif", Font.BOLD, 15));
            brand.setForeground(PRIMARY);
            brand.setAlignmentX(Component.CENTER_ALIGNMENT);
            brand.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    brand.getPreferredSize().height));
            slip.add(brand);
            JLabel orderNumber = new JLabel("Order #" + order.orderId, SwingConstants.CENTER);
            orderNumber.setFont(new Font("SansSerif", Font.BOLD, 28));
            orderNumber.setForeground(PRIMARY);
            orderNumber.setAlignmentX(Component.CENTER_ALIGNMENT);
            orderNumber.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    orderNumber.getPreferredSize().height));
            slip.add(orderNumber);
            JLabel reference = new JLabel(
                    "Please take a photo of this order slip for pickup reference",
                    SwingConstants.CENTER);
            reference.setFont(new Font("SansSerif", Font.PLAIN, 11));
            reference.setForeground(MUTED);
            reference.setAlignmentX(Component.CENTER_ALIGNMENT);
            reference.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    reference.getPreferredSize().height));
            slip.add(reference);
            slip.add(Box.createVerticalStrut(12));
            JPanel details = new JPanel();
            details.setOpaque(false);
            details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
            addWizardSummaryRow(details, "Customer Name", order.customerName, PRIMARY);
            addWizardSummaryRow(details, "Contact Number", order.contactNumber, PRIMARY);
            addWizardSummaryRow(details, "Preferred Pickup Date", order.pickupDate, PRIMARY);
            addWizardSummaryRow(details, "Payment Method", "Cash (Pay on Pickup)", PRIMARY);
            details.setAlignmentX(Component.CENTER_ALIGNMENT);
            Dimension detailsSize = details.getPreferredSize();
            details.setPreferredSize(new Dimension(480, detailsSize.height));
            details.setMaximumSize(new Dimension(480, detailsSize.height));
            JPanel receiptDetailsBlock = new JPanel();
            receiptDetailsBlock.setOpaque(false);
            receiptDetailsBlock.setLayout(new BoxLayout(
                    receiptDetailsBlock, BoxLayout.Y_AXIS));
            receiptDetailsBlock.add(details);
            receiptDetailsBlock.add(Box.createVerticalStrut(10));
            JLabel itemHeading = new JLabel("Order Items");
            itemHeading.setFont(new Font("SansSerif", Font.BOLD, 13));
            itemHeading.setForeground(PRIMARY);
            itemHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
            itemHeading.setMaximumSize(new Dimension(480,
                    itemHeading.getPreferredSize().height));
            receiptDetailsBlock.add(itemHeading);

            JPanel items = new JPanel();
            items.setOpaque(false);
            items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
            for (OrderItem item : order.orderItems) {
                JPanel row = new JPanel(new BorderLayout(12, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
                JLabel name = new JLabel(item.quantity + " × " + item.productName);
                name.setFont(new Font("SansSerif", Font.PLAIN, 12));
                name.setForeground(PRIMARY);
                JLabel amount = new JLabel(formatPrice(item.getSubtotal()));
                amount.setFont(new Font("SansSerif", Font.BOLD, 12));
                amount.setForeground(PRIMARY);
                row.add(name, BorderLayout.CENTER);
                row.add(amount, BorderLayout.EAST);
                items.add(row);
            }
            items.setAlignmentX(Component.CENTER_ALIGNMENT);
            Dimension itemsSize = items.getPreferredSize();
            items.setPreferredSize(new Dimension(480, itemsSize.height));
            items.setMaximumSize(new Dimension(480, itemsSize.height));
            receiptDetailsBlock.add(items);
            JPanel total = new JPanel(new BorderLayout());
            total.setOpaque(false);
            total.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                    BorderFactory.createEmptyBorder(10, 0, 2, 0)));
            JLabel totalLabel = new JLabel("Total Amount");
            totalLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
            totalLabel.setForeground(EMERALD);
            JLabel totalAmount = new JLabel(formatPrice(order.getTotalAmount()));
            totalAmount.setFont(new Font("SansSerif", Font.BOLD, 17));
            totalAmount.setForeground(EMERALD);
            total.add(totalLabel, BorderLayout.WEST);
            total.add(totalAmount, BorderLayout.EAST);
            total.setAlignmentX(Component.CENTER_ALIGNMENT);
            Dimension totalSize = total.getPreferredSize();
            total.setPreferredSize(new Dimension(480, totalSize.height));
            total.setMaximumSize(new Dimension(480, totalSize.height));
            receiptDetailsBlock.add(total);
            receiptDetailsBlock.setAlignmentX(Component.CENTER_ALIGNMENT);
            Dimension detailsBlockSize = receiptDetailsBlock.getPreferredSize();
            receiptDetailsBlock.setPreferredSize(
                    new Dimension(480, detailsBlockSize.height));
            receiptDetailsBlock.setMaximumSize(new Dimension(480, Integer.MAX_VALUE));
            JPanel centeredReceiptBlock = new JPanel(new GridBagLayout());
            centeredReceiptBlock.setOpaque(false);
            centeredReceiptBlock.add(receiptDetailsBlock);
            centeredReceiptBlock.setAlignmentX(Component.CENTER_ALIGNMENT);
            centeredReceiptBlock.setMaximumSize(
                    new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            slip.add(centeredReceiptBlock);
            Dimension slipSize = slip.getPreferredSize();
            slip.setPreferredSize(new Dimension(Math.max(620, slipSize.width),
                    slipSize.height));
            JScrollPane scroll = new JScrollPane(slip);
            styleScrollPane(scroll);
            page.add(scroll, BorderLayout.CENTER);

            JPanel footer = wizardFooter(page);
            RoundedButton done = wizardButton("Done / Close", PRIMARY, Color.WHITE, 145);
            done.addActionListener(event -> dialog.dispose());
            footer.add(done, BorderLayout.EAST);
            return page;
        }

        private void placeOrder() {
            boolean valid = true;
            String name = customerName.getText().trim();
            String contact = contactNumber.getText().trim();
            String dateText = pickupDate.getText().trim();
            if (name.isEmpty()) {
                showValidation(nameError, "Please enter customer name.");
                valid = false;
            }
            if (contact.isEmpty()) {
                showValidation(contactError, "Please enter contact number.");
                valid = false;
            } else {
                String normalizedContact = contact.replaceAll("[\\s()-]", "");
                if (!normalizedContact.matches("09[0-9]{9}")
                        && !normalizedContact.matches("\\+639[0-9]{9}")) {
                    showValidation(contactError,
                            "Enter a valid Philippine mobile number.");
                    valid = false;
                }
            }
            try {
                LocalDate date = LocalDate.parse(dateText);
                if (date.isBefore(LocalDate.now())) {
                    showValidation(pickupError, "Pickup date cannot be in the past.");
                    valid = false;
                } else {
                    clearValidation(pickupError);
                }
            } catch (java.time.format.DateTimeParseException e) {
                showValidation(pickupError, "Enter pickup date as YYYY-MM-DD.");
                valid = false;
            }
            if (cart.isEmpty()) {
                javax.swing.JOptionPane.showMessageDialog(dialog,
                        "Add at least one product to the order.",
                        "Order Items Required", javax.swing.JOptionPane.WARNING_MESSAGE);
                valid = false;
            }
            if (!valid) return;

            List<OrderItem> submittedItems = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                InventoryItem item = productsByKey.get(entry.getKey());
                if (item != null) {
                    submittedItems.add(new OrderItem(item.itemName, entry.getValue(),
                            item.unitPrice));
                }
            }
            String orderId;
            try {
                orderId = nextCustomerOrderId();
            } catch (IOException e) {
                javax.swing.JOptionPane.showMessageDialog(dialog,
                        "Could not create the order: " + e.getMessage(),
                        "Order Creation Failed", javax.swing.JOptionPane.ERROR_MESSAGE);
                return;
            }
            CustomerOrder order = new CustomerOrder(orderId,
                    LocalDateTime.now().toString(), name, submittedItems,
                    contact, dateText, "Walk-In", "PENDING", vehicleNotes.getText().trim());
            showOrderConfirmation(order);
        }

        private BufferedImage productImage(String productName) {
            String key = productName.toLowerCase(Locale.ROOT);
            if (productImages.containsKey(key)) return productImages.get(key);
            String baseName = orderProductImageBaseName(productName);
            if (baseName == null) {
                productImages.put(key, null);
                return null;
            }
            String[] extensions = {".png", ".jpg", ".jpeg", ".webp", ".jfif"};
            Path workingDirectory = Paths.get("").toAbsolutePath();
            Path[] roots = {
                workingDirectory,
                workingDirectory.resolve("resources"),
                workingDirectory.resolve("images"),
                workingDirectory.resolve("assets"),
                workingDirectory.resolve("src").resolve("main").resolve("resources")
            };
            for (Path root : roots) {
                for (String extension : extensions) {
                    Path candidate = root.resolve(baseName + extension);
                    if (!Files.isRegularFile(candidate)) continue;
                    try {
                        BufferedImage image = ImageIO.read(candidate.toFile());
                        if (image != null) {
                            BufferedImage trimmed = trimProductImage(image);
                            productImages.put(key, trimmed);
                            return trimmed;
                        }
                    } catch (IOException e) {
                        System.err.println("Unable to read product image " + candidate + ": "
                                + e.getMessage());
                    }
                }
            }
            productImages.put(key, null);
            return null;
        }

        private BufferedImage trimProductImage(BufferedImage source) {
            BufferedImage prepared = new BufferedImage(source.getWidth(), source.getHeight(),
                    BufferedImage.TYPE_INT_ARGB);
            int minX = prepared.getWidth();
            int minY = prepared.getHeight();
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < prepared.getHeight(); y++) {
                for (int x = 0; x < prepared.getWidth(); x++) {
                    int pixel = source.getRGB(x, y);
                    int alpha = (pixel >>> 24) & 0xFF;
                    int red = (pixel >>> 16) & 0xFF;
                    int green = (pixel >>> 8) & 0xFF;
                    int blue = pixel & 0xFF;
                    if (red > 235 && green > 235 && blue > 235) alpha = 0;
                    prepared.setRGB(x, y, (alpha << 24) | (pixel & 0x00FFFFFF));
                    if (alpha > 8) {
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            if (maxX < minX || maxY < minY) return prepared;
            minX = Math.max(0, minX - 6);
            minY = Math.max(0, minY - 6);
            maxX = Math.min(prepared.getWidth() - 1, maxX + 6);
            maxY = Math.min(prepared.getHeight() - 1, maxY + 6);
            int width = maxX - minX + 1;
            int height = maxY - minY + 1;
            if (width == prepared.getWidth() && height == prepared.getHeight()) {
                return prepared;
            }
            BufferedImage trimmed = new BufferedImage(width, height,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = trimmed.createGraphics();
            graphics.drawImage(prepared, -minX, -minY, null);
            graphics.dispose();
            return trimmed;
        }

        private static String orderProductImageBaseName(String productName) {
            switch (productName.toLowerCase(Locale.ROOT)) {
                case "bike rack": return "bikerack_image";
                case "cargo basket": return "cargobasket_image";
                case "clamp": return "clamp_image";
                case "hitch accessories": return "hitchaccessories_image";
                case "hitch ball assembly": return "hitchballassembly_image";
                case "motor rack carrier": return "motorrackcarrier_image";
                case "trailer": return "trailer_image";
                default: return null;
            }
        }

        private static String orderProductDescription(String productName) {
            switch (productName) {
                case "Hitch Accessories":
                    return "Includes Hitch Pin & Clip, Hitch Lock, Ball Mount, Hitch Adapter, and Hitch Cover.";
                case "Cargo Basket":
                    return "Powder-coated steel rear cargo carrier for extra luggage and travel gear.";
                case "Bike Rack":
                    return "Sturdy hitch-mounted carrier built to safely transport multiple bicycles on trips.";
                case "Trailer":
                    return "Custom-fabricated steel utility trailer engineered for heavy hauling and long-distance towing.";
                case "Motor Rack Carrier":
                    return "Reinforced steel motorcycle carrier with loading ramp for SUVs and pickup trucks.";
                case "Clamp":
                    return "Anti-rattle steel hitch clamp that eliminates wobble and noise while towing.";
                case "Hitch Ball Assembly":
                    return "Complete heavy-duty ball mount and tow ball set for trailer coupling.";
                default:
                    return "Custom-fabricated automotive towing and cargo accessory by Tow Hitch by 5-21.";
            }
        }

        private static String escapeHtml(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;")
                    .replace(">", "&gt;").replace("\"", "&quot;");
        }
    }

    private static final class OrderProductPhotoPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final BufferedImage image;
        private final String fallbackLabel;

        private OrderProductPhotoPanel(BufferedImage image, String fallbackLabel, int height) {
            this.image = image;
            this.fallbackLabel = fallbackLabel;
            setOpaque(false);
            setPreferredSize(new Dimension(200, height));
            setMinimumSize(new Dimension(120, height));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setColor(new Color(0xEFECE4));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g.setColor(new Color(0xE2DDD3));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            if (image != null) {
                Graphics2D imageGraphics = (Graphics2D) g.create();
                imageGraphics.clip(new RoundRectangle2D.Double(
                        1, 1, getWidth() - 2, getHeight() - 2, 14, 14));
                double scale = Math.min((double) (getWidth() - 8) / image.getWidth(),
                        (double) (getHeight() - 8) / image.getHeight());
                int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
                int imageHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
                imageGraphics.drawImage(image, (getWidth() - width) / 2,
                        (getHeight() - imageHeight) / 2, width, imageHeight, null);
                imageGraphics.dispose();
            } else {
                g.setColor(new Color(0xB8B1A5));
                g.setFont(new Font("SansSerif", Font.PLAIN, 10));
                FontMetrics metrics = g.getFontMetrics();
                g.drawString(fallbackLabel,
                        Math.max(4, (getWidth() - metrics.stringWidth(fallbackLabel)) / 2),
                        getHeight() / 2 + metrics.getAscent() / 2);
            }
            g.dispose();
        }
    }

    private static String nextCustomerOrderId() throws IOException {
        int maximum = 0;
        for (CustomerOrder order : loadCustomerOrders()) {
            if (!order.orderId.startsWith("CO-")) continue;
            try {
                maximum = Math.max(maximum,
                        Integer.parseInt(order.orderId.substring(3)));
            } catch (NumberFormatException ignored) {
                // Ignore non-sequential order identifiers.
            }
        }
        if (maximum == Integer.MAX_VALUE) {
            throw new IOException("No customer order identifiers remain.");
        }
        return String.format(Locale.ROOT, "CO-%03d", maximum + 1);
    }

    private static JLabel createWizardValidationLabel() {
        JLabel validation = new JLabel();
        validation.setFont(new Font("SansSerif", Font.PLAIN, 11));
        validation.setForeground(new Color(0xB84A4A));
        validation.setPreferredSize(new Dimension(240, 15));
        validation.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));
        validation.setVisible(false);
        return validation;
    }

    private static void showValidation(JLabel label, String message) {
        label.setText(message);
        label.setVisible(true);
        if (label.getParent() != null) {
            label.getParent().revalidate();
            label.getParent().repaint();
        }
    }

    private static void clearValidation(JLabel label) {
        if (!label.isVisible()) return;
        label.setText("");
        label.setVisible(false);
        if (label.getParent() != null) {
            label.getParent().revalidate();
            label.getParent().repaint();
        }
    }

    private static void clearValidationOnChange(JTextField field, JLabel validation) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                clearValidation(validation);
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                clearValidation(validation);
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                clearValidation(validation);
            }
        });
    }

    private static void addOrderSummaryRow(JPanel parent, String label, String value,
                                          ThemeController theme) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JLabel key = new JLabel(label);
        key.setFont(FONT_BODY);
        key.setForeground(theme.secondaryText());
        JLabel content = new JLabel(value == null || value.trim().isEmpty()
                ? "Not scheduled" : value);
        content.setFont(new Font("SansSerif", Font.BOLD, 12));
        content.setForeground(theme.text());
        row.add(key, BorderLayout.WEST);
        row.add(content, BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(row);
    }

    private static void addOrderSlipSummaryRow(JPanel parent, String label, String value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JLabel key = new JLabel(label);
        key.setFont(FONT_BODY);
        key.setForeground(new Color(0x7F7A75));
        JLabel content = new JLabel(value == null || value.trim().isEmpty()
                ? "Not scheduled" : value);
        content.setFont(new Font("SansSerif", Font.BOLD, 12));
        content.setForeground(new Color(0x1C1B19));
        row.add(key, BorderLayout.WEST);
        row.add(content, BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(row);
    }

    public static boolean showModernInputDialog(Component parent, String title,
                                                 String message, JComponent input,
                                                 String confirmLabel) {
        return showModernDialog(parent, title, message, input, confirmLabel, false);
    }

    public static boolean showModernInputDialog(Component parent, String title,
                                                 String message, JComponent input,
                                                 String confirmLabel, Dimension size) {
        return showModernDialog(parent, title, message, input, confirmLabel, false, size);
    }

    private static boolean showModernDialog(Component parent, String title, String message,
                                            JComponent input, String confirmLabel,
                                            boolean isDestructive) {
        return showModernDialog(parent, title, message, input, confirmLabel,
                isDestructive, null);
    }

    private static boolean showModernDialog(Component parent, String title, String message,
                                            JComponent input, String confirmLabel,
                                            boolean isDestructive, Dimension requestedSize) {
        boolean compact = requestedSize != null;
        boolean dark = UIManager.getBoolean("TowHitch.darkMode");
        ThemeController theme = new ThemeController();
        theme.setDark(dark);
        java.awt.Window owner = parent instanceof java.awt.Window
                ? (java.awt.Window) parent : SwingUtilities.getWindowAncestor(parent);
        javax.swing.JDialog dialog = new javax.swing.JDialog(owner, title,
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        try {
            dialog.setBackground(new Color(0, 0, 0, 0));
        } catch (UnsupportedOperationException | java.awt.IllegalComponentStateException e) {
            dialog.setBackground(theme.panel());
        }

        RoundedPanel surface = new RoundedPanel(18);
        surface.setBackground(theme.panel());
        surface.setLayout(new BoxLayout(surface, BoxLayout.Y_AXIS));
        surface.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 18, false),
                BorderFactory.createEmptyBorder(compact ? 14 : 20,
                        compact ? 18 : 22, compact ? 14 : 18, compact ? 18 : 22)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        heading.setForeground(theme.text());
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(heading);
        surface.add(javax.swing.Box.createVerticalStrut(compact ? 5 : 10));
        JTextArea detail = new JTextArea(message);
        detail.setFont(FONT_BODY);
        detail.setForeground(theme.text());
        detail.setOpaque(false);
        detail.setEditable(false);
        detail.setFocusable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detail.setRows(compact ? 1 : Math.max(2, Math.min(5, message.split("\\R").length)));
        detail.setColumns(compact ? 30 : 40);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(detail);
        if (input != null) {
            surface.add(javax.swing.Box.createVerticalStrut(compact ? 8 : 12));
            if (compact) input.setPreferredSize(new Dimension(300, 38));
            input.setAlignmentX(Component.LEFT_ALIGNMENT);
            surface.add(input);
        }
        surface.add(javax.swing.Box.createVerticalStrut(compact ? 12 : 20));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        TowHitchCore.RoundedButton cancel = new RoundedButton(
                "Cancel", theme.input(), theme.text(), 12, theme);
        TowHitchCore.RoundedButton confirm = new RoundedButton(
                confirmLabel, isDestructive ? new Color(0xA63A3A)
                        : theme.primaryButton(), Color.WHITE, 12, theme);
        boolean[] confirmed = {false};
        cancel.addActionListener(event -> dialog.dispose());
        confirm.addActionListener(event -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        actions.add(cancel);
        actions.add(confirm);
        surface.add(actions);

        JPanel transparentRoot = new JPanel(new BorderLayout());
        transparentRoot.setOpaque(false);
        transparentRoot.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        transparentRoot.add(surface, BorderLayout.CENTER);
        dialog.setContentPane(transparentRoot);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        if (requestedSize != null) dialog.setSize(requestedSize);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return confirmed[0];
    }

    public static void paintThemeSwitch(Graphics2D graphics, int width, int height,
                                        float position, boolean darkMode) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(darkMode ? new Color(0x34312F) : new Color(0xE8E4DC));
        g.fillRoundRect(0, 1, width, height - 2, height - 2, height - 2);

        double leftCenterX = width / 4.0;
        double rightCenterX = width * 3.0 / 4.0;
        int knobDiameter = height - 10;
        double targetKnobCenterX = leftCenterX + (rightCenterX - leftCenterX) * position;
        int knobX = (int) Math.round(targetKnobCenterX - knobDiameter / 2.0);
        double knobCenterX = knobX + knobDiameter / 2.0;
        double knobCenterY = height / 2.0;
        int knobY = (int) Math.round(knobCenterY - knobDiameter / 2.0);
        g.setColor(darkMode ? new Color(0x303856) : Color.WHITE);
        g.fillOval(knobX, knobY, knobDiameter, knobDiameter);

        boolean sunOnKnob = position < 0.5f;
        String sun = "\u2600";
        String moon = "\u263E";
        Font sunFont = new Font("SansSerif", Font.BOLD, 14);
        Font moonFont = new Font("SansSerif", Font.PLAIN, 14);
        double sunCenterX = sunOnKnob ? knobCenterX : leftCenterX;
        double moonCenterX = sunOnKnob ? rightCenterX : knobCenterX;
        drawCenteredGlyph(g, sun, sunFont, sunOnKnob
                ? (darkMode ? new Color(0x23211F) : new Color(0x23211F))
                : new Color(0x969DAD), sunCenterX, knobCenterY);
        drawCenteredGlyph(g, moon, moonFont, sunOnKnob
                ? new Color(0x8B949E) : new Color(0xF5E9B8), moonCenterX, knobCenterY);
        g.dispose();
    }

    private static void drawCenteredGlyph(Graphics2D graphics, String glyph, Font font,
                                          Color color, double centerX, double centerY) {
        graphics.setFont(font);
        graphics.setColor(color);
        java.awt.FontMetrics metrics = graphics.getFontMetrics(font);
        int x = (int) Math.round(centerX - metrics.stringWidth(glyph) / 2.0);
        int baseline = (int) Math.round(centerY
                + (metrics.getAscent() - metrics.getDescent()) / 2.0);
        graphics.drawString(glyph, x, baseline);
    }

    public static String formatSmartDate(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        return dateTime.getYear() == LocalDate.now().getYear()
                ? dateTime.format(SMART_DATE_CURRENT) : dateTime.format(SMART_DATE_PAST);
    }

    public static String formatSmartDateOnly(String date) {
        if (date == null || date.trim().isEmpty()) {
            return "";
        }
        try {
            LocalDate parsed = LocalDate.parse(date.trim());
            DateTimeFormatter formatter = parsed.getYear() == LocalDate.now().getYear()
                    ? DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
                    : DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
            return parsed.format(formatter);
        } catch (java.time.format.DateTimeParseException e) {
            return date.trim();
        }
    }

    public static String formatSmartDate(String timestamp) {
        if (timestamp == null || timestamp.trim().isEmpty()) {
            return "";
        }

        String value = timestamp.trim();
        try {
            return formatSmartDate(LocalDateTime.parse(value));
        } catch (java.time.format.DateTimeParseException ignored) {
            try {
                return formatSmartDate(LocalDateTime.parse(value,
                        DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm[:ss]", Locale.ROOT)));
            } catch (java.time.format.DateTimeParseException ignoredLegacy) {
                try {
                    return formatSmartDate(LocalDateTime.parse(value,
                            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm[:ss]", Locale.ROOT)));
                } catch (java.time.format.DateTimeParseException e) {
                    try {
                        return formatSmartDate(java.time.OffsetDateTime.parse(value)
                                .toLocalDateTime());
                    } catch (java.time.format.DateTimeParseException ignoredOffset) {
                        try {
                            return formatSmartDate(LocalDateTime.parse(value,
                                    DateTimeFormatter.ofPattern("MMM d, uuuu h:mm a",
                                            Locale.ENGLISH)));
                        } catch (java.time.format.DateTimeParseException parseFailure) {
                            return value;
                        }
                    }
                }
            }
        }
    }

    public static String formatPrice(BigDecimal price) {
        return "\u20B1" + String.format(Locale.US, "%,.2f",
                price == null ? BigDecimal.ZERO : price);
    }

    public static RoundedPanel createSectionPanel(ThemeController theme) {
        RoundedPanel section = new RoundedPanel(20);
        section.setLayout(new BorderLayout());
        section.setBackground(theme.isDark() ? new Color(0x1C1F26) : new Color(0xFAF8F4));
        section.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(theme.isDark()
                        ? new Color(0x2E323B) : new Color(0xE6E2D8), 20),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        return section;
    }

    public static String formatHistoryTime(String time) {
        if (time == null || time.trim().isEmpty()) {
            return "";
        }
        try {
            java.time.LocalTime parsed = java.time.LocalTime.parse(time.trim(),
                    DateTimeFormatter.ofPattern("H:mm[:ss]", Locale.ROOT));
            return parsed.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
        } catch (java.time.format.DateTimeParseException e) {
            try {
                java.time.LocalTime parsed = java.time.LocalTime.parse(time.trim(),
                        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
                return parsed.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
            } catch (java.time.format.DateTimeParseException ignored) {
                return time.trim();
            }
        }
    }

    public static final class RoundedBorder extends AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final Color color;
        private final int radius;

        public RoundedBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        public static final class RoundedShadowBorder extends AbstractBorder {
            private static final long serialVersionUID = 1L;
            private final Color outline;
            private final int radius;
            private final boolean drawOutline;

            public RoundedShadowBorder(Color outline, int radius) {
                this(outline, radius, true);
            }

            public RoundedShadowBorder(Color outline, int radius, boolean drawOutline) {
                this.outline = outline;
                this.radius = radius;
                this.drawOutline = drawOutline;
            }

            @Override
            public void paintBorder(Component component, Graphics graphics, int x, int y,
                                    int width, int height) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                for (int i = 6; i >= 1; i--) {
                    g.setColor(new Color(0, 0, 0, 5 + (6 - i) * 2));
                    g.drawRoundRect(x + i, y + i + 2, width - i * 2 - 1,
                            height - i * 2 - 3, radius, radius);
                }
                if (drawOutline) {
                    g.setColor(outline);
                    g.drawRoundRect(x + 6, y + 6, width - 13, height - 14, radius, radius);
                }
                g.dispose();
            }

            @Override
            public Insets getBorderInsets(Component component) {
                return new Insets(12, 12, 12, 12);
            }
        }

        public static final class QuantityStepper extends JPanel {
            private static final long serialVersionUID = 1L;
            private final JTextField valueField;
            private final int minimum;
            private final int maximum;

            public QuantityStepper(int initialValue, int minimum, int maximum,
                                   ThemeController theme) {
                if (minimum < 0 || maximum < minimum || initialValue < minimum
                        || initialValue > maximum) {
                    throw new IllegalArgumentException("Invalid quantity stepper bounds.");
                }
                this.minimum = minimum;
                this.maximum = maximum;
                setOpaque(false);
                setBackground(theme.input());
                setLayout(new BorderLayout(2, 0));
                setPreferredSize(new Dimension(120, 38));
                setMinimumSize(new Dimension(120, 38));
                setMaximumSize(new Dimension(120, 38));
                setBorder(new CompoundBorder(new RoundedBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 10),
                        BorderFactory.createEmptyBorder(1, 2, 1, 2)));

                JButton decrease = stepButton("\u2212", theme, -1);
                JButton increase = stepButton("+", theme, 1);
                valueField = new JTextField(Integer.toString(initialValue), 3);
                valueField.setHorizontalAlignment(SwingConstants.CENTER);
                valueField.putClientProperty("towHitchPreserveAlignment", Boolean.TRUE);
                valueField.setFont(new Font("SansSerif", Font.PLAIN, 13));
                valueField.setForeground(theme.text());
                valueField.setOpaque(false);
                valueField.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
                selectAllOnFocus(valueField);
                valueField.addFocusListener(new java.awt.event.FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent event) {
                        valueField.setHorizontalAlignment(SwingConstants.CENTER);
                    }

                    @Override
                    public void focusLost(FocusEvent event) {
                        valueField.setHorizontalAlignment(SwingConstants.CENTER);
                        valueField.setCaretPosition(0);
                    }
                });
                add(decrease, BorderLayout.WEST);
                add(valueField, BorderLayout.CENTER);
                add(increase, BorderLayout.EAST);
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getBackground());
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g.dispose();
                super.paintComponent(graphics);
            }

            private JButton stepButton(String label, ThemeController theme, int amount) {
                boolean[] repeated = {false};
                boolean[] mouseClick = {false};
                javax.swing.Timer repeatTimer = new javax.swing.Timer(55, event -> {
                    repeated[0] = true;
                    adjust(amount);
                });
                repeatTimer.setInitialDelay(350);
                JButton button = new JButton(label) {
                    private static final long serialVersionUID = 1L;

                    @Override
                    protected void processMouseEvent(java.awt.event.MouseEvent event) {
                        boolean releasedClick = false;
                        if (event.getID() == java.awt.event.MouseEvent.MOUSE_PRESSED) {
                            repeated[0] = false;
                            repeatTimer.restart();
                        } else if (event.getID() == java.awt.event.MouseEvent.MOUSE_RELEASED) {
                            releasedClick = getModel().isArmed() && getModel().isPressed();
                            repeatTimer.stop();
                            mouseClick[0] = true;
                        }
                        super.processMouseEvent(event);
                        if (event.getID() == java.awt.event.MouseEvent.MOUSE_RELEASED) {
                            mouseClick[0] = false;
                            if (releasedClick && !repeated[0]) {
                                adjust(amount);
                            }
                        }
                    }
                };
                button.addActionListener(event -> {
                    if (!mouseClick[0]) {
                        adjust(amount);
                    }
                });
                button.setFont(new Font("SansSerif", Font.BOLD, 14));
                button.setForeground(theme.text());
                button.setOpaque(false);
                button.setContentAreaFilled(false);
                button.setFocusPainted(false);
                button.setMargin(new Insets(0, 0, 0, 0));
                button.setPreferredSize(new Dimension(34, 38));
                button.setMinimumSize(new Dimension(34, 38));
                button.setMaximumSize(new Dimension(34, 38));
                button.setBorder(BorderFactory.createEmptyBorder());
                return button;
            }

            private void adjust(int amount) {
                try {
                    int current = getValue();
                    long next = (long) current + amount;
                    valueField.setText(Integer.toString((int) Math.max(minimum,
                            Math.min(maximum, next))));
                } catch (IllegalArgumentException e) {
                    valueField.setText(Integer.toString(minimum));
                }
            }

            public int getValue() {
                try {
                    int value = Integer.parseInt(valueField.getText().trim());
                    if (value < minimum || value > maximum) {
                        throw new IllegalArgumentException("Quantity is outside the allowed range.");
                    }
                    return value;
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Enter a valid whole-number quantity.", e);
                }
            }

            public void setPreferredWidth(int width) {
                Dimension size = new Dimension(width, 38);
                setPreferredSize(size);
                setMinimumSize(size);
                setMaximumSize(size);
            }

            public JTextField getTextField() {
                return valueField;
            }
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y,
                                int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 1, 1, 1);
        }
    }

    public static Icon createLogoutIcon(Color color) {
        return new Icon() {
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
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.setStroke(new java.awt.BasicStroke(1.6f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                Path2D door = new Path2D.Float();
                door.moveTo(6, 2.5);
                door.curveTo(4.5, 2.5, 3.5, 3.5, 3.5, 5);
                door.lineTo(3.5, 11);
                door.curveTo(3.5, 12.5, 4.5, 13.5, 6, 13.5);
                g.draw(door);
                g.draw(new java.awt.geom.Line2D.Float(1.5f, 8, 11.5f, 8));
                g.draw(new java.awt.geom.Line2D.Float(8.5f, 5, 11.5f, 8));
                g.draw(new java.awt.geom.Line2D.Float(8.5f, 11, 11.5f, 8));
                g.dispose();
            }
        };
    }

    public static void addAlignedTableCell(JPanel panel, Component component, int column,
                                           int[] columnWidths, double[] columnWeights,
                                           int alignment) {
        if (columnWidths.length != columnWeights.length || column < 0
                || column >= columnWidths.length) {
            throw new IllegalArgumentException("Invalid aligned table column configuration.");
        }
        JPanel cell = new JPanel(new java.awt.GridBagLayout());
        cell.setOpaque(false);
        Dimension componentSize = component.getPreferredSize();
        int width = columnWidths[column] > 0 ? columnWidths[column] : 1;
        int height = Math.max(28, componentSize.height);
        Dimension cellSize = new Dimension(width, height);
        cell.setPreferredSize(cellSize);
        cell.setMinimumSize(cellSize);
        if (columnWidths[column] > 0) {
            cell.setMaximumSize(new Dimension(width, Integer.MAX_VALUE));
        }

        if (component instanceof JLabel) {
            ((JLabel) component).setHorizontalAlignment(alignment);
        }
        java.awt.GridBagConstraints inner = new java.awt.GridBagConstraints();
        inner.gridx = 0;
        inner.gridy = 0;
        inner.weightx = 1.0;
        inner.fill = alignment == SwingConstants.LEFT || alignment == SwingConstants.RIGHT
                ? java.awt.GridBagConstraints.HORIZONTAL : java.awt.GridBagConstraints.NONE;
        inner.anchor = alignment == SwingConstants.LEFT ? java.awt.GridBagConstraints.WEST
                : alignment == SwingConstants.RIGHT ? java.awt.GridBagConstraints.EAST
                : java.awt.GridBagConstraints.CENTER;
        cell.add(component, inner);

        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = 0;
        constraints.weightx = columnWeights[column];
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        constraints.anchor = java.awt.GridBagConstraints.CENTER;
        constraints.insets = new Insets(0, 4, 0, 4);
        panel.add(cell, constraints);
    }

    public static void configureSmoothScroll(javax.swing.JScrollPane scrollPane) {
        scrollPane.setDoubleBuffered(true);
        scrollPane.getViewport().setDoubleBuffered(true);
        JScrollBar vertical = scrollPane.getVerticalScrollBar();
        vertical.setUnitIncrement(24);
        vertical.setBlockIncrement(96);
        vertical.setOpaque(false);
        vertical.setPreferredSize(new Dimension(6, 6));
        JScrollBar horizontal = scrollPane.getHorizontalScrollBar();
        horizontal.setUnitIncrement(24);
        horizontal.setBlockIncrement(96);
        horizontal.setOpaque(false);
        horizontal.setPreferredSize(new Dimension(6, 6));
    }

    public static void showToast(JFrame parent, String message, boolean isSuccess) {
        if (parent == null || !parent.isShowing()) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JWindow toast = new JWindow(parent);
            JPanel surface = new RoundedPanel(12);
            surface.setBackground(new Color(0xFDFBF7));
            surface.setLayout(new java.awt.BorderLayout(10, 0));
            surface.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(isSuccess
                            ? new Color(0x2E6F40) : new Color(0xA63A3A)),
                    BorderFactory.createEmptyBorder(12, 16, 12, 16)));
            JLabel label = new JLabel(message);
            label.setFont(new Font("SansSerif", Font.BOLD, 13));
            label.setForeground(isSuccess ? new Color(0x2E6F40) : new Color(0xA63A3A));
            surface.add(label, java.awt.BorderLayout.CENTER);
            toast.setContentPane(surface);
            toast.pack();
            java.awt.Point location = parent.getLocationOnScreen();
            toast.setLocation(location.x + parent.getWidth() - toast.getWidth() - 24,
                    location.y + parent.getHeight() - toast.getHeight() - 28);
            toast.setAlwaysOnTop(true);
            toast.setVisible(true);
            Timer timer = new Timer(3500, event -> toast.dispose());
            timer.setRepeats(false);
            timer.start();
        });
    }

    public static final class TrashEntry {
        public final String id;
        public final String category;
        public final String itemName;
        public final int quantity;
        public final int minAlert;
        public final String extraData;
        public final String deletedBy;
        public final String deletedByUsername;
        public final String deletedAtIso;

        public TrashEntry(String id, String category, String itemName, int quantity,
                          int minAlert, String extraData, String deletedBy, String deletedAtIso) {
            this(id, category, itemName, quantity, minAlert, extraData, deletedBy, "",
                    deletedAtIso);
        }

        public TrashEntry(String id, String category, String itemName, int quantity,
                          int minAlert, String extraData, String deletedBy,
                          String deletedByUsername, String deletedAtIso) {
            this.id = id;
            this.category = category;
            this.itemName = itemName;
            this.quantity = quantity;
            this.minAlert = minAlert;
            this.extraData = extraData == null ? "" : extraData;
            this.deletedBy = deletedBy;
            this.deletedByUsername = deletedByUsername == null ? "" : deletedByUsername;
            this.deletedAtIso = deletedAtIso;
        }
    }

    public static synchronized List<TrashEntry> loadTrash() throws IOException {
        ensureTrashFile();
        List<TrashEntry> entries = new ArrayList<>();
        List<String> lines = Files.readAllLines(TRASH_FILE.toAbsolutePath(), StandardCharsets.UTF_8);
        LocalDateTime now = LocalDateTime.now();
        boolean purged = false;
        for (int lineNumber = 0; lineNumber < lines.size(); lineNumber++) {
            String line = lines.get(lineNumber);
            if (line.trim().isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split("\\t", -1);
            if (fields.length != 8 && fields.length != 9) {
                System.err.println("Ignoring malformed trash data at line " + (lineNumber + 1) + ".");
                continue;
            }
            try {
                int deletedAtIndex = fields.length == 9 ? 8 : 7;
                LocalDateTime deletedAt = LocalDateTime.parse(fields[deletedAtIndex]);
                if (ChronoUnit.DAYS.between(deletedAt, now) >= 30) {
                    purged = true;
                    continue;
                }
                int quantity = Integer.parseInt(fields[3]);
                int minAlert = Integer.parseInt(fields[4]);
                if (quantity < 0 || minAlert < 0 || fields[0].isEmpty()
                        || fields[1].isEmpty() || fields[2].isEmpty()) {
                    throw new IllegalArgumentException("Invalid trash entry.");
                }
                entries.add(new TrashEntry(fields[0], fields[1], fields[2], quantity, minAlert,
                        fields[5], fields[6], fields.length == 9 ? fields[7] : "",
                        fields[deletedAtIndex]));
            } catch (RuntimeException e) {
                System.err.println("Ignoring invalid trash data at line " + (lineNumber + 1) + ".");
            }
        }
        if (purged) {
            saveTrash(entries);
        }
        return entries;
    }

    public static synchronized void saveTrash(List<TrashEntry> entries) throws IOException {
        Path target = TRASH_FILE.toAbsolutePath();
        Path parent = target.getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "trash_bin", ".tmp");
        boolean moved = false;
        try {
            try (java.io.BufferedWriter writer =
                         Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                for (TrashEntry entry : entries) {
                    writer.write(entry.id + "\t" + entry.category + "\t" + entry.itemName + "\t"
                            + entry.quantity + "\t" + entry.minAlert + "\t" + entry.extraData + "\t"
                            + entry.deletedBy + "\t" + entry.deletedByUsername + "\t"
                            + entry.deletedAtIso);
                    writer.newLine();
                }
            }
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
        } finally {
            if (!moved) {
                Files.deleteIfExists(temporary);
            }
        }
    }

    public static synchronized void addToTrash(String category, String itemName, int quantity,
                                                int minAlert, String extraData, String deletedBy)
            throws IOException {
        addToTrash(category, itemName, quantity, minAlert, extraData, deletedBy, "");
    }

    public static synchronized void addToTrash(String category, String itemName, int quantity,
                                                int minAlert, String extraData, String deletedBy,
                                                String deletedByUsername) throws IOException {
        List<TrashEntry> entries = loadTrash();
        String timestamp = LocalDateTime.now().toString();
        entries.add(new TrashEntry(UUID.randomUUID().toString(), category, itemName, quantity,
                minAlert, extraData, deletedBy, deletedByUsername, timestamp));
        saveTrash(entries);
    }

    public static boolean trashEntryBelongsToAccount(TrashEntry entry, String username,
                                                     String displayName) {
        if (entry == null) return false;
        String accountUsername = username == null ? "" : username.trim();
        String accountDisplayName = displayName == null ? "" : displayName.trim();
        String deletedByUsername = entry.deletedByUsername == null
                ? "" : entry.deletedByUsername.trim();
        if (!deletedByUsername.isEmpty()) {
            return !accountUsername.isEmpty()
                    && deletedByUsername.equalsIgnoreCase(accountUsername);
        }
        return sameHistoryAccount(entry.deletedBy, accountUsername, accountDisplayName);
    }

    public static synchronized void removeFromTrash(String id) throws IOException {
        List<TrashEntry> entries = loadTrash();
        entries.removeIf(entry -> entry.id.equals(id));
        saveTrash(entries);
    }

    public static synchronized void restoreTrashEntries(
            Set<String> ids, String actorUsername, String actorDisplayName) throws IOException {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Select at least one trash item to restore.");
        }
        List<TrashEntry> trash = loadTrash();
        List<TrashEntry> selected = new ArrayList<>();
        for (TrashEntry entry : trash) {
            if (ids.contains(entry.id)) selected.add(entry);
        }
        if (selected.size() != ids.size()) {
            throw new IllegalArgumentException("One or more selected trash items are no longer available.");
        }
        requireTrashAccountOwnership(selected, actorUsername, actorDisplayName);

        List<InventoryItem> inventory = loadInventory();
        Map<String, List<BOMItem>> bom = loadBOM();
        Set<String> restoreKeys = new HashSet<>();
        for (TrashEntry entry : selected) {
            String type = "F".equals(entry.category) ? "F"
                    : "U".equals(entry.category) ? "U" : "R";
            String key = type + "\u0000" + entry.itemName.toLowerCase(Locale.ROOT);
            if (!restoreKeys.add(key)) {
                throw new IllegalArgumentException(
                        "The selection contains duplicate items that cannot be restored together.");
            }
            for (InventoryItem current : inventory) {
                if (current.type.equals(type)
                        && current.itemName.equalsIgnoreCase(entry.itemName)) {
                    throw new IllegalArgumentException(
                            "An item named " + entry.itemName + " already exists in inventory.");
                }
            }
        }

        List<InventoryItem> updatedInventory = new ArrayList<>(inventory);
        Map<TrashEntry, String[]> restoreData = new LinkedHashMap<>();
        for (TrashEntry entry : selected) {
            String type = "F".equals(entry.category) ? "F"
                    : "U".equals(entry.category) ? "U" : "R";
            String[] lines = entry.extraData.isEmpty() ? new String[0]
                    : new String(Base64.getDecoder().decode(entry.extraData),
                            StandardCharsets.UTF_8).split("\\n");
            BigDecimal price = BigDecimal.ZERO;
            if ("F".equals(type) && lines.length > 0
                    && lines[0].startsWith("PRODUCT\t")) {
                price = new BigDecimal(lines[0].substring("PRODUCT\t".length()));
            }
            updatedInventory.add(new InventoryItem(type, entry.itemName,
                    entry.quantity, entry.minAlert, price));
            restoreData.put(entry, lines);
        }

        for (Map.Entry<TrashEntry, String[]> saved : restoreData.entrySet()) {
            TrashEntry entry = saved.getKey();
            String type = "F".equals(entry.category) ? "F"
                    : "U".equals(entry.category) ? "U" : "R";
            String[] lines = saved.getValue();
            if ("F".equals(type) && lines.length > 0
                    && lines[0].startsWith("PRODUCT\t")) {
                List<BOMItem> recipe = new ArrayList<>();
                for (int i = 1; i < lines.length; i++) {
                    String[] fields = lines[i].split("\\t", -1);
                    if (fields.length == 2) {
                        recipe.add(new BOMItem(fields[0], Integer.parseInt(fields[1])));
                    }
                }
                bom.put(entry.itemName, recipe);
            } else if (!"F".equals(type) && lines.length > 0
                    && "RAW".equals(lines[0])) {
                for (int i = 1; i < lines.length; i++) {
                    String[] fields = lines[i].split("\\t", -1);
                    if (fields.length == 2) {
                        bom.computeIfAbsent(fields[0], ignored -> new ArrayList<>())
                                .add(new BOMItem(entry.itemName, Integer.parseInt(fields[1])));
                    }
                }
            }
        }

        saveInventory(updatedInventory);
        saveBOM(bom);
        syncCustomerOrderReadiness();
        trash.removeIf(entry -> ids.contains(entry.id));
        saveTrash(trash);
        for (TrashEntry entry : selected) {
            appendHistoryForAccount("Restored from Trash: " + entry.itemName
                    + " by " + actorDisplayName, actorUsername, actorDisplayName);
        }
    }

    public static synchronized void permanentlyDeleteTrashEntries(
            Set<String> ids, String actorUsername, String actorDisplayName) throws IOException {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Select at least one trash item to delete.");
        }
        List<TrashEntry> entries = loadTrash();
        List<TrashEntry> selected = new ArrayList<>();
        for (TrashEntry entry : entries) {
            if (ids.contains(entry.id)) selected.add(entry);
        }
        if (selected.size() != ids.size()) {
            throw new IllegalArgumentException("One or more selected trash items are no longer available.");
        }
        requireTrashAccountOwnership(selected, actorUsername, actorDisplayName);
        entries.removeIf(entry -> ids.contains(entry.id));
        saveTrash(entries);
        for (TrashEntry entry : selected) {
            appendHistoryForAccount("Permanently deleted from Trash: " + entry.itemName
                    + " by " + actorDisplayName, actorUsername, actorDisplayName);
        }
    }

    private static void requireTrashAccountOwnership(List<TrashEntry> entries,
                                                     String actorUsername,
                                                     String actorDisplayName) {
        if ("admin".equalsIgnoreCase(actorUsername == null ? "" : actorUsername.trim())) {
            return;
        }
        for (TrashEntry entry : entries) {
            if (!trashEntryBelongsToAccount(entry, actorUsername, actorDisplayName)) {
                throw new IllegalArgumentException(
                        "One or more selected trash items do not belong to this account.");
            }
        }
    }

    private static synchronized void ensureTrashFile() throws IOException {
        Path file = TRASH_FILE.toAbsolutePath();
        if (!Files.exists(file)) {
            Files.createDirectories(file.getParent());
            Files.createFile(file);
        }
    }

    public static List<SystemNotification> loadSystemNotifications(String role,
                                                                    String customerName)
            throws IOException {
        return loadSystemNotifications(role, customerName, "");
    }

    public static List<SystemNotification> loadSystemNotifications(String role,
                                                                    String customerName,
                                                                    String username)
            throws IOException {
        List<SystemNotification> notifications = new ArrayList<>();
        if ("OWNER".equals(role)) {
            for (StaffAccount account : loadStaffAccounts()) {
                if ("PENDING".equals(account.status)) {
                    notifications.add(new SystemNotification(
                            "crew:" + account.id + ":PENDING",
                            "<html><b>" + notificationEntity(account.displayName)
                                    + "</b> requested a Staff account.</html>",
                            new Color(0x536A86), "crew", account.createdAtIso));
                }
            }
        }
        if (Files.isRegularFile(INVENTORY_ALERTS_FILE.toAbsolutePath())) {
            try (BufferedReader reader = Files.newBufferedReader(
                    INVENTORY_ALERTS_FILE.toAbsolutePath(), StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    String[] fields = line.split("\\t", -1);
                    if (fields.length != 4) {
                        System.err.println("Ignoring malformed inventory alert record.");
                        continue;
                    }
                    try {
                        long epochMillis = Long.parseLong(fields[1]);
                        String itemName = new String(Base64.getUrlDecoder().decode(fields[2]),
                                StandardCharsets.UTF_8);
                        int quantity = Integer.parseInt(fields[3]);
                        String escapedName = notificationEntity(itemName);
                        String text = quantity == 0
                                ? "<html><b>" + escapedName + "</b> is out of stock.</html>"
                                : "<html><b>" + escapedName + "</b> is running low on stock (<b>"
                                        + quantity + "</b> left).</html>";
                        notifications.add(new SystemNotification(fields[0], text,
                                quantity == 0 ? new Color(0xA63A3A) : new Color(0x9A6B36),
                                "inventory", Long.toString(epochMillis)));
                    } catch (IllegalArgumentException e) {
                        System.err.println("Ignoring invalid inventory alert record: "
                                + e.getMessage());
                    }
                }
            }
        }

        List<StockRequest> requests = loadStockRequests();
        if ("OWNER".equals(role)) {
            for (StockRequest request : requests) {
                if ("PENDING".equals(request.status)) {
                    notifications.add(new SystemNotification(
                            "request:" + request.requestId + ":" + request.status,
                            "<html><b>" + notificationEntity(request.requestedBy)
                                    + "</b> requested stock for <b>" + request.quantity + " "
                                    + notificationEntity(request.materialName)
                                    + "</b>.</html>",
                            new Color(0x536A86), "request", request.timestamp));
                }
            }
        } else if ("STAFF".equals(role)) {
            for (StockRequest request : requests) {
                if (("APPROVED".equals(request.status) || "REJECTED".equals(request.status))
                        && request.requestedBy.equalsIgnoreCase(customerName)) {
                    notifications.add(new SystemNotification(
                            "request:" + request.requestId + ":" + request.status,
                            "<html>Your restock request for <b>" + request.quantity + " "
                                    + notificationEntity(request.materialName)
                                    + "</b> has been "
                                    + request.status.toLowerCase(Locale.ROOT) + ".</html>",
                            new Color(0x536A86), "request", request.statusChangedAt));
                }
            }
        }

        for (CustomerOrder order : loadCustomerOrders()) {
            if ("OWNER".equals(role) || "STAFF".equals(role)) {
                if (isActiveCustomerOrderStatus(order.status)) {
                    notifications.add(new SystemNotification(
                            "order:" + order.orderId + ":NEW",
                            "<html><b>Order #" + notificationEntity(order.orderId)
                                    + "</b> \u2014 <b>"
                                    + notificationEntity(order.customerName)
                                    + "</b> placed a new order for <b>"
                                    + notificationEntity(order.productName) + "</b>.</html>",
                            new Color(0x536A86), "order", order.timestamp));
                }
                if ("READY".equalsIgnoreCase(order.status)) {
                    notifications.add(new SystemNotification(
                            "order:" + order.orderId + ":READY:"
                                    + order.statusChangedAt,
                            "<html>Order #" + notificationEntity(order.orderId) + " for "
                                    + notificationEntity(order.customerName)
                                    + " is now ready for release.</html>",
                            new Color(0x536A86), "order", order.statusChangedAt));
                } else if ("RELEASED".equals(order.status)
                        || "COMPLETED".equals(order.status)
                        || "CANCELLED".equals(order.status)) {
                    boolean released = !"CANCELLED".equals(order.status);
                    notifications.add(new SystemNotification(
                            "order:" + order.orderId
                                    + (released ? ":RELEASED" : ":CANCELLED"),
                            "<html><b>Order #" + notificationEntity(order.orderId) + "</b>"
                                    + " for <b>" + notificationEntity(order.customerName)
                                    + "</b> was "
                                    + (released
                                            ? "released." : "cancelled.")
                                    + "</html>",
                            new Color(0x536A86), "order", order.statusChangedAt));
                }
            } else if ("CUSTOMER".equals(role)
                    && order.customerName.equalsIgnoreCase(customerName)
                    && ("RELEASED".equals(order.status) || "COMPLETED".equals(order.status)
                            || "CANCELLED".equals(order.status))) {
                boolean released = !"CANCELLED".equals(order.status);
                notifications.add(new SystemNotification(
                        "order:" + order.orderId
                                + (released ? ":RELEASED" : ":CANCELLED"),
                        "<html>Your order for <b>" + order.quantity + "x "
                                + notificationEntity(order.productName) + "</b> was "
                                + (released ? "confirmed." : "cancelled.")
                                + "</html>",
                        new Color(0x536A86), "order", order.statusChangedAt));
            }
        }
        Map<String, Set<String>> readState = loadNotificationReadState();
        Map<String, Set<String>> deletionState = loadNotificationDeletionState();
        for (SystemNotification notification : notifications) {
            notification.readByUsernames.addAll(
                    readState.getOrDefault(notification.id, Collections.<String>emptySet()));
            notification.deletedByUsernames.addAll(
                    deletionState.getOrDefault(
                            notification.id, Collections.<String>emptySet()));
        }
        return notifications;
    }

    private static synchronized void appendInventoryStockAlerts(
            List<InventoryItem> previousInventory, List<InventoryItem> updatedInventory)
            throws IOException {
        Map<String, InventoryItem> previousByKey = new HashMap<>();
        for (InventoryItem item : previousInventory) {
            previousByKey.put(item.type + "\t" + item.itemName.toLowerCase(Locale.ROOT), item);
        }
        List<String> newAlerts = new ArrayList<>();
        long createdAt = System.currentTimeMillis();
        for (InventoryItem item : updatedInventory) {
            InventoryItem previous = previousByKey.get(
                    item.type + "\t" + item.itemName.toLowerCase(Locale.ROOT));
            if (previous == null || item.quantity >= previous.quantity) continue;
            boolean crossedLowThreshold = previous.quantity > item.minAlert
                    && item.quantity <= item.minAlert;
            boolean becameOutOfStock = previous.quantity > 0 && item.quantity == 0;
            if (!crossedLowThreshold && !becameOutOfStock) continue;
            String encodedName = Base64.getUrlEncoder().withoutPadding().encodeToString(
                    item.itemName.getBytes(StandardCharsets.UTF_8));
            newAlerts.add("inventory:" + UUID.randomUUID().toString() + "\t"
                    + createdAt + "\t" + encodedName + "\t" + item.quantity);
        }
        if (newAlerts.isEmpty()) return;

        Path file = INVENTORY_ALERTS_FILE.toAbsolutePath();
        Path parent = file.getParent();
        Files.createDirectories(parent);
        Path temporaryFile = Files.createTempFile(parent, "inventory_alerts", ".tmp");
        boolean moved = false;
        try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile,
                StandardCharsets.UTF_8)) {
            if (Files.isRegularFile(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            for (String alert : newAlerts) {
                writer.write(alert);
                writer.newLine();
            }
        }
        try {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            moved = true;
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporaryFile);
        }
    }

    public static synchronized void markSystemNotificationRead(
            String username, String notificationId) throws IOException {
        markSystemNotificationsRead(username,
                Collections.singletonList(new SystemNotification(notificationId, "",
                        Color.GRAY, "", "")));
    }

    public static synchronized void markSystemNotificationsRead(
            String username, List<SystemNotification> notifications) throws IOException {
        setSystemNotificationsRead(username, notifications, true);
    }

    public static synchronized void setSystemNotificationRead(
            String username, String notificationId, boolean read) throws IOException {
        setSystemNotificationsRead(username,
                Collections.singletonList(new SystemNotification(notificationId, "",
                        Color.GRAY, "", "")), read);
    }

    private static synchronized void setSystemNotificationsRead(
            String username, List<SystemNotification> notifications, boolean read)
            throws IOException {
        String normalizedUsername = normalizeNotificationUsername(username);
        if (normalizedUsername.isEmpty()) {
            throw new IllegalArgumentException("A username is required to persist notification state.");
        }
        Map<String, Set<String>> readState = loadNotificationReadState();
        for (SystemNotification notification : notifications) {
            if (read) {
                readState.computeIfAbsent(notification.id, ignored -> new HashSet<>())
                        .add(normalizedUsername);
            } else {
                Set<String> usernames = readState.get(notification.id);
                if (usernames != null) {
                    usernames.remove(normalizedUsername);
                    if (usernames.isEmpty()) readState.remove(notification.id);
                }
            }
        }
        saveNotificationReadState(readState);
    }

    public static synchronized void deleteSystemNotification(
            String username, String notificationId) throws IOException {
        String normalizedUsername = normalizeNotificationUsername(username);
        if (normalizedUsername.isEmpty()) {
            throw new IllegalArgumentException(
                    "A username is required to persist notification dismissal.");
        }
        Map<String, Set<String>> state = loadNotificationDeletionState();
        state.computeIfAbsent(notificationId, ignored -> new HashSet<>())
                .add(normalizedUsername);
        saveNotificationDeletionState(state);
    }

    private static String normalizeNotificationUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static synchronized Map<String, Set<String>> loadNotificationReadState()
            throws IOException {
        Map<String, Set<String>> state = new HashMap<>();
        Path file = NOTIFICATION_READS_FILE.toAbsolutePath();
        if (!Files.isRegularFile(file)) return state;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length != 2) {
                    System.err.println("Ignoring malformed notification read-state record.");
                    continue;
                }
                try {
                    String notificationId = new String(Base64.getUrlDecoder().decode(fields[0]),
                            StandardCharsets.UTF_8);
                    String username = normalizeNotificationUsername(new String(
                            Base64.getUrlDecoder().decode(fields[1]), StandardCharsets.UTF_8));
                    state.computeIfAbsent(notificationId, ignored -> new HashSet<>())
                            .add(username);
                } catch (IllegalArgumentException e) {
                    System.err.println("Ignoring invalid notification read-state record: "
                            + e.getMessage());
                }
            }
        }
        return state;
    }

    private static void saveNotificationReadState(Map<String, Set<String>> state)
            throws IOException {
        Path file = NOTIFICATION_READS_FILE.toAbsolutePath();
        Path parent = file.getParent();
        Files.createDirectories(parent);
        Path temporaryFile = Files.createTempFile(parent, "notification_reads", ".tmp");
        boolean moved = false;
        try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile,
                StandardCharsets.UTF_8)) {
            for (Map.Entry<String, Set<String>> entry : state.entrySet()) {
                String encodedId = Base64.getUrlEncoder().withoutPadding().encodeToString(
                        entry.getKey().getBytes(StandardCharsets.UTF_8));
                for (String username : entry.getValue()) {
                    String encodedUsername = Base64.getUrlEncoder().withoutPadding()
                            .encodeToString(username.getBytes(StandardCharsets.UTF_8));
                    writer.write(encodedId + "\t" + encodedUsername);
                    writer.newLine();
                }
            }
        }
        try {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            moved = true;
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporaryFile);
        }
    }

    private static synchronized Map<String, Set<String>> loadNotificationDeletionState()
            throws IOException {
        Map<String, Set<String>> state = new HashMap<>();
        Path file = NOTIFICATION_DELETIONS_FILE.toAbsolutePath();
        if (!Files.isRegularFile(file)) return state;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length != 2) {
                    System.err.println("Ignoring malformed notification dismissal record.");
                    continue;
                }
                try {
                    String notificationId = new String(Base64.getUrlDecoder().decode(fields[0]),
                            StandardCharsets.UTF_8);
                    String username = normalizeNotificationUsername(new String(
                            Base64.getUrlDecoder().decode(fields[1]), StandardCharsets.UTF_8));
                    state.computeIfAbsent(notificationId, ignored -> new HashSet<>())
                            .add(username);
                } catch (IllegalArgumentException e) {
                    System.err.println("Ignoring invalid notification dismissal record: "
                            + e.getMessage());
                }
            }
        }
        return state;
    }

    private static void saveNotificationDeletionState(Map<String, Set<String>> state)
            throws IOException {
        Path file = NOTIFICATION_DELETIONS_FILE.toAbsolutePath();
        Path parent = file.getParent();
        Files.createDirectories(parent);
        Path temporaryFile = Files.createTempFile(parent, "notification_deletions", ".tmp");
        boolean moved = false;
        try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile,
                StandardCharsets.UTF_8)) {
            for (Map.Entry<String, Set<String>> entry : state.entrySet()) {
                String encodedId = Base64.getUrlEncoder().withoutPadding().encodeToString(
                        entry.getKey().getBytes(StandardCharsets.UTF_8));
                for (String username : entry.getValue()) {
                    String encodedUsername = Base64.getUrlEncoder().withoutPadding()
                            .encodeToString(username.getBytes(StandardCharsets.UTF_8));
                    writer.write(encodedId + "\t" + encodedUsername);
                    writer.newLine();
                }
            }
        }
        try {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            moved = true;
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporaryFile);
        }
    }

    private static String notificationEntity(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static final class SystemNotification {
        public final String id;
        public final String text;
        public final Color indicatorColor;
        public final String category;
        public final String timestamp;
        public final long createdAtEpochMillis;
        public final Set<String> readByUsernames = new HashSet<>();
        public final Set<String> deletedByUsernames = new HashSet<>();

        private SystemNotification(String id, String text, Color indicatorColor,
                                   String category, String timestamp) {
            this.id = id;
            this.text = text;
            this.indicatorColor = indicatorColor;
            this.category = category;
            this.timestamp = timestamp == null ? "" : timestamp;
            this.createdAtEpochMillis = notificationEpochMillis(this.timestamp);
        }

        private static long notificationEpochMillis(String timestamp) {
            try {
                return Long.parseLong(timestamp);
            } catch (NumberFormatException ignored) {
                try {
                    LocalDateTime time;
                    try {
                        time = LocalDateTime.parse(timestamp);
                    } catch (java.time.format.DateTimeParseException e) {
                        time = LocalDateTime.parse(timestamp,
                                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
                    }
                    return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                } catch (java.time.format.DateTimeParseException e) {
                    return 0L;
                }
            }
        }
    }

    public static final class WarningIcon implements Icon {
        private final Color color;

        public WarningIcon(Color color) {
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
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Path2D triangle = new Path2D.Double();
            triangle.moveTo(10, 1.5);
            triangle.lineTo(19, 18);
            triangle.lineTo(1, 18);
            triangle.closePath();
            g.setColor(color);
            g.setStroke(new java.awt.BasicStroke(1.75f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.draw(triangle);
            g.drawLine(10, 7, 10, 12);
            g.fillOval(9, 14, 2, 2);
            g.dispose();
        }
    }

    private static synchronized void ensureDefaultCatalogData() throws IOException {
        initializeInventoryFile();
        List<InventoryItem> inventory = readInventoryFile();
        boolean inventoryChanged = false;
        for (String material : DEFAULT_RAW_MATERIALS) {
            if (!hasInventoryItem(inventory, material, false)) {
                inventory.add(0, new InventoryItem("U", material, 0, DEFAULT_MIN_ALERT));
                inventoryChanged = true;
            }
        }

        Map<String, List<BOMItem>> recipes = defaultRecipes();
        for (String product : recipes.keySet()) {
            BigDecimal defaultPrice = defaultProductPrice(product);
            int existingIndex = -1;
            for (int i = 0; i < inventory.size(); i++) {
                InventoryItem item = inventory.get(i);
                if ("F".equals(item.type) && item.itemName.equalsIgnoreCase(product)) {
                    existingIndex = i;
                    break;
                }
            }
            if (existingIndex < 0) {
                inventory.add(0, new InventoryItem("F", product, 0, 3, defaultPrice));
                inventoryChanged = true;
            } else {
                InventoryItem existing = inventory.get(existingIndex);
                if (existing.unitPrice.signum() == 0) {
                    inventory.set(existingIndex, new InventoryItem("F", existing.itemName,
                            existing.quantity, existing.minAlert, defaultPrice));
                    inventoryChanged = true;
                }
            }
        }
        if (inventoryChanged) {
            saveInventory(inventory);
        }

        Map<String, List<BOMItem>> bom = loadBOM();
        boolean bomChanged = false;
        for (Map.Entry<String, List<BOMItem>> recipe : recipes.entrySet()) {
            if (!bom.containsKey(recipe.getKey()) || bom.get(recipe.getKey()).isEmpty()) {
                bom.put(recipe.getKey(), recipe.getValue());
                bomChanged = true;
            }
        }
        if (bomChanged || !Files.isRegularFile(Paths.get("bom_data.txt").toAbsolutePath())) {
            saveBOM(bom);
        }
        defaultCatalogSeeded = true;
    }

    private static BigDecimal defaultProductPrice(String product) {
        switch (product) {
            case "Hitch Accessories": return new BigDecimal("2000.00");
            case "Cargo Basket": return new BigDecimal("15000.00");
            case "Bike Rack": return new BigDecimal("10000.00");
            case "Trailer": return new BigDecimal("25000.00");
            case "Motor Rack Carrier": return new BigDecimal("15000.00");
            case "Clamp": return new BigDecimal("1000.00");
            case "Hitch Ball Assembly": return new BigDecimal("4000.00");
            default: return BigDecimal.ZERO;
        }
    }

    private static boolean hasInventoryItem(List<InventoryItem> inventory, String name,
                                            boolean finished) {
        for (InventoryItem item : inventory) {
            if (("F".equals(item.type)) == finished
                    && item.itemName.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, List<BOMItem>> defaultRecipes() {
        Map<String, List<BOMItem>> recipes = new LinkedHashMap<>();
        recipes.put("Hitch Accessories", recipe(
                "Mild steel plates:1", "Square steel tubing:1", "Steel flat bars:1",
                "Steel rods:1", "Bolts:2", "Nuts:2", "Washers:2", "Welding rods:1",
                "Metal primer:1", "Paint:1"));
        recipes.put("Cargo Basket", recipe(
                "Square steel tubing:4", "Steel flat bars:2", "Expanded metal mesh:1",
                "Bolts:4", "Nuts:4", "Washers:4", "Welding rods:1", "Metal primer:1",
                "Paint:1"));
        recipes.put("Bike Rack", recipe(
                "Square steel tubing:3", "Round steel tubing:1", "Steel flat bars:1",
                "Steel rods:1", "Rubber straps:2", "Bolts:4", "Nuts:4", "Washers:4",
                "Welding rods:1", "Metal primer:1", "Paint:1"));
        recipes.put("Trailer", recipe(
                "Square steel tubing:12", "Steel plates:2", "Steel flat bars:3",
                "Trailer axle:1", "Wheels and tires:2", "Trailer hitch coupler:1",
                "Safety chains:2", "Bolts:8", "Nuts:8", "Washers:8", "Welding rods:2",
                "Electrical wires:1", "Trailer signal lights:2", "Metal primer:1", "Paint:1"));
        recipes.put("Motor Rack Carrier", recipe(
                "Square steel tubing:5", "Steel plates:2", "Steel flat bars:2",
                "Steel rods:1", "Expanded metal mesh:1", "Wheel chock:1", "Tie-down rings:4",
                "Bolts:6", "Nuts:6", "Washers:6", "Welding rods:1", "Metal primer:1",
                "Paint:1"));
        recipes.put("Clamp", recipe(
                "Steel plates:2", "Steel bars:1", "Bolts:1", "Nuts:1", "Washers:2",
                "Welding rods:1", "Metal primer:1", "Paint:1"));
        recipes.put("Hitch Ball Assembly", recipe(
                "Steel hitch ball:1", "Steel mounting plate:1", "Bolts:2", "Nuts:2",
                "Washers:2"));
        return recipes;
    }

    private static List<BOMItem> recipe(String... items) {
        List<BOMItem> recipe = new ArrayList<>();
        for (String item : items) {
            int separator = item.lastIndexOf(':');
            recipe.add(new BOMItem(item.substring(0, separator),
                    Integer.parseInt(item.substring(separator + 1))));
        }
        return recipe;
    }

    public static final class ThemeController implements Serializable {
        private static final long serialVersionUID = 1L;
        private boolean darkMode;

        public void toggle() {
            setDark(!darkMode);
        }

        public void setDark(boolean dark) {
            darkMode = dark;
            applyToolTipTheme(darkMode);
        }

        public boolean isDark() {
            return darkMode;
        }

        public Color canvasStart() {
            return darkMode ? new Color(0x34312F) : new Color(0xF0E5D8);
        }

        public Color canvasEnd() {
            return darkMode ? new Color(0x34312F) : new Color(0xF8F1E9);
        }

        public Color workspaceCanvas() {
            return darkMode ? new Color(0x1F1C1A) : new Color(0xF2E3CE);
        }

        public Color sidebar() {
            return darkMode ? new Color(0x2D2A26) : new Color(0xF4EFE6);
        }

        public Color dashboardPanel() {
            return darkMode ? new Color(0x34312F) : Color.WHITE;
        }

        public Color panel() {
            return darkMode ? new Color(0x4A4643) : new Color(0xFDFBF7);
        }

        public Color row() {
            return darkMode ? new Color(0x292725) : new Color(0xF8F4EE);
        }

        public Color input() {
            return darkMode ? new Color(0xB6B1AA) : new Color(0xF6F0E5);
        }

        public Color text() {
            return darkMode ? new Color(0xF7F4EF) : new Color(0x23211F);
        }

        public Color secondaryText() {
            return darkMode ? new Color(0xB6B1AA) : new Color(0x7F7A75);
        }

        public Color primaryButton() {
            return darkMode ? new Color(0x242221) : new Color(0x23211F);
        }

        public Color accent() {
            return darkMode ? new Color(0xA9B7D0) : new Color(0x46566B);
        }

        public Color danger() {
            return darkMode ? new Color(0xE2A09A) : new Color(0xA63A3A);
        }

        public Color success() {
            return darkMode ? new Color(0xA6C3A8) : new Color(0x2E6F40);
        }
    }

    @SuppressWarnings("this-escape")
    public static class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int radius;

        public RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    @SuppressWarnings("this-escape")
    public static final class StatusPillBadge extends RoundedPanel {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;
        private final String status;

        public StatusPillBadge(String status, ThemeController theme) {
            super(24);
            this.status = status;
            this.theme = theme;
            setLayout(new java.awt.GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            JLabel label = new JLabel(status, SwingConstants.CENTER);
            label.setFont(new Font("SansSerif", Font.BOLD, 11));
            label.setForeground(textColor());
            add(label, new java.awt.GridBagConstraints());
            setPreferredSize(new Dimension(label.getPreferredSize().width + 24, 24));
            setMinimumSize(getPreferredSize());
            setMaximumSize(new Dimension(getPreferredSize().width, 24));
        }

        private Color textColor() {
            if ("APPROVED".equals(status) || "COMPLETED".equals(status)
                    || "READY".equals(status)
                    || "RELEASED".equals(status)
                    || "IN STOCK".equals(status)) {
                return theme.isDark() ? new Color(0xB6D1BB) : new Color(0x275937);
            }
            if ("LOW STOCK".equals(status) || "OUT OF STOCK".equals(status)
                    || "REJECTED".equals(status) || "REMOVED".equals(status)
                    || "CANCELLED".equals(status)) {
                return theme.isDark() ? new Color(0xE0A3A0) : new Color(0x8F3232);
            }
            return theme.isDark() ? new Color(0xD5BD94) : new Color(0x7C5324);
        }

        private Color backgroundColor() {
            if ("APPROVED".equals(status) || "COMPLETED".equals(status)
                    || "READY".equals(status)
                    || "RELEASED".equals(status)
                    || "IN STOCK".equals(status)) {
                return theme.isDark()
                        ? new Color(0x3D5441) : new Color(0xE6EFE9);
            }
            if ("LOW STOCK".equals(status) || "OUT OF STOCK".equals(status)
                    || "REJECTED".equals(status) || "REMOVED".equals(status)
                    || "CANCELLED".equals(status)) {
                return theme.isDark()
                        ? new Color(0x573B3B) : new Color(0xF5E6E6);
            }
            return theme.isDark()
                    ? new Color(0x51483B) : new Color(0xF4ECE1);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(backgroundColor());
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
            g.setColor(textColor());
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
            g.dispose();
        }
    }

    public static final class NotificationUnreadDotIcon implements Icon {
        private static final Color BLUE = new Color(24, 119, 242);

        @Override
        public int getIconWidth() {
            return 9;
        }

        @Override
        public int getIconHeight() {
            return 9;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setColor(BLUE);
            copy.fillOval(x, y, getIconWidth(), getIconHeight());
            copy.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static class RoundedButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final Color fill;
        private final Color foreground;
        private final int cornerRadius;
        private final ThemeController theme;

        public RoundedButton(String text, Color fill, Color foreground) {
            this(text, fill, foreground, 12);
        }

        public RoundedButton(String text, Color fill, Color foreground, int cornerRadius) {
            this(text, fill, foreground, cornerRadius, new ThemeController());
        }

        public RoundedButton(String text, Color fill, Color foreground, int cornerRadius,
                             ThemeController theme) {
            super(text);
            this.fill = fill;
            this.foreground = foreground;
            this.cornerRadius = cornerRadius;
            this.theme = theme;
            setForeground(foreground);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color actualFill = isEnabled() ? fill : theme.input();
            if (getModel().isRollover() && isEnabled()) {
                if (fill.equals(new Color(0x2E6F40))) {
                    actualFill = new Color(0x245832);
                } else if (fill.equals(new Color(0xA63A3A))) {
                    actualFill = new Color(0x8C2E2E);
                }
            }
            g.setColor(actualFill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
            if (getModel().isRollover() && isEnabled()
                    && !fill.equals(new Color(0x2E6F40))
                    && !fill.equals(new Color(0xA63A3A))) {
                g.setColor(new Color(255, 255, 255, 25));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
            }
            g.dispose();
            setForeground(isEnabled() ? foreground : theme.secondaryText());
            super.paintComponent(graphics);
        }
    }

    public static final class ChevronNavigationButton extends RoundedButton {
        private static final long serialVersionUID = 1L;
        private final boolean expanded;

        public ChevronNavigationButton(String text, Color fill, Color foreground,
                                       ThemeController theme, boolean expanded) {
            super(text, fill, foreground, 12, theme);
            this.expanded = expanded;
            setMargin(new Insets(6, 14, 6, 30));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(isEnabled() ? getForeground() : new Color(0xA8A39A));
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            int centerX = getWidth() - 19;
            int centerY = getHeight() / 2;
            Path2D chevron = new Path2D.Double();
            if (expanded) {
                chevron.moveTo(centerX - 5, centerY - 2.75);
                chevron.lineTo(centerX, centerY + 2.75);
                chevron.lineTo(centerX + 5, centerY - 2.75);
            } else {
                chevron.moveTo(centerX - 2.75, centerY - 5);
                chevron.lineTo(centerX + 2.75, centerY);
                chevron.lineTo(centerX - 2.75, centerY + 5);
            }
            g.draw(chevron);
            g.dispose();
        }
    }

    public static final class RememberedLogin {
        public final String username;
        public final String password;

        private RememberedLogin(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    public static final class LogoutIcon implements Icon {
        private final Color color;
        private final Color background;

        public LogoutIcon(Color color) {
            this(color, null);
        }

        public LogoutIcon(Color color, Color background) {
            this.color = color;
            this.background = background;
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new java.awt.BasicStroke(1.8f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.draw(new RoundRectangle2D.Double(3.0, 1.8, 9.0, 14.4, 3.2, 3.2));
            if (background != null) {
                g.setColor(background);
                g.setStroke(new java.awt.BasicStroke(3.0f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawLine(12, 6, 12, 12);
            }
            g.setColor(color);
            g.setStroke(new java.awt.BasicStroke(1.8f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.drawLine(8, 9, 17, 9);
            g.drawLine(13, 5, 17, 9);
            g.drawLine(17, 9, 13, 13);
            g.dispose();
        }
    }

    public static final class MoreOptionsButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;

        public MoreOptionsButton(ThemeController theme) {
            this.theme = theme;
            setToolTipText("More actions");
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.isDark() ? new Color(0x252832) : Color.WHITE);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(theme.isDark() ? new Color(0x383C45) : new Color(0xDDD7CC));
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(theme.text());
            int centerX = getWidth() / 2;
            int centerY = getHeight() / 2;
            for (int centerDotX = centerX - 6; centerDotX <= centerX + 6;
                    centerDotX += 6) {
                g.fillOval(centerDotX - 1, centerY - 1, 3, 3);
            }
            g.dispose();
        }
    }

    public static final class ChevronButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;
        private boolean expanded;

        public ChevronButton(ThemeController theme) {
            this.theme = theme;
            setToolTipText("Show bill of materials");
            setPreferredSize(new Dimension(32, 32));
            setMinimumSize(new Dimension(32, 32));
            setMaximumSize(new Dimension(32, 32));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        public boolean isExpanded() {
            return expanded;
        }

        public void setExpanded(boolean expanded) {
            this.expanded = expanded;
            setToolTipText(expanded ? "Hide bill of materials" : "Show bill of materials");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover()) {
                g.setColor(theme.input());
                g.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            }
            g.setColor(theme.secondaryText());
            g.setStroke(new java.awt.BasicStroke(2.0f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            int centerX = getWidth() / 2;
            int centerY = getHeight() / 2;
            if (expanded) {
                g.drawLine(centerX - 5, centerY + 2, centerX, centerY - 3);
                g.drawLine(centerX, centerY - 3, centerX + 5, centerY + 2);
            } else {
                g.drawLine(centerX - 5, centerY - 2, centerX, centerY + 3);
                g.drawLine(centerX, centerY + 3, centerX + 5, centerY - 2);
            }
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static class RoundedTextField extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;
        private final ThemeController theme;

        public RoundedTextField(String placeholder, int columns) {
            this(placeholder, columns, new ThemeController());
        }

        public RoundedTextField(String placeholder, int columns, ThemeController theme) {
            super(columns);
            this.placeholder = placeholder;
            this.theme = theme;
            configureTextField(this);
            putClientProperty("towHitchTextFieldConfigured", Boolean.TRUE);
            setFont(BODY_FONT);
            setForeground(theme.text());
            setCaretColor(theme.text());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            setPreferredSize(new Dimension(220, 38));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (!Boolean.TRUE.equals(getClientProperty("towHitchSeamlessSearchField"))) {
                Graphics2D background = (Graphics2D) graphics.create();
                background.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                background.setColor(theme.input());
                background.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                background.setColor(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE));
                background.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                background.dispose();
            }
            setForeground(theme.text());
            setCaretColor(theme.text());
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                Graphics2D placeholderGraphics = (Graphics2D) graphics.create();
                placeholderGraphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                placeholderGraphics.setFont(getFont());
                placeholderGraphics.setColor(theme.secondaryText());
                Insets margin = getMargin();
                int leftPadding = getInsets().left + (margin == null ? 0 : margin.left);
                java.awt.FontMetrics metrics = placeholderGraphics.getFontMetrics();
                int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                placeholderGraphics.drawString(placeholder, leftPadding, baseline);
                placeholderGraphics.dispose();
            }
        }
    }

    @SuppressWarnings("this-escape")
    public static final class TrashIconButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final Icon trashIcon;
        private final ThemeController theme;

        public TrashIconButton(ThemeController theme) {
            this(theme, 32);
        }

        public TrashIconButton(ThemeController theme, int buttonSize) {
            if (buttonSize < 16) {
                throw new IllegalArgumentException("Trash icon button must be at least 16px.");
            }
            this.theme = theme;
            trashIcon = loadTintedIcon("trash_icon", 16, new Color(0xB84A4A));
            setToolTipText("Remove item");
            getAccessibleContext().setAccessibleName("Remove item");
            Dimension buttonDimension = new Dimension(buttonSize, buttonSize);
            setPreferredSize(buttonDimension);
            setMinimumSize(buttonDimension);
            setMaximumSize(buttonDimension);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover() || getModel().isPressed()) {
                g.setColor(theme.isDark() ? new Color(0x3A2929) : new Color(0xF5E8E6));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            trashIcon.paintIcon(this, g,
                    (getWidth() - trashIcon.getIconWidth()) / 2,
                    (getHeight() - trashIcon.getIconHeight()) / 2);
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static final class SearchableItemDropdown extends JPanel {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;
        private final JTextField textField;
        private final DefaultListModel<String> suggestionModel = new DefaultListModel<>();
        private final JList<String> suggestions = new JList<>(suggestionModel);
        private final JPopupMenu popup = new JPopupMenu();
        private final List<String> items = new ArrayList<>();

        public SearchableItemDropdown(List<String> items, String value,
                                      ThemeController theme) {
            this(items, value, "", theme);
        }

        public SearchableItemDropdown(List<String> items, String value,
                                      String placeholder, ThemeController theme) {
            this.theme = theme;
            setOpaque(false);
            setLayout(new BorderLayout());
            setPreferredSize(new Dimension(250, 38));

            TowHitchCore.RoundedPanel input = new TowHitchCore.RoundedPanel(12);
            input.setBackground(theme.input());
            input.setLayout(new BorderLayout(4, 0));
            input.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(theme.row(), 12),
                    BorderFactory.createEmptyBorder(0, 9, 0, 5)));
            textField = new JTextField(value == null ? "" : value) {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics);
                    if (getText().isEmpty() && placeholder != null
                            && !placeholder.isEmpty()) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g.setFont(getFont());
                        g.setColor(theme.secondaryText());
                        Insets margin = getMargin();
                        int left = getInsets().left + (margin == null ? 0 : margin.left);
                        int baseline = (getHeight() - g.getFontMetrics().getHeight()) / 2
                                + g.getFontMetrics().getAscent();
                        g.drawString(placeholder, left, baseline);
                        g.dispose();
                    }
                }
            };
            configureTextField(textField);
            textField.setFont(BODY_FONT);
            textField.setForeground(theme.text());
            textField.setCaretColor(theme.text());
            textField.setOpaque(false);
            textField.setBorder(BorderFactory.createEmptyBorder(0, 1, 0, 1));
            input.add(textField, BorderLayout.CENTER);

            JButton arrow = new JButton() {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(theme.secondaryText());
                    g.setStroke(new java.awt.BasicStroke(1.7f,
                            java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                    Path2D chevron = new Path2D.Double();
                    int centerX = getWidth() / 2;
                    int centerY = getHeight() / 2 - 1;
                    chevron.moveTo(centerX - 4, centerY - 2);
                    chevron.lineTo(centerX, centerY + 2);
                    chevron.lineTo(centerX + 4, centerY - 2);
                    g.draw(chevron);
                    g.dispose();
                }
            };
            arrow.setOpaque(false);
            arrow.setContentAreaFilled(false);
            arrow.setBorderPainted(false);
            arrow.setFocusPainted(false);
            arrow.setFocusable(false);
            arrow.setPreferredSize(new Dimension(24, 30));
            arrow.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            arrow.addActionListener(event -> {
                if (popup.isVisible()) closePopup();
                else {
                    refreshSuggestions("");
                    showSuggestions();
                }
            });
            input.add(arrow, BorderLayout.EAST);
            add(input, BorderLayout.CENTER);

            suggestions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            suggestions.setFixedCellHeight(32);
            suggestions.setFont(BODY_FONT);
            suggestions.setBackground(theme.panel());
            suggestions.setForeground(theme.text());
            suggestions.setSelectionBackground(theme.isDark()
                    ? new Color(0x3B3732) : new Color(0xEEE9E0));
            suggestions.setSelectionForeground(theme.text());
            suggestions.setCellRenderer(new DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;

                @Override
                public Component getListCellRendererComponent(JList<?> list,
                        Object item, int index, boolean selected, boolean focus) {
                    JLabel label = (JLabel) super.getListCellRendererComponent(
                            list, item, index, selected, focus);
                    label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                    label.setForeground(theme.text());
                    label.setBackground(selected
                            ? (theme.isDark() ? new Color(0x3B3732) : new Color(0xEEE9E0))
                            : theme.panel());
                    return label;
                }
            });
            suggestions.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent event) {
                    if (event.getClickCount() == 1) {
                        acceptSelection();
                    }
                }
            });
            suggestions.getInputMap().put(
                    javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, 0),
                    "chooseItem");
            suggestions.getActionMap().put("chooseItem", new javax.swing.AbstractAction() {
                private static final long serialVersionUID = 1L;

                @Override
                public void actionPerformed(java.awt.event.ActionEvent event) {
                    acceptSelection();
                }
            });
            JScrollPane listScroll = new JScrollPane(suggestions);
            listScroll.setBorder(BorderFactory.createEmptyBorder());
            listScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            listScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            configureSmoothScroll(listScroll);
            listScroll.getVerticalScrollBar().setUI(new MinimalScrollBarUI(theme));
            popup.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder.RoundedShadowBorder(theme.isDark()
                            ? new Color(0x383C45) : new Color(0xDCD8CE), 12, false),
                    BorderFactory.createEmptyBorder(4, 4, 4, 4)));
            popup.setBackground(theme.panel());
            popup.add(listScroll);
            textField.addActionListener(event -> closePopup());
            popup.setFocusable(false);
            textField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override
                public void insertUpdate(javax.swing.event.DocumentEvent event) {
                    textChanged();
                }

                @Override
                public void removeUpdate(javax.swing.event.DocumentEvent event) {
                    textChanged();
                }

                @Override
                public void changedUpdate(javax.swing.event.DocumentEvent event) {
                    textChanged();
                }
            });
            setItems(items);
        }

        private void textChanged() {
            refreshSuggestions(textField.getText());
            if (textField.isFocusOwner() && suggestionModel.getSize() > 0) {
                showSuggestions();
            }
        }

        private void refreshSuggestions(String query) {
            suggestionModel.clear();
            String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            for (String item : items) {
                if (normalized.isEmpty()
                        || item.toLowerCase(Locale.ROOT).contains(normalized)) {
                    suggestionModel.addElement(item);
                }
            }
        }

        private void showSuggestions() {
            if (!isShowing() || suggestionModel.isEmpty()) return;
            int height = Math.min(224, Math.max(40, suggestionModel.size() * 32 + 8));
            popup.setPopupSize(Math.max(getWidth(), 220), height);
            if (!popup.isVisible()) {
                popup.show(this, 0, getHeight());
                java.awt.Window popupWindow = SwingUtilities.getWindowAncestor(popup);
                if (popupWindow != null) popupWindow.setFocusableWindowState(false);
            }
        }

        private void closePopup() {
            popup.setVisible(false);
        }

        private void acceptSelection() {
            String selected = suggestions.getSelectedValue();
            if (selected == null) return;
            textField.setText(selected);
            textField.setCaretPosition(selected.length());
            closePopup();
        }

        public void setItems(List<String> values) {
            items.clear();
            if (values != null) {
                for (String item : values) {
                    if (item != null && !item.trim().isEmpty()
                            && !items.contains(item.trim())) {
                        items.add(item.trim());
                    }
                }
            }
            refreshSuggestions(textField.getText());
        }

        public String getText() {
            return textField.getText();
        }

        public void setText(String value) {
            textField.setText(value == null ? "" : value);
        }

        public JTextField getTextField() {
            return textField;
        }
    }

    @SuppressWarnings("this-escape")
    public static class RoundedPasswordField extends JPasswordField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;
        private final ThemeController theme;

        public RoundedPasswordField(String placeholder, int columns) {
            this(placeholder, columns, new ThemeController());
        }

        public RoundedPasswordField(String placeholder, int columns, ThemeController theme) {
            super(columns);
            this.placeholder = placeholder;
            this.theme = theme;
            setFont(BODY_FONT);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            setPreferredSize(new Dimension(220, 38));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.input());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g.setColor(theme.isDark() ? new Color(0x383C45) : new Color(0xDCD8CE));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            setForeground(theme.text());
            setCaretColor(theme.text());
            super.paintComponent(graphics);
            if (getPassword().length == 0) {
                Graphics2D placeholderGraphics = (Graphics2D) graphics.create();
                placeholderGraphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                placeholderGraphics.setFont(getFont());
                placeholderGraphics.setColor(theme.isDark()
                        ? new Color(0x5D5954) : theme.secondaryText());
                placeholderGraphics.drawString(placeholder, getInsets().left,
                        (getHeight() + getFont().getSize()) / 2 - 2);
                placeholderGraphics.dispose();
            }
        }
    }

    @SuppressWarnings("this-escape")
    public static class FlatIconButton extends JButton {
        private static final long serialVersionUID = 1L;
        private int unreadCount;
        private final ThemeController theme;

        public FlatIconButton(String icon, String tooltip) {
            this(icon, tooltip, new ThemeController());
        }

        public FlatIconButton(Icon icon, String tooltip) {
            this(icon, tooltip, new ThemeController());
        }

        public FlatIconButton(String icon, String tooltip, ThemeController theme) {
            super(icon);
            this.theme = theme;
            initialize(tooltip);
        }

        public FlatIconButton(Icon icon, String tooltip, ThemeController theme) {
            super(icon);
            this.theme = theme;
            initialize(tooltip);
        }

        private void initialize(String tooltip) {
            setToolTipText(tooltip);
            setFont(new Font("SansSerif", Font.PLAIN, 22));
            setForeground(theme.text());
            setPreferredSize(new Dimension(42, 42));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        public void setIconButtonSize(int size) {
            Dimension dimensions = new Dimension(size, size);
            setPreferredSize(dimensions);
            setMinimumSize(dimensions);
            setMaximumSize(dimensions);
            setMargin(new Insets(0, 0, 0, 0));
        }

        public void setUnreadCount(int count) {
            unreadCount = count;
            setToolTipText(count == 0 ? "Notifications"
                    : count + " unread notification" + (count == 1 ? "" : "s"));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            setForeground(theme.text());
            super.paintComponent(graphics);
            if (unreadCount > 0) {
                Graphics2D badge = (Graphics2D) graphics.create();
                badge.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                String countText = unreadCount > 99 ? "99+" : Integer.toString(unreadCount);
                badge.setFont(new Font("SansSerif", Font.BOLD, 8));
                java.awt.FontMetrics metrics = badge.getFontMetrics();
                int badgeWidth = Math.max(14, metrics.stringWidth(countText) + 6);
                int badgeX = getWidth() - badgeWidth + 1;
                badge.setColor(theme.danger());
                badge.fillRoundRect(badgeX, 2, badgeWidth, 13, 13, 13);
                badge.setColor(Color.WHITE);
                badge.drawString(countText,
                        badgeX + (badgeWidth - metrics.stringWidth(countText)) / 2, 11);
                badge.dispose();
            }
        }
    }

    @SuppressWarnings("this-escape")
    public static class ProfileButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;
        private final ImageIcon profileIcon;

        public ProfileButton(ThemeController theme) {
            this.theme = theme;
            profileIcon = loadTintedIcon("profile_icon", 18,
                    theme.isDark() ? Color.WHITE : new Color(0x3B3936));
            setToolTipText("Profile");
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getModel().isRollover()
                    ? (theme.isDark() ? new Color(0x48433D) : new Color(0xEAE4DA))
                    : (theme.isDark() ? new Color(0x3B3732) : new Color(0xF3EEE6)));
            g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            int x = (getWidth() - profileIcon.getIconWidth()) / 2;
            int y = (getHeight() - profileIcon.getIconHeight()) / 2;
            g.drawImage(profileIcon.getImage(), x, y, null);
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static class PopoverMenuButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final String leadingIcon;
        private final boolean showChevron;
        private final ThemeController theme;
        private final boolean danger;
        private final ImageIcon menuIcon;

        public PopoverMenuButton(String label, String leadingIcon, boolean showChevron,
                                 boolean danger, ThemeController theme) {
            super(label);
            this.leadingIcon = leadingIcon;
            this.showChevron = showChevron;
            this.danger = danger;
            this.theme = theme;
            String iconAsset = profileMenuIcon(label, danger);
            menuIcon = iconAsset == null ? null : loadTintedIcon(iconAsset, 18,
                    "Logout".equals(label)
                            ? theme.isDark() ? Color.WHITE : new Color(0x3B3936)
                            : danger ? new Color(0xA63A3A)
                                    : theme.isDark() ? Color.WHITE : new Color(0x3B3936));
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(danger ? theme.danger() : theme.text());
            setHorizontalAlignment(SwingConstants.LEFT);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            setPreferredSize(new Dimension(286, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover()) {
                g.setColor(theme.isDark() ? new Color(0x34312F) : new Color(0xF2EEE7));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g.setFont(getFont());
            g.setColor(danger && !"Logout".equals(getText())
                    ? theme.danger() : theme.secondaryText());
            java.awt.FontMetrics metrics = g.getFontMetrics();
            int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            int x = 16;
            if (menuIcon != null) {
                int iconY = (getHeight() - menuIcon.getIconHeight()) / 2;
                g.drawImage(menuIcon.getImage(), x, iconY, null);
                x += menuIcon.getIconWidth() + 10;
            } else if (leadingIcon != null && !leadingIcon.isEmpty()) {
                g.drawString(leadingIcon, x, baseline);
                x += metrics.stringWidth(leadingIcon) + 10;
            }
            g.setColor(danger && !"Logout".equals(getText())
                    ? theme.danger() : theme.text());
            g.drawString(getText(), x, baseline);
            if (showChevron) {
                g.setColor(theme.secondaryText());
                g.setStroke(new java.awt.BasicStroke(1.7f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int centerX = getWidth() - 22;
                int centerY = getHeight() / 2;
                Path2D chevron = new Path2D.Double();
                chevron.moveTo(centerX - 5, centerY - 5);
                chevron.lineTo(centerX + 2, centerY);
                chevron.lineTo(centerX - 5, centerY + 5);
                g.draw(chevron);
            }
            g.dispose();
        }

        private static String profileMenuIcon(String label, boolean danger) {
            if (danger || "Logout".equals(label)) return "logout_icon";
            if ("Account & Profile".equals(label)) return "profile_icon";
            if ("Settings".equals(label)) return "settings_icon";
            if ("Display & Accessibility".equals(label)) return "displayaccessibility_icon";
            return null;
        }
    }

    @SuppressWarnings("this-escape")
    public static final class PillToggleSwitch extends JToggleButton {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;

        public PillToggleSwitch(boolean selected, ThemeController theme) {
            this.theme = theme;
            setSelected(selected);
            setPreferredSize(new Dimension(38, 20));
            setMinimumSize(new Dimension(38, 20));
            setMaximumSize(new Dimension(38, 20));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(isSelected() ? new Color(0x1C1B19)
                    : theme.isDark() ? new Color(0x55514A) : new Color(0xD6D1C8));
            g.fillRoundRect(0, 0, 38, 20, 20, 20);
            g.setColor(Color.WHITE);
            g.fillOval(isSelected() ? 20 : 2, 2, 16, 16);
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static final class ProfileRadioCard extends JToggleButton {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;

        public ProfileRadioCard(String text, boolean selected, ThemeController theme) {
            super(text);
            this.theme = theme;
            setSelected(selected);
            setFont(FONT_BODY);
            setForeground(theme.text());
            setHorizontalAlignment(SwingConstants.LEFT);
            setPreferredSize(new Dimension(132, 42));
            setMinimumSize(new Dimension(132, 42));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = isSelected()
                    ? (theme.isDark() ? new Color(0x34312F) : new Color(0xF0ECE4))
                    : theme.panel();
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(isSelected()
                    ? (theme.isDark() ? new Color(0x8B8174) : new Color(0xA69A88))
                    : (theme.isDark() ? new Color(0x44464D) : new Color(0xE2DDD3)));
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            int centerY = getHeight() / 2;
            g.setColor(isSelected() ? new Color(0x1C1B19) : theme.secondaryText());
            g.setStroke(new java.awt.BasicStroke(1.4f));
            g.drawOval(12, centerY - 7, 14, 14);
            if (isSelected()) {
                g.fillOval(16, centerY - 3, 6, 6);
            }
            g.setFont(getFont());
            g.setColor(theme.text());
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(getText(), 34,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static final class RoundedCheckBox extends javax.swing.JCheckBox {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;

        public RoundedCheckBox(String text, boolean selected, ThemeController theme) {
            super(text, selected);
            this.theme = theme;
            setFont(FONT_BODY);
            setForeground(theme.text());
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setPreferredSize(new Dimension(230, 36));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover()) {
                g.setColor(theme.input());
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            int y = (getHeight() - 18) / 2;
            g.setStroke(new java.awt.BasicStroke(1.5f));
            if (isSelected()) {
                g.setColor(new Color(0x1C1B19));
                g.fillRoundRect(0, y, 18, 18, 5, 5);
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(1.8f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                Path2D check = new Path2D.Double();
                check.moveTo(4.0, y + 9.0);
                check.lineTo(7.5, y + 12.5);
                check.lineTo(14.0, y + 5.5);
                g.draw(check);
            } else {
                g.setColor(theme.secondaryText());
                g.drawRoundRect(0, y, 17, 17, 5, 5);
            }
            g.setFont(getFont());
            g.setColor(getForeground());
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(getText(), 28,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }

    public static class MinimalScrollBarUI extends BasicScrollBarUI {
        private final ThemeController theme;

        public MinimalScrollBarUI() {
            this(new ThemeController());
        }

        public MinimalScrollBarUI(ThemeController theme) {
            this.theme = theme;
        }

        @Override
        public Dimension getPreferredSize(JComponent component) {
            return scrollbar != null && scrollbar.getOrientation() == JScrollBar.HORIZONTAL
                    ? new Dimension(0, 6) : new Dimension(6, 0);
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            scrollbar.setOpaque(false);
            scrollbar.setBackground(new Color(0, 0, 0, 0));
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createHiddenScrollButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createHiddenScrollButton();
        }

        private JButton createHiddenScrollButton() {
            JButton button = new JButton();
            Dimension hidden = new Dimension(0, 0);
            button.setPreferredSize(hidden);
            button.setMinimumSize(hidden);
            button.setMaximumSize(hidden);
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, java.awt.Rectangle bounds) {
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, java.awt.Rectangle bounds) {
            JScrollBar scrollBar = (JScrollBar) component;
            if (bounds.isEmpty() || !scrollBar.isEnabled()) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean active = isThumbRollover() || isDragging;
            Color thumb = theme.isDark()
                    ? (active ? new Color(0x635C53) : new Color(0x4A453E))
                    : (active ? new Color(0xA8A093) : new Color(0xC8C1B4));
            g.setColor(thumb);
            if (scrollBar.getOrientation() == JScrollBar.HORIZONTAL) {
                int height = 6;
                int y = bounds.y + (bounds.height - height) / 2;
                g.fillRoundRect(bounds.x, y, bounds.width, height, 6, 6);
            } else {
                int width = 6;
                int x = bounds.x + (bounds.width - width) / 2;
                g.fillRoundRect(x, bounds.y, width, bounds.height, 6, 6);
            }
            g.dispose();
        }
    }

    @SuppressWarnings("this-escape")
    public static class SelectionCircleButton extends JToggleButton {
        private static final long serialVersionUID = 1L;
        private final ThemeController theme;

        public SelectionCircleButton() {
            this(new ThemeController());
        }

        public SelectionCircleButton(ThemeController theme) {
            this.theme = theme;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setPreferredSize(new Dimension(24, 24));
            setMinimumSize(new Dimension(24, 24));
            setMaximumSize(new Dimension(24, 24));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int diameter = Math.min(getWidth(), getHeight()) - 10;
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;
            g.setColor(isSelected() ? theme.primaryButton() : theme.secondaryText());
            g.setStroke(new java.awt.BasicStroke(1.5f));
            if (isSelected()) {
                g.fillOval(x, y, diameter, diameter);
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(1.8f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawLine(x + 5, y + diameter / 2, x + diameter / 2 - 1, y + diameter - 6);
                g.drawLine(x + diameter / 2 - 1, y + diameter - 6,
                        x + diameter - 4, y + 5);
            } else {
                g.drawOval(x, y, diameter, diameter);
            }
            g.dispose();
        }
    }

        public static final class BOMItem {
            public final String materialName;
            public final int quantityRequired;

            public BOMItem(String materialName, int quantityRequired) {
                this.materialName = materialName;
                this.quantityRequired = quantityRequired;
            }

            public String getMaterialName() {
                return materialName;
            }

            public int getQuantityRequired() {
                return quantityRequired;
            }
        }

        public static final class ProductionBatch {
            public final Instant producedAt;
            public final String productName;
            public final int quantity;

            public ProductionBatch(Instant producedAt, String productName, int quantity) {
                this.producedAt = producedAt;
                this.productName = productName;
                this.quantity = quantity;
            }

            public Instant getProducedAt() {
                return producedAt;
            }

            public String getProductName() {
                return productName;
            }

            public int getQuantity() {
                return quantity;
            }
        }

        public static final class HistoryEntry {
            public final String itemText;
            public final String date;
            public final String time;

            public HistoryEntry(String itemText, String date, String time) {
                this.itemText = itemText;
                this.date = date;
                this.time = time;
            }

            public String getItemText() {
                return itemText;
            }

            public String getDate() {
                return date;
            }

            public String getTime() {
                return time;
            }
        }

        public static final class UserAccount {
            public String username;
            public String password;
            public String fullName;
            public String role;

            public UserAccount(String username, String password, String fullName, String role) {
                this.username = username;
                this.password = password;
                this.fullName = fullName;
                this.role = role;
            }

            public String getUsername() {
                return username;
            }

            public void setUsername(String username) {
                this.username = username;
            }

            public String getPassword() {
                return password;
            }

            public void setPassword(String password) {
                this.password = password;
            }

            public String getFullName() {
                return fullName;
            }

            public void setFullName(String fullName) {
                this.fullName = fullName;
            }

            public String getRole() {
                return role;
            }

            public void setRole(String role) {
                this.role = role;
            }
        }

        public static final class StaffAccount {
            public final String id;
            public final String fullName;
            public final String displayName;
            public final String username;
            public final String password;
            public String status;
            public final String createdAtIso;

            public StaffAccount(String id, String fullName, String username, String password,
                                String status, String createdAtIso) {
                this(id, fullName, fullName, username, password, status, createdAtIso);
            }

            public StaffAccount(String id, String fullName, String displayName, String username,
                                String password, String status, String createdAtIso) {
                this.id = id;
                this.fullName = fullName;
                this.displayName = displayName;
                this.username = username;
                this.password = password;
                this.status = status;
                this.createdAtIso = createdAtIso;
            }

            public void setStatus(String status) {
                this.status = status;
            }
        }

        public static final class InventoryItem {
            public final String type;
            public final String itemName;
            public final int quantity;
            public final int minAlert;
            public final BigDecimal unitPrice;

            public InventoryItem(String type, String itemName, int quantity, int minAlert) {
                this(type, itemName, quantity, minAlert, BigDecimal.ZERO);
            }

            public InventoryItem(String type, String itemName, int quantity, int minAlert,
                                 BigDecimal unitPrice) {
                this.type = normalizeInventoryType(type);
                this.itemName = itemName;
                this.quantity = quantity;
                this.minAlert = minAlert < 0 ? DEFAULT_MIN_ALERT : minAlert;
                if (unitPrice == null || unitPrice.signum() < 0) {
                    throw new IllegalArgumentException("Unit price must not be negative.");
                }
                this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
            }

            public String getType() {
                return type;
            }

            public String getItemName() {
                return itemName;
            }

            public int getQuantity() {
                return quantity;
            }

            public int getMinAlert() {
                return minAlert;
            }
        }

        public static String finishedGoodsStockStatus(
                InventoryItem product, List<InventoryItem> inventory,
                List<BOMItem> recipe) {
            if (product == null || inventory == null) {
                throw new IllegalArgumentException("Product and inventory are required.");
            }
            if (product.quantity > 0) {
                return "IN STOCK";
            }
            if (recipe == null || recipe.isEmpty()) {
                return "OUT OF STOCK";
            }

            Map<String, Long> requirements = new LinkedHashMap<>();
            Map<String, String> materialNames = new LinkedHashMap<>();
            for (BOMItem component : recipe) {
                if (component == null || component.materialName == null
                        || component.materialName.trim().isEmpty()
                        || component.quantityRequired < 1) {
                    return "OUT OF STOCK";
                }
                String key = component.materialName.toLowerCase(Locale.ROOT);
                requirements.merge(key, (long) component.quantityRequired, Long::sum);
                materialNames.putIfAbsent(key, component.materialName);
            }

            boolean lowMaterial = false;
            for (Map.Entry<String, Long> requirement : requirements.entrySet()) {
                InventoryItem matched = null;
                int matches = 0;
                for (InventoryItem material : inventory) {
                    if (!"F".equals(material.type)
                            && material.itemName.equalsIgnoreCase(
                                    materialNames.get(requirement.getKey()))) {
                        matched = material;
                        matches++;
                    }
                }
                if (matches != 1 || matched == null
                        || matched.quantity < requirement.getValue()) {
                    return "OUT OF STOCK";
                }
                if (matched.quantity <= matched.minAlert) {
                    lowMaterial = true;
                }
            }
            return lowMaterial ? "LOW STOCK" : "IN STOCK";
        }

        public static synchronized void produceFinishedGoods(
                String productName, int batchQuantity, String producedBy,
                String actorUsername) throws IOException {
            String normalizedProduct = productName == null ? "" : productName.trim();
            String normalizedActor = producedBy == null ? "" : producedBy.trim();
            String normalizedUsername = actorUsername == null ? "" : actorUsername.trim();
            if (normalizedProduct.isEmpty() || normalizedProduct.indexOf('\t') >= 0
                    || normalizedProduct.indexOf('\n') >= 0 || normalizedProduct.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("Select a valid finished good.");
            }
            if (batchQuantity < 1 || batchQuantity > 9999) {
                throw new IllegalArgumentException("Quantity must be between 1 and 9999.");
            }
            if (normalizedActor.isEmpty() || normalizedUsername.isEmpty()) {
                throw new IllegalArgumentException("A production account is required.");
            }

            List<InventoryItem> inventory = loadInventory();
            Map<String, List<BOMItem>> bom = loadBOM();
            List<BOMItem> recipe = bom.getOrDefault(normalizedProduct, new ArrayList<>());
            if (recipe.isEmpty()) {
                throw new IllegalArgumentException(
                        "No BOM recipe is configured for " + normalizedProduct + ".");
            }

            Map<String, Long> deductions = new LinkedHashMap<>();
            Map<String, String> materialNames = new LinkedHashMap<>();
            for (BOMItem component : recipe) {
                if (component == null || component.quantityRequired <= 0
                        || component.materialName == null
                        || component.materialName.trim().isEmpty()) {
                    throw new IllegalArgumentException(
                            "The BOM contains an invalid material or quantity.");
                }
                long total = (long) component.quantityRequired * batchQuantity;
                String key = component.materialName.toLowerCase(Locale.ROOT);
                long combined = deductions.getOrDefault(key, 0L) + total;
                if (total > Integer.MAX_VALUE || combined > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException(
                            "The requested batch quantity is too large.");
                }
                deductions.put(key, combined);
                materialNames.putIfAbsent(key, component.materialName);
            }

            for (Map.Entry<String, Long> deduction : deductions.entrySet()) {
                int matches = 0;
                InventoryItem material = null;
                for (InventoryItem candidate : inventory) {
                    if (!"F".equals(candidate.type)
                            && candidate.itemName.equalsIgnoreCase(
                                    materialNames.get(deduction.getKey()))) {
                        material = candidate;
                        matches++;
                    }
                }
                if (matches != 1) {
                    throw new IllegalArgumentException(matches == 0
                            ? "Unfinished Good not found: "
                                    + materialNames.get(deduction.getKey()) + "."
                            : "Inventory has duplicate entries for "
                                    + materialNames.get(deduction.getKey()) + ".");
                }
                if (material.quantity < deduction.getValue()) {
                    throw new IllegalArgumentException("Insufficient Unfinished Good: "
                            + material.itemName + ".");
                }
            }

            InventoryItem selectedProduct = null;
            int productMatches = 0;
            for (InventoryItem item : inventory) {
                if ("F".equals(item.type)
                        && item.itemName.equalsIgnoreCase(normalizedProduct)) {
                    selectedProduct = item;
                    productMatches++;
                }
            }
            if (productMatches != 1) {
                throw new IllegalArgumentException(productMatches == 0
                        ? "The selected finished good no longer exists."
                        : "Inventory has duplicate entries for " + normalizedProduct + ".");
            }
            if ((long) selectedProduct.quantity + batchQuantity > Integer.MAX_VALUE) {
                throw new IllegalArgumentException(
                        "Finished goods quantity would exceed the supported limit.");
            }

            List<InventoryItem> updated = new ArrayList<>();
            for (InventoryItem item : inventory) {
                int quantity = item.quantity;
                if (!"F".equals(item.type)) {
                    for (Map.Entry<String, Long> deduction : deductions.entrySet()) {
                        if (item.itemName.equalsIgnoreCase(
                                materialNames.get(deduction.getKey()))) {
                            quantity -= deduction.getValue().intValue();
                            break;
                        }
                    }
                } else if (item.itemName.equalsIgnoreCase(normalizedProduct)) {
                    quantity += batchQuantity;
                }
                updated.add(new InventoryItem(item.type, item.itemName, quantity,
                        item.minAlert, item.unitPrice));
            }
            saveInventory(updated);
            syncCustomerOrderReadiness();
            appendHistoryForAccount("Produced: " + batchQuantity + " "
                    + normalizedProduct + " (by " + normalizedActor + ")",
                    normalizedUsername, normalizedActor);
            for (Map.Entry<String, Long> deduction : deductions.entrySet()) {
                appendHistoryForAccount("Deducted: " + deduction.getValue() + " "
                        + materialNames.get(deduction.getKey()) + " - for "
                        + normalizedProduct + " (by " + normalizedActor + ")",
                        normalizedUsername, normalizedActor);
            }
        }

        public static synchronized void ensureUsersFile() throws IOException {
            Path absoluteUsersFile = USERS_FILE.toAbsolutePath();
            Files.createDirectories(absoluteUsersFile.getParent());
            if (!Files.exists(absoluteUsersFile)) {
                List<UserAccount> defaults = new ArrayList<>();
                defaults.add(new UserAccount("owner", "owner123", "Shop Owner", "OWNER"));
                defaults.add(new UserAccount("staff", "staff123", "Production Staff", "STAFF"));
                defaults.add(new UserAccount("customer", "cust123", "Walk-in Client", "CUSTOMER"));
                saveUsers(defaults);
            }
        }

        public static synchronized void ensureStaffAccountsFile() throws IOException {
            Path file = STAFF_ACCOUNTS_FILE.toAbsolutePath();
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) {
                Files.createFile(file);
            }
        }

        public static List<StaffAccount> loadStaffAccounts() throws IOException {
            ensureStaffAccountsFile();
            List<StaffAccount> accounts = new ArrayList<>();
            try (BufferedReader reader = Files.newBufferedReader(
                    STAFF_ACCOUNTS_FILE.toAbsolutePath(), StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split("\\t", -1);
                    if (fields.length != 6 && fields.length != 7) {
                        continue;
                    }
                    boolean hasDisplayName = fields.length == 7;
                    int statusIndex = hasDisplayName ? 5 : 4;
                    int createdAtIndex = hasDisplayName ? 6 : 5;
                    String status = fields[statusIndex].trim().toUpperCase(Locale.ROOT);
                    if (!"PENDING".equals(status) && !"APPROVED".equals(status)
                            && !"REMOVED".equals(status)) {
                        continue;
                    }
                    if (fields[0].trim().isEmpty() || fields[1].trim().isEmpty()
                            || (hasDisplayName && fields[2].trim().isEmpty())) {
                        continue;
                    }
                    String displayName = hasDisplayName ? fields[2].trim() : fields[1].trim();
                    String username = fields[hasDisplayName ? 3 : 2].trim();
                    String password = fields[hasDisplayName ? 4 : 3];
                    accounts.add(new StaffAccount(fields[0].trim(), fields[1].trim(),
                            displayName, username, password, status, fields[createdAtIndex].trim()));
                }
            }
            return accounts;
        }

        public static synchronized StaffAccount registerStaffAccount(
                String fullName, String username, String password) throws IOException {
            return registerStaffAccount(fullName, fullName, username, password);
        }

        public static synchronized StaffAccount registerStaffAccount(
                String fullName, String displayName, String username, String password)
                throws IOException {
            return createStaffAccount(fullName, displayName, username, password, "PENDING");
        }

        public static synchronized StaffAccount registerApprovedStaffAccount(
                String fullName, String displayName, String username, String password)
                throws IOException {
            return createStaffAccount(fullName, displayName, username, password, "APPROVED");
        }

        private static StaffAccount createStaffAccount(
                String fullName, String displayName, String username, String password,
                String status) throws IOException {
            String name = validateStaffAccountField(fullName, "Full name");
            String display = validateStaffAccountField(displayName, "Display name");
            String login = validateStaffAccountField(username, "Username");
            String secret = validateStaffAccountField(password, "Password");
            ensureUsersFile();
            List<UserAccount> users = loadUsers();
            for (UserAccount user : users) {
                if (user.username.equalsIgnoreCase(login)) {
                    throw new IOException("That username is already in use.");
                }
            }
            List<StaffAccount> accounts = loadStaffAccounts();
            for (StaffAccount account : accounts) {
                if (account.username.equalsIgnoreCase(login)) {
                    throw new IOException("That username is already in use.");
                }
            }
            StaffAccount account = new StaffAccount(UUID.randomUUID().toString(), name, display,
                    login, secret, status, LocalDateTime.now().toString());
            accounts.add(account);
            saveStaffAccounts(accounts);
            return account;
        }

        private static String validateStaffAccountField(String value, String label)
                throws IOException {
            if (value == null || value.trim().isEmpty()) {
                throw new IOException(label + " is required.");
            }
            String normalized = value.trim();
            if (normalized.indexOf('\t') >= 0 || normalized.indexOf('\n') >= 0
                    || normalized.indexOf('\r') >= 0) {
                throw new IOException(label + " contains an unsupported character.");
            }
            return normalized;
        }

        public static synchronized void saveStaffAccounts(List<StaffAccount> accounts)
                throws IOException {
            Path file = STAFF_ACCOUNTS_FILE.toAbsolutePath();
            Files.createDirectories(file.getParent());
            Path temporaryFile = Files.createTempFile(file.getParent(), "staff_accounts", ".tmp");
            boolean moved = false;
            try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile,
                    StandardCharsets.UTF_8)) {
                for (StaffAccount account : accounts) {
                    writer.write(account.id + "\t" + account.fullName + "\t"
                            + account.displayName + "\t" + account.username + "\t" + account.password + "\t"
                            + account.status + "\t"
                            + account.createdAtIso);
                    writer.newLine();
                }
            }
            try {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
                moved = true;
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
                moved = true;
            } finally {
                if (!moved) {
                    Files.deleteIfExists(temporaryFile);
                }
            }
        }

        public static List<UserAccount> loadUsers() throws IOException {
            ensureUsersFile();
            List<UserAccount> users = new ArrayList<>();
            try (BufferedReader reader = Files.newBufferedReader(USERS_FILE.toAbsolutePath(),
                    StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split("\\t", -1);
                    if (fields.length != 4) {
                        continue;
                    }
                    String role = fields[3].trim().toUpperCase();
                    if (!role.equals("OWNER") && !role.equals("STAFF") && !role.equals("CUSTOMER")) {
                        continue;
                    }
                    users.add(new UserAccount(fields[0].trim(), fields[1].trim(),
                            fields[2].trim(), role));
                }
            }
            return users;
        }

        public static synchronized void saveUsers(List<UserAccount> users) throws IOException {
            Path absoluteUsersFile = USERS_FILE.toAbsolutePath();
            Files.createDirectories(absoluteUsersFile.getParent());
            Path temporaryFile = Files.createTempFile(absoluteUsersFile.getParent(),
                    "users", ".tmp");
            boolean moved = false;
            try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
                for (UserAccount user : users) {
                    writer.write(user.username + "\t" + user.password + "\t"
                            + user.fullName + "\t" + user.role);
                    writer.newLine();
                }
            }
            try {
                Files.move(temporaryFile, absoluteUsersFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
                moved = true;
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, absoluteUsersFile, StandardCopyOption.REPLACE_EXISTING);
                moved = true;
            } finally {
                if (!moved) {
                    Files.deleteIfExists(temporaryFile);
                }
            }
        }

        public static void showPasswordResetDialog(Component owner, ThemeController theme,
                                                   String portal) {
            String normalizedPortal = normalizeLoginPortal(portal);
            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(owner),
                    "Reset Password", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
            dialog.setUndecorated(true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.setBackground(new Color(0, 0, 0, 0));
            dialog.setSize(480, 430);
            dialog.setLocationRelativeTo(owner);

            RoundedPanel surface = new RoundedPanel(18);
            surface.setBackground(theme.panel());
            surface.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(theme.isDark()
                            ? new Color(0x454954) : new Color(0xDDD7CC), 18),
                    BorderFactory.createEmptyBorder(18, 22, 20, 22)));
            surface.setLayout(new BorderLayout(0, 12));
            JPanel heading = new JPanel(new BorderLayout());
            heading.setOpaque(false);
            JLabel title = new JLabel("Reset your password");
            title.setFont(new Font("SansSerif", Font.BOLD, 19));
            title.setForeground(theme.text());
            heading.add(title, BorderLayout.CENTER);
            JButton close = new JButton("X");
            close.setFont(new Font("SansSerif", Font.BOLD, 14));
            close.setForeground(theme.secondaryText());
            close.setOpaque(false);
            close.setContentAreaFilled(false);
            close.setBorderPainted(false);
            close.setFocusPainted(false);
            close.setMargin(new Insets(0, 0, 0, 0));
            close.setPreferredSize(new Dimension(32, 32));
            close.addActionListener(event -> dialog.dispose());
            heading.add(close, BorderLayout.EAST);
            surface.add(heading, BorderLayout.NORTH);

            java.awt.CardLayout stepLayout = new java.awt.CardLayout();
            JPanel steps = new JPanel(stepLayout);
            steps.setOpaque(false);

            JPanel accountStep = new JPanel();
            accountStep.setOpaque(false);
            accountStep.setLayout(new BoxLayout(accountStep, BoxLayout.Y_AXIS));
            JLabel accountIntro = new JLabel("Step 1 — Verify Account & Email");
            accountIntro.setFont(new Font("SansSerif", Font.BOLD, 14));
            accountIntro.setForeground(theme.text());
            accountIntro.setAlignmentX(Component.LEFT_ALIGNMENT);
            accountStep.add(accountIntro);
            accountStep.add(Box.createVerticalStrut(6));
            JLabel accountHelp = new JLabel("Enter your account username and the email address to receive a code.");
            accountHelp.setFont(new Font("SansSerif", Font.PLAIN, 12));
            accountHelp.setForeground(theme.secondaryText());
            accountHelp.setAlignmentX(Component.LEFT_ALIGNMENT);
            accountStep.add(accountHelp);
            accountStep.add(Box.createVerticalStrut(14));
            JTextField usernameField = new RoundedTextField("Username", 24, theme);
            JTextField emailField = new RoundedTextField("Email Address", 30, theme);
            addPasswordResetField(accountStep, "Username", usernameField, theme);
            addPasswordResetField(accountStep, "Email Address", emailField, theme);
            JLabel accountError = passwordResetMessage(theme);
            accountStep.add(accountError);
            accountStep.add(Box.createVerticalGlue());
            RoundedButton sendOtpButton = passwordResetButton("Send OTP", theme);
            sendOtpButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            accountStep.add(sendOtpButton);
            steps.add(accountStep, "ACCOUNT");

            JPanel otpStep = new JPanel();
            otpStep.setOpaque(false);
            otpStep.setLayout(new BoxLayout(otpStep, BoxLayout.Y_AXIS));
            JLabel otpTitle = new JLabel("Step 2 — Enter 6-Digit OTP");
            otpTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
            otpTitle.setForeground(theme.text());
            otpTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            otpStep.add(otpTitle);
            otpStep.add(Box.createVerticalStrut(6));
            JLabel otpHelp = new JLabel("Enter the code sent to your email. Codes expire after 10 minutes.");
            otpHelp.setFont(new Font("SansSerif", Font.PLAIN, 12));
            otpHelp.setForeground(theme.secondaryText());
            otpHelp.setAlignmentX(Component.LEFT_ALIGNMENT);
            otpStep.add(otpHelp);
            otpStep.add(Box.createVerticalStrut(12));
            RoundedPanel otpBanner = new RoundedPanel(10);
            otpBanner.setBackground(theme.isDark()
                    ? new Color(0x30332B) : new Color(0xFFF3D6));
            otpBanner.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(theme.isDark()
                            ? new Color(0x65764E) : new Color(0xD6A94D), 10),
                    BorderFactory.createEmptyBorder(9, 11, 9, 11)));
            otpBanner.setLayout(new BorderLayout());
            JLabel otpNotice = new JLabel("Preparing your verification code...");
            otpNotice.setFont(new Font("SansSerif", Font.PLAIN, 12));
            otpNotice.setForeground(theme.text());
            otpBanner.add(otpNotice, BorderLayout.CENTER);
            otpBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
            otpStep.add(otpBanner);
            otpStep.add(Box.createVerticalStrut(12));
            JTextField otpField = new RoundedTextField("6-digit OTP", 8, theme);
            addPasswordResetField(otpStep, "Verification Code", otpField, theme);
            JLabel otpError = passwordResetMessage(theme);
            otpStep.add(otpError);
            JPanel otpActions = new JPanel(new BorderLayout());
            otpActions.setOpaque(false);
            JButton resendOtpButton = passwordResetLink("Resend OTP", theme);
            otpActions.add(resendOtpButton, BorderLayout.WEST);
            RoundedButton verifyOtpButton = passwordResetButton("Verify OTP", theme);
            verifyOtpButton.setPreferredSize(new Dimension(140, 42));
            verifyOtpButton.setMinimumSize(new Dimension(140, 42));
            verifyOtpButton.setMaximumSize(new Dimension(140, 42));
            otpActions.add(verifyOtpButton, BorderLayout.EAST);
            otpActions.setAlignmentX(Component.LEFT_ALIGNMENT);
            otpStep.add(Box.createVerticalGlue());
            otpStep.add(otpActions);
            steps.add(otpStep, "OTP");

            JPanel passwordStep = new JPanel();
            passwordStep.setOpaque(false);
            passwordStep.setLayout(new BoxLayout(passwordStep, BoxLayout.Y_AXIS));
            JLabel passwordTitle = new JLabel("Step 3 — Set New Password");
            passwordTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
            passwordTitle.setForeground(theme.text());
            passwordTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            passwordStep.add(passwordTitle);
            passwordStep.add(Box.createVerticalStrut(14));
            JPasswordField newPasswordField =
                    new RoundedPasswordField("New password (at least 8 characters)", 24, theme);
            JPasswordField confirmPasswordField =
                    new RoundedPasswordField("Confirm new password", 24, theme);
            newPasswordField.setPreferredSize(new Dimension(420, 38));
            confirmPasswordField.setPreferredSize(new Dimension(420, 38));
            addPasswordResetField(passwordStep, "New Password",
                    passwordFieldWithEye(newPasswordField), theme);
            addPasswordResetField(passwordStep, "Confirm Password",
                    passwordFieldWithEye(confirmPasswordField), theme);
            JLabel passwordError = passwordResetMessage(theme);
            passwordStep.add(passwordError);
            passwordStep.add(Box.createVerticalGlue());
            RoundedButton updatePasswordButton = passwordResetButton("Update Password", theme);
            updatePasswordButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            passwordStep.add(updatePasswordButton);
            steps.add(passwordStep, "PASSWORD");

            JPanel successStep = new JPanel(new BorderLayout());
            successStep.setOpaque(false);
            JLabel successMessage = new JLabel(
                    "<html><div style='text-align:center'>Your password has been updated.<br>"
                    + "You can now sign in with your new password.</div></html>",
                    SwingConstants.CENTER);
            successMessage.setFont(new Font("SansSerif", Font.PLAIN, 14));
            successMessage.setForeground(theme.text());
            successStep.add(successMessage, BorderLayout.CENTER);
            RoundedButton doneButton = passwordResetButton("Done", theme);
            successStep.add(doneButton, BorderLayout.SOUTH);
            doneButton.addActionListener(event -> dialog.dispose());
            steps.add(successStep, "SUCCESS");

            surface.add(steps, BorderLayout.CENTER);
            dialog.setContentPane(surface);

            String[] verifiedUsername = {""};
            String[] verifiedEmail = {""};
            String[] generatedOtp = {""};
            long[] otpExpiresAt = {0L};
            int[] failedAttempts = {0};
            Runnable[] deliverOtp = new Runnable[1];
            deliverOtp[0] = () -> {
                generatedOtp[0] = String.format(Locale.ROOT, "%06d",
                        new java.security.SecureRandom().nextInt(1_000_000));
                otpExpiresAt[0] = System.currentTimeMillis() + 10L * 60L * 1000L;
                failedAttempts[0] = 0;
                otpField.setText("");
                otpError.setText(" ");
                otpNotice.setText("Sending a verification code...");
                sendOtpButton.setEnabled(false);
                resendOtpButton.setEnabled(false);
                String recipient = verifiedEmail[0];
                String code = generatedOtp[0];
                Thread mailThread = new Thread(() -> {
                    boolean delivered = false;
                    try {
                        delivered = sendPasswordResetOtpEmail(recipient, code);
                    } catch (IOException e) {
                        delivered = false;
                    }
                    boolean wasDelivered = delivered;
                    SwingUtilities.invokeLater(() -> {
                        if (!dialog.isDisplayable()) return;
                        sendOtpButton.setEnabled(true);
                        resendOtpButton.setEnabled(true);
                        if (wasDelivered) {
                            otpNotice.setText("A 6-digit verification code has been sent to "
                                    + recipient + ".");
                        } else {
                            otpNotice.setText("<html>Verification code generated for local session. "
                                    + "Use OTP: <b>" + code + "</b></html>");
                        }
                    });
                }, "towhitch-password-reset-email");
                mailThread.setDaemon(true);
                mailThread.start();
            };

            sendOtpButton.addActionListener(event -> {
                String username = usernameField.getText().trim();
                String email = emailField.getText().trim();
                accountError.setForeground(theme.danger());
                if (username.isEmpty() || email.isEmpty()) {
                    accountError.setText("Enter both your username and email address.");
                    return;
                }
                if (!email.matches("(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$")) {
                    accountError.setText("Enter a valid email address.");
                    return;
                }
                try {
                    if (!hasPasswordResetAccount(normalizedPortal, username)) {
                        accountError.setText("No active account was found for this username.");
                        return;
                    }
                } catch (IOException e) {
                    accountError.setText("Unable to verify the account. Please try again.");
                    return;
                }
                verifiedUsername[0] = username;
                verifiedEmail[0] = email;
                stepLayout.show(steps, "OTP");
                deliverOtp[0].run();
            });
            resendOtpButton.addActionListener(event -> deliverOtp[0].run());
            verifyOtpButton.addActionListener(event -> {
                String enteredCode = otpField.getText().trim();
                if (System.currentTimeMillis() > otpExpiresAt[0]) {
                    otpError.setText("This code has expired. Request a new OTP.");
                    return;
                }
                if (failedAttempts[0] >= 5) {
                    otpError.setText("Too many attempts. Request a new OTP to continue.");
                    return;
                }
                if (!enteredCode.matches("\\d{6}")
                        || !enteredCode.equals(generatedOtp[0])) {
                    failedAttempts[0]++;
                    otpError.setText("That code is not valid. Check it and try again.");
                    return;
                }
                stepLayout.show(steps, "PASSWORD");
            });
            updatePasswordButton.addActionListener(event -> {
                String password = new String(newPasswordField.getPassword());
                String confirmation = new String(confirmPasswordField.getPassword());
                if (password.length() < 8) {
                    passwordError.setText("Use a password with at least 8 characters.");
                    return;
                }
                if (!password.equals(confirmation)) {
                    passwordError.setText("The password entries do not match.");
                    return;
                }
                try {
                    if (!updateAccountPassword(normalizedPortal, verifiedUsername[0], password)) {
                        passwordError.setText("This account is no longer available. Start again.");
                        stepLayout.show(steps, "ACCOUNT");
                        return;
                    }
                } catch (IOException e) {
                    passwordError.setText("Unable to save the new password. Please try again.");
                    return;
                }
                newPasswordField.setText("");
                confirmPasswordField.setText("");
                stepLayout.show(steps, "SUCCESS");
            });

            stepLayout.show(steps, "ACCOUNT");
            dialog.setVisible(true);
        }

        private static void addPasswordResetField(JPanel panel, String labelText,
                                                  JComponent field,
                                                  ThemeController theme) {
            JLabel label = new JLabel(labelText);
            label.setFont(new Font("SansSerif", Font.BOLD, 12));
            label.setForeground(theme.text());
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            field.setPreferredSize(new Dimension(420, 38));
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            field.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(label);
            panel.add(Box.createVerticalStrut(5));
            panel.add(field);
            panel.add(Box.createVerticalStrut(10));
        }

        private static JLabel passwordResetMessage(ThemeController theme) {
            JLabel label = new JLabel(" ");
            label.setFont(new Font("SansSerif", Font.PLAIN, 12));
            label.setForeground(theme.danger());
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            return label;
        }

        private static RoundedButton passwordResetButton(String text, ThemeController theme) {
            RoundedButton button = new RoundedButton(
                    text, theme.primaryButton(), Color.WHITE, 12, theme);
            button.setFont(new Font("SansSerif", Font.BOLD, 13));
            button.setPreferredSize(new Dimension(160, 40));
            button.setMinimumSize(new Dimension(160, 40));
            button.setMaximumSize(new Dimension(160, 40));
            return button;
        }

        private static JButton passwordResetLink(String text, ThemeController theme) {
            JButton button = new JButton(text);
            button.setFont(new Font("SansSerif", Font.PLAIN, 12));
            button.setForeground(theme.isDark()
                    ? new Color(0xD6C1A3) : new Color(0x7C5B32));
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setMargin(new Insets(0, 0, 0, 0));
            button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            return button;
        }

        private static boolean hasPasswordResetAccount(String portal, String username)
                throws IOException {
            if ("OWNER".equals(portal)) {
                for (UserAccount account : loadUsers()) {
                    if ("OWNER".equalsIgnoreCase(account.role)
                            && account.username.equalsIgnoreCase(username)) return true;
                }
                return false;
            }
            for (StaffAccount account : loadStaffAccounts()) {
                if (account.username.equalsIgnoreCase(username)) {
                    return "APPROVED".equalsIgnoreCase(account.status);
                }
            }
            for (UserAccount account : loadUsers()) {
                if ("STAFF".equalsIgnoreCase(account.role)
                        && account.username.equalsIgnoreCase(username)) return true;
            }
            return false;
        }

        private static synchronized boolean updateAccountPassword(
                String portal, String username, String password) throws IOException {
            if (password == null || password.length() < 8) {
                throw new IllegalArgumentException("Password must contain at least 8 characters.");
            }
            if ("OWNER".equals(portal)) {
                List<UserAccount> users = loadUsers();
                for (UserAccount account : users) {
                    if ("OWNER".equalsIgnoreCase(account.role)
                            && account.username.equalsIgnoreCase(username)) {
                        account.password = password;
                        saveUsers(users);
                        return true;
                    }
                }
                return false;
            }
            List<StaffAccount> staffAccounts = loadStaffAccounts();
            for (int i = 0; i < staffAccounts.size(); i++) {
                StaffAccount account = staffAccounts.get(i);
                if (account.username.equalsIgnoreCase(username)) {
                    if (!"APPROVED".equalsIgnoreCase(account.status)) return false;
                    staffAccounts.set(i, new StaffAccount(account.id, account.fullName,
                            account.displayName, account.username, password,
                            account.status, account.createdAtIso));
                    saveStaffAccounts(staffAccounts);
                    return true;
                }
            }
            List<UserAccount> users = loadUsers();
            for (UserAccount account : users) {
                if ("STAFF".equalsIgnoreCase(account.role)
                        && account.username.equalsIgnoreCase(username)) {
                    account.password = password;
                    saveUsers(users);
                    return true;
                }
            }
            return false;
        }

        private static boolean sendPasswordResetOtpEmail(String recipient, String otp)
                throws IOException {
            Path configFile = Paths.get("towhitch_mail.properties").toAbsolutePath();
            if (!Files.isRegularFile(configFile)) return false;
            java.util.Properties config = new java.util.Properties();
            try (java.io.Reader reader = Files.newBufferedReader(
                    configFile, StandardCharsets.UTF_8)) {
                config.load(reader);
            }
            String sender = config.getProperty("SMTP_EMAIL", "").trim();
            String appPassword = config.getProperty("SMTP_APP_PASSWORD", "")
                    .replaceAll("\\s", "");
            String senderUpper = sender.toUpperCase(Locale.ROOT);
            if (senderUpper.contains("YOUR_") || senderUpper.contains("PLACEHOLDER")
                    || !sender.matches("(?i)^[A-Z0-9._%+-]+@gmail\\.com$")
                    || appPassword.length() != 16
                    || appPassword.toUpperCase(Locale.ROOT).contains("YOUR_")) {
                return false;
            }

            String script = "$ErrorActionPreference = 'Stop'\n"
                    + "$mail = $null\n$smtp = $null\n$sent = 0\n"
                    + "try {\n"
                    + "  $mail = New-Object System.Net.Mail.MailMessage\n"
                    + "  $mail.From = [System.Net.Mail.MailAddress]::new($env:TOWHITCH_SMTP_EMAIL)\n"
                    + "  $mail.To.Add([System.Net.Mail.MailAddress]::new($env:TOWHITCH_SMTP_RECIPIENT))\n"
                    + "  $mail.Subject = 'Tow Hitch by 5-21 ' + [char]0x2014 + ' Password Reset OTP'\n"
                    + "  $mail.SubjectEncoding = [System.Text.Encoding]::UTF8\n"
                    + "  $mail.BodyEncoding = [System.Text.Encoding]::UTF8\n"
                    + "  $mail.Body = 'Your 6-digit Tow Hitch by 5-21 password reset OTP is ' "
                    + " + $env:TOWHITCH_RESET_OTP + '. It expires in 10 minutes.'\n"
                    + "  $smtp = New-Object System.Net.Mail.SmtpClient('smtp.gmail.com', 587)\n"
                    + "  $smtp.EnableSsl = $true\n"
                    + "  $smtp.UseDefaultCredentials = $false\n"
                    + "  $smtp.Credentials = New-Object System.Net.NetworkCredential("
                    + "$env:TOWHITCH_SMTP_EMAIL, $env:TOWHITCH_SMTP_APP_PASSWORD)\n"
                    + "  $smtp.Timeout = 10000\n"
                    + "  $smtp.Send($mail)\n"
                    + "  $sent = 1\n"
                    + "} catch {\n"
                    + "  $sent = 0\n"
                    + "} finally {\n"
                    + "  if ($smtp -ne $null) { $smtp.Dispose() }\n"
                    + "  if ($mail -ne $null) { $mail.Dispose() }\n"
                    + "}\n"
                    + "exit $sent";
            ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoLogo",
                    "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-Command", script);
            builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.environment().put("TOWHITCH_SMTP_EMAIL", sender);
            builder.environment().put("TOWHITCH_SMTP_APP_PASSWORD", appPassword);
            builder.environment().put("TOWHITCH_SMTP_RECIPIENT", recipient);
            builder.environment().put("TOWHITCH_RESET_OTP", otp);
            Process process = builder.start();
            try {
                if (!process.waitFor(15, java.util.concurrent.TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    return false;
                }
            } catch (InterruptedException e) {
                process.destroyForcibly();
                Thread.currentThread().interrupt();
                throw new IOException("SMTP delivery was interrupted.", e);
            }
            return process.exitValue() == 0;
        }

        public static synchronized void rememberLogin(String portal, String username)
                throws IOException {
            String normalizedPortal = normalizeLoginPortal(portal);
            if (username == null || username.trim().isEmpty()) {
                throw new IllegalArgumentException("Remembered username must not be empty.");
            }
            String normalizedUsername = username.trim();
            Map<String, List<String>> remembered = readRememberedLoginIndex();
            List<String> usernames = remembered.computeIfAbsent(
                    normalizedPortal, ignored -> new ArrayList<>());
            for (String savedUsername : usernames) {
                if (savedUsername.equalsIgnoreCase(normalizedUsername)) return;
            }
            usernames.add(normalizedUsername);
            Path file = REMEMBERED_LOGIN_FILE.toAbsolutePath();
            atomicMoveTextFile(file, "remembered_logins", writer -> {
                for (Map.Entry<String, List<String>> entry : remembered.entrySet()) {
                    for (String savedUsername : entry.getValue()) {
                        writer.write(Base64.getUrlEncoder().withoutPadding().encodeToString(
                                entry.getKey().getBytes(StandardCharsets.UTF_8)));
                        writer.write('\t');
                        writer.write(Base64.getUrlEncoder().withoutPadding().encodeToString(
                                savedUsername.getBytes(StandardCharsets.UTF_8)));
                        writer.newLine();
                    }
                }
            });
        }

        public static synchronized List<RememberedLogin> loadRememberedLogins(String portal)
                throws IOException {
            String normalizedPortal = normalizeLoginPortal(portal);
            List<String> usernames = readRememberedLoginIndex()
                    .getOrDefault(normalizedPortal, Collections.emptyList());
            Map<String, RememberedLogin> accountByUsername = new HashMap<>();
            if ("OWNER".equals(normalizedPortal)) {
                for (UserAccount account : loadUsers()) {
                    if ("OWNER".equalsIgnoreCase(account.role)) {
                        accountByUsername.put(account.username.toLowerCase(Locale.ROOT),
                                new RememberedLogin(account.username, account.password));
                    }
                }
            } else {
                for (StaffAccount account : loadStaffAccounts()) {
                    if (!"PENDING".equalsIgnoreCase(account.status)
                            && !"REMOVED".equalsIgnoreCase(account.status)) {
                        accountByUsername.put(account.username.toLowerCase(Locale.ROOT),
                                new RememberedLogin(account.username, account.password));
                    }
                }
                for (UserAccount account : loadUsers()) {
                    if ("STAFF".equalsIgnoreCase(account.role)) {
                        accountByUsername.putIfAbsent(account.username.toLowerCase(Locale.ROOT),
                                new RememberedLogin(account.username, account.password));
                    }
                }
            }
            List<RememberedLogin> results = new ArrayList<>();
            for (String username : usernames) {
                RememberedLogin account = accountByUsername.get(
                        username.toLowerCase(Locale.ROOT));
                if (account != null) results.add(account);
            }
            return results;
        }

        public static void installRememberedLoginAutocomplete(
                String portal, JTextField usernameField, JPasswordField passwordField,
                JCheckBox rememberCheckbox) throws IOException {
            List<RememberedLogin> savedAccounts = loadRememberedLogins(portal);
            if (savedAccounts.isEmpty()) return;

            Map<String, RememberedLogin> accountByUsername = new HashMap<>();
            for (RememberedLogin account : savedAccounts) {
                accountByUsername.put(account.username.toLowerCase(Locale.ROOT), account);
            }
            javax.swing.DefaultListModel<String> model = new javax.swing.DefaultListModel<>();
            javax.swing.JList<String> suggestions = new javax.swing.JList<>(model);
            suggestions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            suggestions.setFont(new Font("SansSerif", Font.PLAIN, 13));
            suggestions.setBackground(new Color(0xFAF8F4));
            suggestions.setForeground(new Color(0x1C1B19));
            suggestions.setFixedCellHeight(32);
            suggestions.setCellRenderer(new DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;

                @Override
                public Component getListCellRendererComponent(
                        JList<?> list, Object value, int index, boolean selected,
                        boolean focused) {
                    JLabel label = (JLabel) super.getListCellRendererComponent(
                            list, value, index, selected, focused);
                    label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
                    label.setBackground(selected
                            ? new Color(0xEEE9E0) : new Color(0xFAF8F4));
                    label.setForeground(new Color(0x1C1B19));
                    return label;
                }
            });
            JScrollPane scroll = new JScrollPane(suggestions);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setPreferredSize(new Dimension(220, 32));
            RoundedPanel suggestionCard = new RoundedPanel(10);
            suggestionCard.setBackground(new Color(0xFAF8F4));
            suggestionCard.setLayout(new BorderLayout());
            suggestionCard.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(new Color(0xE2DDD3), 10),
                    BorderFactory.createEmptyBorder(3, 3, 3, 3)));
            suggestionCard.add(scroll, BorderLayout.CENTER);
            JPopupMenu popup = new JPopupMenu();
            popup.setBorder(BorderFactory.createEmptyBorder());
            popup.setOpaque(false);
            popup.setFocusable(false);
            popup.add(suggestionCard);
            boolean[] fillingSuggestion = {false};

            Runnable updateSuggestions = () -> {
                if (fillingSuggestion[0]) return;
                String prefix = usernameField.getText().trim().toLowerCase(Locale.ROOT);
                model.clear();
                if (prefix.isEmpty()) {
                    popup.setVisible(false);
                    return;
                }
                for (RememberedLogin account : savedAccounts) {
                    if (account.username.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        if (account.username.equalsIgnoreCase(prefix)) {
                            fillRememberedLogin(account, usernameField, passwordField,
                                    rememberCheckbox, fillingSuggestion);
                            popup.setVisible(false);
                            return;
                        }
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
                if (!popup.isVisible()) {
                    popup.show(usernameField, 0, usernameField.getHeight());
                }
            };
            usernameField.getDocument().addDocumentListener(new DocumentListener() {
                private void changed() {
                    if (!fillingSuggestion[0]) {
                        passwordField.setText("");
                        rememberCheckbox.setSelected(false);
                    }
                    SwingUtilities.invokeLater(updateSuggestions);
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
            suggestions.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mousePressed(java.awt.event.MouseEvent event) {
                    int index = suggestions.locationToIndex(event.getPoint());
                    if (index >= 0) {
                        String username = model.getElementAt(index);
                        RememberedLogin account = accountByUsername.get(
                                username.toLowerCase(Locale.ROOT));
                        if (account != null) {
                            fillRememberedLogin(account, usernameField, passwordField,
                                    rememberCheckbox, fillingSuggestion);
                            popup.setVisible(false);
                        }
                    }
                }
            });
            usernameField.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusLost(java.awt.event.FocusEvent event) {
                    SwingUtilities.invokeLater(() -> popup.setVisible(false));
                }
            });
        }

        private static void fillRememberedLogin(RememberedLogin account,
                                                JTextField usernameField,
                                                JPasswordField passwordField,
                                                JCheckBox rememberCheckbox,
                                                boolean[] fillingSuggestion) {
            fillingSuggestion[0] = true;
            usernameField.setText(account.username);
            passwordField.setText(account.password);
            rememberCheckbox.setSelected(true);
            fillingSuggestion[0] = false;
        }

        private static String normalizeLoginPortal(String portal) {
            if (portal == null) {
                throw new IllegalArgumentException("Login portal must be OWNER or STAFF.");
            }
            String normalized = portal.trim().toUpperCase(Locale.ROOT);
            if (!"OWNER".equals(normalized) && !"STAFF".equals(normalized)) {
                throw new IllegalArgumentException("Login portal must be OWNER or STAFF.");
            }
            return normalized;
        }

        private static Map<String, List<String>> readRememberedLoginIndex()
                throws IOException {
            Map<String, List<String>> remembered = new LinkedHashMap<>();
            Path file = REMEMBERED_LOGIN_FILE.toAbsolutePath();
            if (!Files.isRegularFile(file)) return remembered;
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] fields = line.split("\\t", -1);
                    if (fields.length != 2) {
                        System.err.println("Ignoring malformed remembered-login entry.");
                        continue;
                    }
                    try {
                        String portal = normalizeLoginPortal(new String(
                                Base64.getUrlDecoder().decode(fields[0]),
                                StandardCharsets.UTF_8));
                        String username = new String(Base64.getUrlDecoder().decode(fields[1]),
                                StandardCharsets.UTF_8).trim();
                        if (username.isEmpty()) continue;
                        List<String> usernames = remembered.computeIfAbsent(
                                portal, ignored -> new ArrayList<>());
                        boolean duplicate = usernames.stream()
                                .anyMatch(existing -> existing.equalsIgnoreCase(username));
                        if (!duplicate) usernames.add(username);
                    } catch (IllegalArgumentException e) {
                        System.err.println("Ignoring invalid remembered-login entry: "
                                + e.getMessage());
                    }
                }
            }
            return remembered;
        }

        public static synchronized void initializeInventory() throws IOException {
            if (!defaultCatalogSeeded) {
                ensureDefaultCatalogData();
            } else {
                initializeInventoryFile();
            }
        }

        private static synchronized void initializeInventoryFile() throws IOException {
            if (!Files.exists(INVENTORY_FILE.toAbsolutePath())) {
                saveInventory(new ArrayList<>());
            }
        }

        public static List<InventoryItem> loadInventory() throws IOException {
            initializeInventory();
            return readInventoryFile();
        }

        private static List<InventoryItem> readInventoryFile() throws IOException {
            List<InventoryItem> inventory = new ArrayList<>();
            try (BufferedReader reader = Files.newBufferedReader(INVENTORY_FILE.toAbsolutePath(),
                    StandardCharsets.UTF_8)) {
                String line;
                int lineNumber = 0;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    if (line.trim().isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split("\\t", -1);
                    if (fields.length < 3 || fields.length > 5) {
                        System.err.println("Ignoring malformed inventory data at line " + lineNumber + ".");
                        continue;
                    }
                    String type = fields[0].trim().toUpperCase();
                    if (!type.equals("U") && !type.equals("R") && !type.equals("F")) {
                        System.err.println("Ignoring malformed inventory data at line " + lineNumber + ".");
                        continue;
                    }
                    String itemName = fields[1].trim();
                    if (itemName.isEmpty()) {
                        System.err.println("Ignoring invalid inventory item at line " + lineNumber + ".");
                        continue;
                    }
                    try {
                        int quantity = Integer.parseInt(fields[2].trim());
                        int minAlert = DEFAULT_MIN_ALERT;
                        if (fields.length == 4) {
                            minAlert = Integer.parseInt(fields[3].trim());
                        } else if (fields.length == 5) {
                            minAlert = Integer.parseInt(fields[3].trim());
                        }
                        BigDecimal unitPrice = fields.length == 5
                                ? new BigDecimal(fields[4].trim()) : BigDecimal.ZERO;
                        if (quantity < 0 || minAlert < 0) {
                            System.err.println("Ignoring negative inventory value at line " + lineNumber + ".");
                            continue;
                        }
                        inventory.add(new InventoryItem(
                                type, itemName, quantity, minAlert, unitPrice));
                    } catch (IllegalArgumentException e) {
                        System.err.println("Ignoring invalid inventory value at line " + lineNumber + ".");
                    }
                }
            }
            return inventory;
        }

        public static synchronized void saveInventory(List<InventoryItem> inventory) throws IOException {
            Path absoluteDataFile = INVENTORY_FILE.toAbsolutePath();
            List<InventoryItem> previousInventory = Files.isRegularFile(absoluteDataFile)
                    ? readInventoryFile() : Collections.<InventoryItem>emptyList();
            Path parent = absoluteDataFile.getParent();
            Files.createDirectories(parent);
            Path temporaryFile = Files.createTempFile(parent, "inventory_data", ".tmp");
            boolean moved = false;
            try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
                writer.write("# Tow Hitch by 5-21 inventory data. Do not edit while the program is running.");
                writer.newLine();
                for (InventoryItem item : inventory) {
                    writer.write(normalizeInventoryType(item.type) + "\t" + item.itemName
                            + "\t" + item.quantity + "\t"
                            + (item.minAlert < 0 ? DEFAULT_MIN_ALERT : item.minAlert)
                            + "\t" + item.unitPrice.toPlainString());
                    writer.newLine();
                }
            }
            try {
                Files.move(temporaryFile, absoluteDataFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
                moved = true;
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, absoluteDataFile, StandardCopyOption.REPLACE_EXISTING);
                moved = true;
            } finally {
                if (!moved) {
                    Files.deleteIfExists(temporaryFile);
                }
            }
            IOException followUpFailure = null;
            try {
                TowHitchCore.appendInventoryStockAlerts(previousInventory, inventory);
            } catch (IOException e) {
                followUpFailure = e;
            }
            try {
                syncCustomerOrderReadiness();
            } catch (IOException e) {
                if (followUpFailure == null) followUpFailure = e;
                else followUpFailure.addSuppressed(e);
            }
            if (followUpFailure != null) {
                throw new IOException("Inventory was saved, but stock alerts or customer order "
                        + "readiness could not be synchronized: "
                        + followUpFailure.getMessage(), followUpFailure);
            }
        }

        public static synchronized void addRawMaterialStock(
                String materialName, int quantity, String actor) throws IOException {
            String normalizedName = materialName == null ? "" : materialName.trim();
            String normalizedActor = actor == null ? "" : actor.trim();
            if (normalizedName.isEmpty()) {
                throw new IllegalArgumentException("Select an Unfinished Good.");
            }
            if (quantity < 1) {
                throw new IllegalArgumentException("Quantity must be at least one.");
            }
            if (normalizedActor.isEmpty()) {
                throw new IllegalArgumentException("An administrator name is required.");
            }

            List<InventoryItem> inventory = loadInventory();
            InventoryItem selected = null;
            int selectedIndex = -1;
            for (int i = 0; i < inventory.size(); i++) {
                InventoryItem item = inventory.get(i);
                if (!"F".equals(item.type)
                        && item.itemName.equalsIgnoreCase(normalizedName)) {
                    selected = item;
                    selectedIndex = i;
                    break;
                }
            }
            if (selected == null) {
                throw new IllegalArgumentException(
                        "The selected Unfinished Good is no longer available.");
            }

            int updatedQuantity;
            try {
                updatedQuantity = Math.addExact(selected.quantity, quantity);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("The resulting stock quantity is too large.", e);
            }
            inventory.set(selectedIndex, new InventoryItem(selected.type,
                    selected.itemName, updatedQuantity, selected.minAlert, selected.unitPrice));
            saveInventory(inventory);
            try {
                appendHistory("Approved stock request: " + quantity + " "
                        + selected.itemName + " requested by " + normalizedActor
                        + " - Added directly to inventory by " + normalizedActor);
            } catch (IOException e) {
                throw new IOException("Stock was added, but the restock history entry "
                        + "could not be saved: " + e.getMessage(), e);
            }
        }

        private static final String HISTORY_ACCOUNT_MARKER = " [account:";

        public static String tagHistoryEntryForAccount(String message, String username,
                                                       String displayName) {
            if (message == null || message.trim().isEmpty()) return message;
            String accountUsername = username == null ? "" : username.trim();
            String accountDisplayName = displayName == null ? "" : displayName.trim();
            if (accountUsername.isEmpty() && accountDisplayName.isEmpty()) return message;
            String cleanMessage = stripHistoryAccountMetadata(message);
            String encodedUsername = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(accountUsername.getBytes(StandardCharsets.UTF_8));
            String encodedDisplayName = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(accountDisplayName.getBytes(StandardCharsets.UTF_8));
            return cleanMessage + HISTORY_ACCOUNT_MARKER + encodedUsername
                    + ":" + encodedDisplayName + "]";
        }

        public static String stripHistoryAccountMetadata(String message) {
            if (message == null) return "";
            int marker = message.lastIndexOf(HISTORY_ACCOUNT_MARKER);
            if (marker >= 0 && message.endsWith("]")) {
                return message.substring(0, marker).trim();
            }
            return message;
        }

        public static boolean historyEntryBelongsToAccount(String message, String username,
                                                           String displayName) {
            if (message == null) return false;
            String accountUsername = username == null ? "" : username.trim();
            String accountDisplayName = displayName == null ? "" : displayName.trim();
            int marker = message.lastIndexOf(HISTORY_ACCOUNT_MARKER);
            if (marker >= 0) {
                if (!message.endsWith("]")) return false;
                String encodedAccount = message.substring(
                        marker + HISTORY_ACCOUNT_MARKER.length(), message.length() - 1);
                int separator = encodedAccount.indexOf(':');
                if (separator < 0) return false;
                try {
                    String storedUsername = new String(Base64.getUrlDecoder().decode(
                            encodedAccount.substring(0, separator)), StandardCharsets.UTF_8);
                    String storedDisplayName = new String(Base64.getUrlDecoder().decode(
                            encodedAccount.substring(separator + 1)), StandardCharsets.UTF_8);
                    if (!storedUsername.isEmpty()) {
                        return !accountUsername.isEmpty()
                                && storedUsername.equalsIgnoreCase(accountUsername);
                    }
                    return sameHistoryAccount(storedDisplayName,
                            accountUsername, accountDisplayName);
                } catch (IllegalArgumentException e) {
                    return false;
                }
            }
            return legacyHistoryEntryBelongsToAccount(
                    stripHistoryAccountMetadata(message), accountUsername, accountDisplayName);
        }

        private static boolean legacyHistoryEntryBelongsToAccount(
                String message, String username, String displayName) {
            String lower = message.toLowerCase(Locale.ROOT);
            if (lower.startsWith("approved stock request:")
                    || lower.startsWith("rejected stock request:")) {
                int requestedBy = lower.indexOf(" requested by ");
                if (requestedBy >= 0) {
                    int end = message.indexOf(" - ", requestedBy);
                    String requester = message.substring(requestedBy + " requested by ".length(),
                            end >= 0 ? end : message.length()).trim();
                    return sameHistoryAccount(requester, username, displayName);
                }
            }
            if (lower.startsWith("requested restock:")) {
                int requestedBy = lower.lastIndexOf("requested by ");
                if (requestedBy >= 0) {
                    return sameHistoryAccount(message.substring(
                            requestedBy + "requested by ".length()).trim(), username, displayName);
                }
            }
            if (lower.startsWith("produced:") || lower.startsWith("deducted:")
                    || lower.startsWith("consumed for ")) {
                int actor = lower.lastIndexOf(" (by ");
                if (actor >= 0 && message.endsWith(")")) {
                    return sameHistoryAccount(message.substring(actor + " (by ".length(),
                            message.length() - 1), username, displayName);
                }
            }
            String[] actorMarkers = {
                "released by ", "cancelled by ", "completed by ", "entered by "
            };
            for (String actorMarker : actorMarkers) {
                int actor = lower.lastIndexOf(actorMarker);
                if (actor >= 0) {
                    return sameHistoryAccount(
                            message.substring(actor + actorMarker.length()).trim(),
                            username, displayName);
                }
            }
            return false;
        }

        private static boolean sameHistoryAccount(String value, String username,
                                                  String displayName) {
            String candidate = value == null ? "" : value.trim();
            if (candidate.isEmpty()) return false;
            return !username.isEmpty() && candidate.equalsIgnoreCase(username)
                    || !displayName.isEmpty() && candidate.equalsIgnoreCase(displayName);
        }

        public static void appendHistoryForAccount(String message, String username,
                                                   String displayName) throws IOException {
            appendHistory(tagHistoryEntryForAccount(message, username, displayName));
        }

        public static void appendHistory(String message) throws IOException {
                if (message == null || message.trim().isEmpty()) {
                    return;
                }
                Path historyFile = Paths.get("history_logs.txt").toAbsolutePath();
                Files.createDirectories(historyFile.getParent());
                String line = java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        + "\t" + message + System.lineSeparator();
                Files.write(historyFile, line.getBytes(StandardCharsets.UTF_8),
                        java.nio.file.StandardOpenOption.CREATE,
                        java.nio.file.StandardOpenOption.APPEND);
            }

            public static synchronized int backfillMaterialConsumptionUsedFor()
                    throws IOException {
                Path historyFile = Paths.get("history_logs.txt").toAbsolutePath();
                if (!Files.isRegularFile(historyFile)) {
                    return 0;
                }
                List<String> lines = Files.readAllLines(historyFile, StandardCharsets.UTF_8);
                List<BackfillLogEntry> productions = new ArrayList<>();
                List<BackfillLogEntry> consumptions = new ArrayList<>();
                for (int index = 0; index < lines.size(); index++) {
                    BackfillLogEntry entry = parseBackfillLogEntry(index, lines.get(index));
                    if (entry == null) {
                        continue;
                    }
                    if (entry.production) {
                        productions.add(entry);
                    } else if (entry.consumption) {
                        consumptions.add(entry);
                    }
                }

                Map<BackfillLogEntry, String> recovered = new LinkedHashMap<>();
                List<BackfillLogEntry> unresolved = new ArrayList<>();
                for (BackfillLogEntry consumption : consumptions) {
                    if (!isMissingUsedFor(consumption.product)) {
                        continue;
                    }
                    String match = matchProducedProduct(consumption, productions);
                    if (match == null) {
                        unresolved.add(consumption);
                    } else {
                        recovered.put(consumption, match);
                    }
                }

                if (!unresolved.isEmpty()) {
                    Map<String, Map<String, Integer>> materialsByBatch =
                            new LinkedHashMap<>();
                    for (BackfillLogEntry consumption : consumptions) {
                        if (consumption.actor.isEmpty() || consumption.timestamp == null
                                || consumption.materials.isEmpty()) {
                            continue;
                        }
                        String batch = backfillBatchKey(consumption);
                        Map<String, Integer> quantities = materialsByBatch.computeIfAbsent(
                                batch, ignored -> new LinkedHashMap<>());
                        for (Map.Entry<String, Integer> material
                                : consumption.materials.entrySet()) {
                            String key = material.getKey().toLowerCase(Locale.ROOT);
                            quantities.put(key, quantities.getOrDefault(key, 0)
                                    + material.getValue());
                        }
                    }
                    Map<String, List<BOMItem>> recipes = loadBOM();
                    for (BackfillLogEntry consumption : unresolved) {
                        if (consumption.timestamp == null || consumption.actor.isEmpty()) {
                            continue;
                        }
                        Map<String, Integer> actual = materialsByBatch.get(
                                backfillBatchKey(consumption));
                        String inferred = inferProductFromBOM(actual, recipes);
                        if (inferred != null) {
                            recovered.put(consumption, inferred);
                        }
                    }
                }

                if (recovered.isEmpty()) {
                    return 0;
                }
                for (Map.Entry<BackfillLogEntry, String> recovery : recovered.entrySet()) {
                    BackfillLogEntry entry = recovery.getKey();
                    String updatedMessage = addUsedForProduct(entry.cleanMessage,
                            recovery.getValue());
                    String accountMetadata = "";
                    int marker = entry.rawMessage.lastIndexOf(HISTORY_ACCOUNT_MARKER);
                    if (marker >= 0 && entry.rawMessage.endsWith("]")) {
                        accountMetadata = " " + entry.rawMessage.substring(marker);
                    }
                    lines.set(entry.index, entry.linePrefix + updatedMessage + accountMetadata);
                }
                Files.write(historyFile, lines, StandardCharsets.UTF_8);
                return recovered.size();
            }

            private static BackfillLogEntry parseBackfillLogEntry(int index, String line) {
                String timestampText = "";
                String linePrefix = "";
                String rawMessage;
                if (line.startsWith("[") && line.contains("] ")) {
                    int end = line.indexOf("] ");
                    timestampText = line.substring(1, end).trim();
                    linePrefix = line.substring(0, end + 2);
                    rawMessage = line.substring(end + 2);
                } else {
                    int separator = line.indexOf('\t');
                    if (separator > 0) {
                        timestampText = line.substring(0, separator).trim();
                        linePrefix = line.substring(0, separator + 1);
                        rawMessage = line.substring(separator + 1);
                    } else {
                        return null;
                    }
                }
                LocalDateTime timestamp = parseHistoryTimestamp(timestampText);
                String cleanMessage = stripHistoryAccountMetadata(rawMessage).trim();
                if (cleanMessage.isEmpty()) {
                    return null;
                }
                BackfillLogEntry entry = new BackfillLogEntry(index, linePrefix,
                        rawMessage, cleanMessage, timestamp);
                String lower = cleanMessage.toLowerCase(Locale.ROOT);
                entry.actor = extractHistoryActor(cleanMessage, rawMessage);
                if (lower.startsWith("produced:")) {
                    entry.production = true;
                    entry.product = parseProducedProduct(
                            cleanMessage.substring("Produced:".length()).trim());
                } else if (lower.startsWith("deducted:")) {
                    entry.consumption = true;
                    parseDeductedMaterial(entry,
                            cleanMessage.substring("Deducted:".length()).trim());
                } else if (lower.startsWith("consumed for ")) {
                    entry.consumption = true;
                    int colon = cleanMessage.indexOf(": ");
                    if (colon > 0) {
                        entry.product = cleanMessage.substring(
                                "Consumed for ".length(), colon).trim();
                        parseLegacyConsumedMaterial(entry,
                                cleanMessage.substring(colon + 2));
                    }
                } else {
                    return null;
                }
                return entry;
            }

            private static LocalDateTime parseHistoryTimestamp(String value) {
                String timestamp = value == null ? "" : value.trim();
                DateTimeFormatter[] formats = {
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                };
                for (DateTimeFormatter format : formats) {
                    try {
                        return LocalDateTime.parse(timestamp, format);
                    } catch (java.time.format.DateTimeParseException ignored) {
                    }
                }
                try {
                    return LocalDateTime.parse(timestamp);
                } catch (java.time.format.DateTimeParseException ignored) {
                    return null;
                }
            }

            private static String extractHistoryActor(String message, String rawMessage) {
                int start = message.lastIndexOf(" (by ");
                if (start >= 0 && message.endsWith(")")) {
                    return message.substring(start + 5, message.length() - 1).trim();
                }
                int marker = rawMessage.lastIndexOf(HISTORY_ACCOUNT_MARKER);
                if (marker >= 0 && rawMessage.endsWith("]")) {
                    String encodedAccount = rawMessage.substring(
                            marker + HISTORY_ACCOUNT_MARKER.length(), rawMessage.length() - 1);
                    int separator = encodedAccount.indexOf(':');
                    if (separator >= 0) {
                        try {
                            return new String(Base64.getUrlDecoder().decode(
                                    encodedAccount.substring(separator + 1)),
                                    StandardCharsets.UTF_8).trim();
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                }
                return "";
            }

            private static String parseProducedProduct(String value) {
                String product = value;
                int actor = product.lastIndexOf(" (by ");
                if (actor >= 0 && product.endsWith(")")) {
                    product = product.substring(0, actor).trim();
                }
                product = product.replaceFirst("^\\d+\\s+", "");
                product = product.replaceFirst("\\s+\\(\\d+\\)$", "");
                return product.trim();
            }

            private static void parseDeductedMaterial(BackfillLogEntry entry, String value) {
                String deduction = value;
                int actor = deduction.lastIndexOf(" (by ");
                if (actor >= 0 && deduction.endsWith(")")) {
                    deduction = deduction.substring(0, actor).trim();
                }
                int usedFor = deduction.indexOf(" - for ");
                if (usedFor >= 0) {
                    entry.product = deduction.substring(usedFor + " - for ".length()).trim();
                    deduction = deduction.substring(0, usedFor).trim();
                }
                java.util.regex.Matcher matcher = java.util.regex.Pattern
                        .compile("^(\\d+)\\s+(.+)$").matcher(deduction);
                if (matcher.matches()) {
                    try {
                        entry.quantity = Integer.parseInt(matcher.group(1));
                        entry.material = matcher.group(2).trim();
                        addBackfillMaterial(entry, entry.material, entry.quantity);
                    } catch (NumberFormatException ignored) {
                        entry.quantity = 0;
                    }
                }
            }

            private static void parseLegacyConsumedMaterial(BackfillLogEntry entry, String value) {
                String actorFree = value;
                int actor = actorFree.lastIndexOf(" (by ");
                if (actor >= 0 && actorFree.endsWith(")")) {
                    actorFree = actorFree.substring(0, actor).trim();
                }
                for (String part : actorFree.split(",\\s*")) {
                    String material = part.trim();
                    java.util.regex.Matcher legacyQuantity = java.util.regex.Pattern
                            .compile("^(.+?)\\s+\\((\\d+)\\)$").matcher(material);
                    java.util.regex.Matcher leadingQuantity = java.util.regex.Pattern
                            .compile("^(\\d+)\\s+(.+)$").matcher(material);
                    try {
                        if (legacyQuantity.matches()) {
                            addBackfillMaterial(entry, legacyQuantity.group(1).trim(),
                                    Integer.parseInt(legacyQuantity.group(2)));
                        } else if (leadingQuantity.matches()) {
                            addBackfillMaterial(entry, leadingQuantity.group(2).trim(),
                                    Integer.parseInt(leadingQuantity.group(1)));
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            private static void addBackfillMaterial(BackfillLogEntry entry, String material,
                    int quantity) {
                if (material == null || material.trim().isEmpty() || quantity <= 0) {
                    return;
                }
                String key = material.trim();
                entry.materials.put(key, entry.materials.getOrDefault(key, 0) + quantity);
                if (entry.material.isEmpty()) {
                    entry.material = key;
                    entry.quantity = quantity;
                }
            }

            private static boolean isMissingUsedFor(String product) {
                if (product == null) {
                    return true;
                }
                String value = product.trim();
                return value.isEmpty() || value.equals("\u2014")
                        || value.equals("\u2013") || value.equals("-");
            }

            private static String matchProducedProduct(BackfillLogEntry consumption,
                    List<BackfillLogEntry> productions) {
                if (consumption.timestamp == null || consumption.actor.isEmpty()) {
                    return null;
                }
                long closestSeconds = Long.MAX_VALUE;
                String closestProduct = null;
                boolean ambiguous = false;
                for (BackfillLogEntry production : productions) {
                    if (production.timestamp == null || production.actor.isEmpty()
                            || !production.actor.equalsIgnoreCase(consumption.actor)
                            || production.product.isEmpty()) {
                        continue;
                    }
                    long seconds = Math.abs(ChronoUnit.SECONDS.between(
                            consumption.timestamp, production.timestamp));
                    if (seconds > 60) {
                        continue;
                    }
                    if (seconds < closestSeconds) {
                        closestSeconds = seconds;
                        closestProduct = production.product;
                        ambiguous = false;
                    } else if (seconds == closestSeconds
                            && !production.product.equalsIgnoreCase(closestProduct)) {
                        ambiguous = true;
                    }
                }
                return ambiguous ? null : closestProduct;
            }

            private static String backfillBatchKey(BackfillLogEntry entry) {
                return entry.timestamp.toString() + "\t" + entry.actor.toLowerCase(Locale.ROOT);
            }

            private static String inferProductFromBOM(Map<String, Integer> actual,
                    Map<String, List<BOMItem>> recipes) {
                if (actual == null || actual.isEmpty()) {
                    return null;
                }
                String match = null;
                for (Map.Entry<String, List<BOMItem>> recipe : recipes.entrySet()) {
                    Map<String, Integer> required = new LinkedHashMap<>();
                    for (BOMItem item : recipe.getValue()) {
                        String key = item.materialName.trim().toLowerCase(Locale.ROOT);
                        required.put(key, required.getOrDefault(key, 0)
                                + item.quantityRequired);
                    }
                    if (required.isEmpty() || required.size() != actual.size()) {
                        continue;
                    }
                    Integer scale = null;
                    boolean matches = true;
                    for (Map.Entry<String, Integer> need : required.entrySet()) {
                        Integer used = actual.get(need.getKey());
                        if (used == null || need.getValue() <= 0
                                || used % need.getValue() != 0) {
                            matches = false;
                            break;
                        }
                        int currentScale = used / need.getValue();
                        if (currentScale < 1
                                || scale != null && scale.intValue() != currentScale) {
                            matches = false;
                            break;
                        }
                        scale = currentScale;
                    }
                    if (matches) {
                        if (match != null) {
                            return null;
                        }
                        match = recipe.getKey();
                    }
                }
                return match;
            }

            private static String addUsedForProduct(String message, String product) {
                if (message.startsWith("Deducted: ")) {
                    int actor = message.lastIndexOf(" (by ");
                    String suffix = actor >= 0 && message.endsWith(")")
                            ? message.substring(actor) : "";
                    String deduction = suffix.isEmpty()
                            ? message.substring("Deducted: ".length())
                            : message.substring("Deducted: ".length(), actor);
                    int existingUsedFor = deduction.indexOf(" - for ");
                    if (existingUsedFor >= 0) {
                        deduction = deduction.substring(0, existingUsedFor).trim();
                    }
                    return "Deducted: " + deduction + " - for " + product + suffix;
                }
                if (message.startsWith("Consumed for ")) {
                    int colon = message.indexOf(": ");
                    if (colon >= 0) {
                        return "Consumed for " + product + message.substring(colon);
                    }
                }
                return message;
            }

            private static final class BackfillLogEntry {
                private final int index;
                private final String linePrefix;
                private final String rawMessage;
                private final String cleanMessage;
                private final LocalDateTime timestamp;
                private String actor = "";
                private String product = "";
                private String material = "";
                private int quantity;
                private final Map<String, Integer> materials = new LinkedHashMap<>();
                private boolean production;
                private boolean consumption;

                private BackfillLogEntry(int index, String linePrefix, String rawMessage,
                        String cleanMessage, LocalDateTime timestamp) {
                    this.index = index;
                    this.linePrefix = linePrefix;
                    this.rawMessage = rawMessage;
                    this.cleanMessage = cleanMessage;
                    this.timestamp = timestamp;
                }
            }

            public static Map<String, List<BOMItem>> loadBOM() throws IOException {
                Map<String, List<BOMItem>> bom = new LinkedHashMap<>();
                Path bomFile = Paths.get("bom_data.txt").toAbsolutePath();
                if (!Files.isRegularFile(bomFile)) {
                    return bom;
                }
                for (String line : Files.readAllLines(bomFile, StandardCharsets.UTF_8)) {
                    if (line.trim().isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split("\\t", -1);
                    if (fields.length != 3) {
                        continue;
                    }
                    try {
                        String product = fields[0].trim();
                        String material = fields[1].trim();
                        int quantity = Integer.parseInt(fields[2].trim());
                        if (!product.isEmpty() && !material.isEmpty() && quantity >= 0) {
                            bom.computeIfAbsent(product, key -> new ArrayList<>())
                                    .add(new BOMItem(material, quantity));
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
                return bom;
            }

            public static synchronized void saveBOM(Map<String, List<BOMItem>> bom) throws IOException {
                Path bomFile = Paths.get("bom_data.txt").toAbsolutePath();
                Files.createDirectories(bomFile.getParent());
                Path temporaryFile = Files.createTempFile(bomFile.getParent(), "bom_data", ".tmp");
                boolean moved = false;
                try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
                    writer.write("# Tow Hitch by 5-21 bill of materials.");
                    writer.newLine();
                    for (Map.Entry<String, List<BOMItem>> entry : bom.entrySet()) {
                        for (BOMItem item : entry.getValue()) {
                            writer.write(entry.getKey() + "\t" + item.materialName
                                    + "\t" + item.quantityRequired);
                            writer.newLine();
                        }
                    }
                }
                try {
                    Files.move(temporaryFile, bomFile, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                    moved = true;
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temporaryFile, bomFile, StandardCopyOption.REPLACE_EXISTING);
                    moved = true;
                } finally {
                    if (!moved) {
                        Files.deleteIfExists(temporaryFile);
                    }
                }
            }

        public static final class StockRequest {
            public final String requestId;
            public final String timestamp;
            public String statusChangedAt;
            public final String requestedBy;
            public final String requestedByUsername;
            public final String materialName;
            public int quantity;
            public final String notes;
            public String status;

            public StockRequest(String requestId, String timestamp, String requestedBy,
                                String materialName, int quantity, String status) {
                this(requestId, timestamp, requestedBy, materialName, quantity, status, "", "");
            }

            public StockRequest(String requestId, String timestamp, String requestedBy,
                                String materialName, int quantity, String status, String notes) {
                this(requestId, timestamp, requestedBy, materialName, quantity, status, notes, "");
            }

            public StockRequest(String requestId, String timestamp, String requestedBy,
                                String materialName, int quantity, String status, String notes,
                                String requestedByUsername) {
                this.requestId = requestId;
                this.timestamp = timestamp;
                this.requestedBy = requestedBy;
                this.requestedByUsername = requestedByUsername == null
                        ? "" : requestedByUsername;
                this.materialName = materialName;
                this.quantity = quantity;
                this.notes = notes == null ? "" : notes;
                this.status = normalizeStockStatus(status);
                this.statusChangedAt = timestamp;
            }

            public String getRequestId() {
                return requestId;
            }

            public String getTimestamp() {
                return timestamp;
            }

            public String getRequestedBy() {
                return requestedBy;
            }

            public String getMaterialName() {
                return materialName;
            }

            public int getQuantity() {
                return quantity;
            }

            public String getStatus() {
                return status;
            }

            public void setStatus(String status) {
                String normalized = normalizeStockStatus(status);
                if (!this.status.equals(normalized)) {
                    this.status = normalized;
                    this.statusChangedAt = LocalDateTime.now().toString();
                }
            }
        }

        public static final class OrderItem {
            public final String productName;
            public final int quantity;
            public final BigDecimal unitPrice;

            public OrderItem(String productName, int quantity, BigDecimal unitPrice) {
                if (productName == null || productName.trim().isEmpty()) {
                    throw new IllegalArgumentException("Order item product name is required.");
                }
                if (quantity < 0) {
                    throw new IllegalArgumentException("Order item quantity must not be negative.");
                }
                if (unitPrice == null || unitPrice.signum() < 0) {
                    throw new IllegalArgumentException("Order item price must not be negative.");
                }
                this.productName = productName.trim();
                this.quantity = quantity;
                this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
            }

            public BigDecimal getSubtotal() {
                return unitPrice.multiply(BigDecimal.valueOf(quantity));
            }
        }

        public static final class CustomerOrder {
            public final String orderId;
            public final String timestamp;
            public final String customerName;
            public final String productName;
            public final int quantity;
            public final String contactNumber;
            public final String pickupDate;
            public final String orderType;
            public final BigDecimal unitPrice;
            public final String vehicleNotes;
            public final List<OrderItem> orderItems;
            public String statusChangedAt;
            public String status;

            public CustomerOrder(String orderId, String timestamp, String customerName,
                                 String productName, int quantity, String status) {
                this(orderId, timestamp, customerName, productName, quantity,
                        "", "", "Walk-In", BigDecimal.ZERO, status);
            }

            public CustomerOrder(String orderId, String timestamp, String customerName,
                                 String productName, int quantity, String contactNumber,
                                 String pickupDate, BigDecimal unitPrice, String status) {
                this(orderId, timestamp, customerName, productName, quantity, contactNumber,
                        pickupDate, "Walk-In", unitPrice, status);
            }

            public CustomerOrder(String orderId, String timestamp, String customerName,
                                 String productName, int quantity, String contactNumber,
                                 String pickupDate, String orderType, BigDecimal unitPrice,
                                 String status) {
                this(orderId, timestamp, customerName, productName, quantity, contactNumber,
                        pickupDate, orderType, unitPrice, status, "");
            }

            public CustomerOrder(String orderId, String timestamp, String customerName,
                                 String productName, int quantity, String contactNumber,
                                 String pickupDate, String orderType, BigDecimal unitPrice,
                                 String status, String vehicleNotes) {
                this(orderId, timestamp, customerName,
                        Collections.singletonList(new OrderItem(
                                productName, quantity, unitPrice)),
                        contactNumber, pickupDate, orderType, status, vehicleNotes);
            }

            public CustomerOrder(String orderId, String timestamp, String customerName,
                                 List<OrderItem> orderItems, String contactNumber,
                                 String pickupDate, String orderType, String status,
                                 String vehicleNotes) {
                if (orderItems == null || orderItems.isEmpty()) {
                    throw new IllegalArgumentException("An order must contain at least one item.");
                }
                this.orderId = orderId;
                this.timestamp = timestamp;
                this.customerName = customerName;
                this.orderItems = Collections.unmodifiableList(
                        new ArrayList<>(orderItems));
                this.productName = summarizeOrderItems(this.orderItems);
                int totalQuantity = 0;
                for (OrderItem item : this.orderItems) {
                    totalQuantity = Math.addExact(totalQuantity, item.quantity);
                }
                this.quantity = totalQuantity;
                this.contactNumber = contactNumber == null ? "" : contactNumber;
                this.pickupDate = pickupDate == null ? "" : pickupDate;
                this.orderType = "ONLINE".equalsIgnoreCase(orderType)
                        ? "Online" : "Walk-In";
                this.unitPrice = this.orderItems.get(0).unitPrice;
                this.vehicleNotes = vehicleNotes == null ? "" : vehicleNotes;
                this.status = normalizeOrderStatus(status);
                this.statusChangedAt = timestamp;
            }

            public BigDecimal getTotalAmount() {
                BigDecimal total = BigDecimal.ZERO;
                for (OrderItem item : orderItems) {
                    total = total.add(item.getSubtotal());
                }
                return total.setScale(2, RoundingMode.HALF_UP);
            }

            private static String summarizeOrderItems(List<OrderItem> items) {
                if (items.size() == 1) {
                    return items.get(0).productName;
                }
                List<String> labels = new ArrayList<>();
                for (OrderItem item : items) {
                    labels.add(item.quantity + "x " + item.productName);
                }
                return String.join(", ", labels);
            }

            public String getOrderId() {
                return orderId;
            }

            public String getTimestamp() {
                return timestamp;
            }

            public String getCustomerName() {
                return customerName;
            }

            public String getProductName() {
                return productName;
            }

            public int getQuantity() {
                return quantity;
            }

            public String getStatus() {
                return status;
            }

            public void setStatus(String status) {
                String normalized = normalizeOrderStatus(status);
                if (!this.status.equals(normalized)) {
                    this.status = normalized;
                    this.statusChangedAt = LocalDateTime.now().toString();
                }
            }
        }

        private static String normalizeStockStatus(String status) {
            if ("APPROVED".equalsIgnoreCase(status)) {
                return "APPROVED";
            }
            if ("REJECTED".equalsIgnoreCase(status)) {
                return "REJECTED";
            }
            if ("CANCELLED".equalsIgnoreCase(status)) {
                return "CANCELLED";
            }
            return "PENDING";
        }

        private static String normalizeOrderStatus(String status) {
            if ("READY".equalsIgnoreCase(status)) {
                return "READY";
            }
            if (isPendingCustomerOrderStatus(status)) {
                return status.trim().toUpperCase(Locale.ROOT);
            }
            if ("RELEASED".equalsIgnoreCase(status)
                    || "COMPLETED".equalsIgnoreCase(status)) {
                return "RELEASED";
            }
            if ("CANCELLED".equalsIgnoreCase(status)) {
                return "CANCELLED";
            }
            return "PENDING";
        }

        public static synchronized void ensureStockRequestsFile() throws IOException {
            Path file = Paths.get("stock_requests.txt").toAbsolutePath();
            if (Files.isRegularFile(file)) {
                return;
            }
            String timestamp = java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            List<StockRequest> seeded = new ArrayList<>();
            seeded.add(new StockRequest("SR-001", timestamp, "Production Staff",
                    "Bolts", 20, "PENDING"));
            seeded.add(new StockRequest("SR-002", timestamp, "Production Staff",
                    "Paint", 10, "PENDING"));
            saveStockRequests(seeded);
        }

        public static List<StockRequest> loadStockRequests() throws IOException {
            ensureStockRequestsFile();
            List<StockRequest> requests = new ArrayList<>();
            Path file = Paths.get("stock_requests.txt").toAbsolutePath();
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split("\\t", -1);
                    if (fields.length < 6 || fields.length > 9) {
                        continue;
                    }
                    try {
                        int quantity = Integer.parseInt(fields[4].trim());
                        if (quantity >= 0) {
                            String notes = fields.length >= 8 && !fields[7].trim().isEmpty()
                                    ? new String(Base64.getUrlDecoder().decode(fields[7].trim()),
                                            StandardCharsets.UTF_8)
                                    : "";
                            String requestedByUsername = fields.length >= 9
                                    && !fields[8].trim().isEmpty()
                                    ? new String(Base64.getUrlDecoder().decode(fields[8].trim()),
                                            StandardCharsets.UTF_8)
                                    : "";
                            StockRequest request = new StockRequest(fields[0].trim(),
                                    fields[1].trim(), fields[2].trim(), fields[3].trim(),
                                    quantity, fields[5].trim(), notes, requestedByUsername);
                            if (fields.length >= 7 && !fields[6].trim().isEmpty()) {
                                request.statusChangedAt = fields[6].trim();
                            }
                            requests.add(request);
                        }
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
            return requests;
        }

        public static synchronized void saveStockRequests(List<StockRequest> requests)
                throws IOException {
            Path file = Paths.get("stock_requests.txt").toAbsolutePath();
            atomicMoveTextFile(file, "stock_requests", writer -> {
                for (StockRequest request : requests) {
                    writer.write(request.requestId + "\t" + request.timestamp + "\t"
                            + request.requestedBy + "\t" + request.materialName + "\t"
                            + request.quantity + "\t" + request.status + "\t"
                            + request.statusChangedAt + "\t"
                            + Base64.getUrlEncoder().withoutPadding().encodeToString(
                                    request.notes.getBytes(StandardCharsets.UTF_8)) + "\t"
                            + Base64.getUrlEncoder().withoutPadding().encodeToString(
                                    request.requestedByUsername.getBytes(StandardCharsets.UTF_8)));
                    writer.newLine();
                }
            });
        }

        public static void addStockRequestListener(Runnable listener) {
            if (listener == null) {
                throw new IllegalArgumentException("A stock request listener is required.");
            }
            stockRequestListeners.addIfAbsent(listener);
        }

        public static void removeStockRequestListener(Runnable listener) {
            if (listener != null) stockRequestListeners.remove(listener);
        }

        private static void notifyListeners() {
            for (Runnable listener : stockRequestListeners) {
                if (SwingUtilities.isEventDispatchThread()) {
                    listener.run();
                } else {
                    SwingUtilities.invokeLater(listener);
                }
            }
        }

        public static synchronized StockRequest findPendingStockRequest(
                String materialName, String staffUsername) throws IOException {
            if (materialName == null || materialName.trim().isEmpty()
                    || staffUsername == null || staffUsername.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "A material name and staff username are required.");
            }
            List<StaffAccount> accounts = loadStaffAccounts();
            StockRequest latest = null;
            for (StockRequest request : loadStockRequests()) {
                if (!"PENDING".equals(request.status)
                        || !request.materialName.equalsIgnoreCase(materialName.trim())
                        || !stockRequestBelongsToStaff(request, staffUsername.trim(), accounts)) {
                    continue;
                }
                if (latest == null || request.statusChangedAt.compareTo(
                        latest.statusChangedAt) > 0) {
                    latest = request;
                }
            }
            return latest;
        }

        public static synchronized StockRequest findActivePendingStockRequest(
                String materialName) throws IOException {
            if (materialName == null || materialName.trim().isEmpty()) {
                throw new IllegalArgumentException("A material name is required.");
            }
            StockRequest latest = null;
            for (StockRequest request : loadStockRequests()) {
                if (!"PENDING".equals(request.status)
                        || !request.materialName.equalsIgnoreCase(materialName.trim())) {
                    continue;
                }
                String requestTime = request.statusChangedAt == null
                        ? request.timestamp : request.statusChangedAt;
                String latestTime = latest == null ? ""
                        : latest.statusChangedAt == null
                                ? latest.timestamp : latest.statusChangedAt;
                if (latest == null || requestTime.compareTo(latestTime) > 0) {
                    latest = request;
                }
            }
            return latest;
        }

        public static synchronized void updatePendingStockRequest(
                String requestId, int newQty, String staffUsername) throws IOException {
            if (newQty <= 0) {
                throw new IllegalArgumentException("Requested quantity must be greater than zero.");
            }
            mutatePendingStockRequest(requestId, staffUsername, newQty, false);
            notifyListeners();
        }

        public static synchronized void cancelPendingStockRequest(
                String requestId, String staffUsername) throws IOException {
            StockRequest request = mutatePendingStockRequest(
                    requestId, staffUsername, 0, true);
            try {
                appendHistoryForAccount("Cancelled stock request: " + request.quantity + " "
                        + request.materialName + " requested by " + request.requestedBy
                        + " - Cancelled by " + request.requestedBy,
                        staffUsername, request.requestedBy);
            } catch (IOException e) {
                notifyListeners();
                throw new IOException(
                        "The request was cancelled, but its archive history could not be saved.",
                        e);
            }
            notifyListeners();
        }

        private static StockRequest mutatePendingStockRequest(
                String requestId, String staffUsername, int newQty, boolean cancel)
                throws IOException {
            if (requestId == null || requestId.trim().isEmpty()
                    || staffUsername == null || staffUsername.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "A request ID and staff username are required.");
            }
            List<StaffAccount> accounts = loadStaffAccounts();
            List<StockRequest> requests = loadStockRequests();
            for (StockRequest request : requests) {
                if (request.requestId.equals(requestId.trim())) {
                    if (!"PENDING".equals(request.status)) {
                        throw new IllegalArgumentException(
                                "Only pending stock requests can be changed.");
                    }
                    if (!stockRequestBelongsToStaff(
                            request, staffUsername.trim(), accounts)) {
                        throw new IllegalArgumentException(
                                "This stock request belongs to another staff account.");
                    }
                    if (cancel) {
                        request.setStatus("CANCELLED");
                    } else {
                        request.quantity = newQty;
                        request.statusChangedAt = LocalDateTime.now().toString();
                    }
                    saveStockRequests(requests);
                    return request;
                }
            }
            throw new IllegalArgumentException("The stock request could not be found.");
        }

        private static boolean stockRequestBelongsToStaff(
                StockRequest request, String staffUsername, List<StaffAccount> accounts) {
            if (request.requestedByUsername != null
                    && !request.requestedByUsername.trim().isEmpty()) {
                return request.requestedByUsername.equalsIgnoreCase(staffUsername);
            }
            if (request.requestedBy.equalsIgnoreCase(staffUsername)) return true;
            for (StaffAccount account : accounts) {
                if (account.username.equalsIgnoreCase(staffUsername)
                        && (request.requestedBy.equalsIgnoreCase(account.displayName)
                                || request.requestedBy.equalsIgnoreCase(account.fullName))) {
                    return true;
                }
            }
            return false;
        }

        public static List<StockRequest> withStockRequestApproval(
                List<StockRequest> requests, String requestId, int approvedQuantity,
                String timestamp) {
            List<StockRequest> updated = new ArrayList<>();
            boolean matched = false;
            StockRequest pendingRemainder = null;
            for (StockRequest request : requests) {
                if (!request.requestId.equals(requestId)) {
                    updated.add(request);
                    continue;
                }
                if (matched || !"PENDING".equals(request.status)
                        || approvedQuantity < 1 || approvedQuantity > request.quantity) {
                    throw new IllegalArgumentException("Invalid stock request approval quantity.");
                }
                matched = true;
                updated.add(new StockRequest(request.requestId, timestamp,
                        request.requestedBy, request.materialName, approvedQuantity, "APPROVED",
                        request.notes, request.requestedByUsername));
                int remainder = request.quantity - approvedQuantity;
                if (remainder > 0) {
                    String remainderId = request.requestId + "-R-"
                            + UUID.randomUUID().toString().substring(0, 8);
                    pendingRemainder = new StockRequest(remainderId, request.timestamp,
                            request.requestedBy, request.materialName, remainder, "PENDING",
                            request.notes, request.requestedByUsername);
                }
            }
            if (!matched) {
                throw new IllegalArgumentException("The pending stock request could not be found.");
            }
            if (pendingRemainder != null) {
                updated.add(pendingRemainder);
            }
            return updated;
        }

        public static synchronized void ensureCustomerOrdersFile() throws IOException {
            Path file = Paths.get("customer_orders.txt").toAbsolutePath();
            if (Files.isRegularFile(file)) {
                return;
            }
            String timestamp = java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            List<CustomerOrder> seeded = new ArrayList<>();
            seeded.add(new CustomerOrder("CO-001", timestamp, "Walk-in Customer",
                    "Cargo Basket", 1, "PENDING"));
            seeded.add(new CustomerOrder("CO-002", timestamp, "Walk-in Customer",
                    "Bike Rack", 1, "PENDING"));
            saveCustomerOrders(seeded);
        }

        public static List<CustomerOrder> loadCustomerOrders() throws IOException {
            ensureCustomerOrdersFile();
            List<CustomerOrder> orders = new ArrayList<>();
            Path file = Paths.get("customer_orders.txt").toAbsolutePath();
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line;
                int lineNumber = 0;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    if (line.trim().isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split("\\t", -1);
                    if (fields.length != 6 && fields.length != 9
                            && fields.length != 10 && fields.length != 11
                            && fields.length != 12 && fields.length != 13) {
                        continue;
                    }
                    try {
                        int quantity = Integer.parseInt(fields[4].trim());
                        if (quantity >= 0) {
                            String contactNumber = fields.length >= 9 ? fields[6].trim() : "";
                            String pickupDate = fields.length >= 9 ? fields[7].trim() : "";
                            String orderType = fields.length >= 10 ? fields[8].trim() : "Walk-In";
                            BigDecimal unitPrice = fields.length >= 9
                                    ? new BigDecimal(fields.length >= 10
                                            ? fields[9].trim() : fields[8].trim())
                                    : BigDecimal.ZERO;
                            String vehicleNotes = fields.length >= 11 ? fields[10].trim() : "";
                            List<OrderItem> items = fields.length >= 12
                                    ? deserializeOrderItems(fields[11])
                                    : new ArrayList<OrderItem>();
                            if (items.isEmpty()
                                    || items.size() == 1
                                            && fields[3].trim().contains(",")
                                            && items.get(0).productName.equalsIgnoreCase(
                                                    fields[3].trim())) {
                                items = parseLegacyOrderItems(
                                        fields[3].trim(), quantity, unitPrice);
                            }
                            CustomerOrder order = new CustomerOrder(fields[0].trim(), fields[1].trim(),
                                    fields[2].trim(), items, contactNumber, pickupDate,
                                    orderType, fields[5].trim(), vehicleNotes);
                            if (fields.length == 13 && !fields[12].trim().isEmpty()) {
                                order.statusChangedAt = fields[12].trim();
                            }
                            orders.add(order);
                        }
                    } catch (IllegalArgumentException e) {
                        System.err.println("Ignoring invalid customer order at line "
                                + lineNumber + ": " + e.getMessage());
                    }
                }
            }
            return orders;
        }

        public static synchronized void saveCustomerOrders(List<CustomerOrder> orders)
                throws IOException {
            Path file = Paths.get("customer_orders.txt").toAbsolutePath();
            atomicMoveTextFile(file, "customer_orders", writer -> {
                for (CustomerOrder order : orders) {
                    writer.write(order.orderId + "\t" + order.timestamp + "\t"
                            + order.customerName + "\t" + order.productName + "\t"
                            + order.quantity + "\t" + order.status + "\t"
                            + order.contactNumber + "\t" + order.pickupDate + "\t"
                            + order.orderType + "\t" + order.unitPrice.toPlainString()
                            + "\t" + order.vehicleNotes.replace('\t', ' ')
                                    .replace('\r', ' ').replace('\n', ' ')
                            + "\t" + serializeOrderItems(order.orderItems));
                    writer.write("\t" + order.statusChangedAt);
                    writer.newLine();
                }
            });
        }

        private static String serializeOrderItems(List<OrderItem> items) {
            List<String> serialized = new ArrayList<>();
            for (OrderItem item : items) {
                String encodedName = Base64.getUrlEncoder().withoutPadding().encodeToString(
                        item.productName.getBytes(StandardCharsets.UTF_8));
                serialized.add(encodedName + ":" + item.quantity + ":"
                        + item.unitPrice.toPlainString());
            }
            return String.join(";", serialized);
        }

        private static List<OrderItem> deserializeOrderItems(String value) {
            List<OrderItem> items = new ArrayList<>();
            if (value == null || value.trim().isEmpty()) {
                return items;
            }
            for (String encoded : value.split(";")) {
                String[] parts = encoded.split(":", -1);
                if (parts.length != 3) {
                    throw new IllegalArgumentException("Invalid stored order item.");
                }
                String name = new String(Base64.getUrlDecoder().decode(parts[0]),
                        StandardCharsets.UTF_8);
                items.add(new OrderItem(name, Integer.parseInt(parts[1]),
                        new BigDecimal(parts[2])));
            }
            return items;
        }

        private static List<OrderItem> parseLegacyOrderItems(
                String productSummary, int fallbackQuantity, BigDecimal unitPrice) {
            List<OrderItem> parsedItems = new ArrayList<>();
            String[] lines = productSummary.split(",", -1);
            for (String line : lines) {
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
                        "^\\s*(\\d+)\\s*[xX\u00D7]\\s+(.+?)\\s*$").matcher(line);
                if (!matcher.matches()) {
                    parsedItems.clear();
                    break;
                }
                int quantity;
                try {
                    quantity = Integer.parseInt(matcher.group(1));
                } catch (NumberFormatException e) {
                    parsedItems.clear();
                    break;
                }
                if (quantity < 1) {
                    parsedItems.clear();
                    break;
                }
                parsedItems.add(new OrderItem(
                        matcher.group(2).trim(), quantity, unitPrice));
            }
            if (parsedItems.isEmpty()) {
                parsedItems.add(new OrderItem(productSummary, fallbackQuantity, unitPrice));
            }
            return parsedItems;
        }

        public static synchronized void syncCustomerOrderReadiness() throws IOException {
            List<InventoryItem> inventory = loadInventory();
            List<CustomerOrder> orders = loadCustomerOrders();
            Map<String, Long> availableByProduct = new HashMap<>();
            for (InventoryItem item : inventory) {
                if ("F".equals(item.type)) {
                    availableByProduct.put(item.itemName.toLowerCase(Locale.ROOT),
                            (long) item.quantity);
                }
            }
            List<CustomerOrder> activeOrders = new ArrayList<>();
            for (CustomerOrder order : orders) {
                if (isActiveCustomerOrderStatus(order.status)) activeOrders.add(order);
            }
            Collections.sort(activeOrders, (left, right) -> {
                String leftTimestamp = left.timestamp == null ? "" : left.timestamp;
                String rightTimestamp = right.timestamp == null ? "" : right.timestamp;
                return leftTimestamp.compareTo(rightTimestamp);
            });
            boolean changed = false;
            for (CustomerOrder order : activeOrders) {
                Map<String, Long> requiredByProduct = new LinkedHashMap<>();
                for (OrderItem orderItem : readinessOrderItems(order)) {
                    String key = orderItem.productName.toLowerCase(Locale.ROOT);
                    requiredByProduct.merge(key, (long) Math.max(0, orderItem.quantity),
                            Long::sum);
                }
                long fulfilledItems = 0;
                long unfulfilledItems = 0;
                for (Map.Entry<String, Long> required : requiredByProduct.entrySet()) {
                    String key = required.getKey();
                    long available = Math.max(0L,
                            availableByProduct.getOrDefault(key, 0L));
                    long fulfilled = Math.min(required.getValue(), available);
                    fulfilledItems += fulfilled;
                    unfulfilledItems += required.getValue() - fulfilled;
                    availableByProduct.put(key, available - fulfilled);
                }
                String nextStatus = unfulfilledItems == 0 ? "READY"
                        : fulfilledItems > 0 ? unfulfilledItems + " PENDING" : "PENDING";
                if (!nextStatus.equals(order.status)) {
                    order.setStatus(nextStatus);
                    changed = true;
                }
            }
            if (changed) {
                saveCustomerOrders(orders);
            }
        }

        private static List<OrderItem> readinessOrderItems(CustomerOrder order) {
            if (order.orderItems != null && !order.orderItems.isEmpty()) {
                return order.orderItems;
            }
            return parseLegacyOrderItems(order.productName, order.quantity, order.unitPrice);
        }

        @FunctionalInterface
        private interface ThrowingBufferedWriterConsumer {
            void accept(BufferedWriter writer) throws IOException;
        }

        private static void atomicMoveTextFile(Path target, String prefix,
                                               ThrowingBufferedWriterConsumer writerAction)
                throws IOException {
            Path parent = target.getParent();
            Files.createDirectories(parent);
            Path temporaryFile = Files.createTempFile(parent, prefix, ".tmp");
            boolean moved = false;
            try (BufferedWriter writer = Files.newBufferedWriter(
                    temporaryFile, StandardCharsets.UTF_8)) {
                writerAction.accept(writer);
            }
            try {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
                moved = true;
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
                moved = true;
            } finally {
                if (!moved) {
                    Files.deleteIfExists(temporaryFile);
                }
            }
        }

            private static String normalizeInventoryType(String type) {
            if (type == null) {
                return "R";
            }
            String normalized = type.trim().toUpperCase();
            return normalized.equals("U") || normalized.equals("F")
                    ? normalized : "R";
        }

        public static ImageIcon loadImageAsset(String assetName) {
            List<Path> candidates = new ArrayList<>();
            Path workspacePath = Paths.get("").toAbsolutePath();
            addAssetCandidates(candidates, workspacePath, assetName);
            try {
                Path codePath = Paths.get(TowHitchCore.class.getProtectionDomain()
                        .getCodeSource().getLocation().toURI()).toAbsolutePath();
                if (Files.isRegularFile(codePath)) {
                    codePath = codePath.getParent();
                }
                addAssetCandidates(candidates, codePath, assetName);
                if (codePath.getParent() != null) {
                    addAssetCandidates(candidates, codePath.getParent(), assetName);
                }
            } catch (java.net.URISyntaxException | SecurityException e) {
                System.err.println("Unable to resolve application directory for UI asset "
                        + assetName + ": " + e.getMessage());
            }

            for (Path candidate : candidates) {
                if (Files.isRegularFile(candidate)) {
                    ImageIcon image = new ImageIcon(candidate.toString());
                    if (image.getIconWidth() > 0 && image.getIconHeight() > 0) {
                        return image;
                    }
                    System.err.println("Unable to decode UI image asset: " + candidate);
                }
            }
            System.err.println("UI image asset not found: " + assetName
                    + " (the login screen will use its fallback artwork).");
            return null;
        }

        public static ImageIcon loadScaledImageAsset(String assetName, int width, int height) {
            ImageIcon original = loadImageAsset(assetName);
            if (original == null) {
                return null;
            }
            Image scaled = original.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        }

        public static ImageIcon loadScaledImageAssetFit(
                String assetName, int maxWidth, int maxHeight) {
            return scaleToFitIcon(loadImageAsset(assetName), maxWidth, maxHeight);
        }

        public static ImageIcon scaleToFitIcon(ImageIcon source, int maxWidth, int maxHeight) {
            if (source == null) {
                return null;
            }
            double scale = Math.min((double) maxWidth / source.getIconWidth(),
                    (double) maxHeight / source.getIconHeight());
            int width = Math.max(1, (int) Math.round(source.getIconWidth() * scale));
            int height = Math.max(1, (int) Math.round(source.getIconHeight() * scale));
            return new ImageIcon(source.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH));
        }

        public static ImageIcon loadTintedIcon(ImageIcon source, int size, Color tint) {
            if (source == null) {
                return null;
            }
            ImageIcon scaled = scaleToFitIcon(source, size, size);
            BufferedImage tinted = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = tinted.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = (size - scaled.getIconWidth()) / 2;
            int y = (size - scaled.getIconHeight()) / 2;
            g.drawImage(scaled.getImage(), x, y, null);
            g.setComposite(java.awt.AlphaComposite.SrcIn);
            g.setColor(tint);
            g.fillRect(0, 0, size, size);
            g.dispose();
            return new ImageIcon(tinted);
        }

        public static void addAssetCandidates(List<Path> candidates, Path directory, String assetName) {
            String lowerName = assetName.toLowerCase(java.util.Locale.ROOT);
            String stem = assetName;
            List<String> names = new ArrayList<>();
            names.add(assetName);
            if (lowerName.endsWith(".png") || lowerName.endsWith(".jpg")
                    || lowerName.endsWith(".jpeg")) {
                int extensionIndex = assetName.lastIndexOf('.');
                stem = assetName.substring(0, extensionIndex);
                names.add(stem + ".png");
                names.add(stem + ".jpg");
                names.add(stem + ".jpeg");
            }
            for (String name : names) {
                Path candidate = directory.resolve(name).normalize();
                if (!candidates.contains(candidate)) {
                    candidates.add(candidate);
                }
            }
        }

        public static ImageIcon loadScaledLoginLogo(String assetName, int size) {
            ImageIcon original = loadImageAsset(assetName);
            if (original == null) {
                return null;
            }
            int imageWidth = original.getIconWidth();
            int imageHeight = original.getIconHeight();
            BufferedImage source = new BufferedImage(imageWidth, imageHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = source.createGraphics();
            graphics.drawImage(original.getImage(), 0, 0, null);
            graphics.dispose();

            int minX = imageWidth;
            int minY = imageHeight;
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < imageHeight; y++) {
                for (int x = 0; x < imageWidth; x++) {
                    if ((source.getRGB(x, y) >>> 24) != 0) {
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                    }
                }
            }

            if (maxX < minX || maxY < minY) {
                Image scaled = original.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
                return new ImageIcon(scaled);
            }

            int cropSize = Math.max(maxX - minX + 1, maxY - minY + 1);
            int cropX = Math.max(0, Math.min(imageWidth - cropSize,
                    (minX + maxX + 1 - cropSize) / 2));
            int cropY = Math.max(0, Math.min(imageHeight - cropSize,
                    (minY + maxY + 1 - cropSize) / 2));
            BufferedImage squareCrop = new BufferedImage(cropSize, cropSize, BufferedImage.TYPE_INT_ARGB);
            Graphics2D cropGraphics = squareCrop.createGraphics();
            cropGraphics.drawImage(source, -cropX, -cropY, null);
            cropGraphics.dispose();
            Image scaled = squareCrop.getScaledInstance(size, size, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        }
    }
