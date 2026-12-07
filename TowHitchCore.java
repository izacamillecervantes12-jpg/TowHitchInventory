import java.awt.Color;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.AWTEvent;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.Path2D;
import java.awt.event.AWTEventListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusEvent;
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
import java.util.function.Predicate;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import java.awt.CardLayout;
import javax.swing.border.CompoundBorder;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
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
import javax.swing.plaf.basic.BasicScrollBarUI;

public final class TowHitchCore {
    public static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    private static final DateTimeFormatter SMART_DATE_CURRENT =
            DateTimeFormatter.ofPattern("MMM d '|' h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter SMART_DATE_PAST =
            DateTimeFormatter.ofPattern("MMM d, yyyy '|' h:mm a", Locale.ENGLISH);

    public static final Path USERS_FILE = Paths.get("users.txt");
    public static final Path STAFF_ACCOUNTS_FILE = Paths.get("staff_accounts.txt");
    public static final Path INVENTORY_FILE = Paths.get("inventory_data.txt");
    public static final Path TRASH_FILE = Paths.get("trash_bin.txt");
    public static final Path INVENTORY_ALERTS_FILE = Paths.get("inventory_alerts.txt");
    public static final Path NOTIFICATION_READS_FILE = Paths.get("notification_reads.txt");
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
        group.add(field);
        group.add(error);
        group.setPreferredSize(new Dimension(336, 51));
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, 51));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(group);
        parent.add(javax.swing.Box.createVerticalStrut(5));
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
                for (String extension : new String[] {".png", ".jpg", ".jpeg", ".webp"}) {
                    if (lowerName.endsWith(extension)) {
                        stem = stem.substring(0, stem.length() - extension.length());
                        break;
                    }
                }
                Path workingDirectory = Paths.get("").toAbsolutePath();
                List<Path> candidates = new ArrayList<>();
                for (String extension : new String[] {".png", ".jpg", ".jpeg", ".webp"}) {
                    candidates.add(workingDirectory.resolve(stem + extension));
                }
                candidates.add(workingDirectory.resolve(stem));

                BufferedImage source = null;
                for (Path candidate : candidates) {
                    if (!Files.isRegularFile(candidate)) {
                        continue;
                    }
                    try {
                        source = ImageIO.read(candidate.toFile());
                    } catch (IOException e) {
                        System.err.println("Unable to decode UI icon " + candidate + ": "
                                + e.getMessage());
                    }
                    if (source != null) {
                        break;
                    }
                    System.err.println("Unsupported or invalid UI icon: " + candidate);
                }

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

                Image scaled = source.getScaledInstance(size, size, Image.SCALE_SMOOTH);
                ImageIcon scaledIcon = new ImageIcon(scaled);
                BufferedImage scaledPixels = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = scaledPixels.createGraphics();
                graphics.drawImage(scaledIcon.getImage(), 0, 0, null);
                graphics.dispose();
                applyIconTint(scaledPixels, tintColor, !hasTransparency(source));
                tinted = scaledPixels;
                return new ImageIcon(tinted);
            }

            private static boolean hasTransparency(BufferedImage image) {
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        if ((image.getRGB(x, y) >>> 24) < 255) {
                            return true;
                        }
                    }
                }
                return false;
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
                            int luminance = (red * 299 + green * 587 + blue * 114) / 1000;
                            alpha = alpha * (255 - luminance) / 255;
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

    public static void showCustomerOrderWizard(Component parent, ThemeController theme,
                                               Predicate<List<CustomerOrder>> onSubmit)
            throws IOException {
        List<InventoryItem> inventory = loadInventory();
        List<String> productNames = new ArrayList<>();
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        for (InventoryItem item : inventory) {
            if ("F".equals(item.type)) {
                productNames.add(item.itemName);
                prices.put(item.itemName.toLowerCase(Locale.ROOT), item.unitPrice);
            }
        }
        java.awt.Window owner = parent instanceof java.awt.Window
                ? (java.awt.Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Customer Order",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        RoundedPanel surface = new RoundedPanel(18);
        surface.setBackground(theme.panel());
        surface.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder.RoundedShadowBorder(theme.isDark()
                        ? new Color(0x383C45) : new Color(0xDCD8CE), 18, false),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));
        surface.setLayout(new BoxLayout(surface, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("New Customer Order");
        heading.setFont(new Font("SansSerif", Font.BOLD, 18));
        heading.setForeground(theme.text());
        JPanel headingRow = new JPanel(new BorderLayout());
        headingRow.setOpaque(false);
        headingRow.add(heading, BorderLayout.CENTER);
        JButton close = new JButton() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isRollover()
                        ? theme.text() : theme.secondaryText());
                g.setStroke(new java.awt.BasicStroke(1.8f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int centerX = getWidth() / 2;
                int centerY = getHeight() / 2;
                g.draw(new java.awt.geom.Line2D.Float(
                        centerX - 4, centerY - 4, centerX + 4, centerY + 4));
                g.draw(new java.awt.geom.Line2D.Float(
                        centerX + 4, centerY - 4, centerX - 4, centerY + 4));
                g.dispose();
            }
        };
        close.setToolTipText("Close");
        close.setFocusable(false);
        close.setContentAreaFilled(false);
        close.setBorderPainted(false);
        close.setPreferredSize(new Dimension(32, 32));
        close.addActionListener(event -> dialog.dispose());
        headingRow.add(close, BorderLayout.EAST);
        headingRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        headingRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        surface.add(headingRow);
        surface.add(javax.swing.Box.createVerticalStrut(6));

        CardLayout cardLayout = new CardLayout();
        JPanel steps = new JPanel(cardLayout);
        steps.setOpaque(false);
        RoundedTextField customer = new RoundedTextField("Enter customer name", 20, theme);
        RoundedTextField contact = new RoundedTextField("Enter contact number", 20, theme);
        SearchableItemDropdown orderType = new SearchableItemDropdown(
                java.util.Arrays.asList("Walk-In", "Online"), "Walk-In", theme);
        JPanel customerStep = new JPanel();
        customerStep.setOpaque(false);
        customerStep.setLayout(new BoxLayout(customerStep, BoxLayout.Y_AXIS));
        JLabel customerError = addWizardField(customerStep, "Customer Name", customer, theme);
        JLabel contactError = addWizardField(customerStep, "Contact Number", contact, theme);
        addWizardField(customerStep, "Order Type", orderType, theme);
        clearValidationOnChange(customer, customerError);
        clearValidationOnChange(contact, contactError);

        JPanel orderStep = new JPanel();
        orderStep.setOpaque(false);
        orderStep.setLayout(new java.awt.GridBagLayout());
        JPanel itemRows = new JPanel();
        itemRows.setOpaque(false);
        itemRows.setLayout(new BoxLayout(itemRows, BoxLayout.Y_AXIS));
        JScrollPane itemScroll = new JScrollPane(itemRows);
        itemScroll.setBorder(BorderFactory.createEmptyBorder());
        itemScroll.setOpaque(false);
        itemScroll.getViewport().setOpaque(false);
        itemScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        itemScroll.setPreferredSize(new Dimension(357, 48));
        itemScroll.setMinimumSize(new Dimension(357, 48));
        itemScroll.setMaximumSize(new Dimension(357, 96));
        JLabel productNameLabel = new JLabel("Product Name");
        productNameLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        productNameLabel.setForeground(theme.text());
        productNameLabel.setPreferredSize(new Dimension(145, 32));
        productNameLabel.setMaximumSize(new Dimension(145, 32));
        java.awt.GridBagConstraints grid = new java.awt.GridBagConstraints();
        grid.fill = java.awt.GridBagConstraints.NONE;
        grid.anchor = java.awt.GridBagConstraints.WEST;
        grid.gridx = 0;
        grid.gridy = 0;
        grid.insets = new Insets(0, 0, 6, 18);
        orderStep.add(productNameLabel, grid);
        grid.gridx = 1;
        grid.insets = new Insets(0, 0, 6, 0);
        orderStep.add(itemScroll, grid);

        JButton addItem = new JButton("+ Add Item");
        addItem.setFont(FONT_BODY);
        addItem.setForeground(theme.primaryButton());
        addItem.setContentAreaFilled(false);
        addItem.setBorderPainted(false);
        addItem.setFocusPainted(false);
        grid.gridx = 1;
        grid.gridy = 1;
        grid.insets = new Insets(0, 0, 14, 0);
        orderStep.add(addItem, grid);

        RoundedTextField pickup = new RoundedTextField("YYYY-MM-DD", 20, theme);
        JLabel pickupLabel = new JLabel("Pickup Schedule Date");
        pickupLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        pickupLabel.setForeground(theme.text());
        pickupLabel.setPreferredSize(new Dimension(145, 32));
        pickupLabel.setMaximumSize(new Dimension(145, 32));
        grid.gridx = 0;
        grid.gridy = 2;
        grid.insets = new Insets(0, 0, 12, 18);
        orderStep.add(pickupLabel, grid);
        Dimension pickupSize = new Dimension(160, 32);
        pickup.setPreferredSize(pickupSize);
        pickup.setMinimumSize(pickupSize);
        pickup.setMaximumSize(pickupSize);
        grid.gridx = 1;
        grid.insets = new Insets(0, 0, 12, 0);
        orderStep.add(pickup, grid);
        JLabel pickupError = createWizardValidationLabel();
        grid.gridx = 1;
        grid.gridy = 3;
        grid.insets = new Insets(0, 0, 4, 0);
        orderStep.add(pickupError, grid);
        clearValidationOnChange(pickup, pickupError);
        JLabel total = new JLabel("Total: " + formatPrice(BigDecimal.ZERO));
        total.setFont(new Font("SansSerif", Font.BOLD, 14));
        total.setForeground(theme.text());
        grid.gridx = 1;
        grid.gridy = 4;
        grid.anchor = java.awt.GridBagConstraints.EAST;
        grid.insets = new Insets(0, 0, 0, 0);
        orderStep.add(total, grid);

        List<OrderLineInput> orderLines = new ArrayList<>();
        Runnable fitOrderStep = () -> {
            orderStep.revalidate();
            int height = Math.max(161, orderStep.getPreferredSize().height);
            Dimension stepSize = new Dimension(520, height);
            steps.setPreferredSize(stepSize);
            steps.setMinimumSize(stepSize);
            steps.setMaximumSize(stepSize);
            if (dialog.isVisible()) {
                dialog.pack();
                dialog.setLocationRelativeTo(parent);
            }
        };
        Runnable refreshDeleteButtons = () -> {
            for (OrderLineInput line : orderLines) {
                line.deleteButton.setVisible(orderLines.size() > 1);
            }
        };
        Runnable updateTotal = () -> {
            BigDecimal sum = BigDecimal.ZERO;
            for (OrderLineInput line : orderLines) {
                BigDecimal price = prices.get(line.product.getText().trim()
                        .toLowerCase(Locale.ROOT));
                if (price == null) continue;
                try {
                    sum = sum.add(price.multiply(BigDecimal.valueOf(line.quantity.getValue())));
                } catch (IllegalArgumentException ignored) {
                    // Invalid in-progress quantities are excluded until corrected.
                }
            }
            total.setText("Total: " + formatPrice(sum));
        };
        Runnable addOrderLine = () -> {
            OrderLineInput line = new OrderLineInput(productNames, theme);
            orderLines.add(line);
            JPanel row = new JPanel(new BorderLayout(6, 0));
            row.setOpaque(false);
            row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
            line.product.setPreferredSize(new Dimension(210, 32));
            line.product.setMinimumSize(new Dimension(210, 32));
            line.product.setMaximumSize(new Dimension(210, 32));
            line.quantity.setPreferredWidth(105);
            line.quantity.setPreferredSize(new Dimension(105, 32));
            line.quantity.setMinimumSize(new Dimension(105, 32));
            line.quantity.setMaximumSize(new Dimension(105, 32));
            row.setMinimumSize(new Dimension(0, 32));
            row.setPreferredSize(new Dimension(357, 32));
            row.setMaximumSize(new Dimension(357, 48));
            row.add(line.product);
            row.add(Box.createHorizontalStrut(8));
            row.add(line.quantity);
            row.add(Box.createHorizontalStrut(6));
            line.deleteButton.setPreferredSize(new Dimension(28, 28));
            line.deleteButton.setMinimumSize(new Dimension(28, 28));
            line.deleteButton.setMaximumSize(new Dimension(28, 28));
            row.add(line.deleteButton);
            JPanel productEntry = new JPanel();
            productEntry.setOpaque(false);
            productEntry.setLayout(new BoxLayout(productEntry, BoxLayout.Y_AXIS));
            line.product.setAlignmentX(Component.LEFT_ALIGNMENT);
            line.productError.setAlignmentX(Component.LEFT_ALIGNMENT);
            productEntry.add(line.productError);
            JPanel rowGroup = new JPanel();
            rowGroup.setOpaque(false);
            rowGroup.setLayout(new BoxLayout(rowGroup, BoxLayout.Y_AXIS));
            rowGroup.add(row);
            rowGroup.add(productEntry);
            rowGroup.add(line.quantityError);
            line.deleteButton.addActionListener(event -> {
                if (orderLines.size() <= 1) return;
                orderLines.remove(line);
                itemRows.remove(rowGroup);
                refreshDeleteButtons.run();
                Dimension rowArea = new Dimension(357,
                        Math.min(2, orderLines.size()) * 48);
                itemScroll.setPreferredSize(rowArea);
                itemScroll.setMinimumSize(rowArea);
                itemRows.revalidate();
                itemRows.repaint();
                orderStep.revalidate();
                orderStep.repaint();
                fitOrderStep.run();
                updateTotal.run();
            });
            line.product.getTextField().getDocument().addDocumentListener(
                    new DocumentListener() {
                        @Override public void insertUpdate(DocumentEvent event) {
                            clearValidation(line.productError);
                            updateTotal.run();
                        }
                        @Override public void removeUpdate(DocumentEvent event) {
                            clearValidation(line.productError);
                            updateTotal.run();
                        }
                        @Override public void changedUpdate(DocumentEvent event) {
                            clearValidation(line.productError);
                            updateTotal.run();
                        }
                    });
            line.quantity.getTextField().getDocument().addDocumentListener(
                    new DocumentListener() {
                        @Override public void insertUpdate(DocumentEvent event) {
                            clearValidation(line.quantityError);
                            updateTotal.run();
                        }
                        @Override public void removeUpdate(DocumentEvent event) {
                            clearValidation(line.quantityError);
                            updateTotal.run();
                        }
                        @Override public void changedUpdate(DocumentEvent event) {
                            clearValidation(line.quantityError);
                            updateTotal.run();
                        }
                    });
            itemRows.add(rowGroup);
            refreshDeleteButtons.run();
            Dimension rowArea = new Dimension(357, Math.min(2, orderLines.size()) * 48);
            itemScroll.setPreferredSize(rowArea);
            itemScroll.setMinimumSize(rowArea);
            itemRows.revalidate();
            itemRows.repaint();
            orderStep.revalidate();
            orderStep.repaint();
            fitOrderStep.run();
        };
        addItem.addActionListener(event -> addOrderLine.run());
        addOrderLine.run();
        steps.add(customerStep, "customer");
        steps.add(orderStep, "order");
        Dimension stepSize = new Dimension(420,
                Math.max(150, customerStep.getPreferredSize().height));
        steps.setPreferredSize(stepSize);
        steps.setMinimumSize(stepSize);
        steps.setMaximumSize(stepSize);
        steps.setAlignmentX(Component.LEFT_ALIGNMENT);
        surface.add(steps);

        JPanel customerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        customerActions.setOpaque(false);
        JPanel orderActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        orderActions.setOpaque(false);
        RoundedButton cancel = new RoundedButton("Cancel", theme.input(), theme.text(), 12, theme);
        RoundedButton next = new RoundedButton("Next \u2192",
                theme.primaryButton(), Color.WHITE, 12, theme);
        cancel.addActionListener(event -> dialog.dispose());
        next.addActionListener(event -> {
            boolean valid = true;
            if (customer.getText().trim().isEmpty()) {
                showValidation(customerError, "Please enter customer name");
                valid = false;
            } else {
                clearValidation(customerError);
            }
            if (contact.getText().trim().isEmpty()) {
                showValidation(contactError, "Please enter contact number");
                valid = false;
            } else {
                clearValidation(contactError);
            }
            if (!valid) return;
            heading.setText(customer.getText().trim() + " (Customer)");
            cardLayout.show(steps, "order");
            Dimension orderSize = new Dimension(520,
                    Math.max(161, orderStep.getPreferredSize().height));
            steps.setPreferredSize(orderSize);
            steps.setMinimumSize(orderSize);
            steps.setMaximumSize(orderSize);
            customerActions.setVisible(false);
            orderActions.setVisible(true);
            dialog.pack();
            dialog.setLocationRelativeTo(parent);
        });
        customerActions.add(cancel);
        customerActions.add(next);
        RoundedButton back = new RoundedButton("\u2190 Back", theme.input(), theme.text(), 12, theme);
        RoundedButton place = new RoundedButton("Place Order",
                theme.primaryButton(), Color.WHITE, 12, theme);
        back.addActionListener(event -> {
            cardLayout.show(steps, "customer");
            Dimension customerSize = new Dimension(420,
                    Math.max(150, customerStep.getPreferredSize().height));
            steps.setPreferredSize(customerSize);
            steps.setMinimumSize(customerSize);
            steps.setMaximumSize(customerSize);
            heading.setText("New Customer Order");
            orderActions.setVisible(false);
            customerActions.setVisible(true);
            dialog.pack();
            dialog.setLocationRelativeTo(parent);
        });
        place.addActionListener(event -> {
            String pickupDate = pickup.getText().trim();
            boolean valid = true;
            try {
                LocalDate.parse(pickupDate);
            } catch (java.time.format.DateTimeParseException e) {
                showValidation(pickupError, "Enter pickup date as YYYY-MM-DD");
                valid = false;
            }
            if (pickupDate.isEmpty()) {
                showValidation(pickupError, "Enter pickup date as YYYY-MM-DD");
                valid = false;
            } else if (valid) {
                clearValidation(pickupError);
            }
            for (OrderLineInput line : orderLines) {
                String product = line.product.getText().trim();
                if (!prices.containsKey(product.toLowerCase(Locale.ROOT))) {
                    showValidation(line.productError, "Please select a product");
                    valid = false;
                } else {
                    clearValidation(line.productError);
                }
                try {
                    if (line.quantity.getValue() < 1) {
                        showValidation(line.quantityError, "Quantity must be at least 1");
                        valid = false;
                    } else {
                        clearValidation(line.quantityError);
                    }
                } catch (IllegalArgumentException e) {
                    showValidation(line.quantityError, "Enter a valid quantity");
                    valid = false;
                }
            }
            if (!valid || orderLines.isEmpty()) return;

            List<OrderItem> submittedItems = new ArrayList<>();
            for (OrderLineInput line : orderLines) {
                String product = line.product.getText().trim();
                BigDecimal price = prices.get(product.toLowerCase(Locale.ROOT));
                int count = line.quantity.getValue();
                submittedItems.add(new OrderItem(product, count, price));
            }
            List<CustomerOrder> orders = Collections.singletonList(new CustomerOrder(
                    "CO-" + UUID.randomUUID().toString().substring(0, 8)
                            .toUpperCase(Locale.ROOT),
                    LocalDateTime.now().toString(), customer.getText().trim(),
                    submittedItems, contact.getText().trim(), pickupDate,
                    orderType.getText().trim(), "PENDING", ""));
            if (onSubmit.test(orders)) dialog.dispose();
        });
        orderActions.add(back);
        orderActions.add(place);
        orderActions.setVisible(false);
        surface.add(javax.swing.Box.createVerticalStrut(6));
        surface.add(customerActions);
        surface.add(orderActions);
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder());
        root.add(surface, BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private static JLabel addWizardField(JPanel parent, String label, JComponent input,
                                         ThemeController theme) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        JLabel caption = new JLabel(label);
        caption.setFont(FONT_BODY);
        caption.setForeground(theme.secondaryText());
        caption.setPreferredSize(new Dimension(160, 32));
        row.add(caption, BorderLayout.WEST);
        Dimension inputSize = new Dimension(240, 32);
        input.setPreferredSize(inputSize);
        input.setMinimumSize(inputSize);
        input.setMaximumSize(inputSize);
        row.add(input, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel validation = createWizardValidationLabel();
        validation.setBorder(BorderFactory.createEmptyBorder(0, 172, 0, 0));
        group.add(row);
        group.add(validation);
        group.setPreferredSize(new Dimension(420, 53));
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, 53));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(group);
        return validation;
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

    private static final class OrderLineInput {
        final SearchableItemDropdown product;
        final RoundedBorder.QuantityStepper quantity;
        final JLabel productError;
        final JLabel quantityError;
        final JButton deleteButton;

        OrderLineInput(List<String> products, ThemeController theme) {
            product = new SearchableItemDropdown(
                    products, "", "Enter Product Order", theme);
            quantity = new RoundedBorder.QuantityStepper(1, 1, 1000000, theme);
            productError = createWizardValidationLabel();
            quantityError = createWizardValidationLabel();
            quantityError.setPreferredSize(new Dimension(92, 15));
            deleteButton = new TrashIconButton(theme, 28);
        }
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
        public final String deletedAtIso;

        public TrashEntry(String id, String category, String itemName, int quantity,
                          int minAlert, String extraData, String deletedBy, String deletedAtIso) {
            this.id = id;
            this.category = category;
            this.itemName = itemName;
            this.quantity = quantity;
            this.minAlert = minAlert;
            this.extraData = extraData == null ? "" : extraData;
            this.deletedBy = deletedBy;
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
            if (fields.length != 8) {
                System.err.println("Ignoring malformed trash data at line " + (lineNumber + 1) + ".");
                continue;
            }
            try {
                LocalDateTime deletedAt = LocalDateTime.parse(fields[7]);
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
                        fields[5], fields[6], fields[7]));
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
                            + entry.deletedBy + "\t" + entry.deletedAtIso);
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
        List<TrashEntry> entries = loadTrash();
        String timestamp = LocalDateTime.now().toString();
        entries.add(new TrashEntry(UUID.randomUUID().toString(), category, itemName, quantity,
                minAlert, extraData, deletedBy, timestamp));
        saveTrash(entries);
    }

    public static synchronized void removeFromTrash(String id) throws IOException {
        List<TrashEntry> entries = loadTrash();
        entries.removeIf(entry -> entry.id.equals(id));
        saveTrash(entries);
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
                if ("PENDING".equals(order.status) || "READY".equals(order.status)) {
                    notifications.add(new SystemNotification(
                            "order:" + order.orderId + ":NEW",
                            "<html><b>Order #" + notificationEntity(order.orderId)
                                    + "</b> \u2014 <b>"
                                    + notificationEntity(order.customerName)
                                    + "</b> placed a new order for <b>"
                                    + notificationEntity(order.productName) + "</b>.</html>",
                            new Color(0x536A86), "order", order.timestamp));
                } else if ("COMPLETED".equals(order.status)
                        || "CANCELLED".equals(order.status)) {
                    notifications.add(new SystemNotification(
                            "order:" + order.orderId + ":" + order.status,
                            "<html><b>Order #" + notificationEntity(order.orderId) + "</b>"
                                    + " for <b>" + notificationEntity(order.customerName)
                                    + "</b> was "
                                    + ("COMPLETED".equals(order.status)
                                            ? "released." : "cancelled.")
                                    + "</html>",
                            new Color(0x536A86), "order", order.statusChangedAt));
                }
            } else if ("CUSTOMER".equals(role)
                    && order.customerName.equalsIgnoreCase(customerName)
                    && ("COMPLETED".equals(order.status) || "CANCELLED".equals(order.status))) {
                notifications.add(new SystemNotification(
                        "order:" + order.orderId + ":" + order.status,
                        "<html>Your order for <b>" + order.quantity + "x "
                                + notificationEntity(order.productName) + "</b> was "
                                + ("COMPLETED".equals(order.status) ? "confirmed." : "cancelled.")
                                + "</html>",
                        new Color(0x536A86), "order", order.statusChangedAt));
            }
        }
        Map<String, Set<String>> readState = loadNotificationReadState();
        for (SystemNotification notification : notifications) {
            notification.readByUsernames.addAll(
                    readState.getOrDefault(notification.id, Collections.<String>emptySet()));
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
        String normalizedUsername = normalizeNotificationUsername(username);
        if (normalizedUsername.isEmpty()) {
            throw new IllegalArgumentException("A username is required to persist notification state.");
        }
        Map<String, Set<String>> readState = loadNotificationReadState();
        for (SystemNotification notification : notifications) {
            readState.computeIfAbsent(notification.id, ignored -> new HashSet<>())
                    .add(normalizedUsername);
        }
        saveNotificationReadState(readState);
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
            g.fill(triangle);
            g.setColor(Color.WHITE);
            g.setStroke(new java.awt.BasicStroke(1.7f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.drawLine(10, 6, 10, 12);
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
                inventory.add(new InventoryItem("U", material, 0, DEFAULT_MIN_ALERT));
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
                inventory.add(new InventoryItem("F", product, 0, 3, defaultPrice));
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

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillOval(1, 1, getWidth() - 3, getHeight() - 3);
            g.setColor(new Color(0xDDD7CC));
            g.setStroke(new java.awt.BasicStroke(1.0f));
            g.drawOval(1, 1, getWidth() - 3, getHeight() - 3);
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
            return new Dimension(6, 6);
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
            Color thumb = theme.isDark()
                    ? new Color(0x4B505C) : new Color(0xB8B3A8);
            g.setColor(thumb);
            if (scrollBar.getOrientation() == JScrollBar.HORIZONTAL) {
                int height = 5;
                int y = bounds.y + (bounds.height - height) / 2;
                g.fillRoundRect(bounds.x, y, bounds.width, height, 6, 6);
            } else {
                int width = 5;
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
            try {
                TowHitchCore.appendInventoryStockAlerts(previousInventory, inventory);
            } catch (IOException e) {
                throw new IOException("Inventory was saved, but stock alert notifications "
                        + "could not be persisted: " + e.getMessage(), e);
            }
        }

        public static synchronized void addRawMaterialStock(
                String materialName, int quantity, String actor) throws IOException {
            String normalizedName = materialName == null ? "" : materialName.trim();
            String normalizedActor = actor == null ? "" : actor.trim();
            if (normalizedName.isEmpty()) {
                throw new IllegalArgumentException("Select a raw material.");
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
                        "The selected raw material is no longer available.");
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
            public final String materialName;
            public final int quantity;
            public String status;

            public StockRequest(String requestId, String timestamp, String requestedBy,
                                String materialName, int quantity, String status) {
                this.requestId = requestId;
                this.timestamp = timestamp;
                this.requestedBy = requestedBy;
                this.materialName = materialName;
                this.quantity = quantity;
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
            return "PENDING";
        }

        private static String normalizeOrderStatus(String status) {
            if ("READY".equalsIgnoreCase(status)) {
                return "READY";
            }
            if ("COMPLETED".equalsIgnoreCase(status)) {
                return "COMPLETED";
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
                    if (fields.length != 6 && fields.length != 7) {
                        continue;
                    }
                    try {
                        int quantity = Integer.parseInt(fields[4].trim());
                        if (quantity >= 0) {
                            StockRequest request = new StockRequest(fields[0].trim(),
                                    fields[1].trim(), fields[2].trim(), fields[3].trim(),
                                    quantity, fields[5].trim());
                            if (fields.length == 7 && !fields[6].trim().isEmpty()) {
                                request.statusChangedAt = fields[6].trim();
                            }
                            requests.add(request);
                        }
                    } catch (NumberFormatException ignored) {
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
                            + request.statusChangedAt);
                    writer.newLine();
                }
            });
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
                        request.requestedBy, request.materialName, approvedQuantity, "APPROVED"));
                int remainder = request.quantity - approvedQuantity;
                if (remainder > 0) {
                    String remainderId = request.requestId + "-R-"
                            + UUID.randomUUID().toString().substring(0, 8);
                    pendingRemainder = new StockRequest(remainderId, request.timestamp,
                            request.requestedBy, request.materialName, remainder, "PENDING");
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
                            if (items.isEmpty()) {
                                items.add(new OrderItem(fields[3].trim(), quantity, unitPrice));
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
            Map<String, Long> reservedByProduct = new HashMap<>();
            for (CustomerOrder order : orders) {
                if ("READY".equals(order.status)) {
                    for (OrderItem orderItem : order.orderItems) {
                        String key = orderItem.productName.toLowerCase(Locale.ROOT);
                        reservedByProduct.merge(key, (long) orderItem.quantity, Long::sum);
                    }
                }
            }
            List<CustomerOrder> pending = new ArrayList<>();
            for (CustomerOrder order : orders) {
                if ("PENDING".equals(order.status)) {
                    pending.add(order);
                }
            }
            Collections.sort(pending, Comparator.comparing(order -> order.timestamp));
            boolean changed = false;
            for (CustomerOrder order : pending) {
                boolean canReserve = true;
                Map<String, Long> requiredByProduct = new HashMap<>();
                for (OrderItem orderItem : order.orderItems) {
                    String key = orderItem.productName.toLowerCase(Locale.ROOT);
                    requiredByProduct.merge(key, (long) orderItem.quantity, Long::sum);
                }
                for (Map.Entry<String, Long> required : requiredByProduct.entrySet()) {
                    String key = required.getKey();
                    long available = availableByProduct.getOrDefault(key, 0L);
                    long reserved = reservedByProduct.getOrDefault(key, 0L);
                    if (required.getValue() > available - reserved) {
                        canReserve = false;
                        break;
                    }
                }
                if (canReserve) {
                    order.setStatus("READY");
                    for (Map.Entry<String, Long> required : requiredByProduct.entrySet()) {
                        String key = required.getKey();
                        long reserved = reservedByProduct.getOrDefault(key, 0L);
                        reservedByProduct.put(key, reserved + required.getValue());
                    }
                    changed = true;
                }
            }
            if (changed) {
                saveCustomerOrders(orders);
            }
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
