import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JDialog;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JList;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JScrollBar;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.imageio.ImageIO;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;

public class CustomerApp {
    private static final Color CANVAS = new Color(0xF4F0E8);
    private static final Color CARD = new Color(0xFAF8F4);
    private static final Color PRIMARY = new Color(0x1C1B19);
    private static final Color TOTAL_ACCENT = new Color(22, 163, 74);
    private static final Color PHOTO = new Color(0xEFECE4);
    private static final Color MUTED = new Color(0x77736C);
    private static final Color BORDER = new Color(0xE2DDD3);
    private static final Color DANGER = new Color(0xA63A3A);
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MM-dd-uuuu", Locale.US)
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private static final Pattern ORDER_CODE = Pattern.compile("^CO-(\\d+)$");

    private final TowHitchCore.ThemeController theme = new TowHitchCore.ThemeController();
    private final ImageIcon welcomeBackground =
            TowHitchCore.loadImageAsset("securitybg_light.jpg");
    private final ImageIcon welcomeLogo =
            TowHitchCore.loadImageAsset("sidebar_logo_light.png");
    private final LinkedHashMap<String, CartLine> cart = new LinkedHashMap<>();
    private final Map<String, TowHitchCore.InventoryItem> activeProducts = new HashMap<>();
    private final Map<String, BufferedImage> productImages = new HashMap<>();
    private JFrame frame;
    private JPanel pageHost;
    private JPanel productGrid;
    private JPanel reviewLines;
    private JPanel calendarGrid;
    private JPanel calendarPanel;
    private JPanel receiptPanel;
    private TowHitchCore.RoundedPanel detailsFormPanel;
    private HintField searchField;
    private HintField nameField;
    private HintField contactField;
    private HintField vehicleField;
    private HintField pickupField;
    private JLabel catalogNotice;
    private JLabel reviewTotal;
    private JLabel detailsNotice;
    private JLabel fullNameError;
    private JLabel contactError;
    private JLabel vehicleError;
    private JLabel pickupError;
    private JLabel catalogTotal;
    private JLabel catalogItemCount;
    private JComboBox<String> calendarMonthSelector;
    private JComboBox<Integer> calendarYearSelector;
    private JLabel receiptCountdown;
    private JButton reviewButton;
    private Timer catalogTimer;
    private Timer receiptTimer;
    private Timer calendarAnimationTimer;
    private int receiptSeconds;
    private int calendarNaturalHeight;
    private int calendarCurrentHeight;
    private boolean calendarExpanded;
    private YearMonth calendarMonth = YearMonth.now();
    private LocalDate selectedPickupDate;
    private boolean updatingCalendarSelectors;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CustomerApp().start());
    }

    private static final class WelcomeBackgroundPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final ImageIcon background;

        private WelcomeBackgroundPanel(ImageIcon background) {
            this.background = background;
            setBackground(CANVAS);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (background == null || background.getIconWidth() <= 0
                    || background.getIconHeight() <= 0) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.max((double) getWidth() / background.getIconWidth(),
                    (double) getHeight() / background.getIconHeight());
            int width = (int) Math.ceil(background.getIconWidth() * scale);
            int height = (int) Math.ceil(background.getIconHeight() * scale);
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;
            g.drawImage(background.getImage(), x, y, width, height, this);
            g.dispose();
        }
    }

    private static final class ProductPhotoPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final BufferedImage image;
        private final String fallbackLabel;

        private ProductPhotoPanel(BufferedImage image, String fallbackLabel) {
            this.image = image;
            this.fallbackLabel = fallbackLabel;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setColor(PHOTO);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g.setColor(BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            if (image != null) {
                Graphics2D imageGraphics = (Graphics2D) g.create();
                imageGraphics.clip(new RoundRectangle2D.Double(
                        1, 1, getWidth() - 2, getHeight() - 2, 18, 18));
                double scale = Math.min((double) (getWidth() - 8) / image.getWidth(),
                        (double) (getHeight() - 8) / image.getHeight());
                int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
                int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
                int x = (getWidth() - width) / 2;
                int y = (getHeight() - height) / 2;
                imageGraphics.drawImage(image, x, y, width, height, null);
                imageGraphics.dispose();
            } else {
                int cx = getWidth() / 2;
                int cy = Math.max(28, getHeight() / 2 - 7);
                g.setColor(new Color(0xB8B1A5));
                g.setStroke(new java.awt.BasicStroke(2.0f,
                        java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawRoundRect(cx - 25, cy - 13, 50, 26, 10, 10);
                g.drawLine(cx - 15, cy + 14, cx - 15, cy + 20);
                g.drawLine(cx + 15, cy + 14, cx + 15, cy + 20);
                g.drawLine(cx - 22, cy + 20, cx + 22, cy + 20);
                g.drawOval(cx - 6, cy - 6, 12, 12);
                g.setFont(new Font("SansSerif", Font.PLAIN, 10));
                java.awt.FontMetrics metrics = g.getFontMetrics();
                g.drawString(fallbackLabel, (getWidth() - metrics.stringWidth(fallbackLabel)) / 2,
                        getHeight() - 8);
            }
            g.dispose();
        }
    }

    private static final class DimmedOverlay extends JPanel {
        private static final long serialVersionUID = 1L;

        private DimmedOverlay() {
            setOpaque(false);
            setLayout(new GridBagLayout());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(new Color(0x1C1B19));
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.52f));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class WelcomeOutlinePanel extends JPanel {
        private static final long serialVersionUID = 1L;

        private WelcomeOutlinePanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(22, 36, 36, 36));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(250, 248, 244, 115));
            g.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            g.setColor(new Color(28, 27, 25, 45));
            g.setStroke(new java.awt.BasicStroke(1.5f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            g.dispose();
        }
    }

    private void start() {
        try {
            TowHitchCore.loadInventory();
            TowHitchCore.loadTrash();
            TowHitchCore.loadCustomerOrders();
        } catch (java.io.IOException e) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "Unable to initialize walk-in kiosk data: " + e.getMessage(),
                    "Startup Error", javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }

        frame = new JFrame("TOW HITCH BY 5-21 \u2014 Walk-In Order Form");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1024, 700));
        frame.setSize(1380, 900);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setLocationRelativeTo(null);

        pageHost = new JPanel(new CardLayout());
        pageHost.setBackground(CANVAS);
        pageHost.add(buildWelcomePage(), "WELCOME");
        pageHost.add(buildCatalogPage(), "CATALOG");
        pageHost.add(buildReviewPage(), "REVIEW");
        pageHost.add(buildDetailsPage(), "DETAILS");
        receiptPanel = new JPanel(new BorderLayout());
        receiptPanel.setBackground(CANVAS);
        pageHost.add(receiptPanel, "RECEIPT");
        frame.setContentPane(pageHost);

        refreshCatalog();
        frame.setVisible(true);
        catalogTimer = new Timer(5000, event -> refreshCatalog());
        catalogTimer.start();
        showPage("WELCOME");
    }

    private JPanel buildWelcomePage() {
        WelcomeBackgroundPanel page = new WelcomeBackgroundPanel(welcomeBackground);
        page.setLayout(new GridBagLayout());
        WelcomeOutlinePanel content = new WelcomeOutlinePanel();
        JLabel title = textLabel("Welcome, Customer", 32, true, PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel prompt = textLabel(
                "Order your car accessories at Tow Hitch by 5-21",
                14, false, new Color(0x78726A));
        prompt.setFont(new Font("SansSerif", Font.PLAIN, 14).deriveFont(14.5f));
        prompt.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel logo = new JLabel("", SwingConstants.CENTER);
        if (welcomeLogo != null) {
            BufferedImage croppedLogo = cropTransparentLogoMargins(welcomeLogo);
            logo.setIcon(TowHitchCore.scaleToFitIcon(
                    new ImageIcon(croppedLogo), 210, 92));
        }
        logo.setPreferredSize(new Dimension(210, 120));
        logo.setMinimumSize(new Dimension(210, 120));
        logo.setMaximumSize(new Dimension(210, 120));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setVerticalAlignment(SwingConstants.CENTER);
        RoundedActionButton begin = primaryButton(
                "Start Order Form", 285, 50);
        begin.setBackground(new Color(0x181715));
        begin.setFont(new Font("SansSerif", Font.BOLD, 15));
        begin.putClientProperty("cornerArc", Integer.valueOf(12));
        begin.setAlignmentX(Component.CENTER_ALIGNMENT);
        begin.addActionListener(event -> showPage("CATALOG"));

        content.add(logo);
        content.add(Box.createVerticalStrut(0));
        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(prompt);
        content.add(Box.createVerticalGlue());
        content.add(begin);
        Dimension cardSize = new Dimension(466, 514);
        content.setPreferredSize(cardSize);
        content.setMinimumSize(cardSize);
        content.setMaximumSize(cardSize);
        page.add(content);
        return page;
    }

    private BufferedImage cropTransparentLogoMargins(ImageIcon icon) {
        int width = icon.getIconWidth();
        int height = icon.getIconHeight();
        BufferedImage source = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = source.createGraphics();
        graphics.drawImage(icon.getImage(), 0, 0, null);
        graphics.dispose();

        int left = width;
        int top = height;
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((source.getRGB(x, y) >>> 24) != 0) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left || bottom < top) return source;

        BufferedImage cropped = new BufferedImage(
                right - left + 1, bottom - top + 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cropGraphics = cropped.createGraphics();
        cropGraphics.drawImage(source, 0, 0, cropped.getWidth(), cropped.getHeight(),
                left, top, right + 1, bottom + 1, null);
        cropGraphics.dispose();
        return cropped;
    }

    private JPanel buildCatalogPage() {
        WelcomeBackgroundPanel page = new WelcomeBackgroundPanel(welcomeBackground);
        page.setLayout(new BorderLayout());
        page.add(buildCatalogHeader(), BorderLayout.NORTH);

        JPanel catalog = new JPanel(new BorderLayout(0, 15));
        catalog.setOpaque(false);
        catalog.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
        intro.add(textLabel("Choose Your Accessories", 24, true, PRIMARY));
        intro.add(Box.createVerticalStrut(4));
        intro.add(textLabel("Browse the Finished Goods catalog and add items to your order.",
                13, false, MUTED));
        catalogNotice = textLabel(" ", 11, false, DANGER);
        intro.add(catalogNotice);
        catalog.add(intro, BorderLayout.NORTH);

        productGrid = new JPanel(new GridLayout(0, 3, 14, 14));
        productGrid.setOpaque(false);
        catalog.add(createScrollPane(productGrid), BorderLayout.CENTER);
        page.add(catalog, BorderLayout.CENTER);
        page.add(buildKioskBar(), BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildCatalogHeader() {
        JPanel header = new JPanel(new BorderLayout(25, 0));
        header.setBackground(CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(13, 28, 13, 28)));
        JButton brand = new JButton("TOW HITCH BY 5-21");
        brand.setFont(new Font("SansSerif", Font.BOLD, 16));
        brand.setForeground(PRIMARY);
        brand.setHorizontalAlignment(SwingConstants.LEFT);
        brand.setOpaque(false);
        brand.setContentAreaFilled(false);
        brand.setBorderPainted(false);
        brand.setFocusPainted(false);
        brand.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        brand.addActionListener(event -> cancelAndWelcome());
        header.add(brand, BorderLayout.WEST);

        TowHitchCore.RoundedPanel search = roundedPanel(CANVAS, 12);
        search.setLayout(new BorderLayout(10, 0));
        search.setBorder(BorderFactory.createEmptyBorder(0, 13, 0, 13));
        search.add(textLabel("\u2315", 20, false, MUTED), BorderLayout.WEST);
        searchField = new HintField("Search products...", 28);
        searchField.setOpaque(false);
        searchField.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        search.add(searchField, BorderLayout.CENTER);
        search.setPreferredSize(new Dimension(440, 42));
        header.add(search, BorderLayout.CENTER);
        JLabel tag = textLabel("CUSTOMER ORDER FORM", 10, true, MUTED);
        tag.setHorizontalAlignment(SwingConstants.RIGHT);
        header.add(tag, BorderLayout.EAST);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshProductGrid();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshProductGrid();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshProductGrid();
            }
        });
        return header;
    }

    private JPanel buildKioskBar() {
        JPanel bar = new JPanel(new BorderLayout(20, 0));
        bar.setBackground(CARD);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(13, 28, 13, 28)));
        RoundedActionButton cancel = secondaryButton("Cancel Order", 160, 42);
        cancel.addActionListener(event -> cancelAndWelcome());
        bar.add(cancel, BorderLayout.WEST);

        JPanel summary = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 8));
        summary.setOpaque(false);
        catalogTotal = textLabel("Order Total: " + price(BigDecimal.ZERO),
                16, true, TOTAL_ACCENT);
        catalogItemCount = textLabel("0 items", 12, false, MUTED);
        summary.add(catalogTotal);
        summary.add(catalogItemCount);
        bar.add(summary, BorderLayout.CENTER);

        reviewButton = primaryButton("Review Order \u2192", 190, 42);
        reviewButton.addActionListener(event -> {
            refreshReviewPage();
            showPage("REVIEW");
        });
        bar.add(reviewButton, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildReviewPage() {
        WelcomeBackgroundPanel page = new WelcomeBackgroundPanel(welcomeBackground);
        page.setLayout(new BorderLayout(0, 14));
        page.setBorder(BorderFactory.createEmptyBorder(27, 24, 20, 24));
        JPanel centered = new JPanel(new BorderLayout(0, 15));
        centered.setOpaque(false);
        centered.setPreferredSize(new Dimension(680, 600));
        centered.setMaximumSize(new Dimension(680, Integer.MAX_VALUE));
        JLabel title = textLabel("Review Your Order", 25, true, PRIMARY);
        centered.add(title, BorderLayout.NORTH);
        reviewLines = new JPanel();
        reviewLines.setOpaque(false);
        reviewLines.setLayout(new BoxLayout(reviewLines, BoxLayout.Y_AXIS));
        centered.add(createScrollPane(reviewLines), BorderLayout.CENTER);
        page.add(centered, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        RoundedActionButton more = secondaryButton("\u2190 Add More Items", 190, 44);
        more.addActionListener(event -> showPage("CATALOG"));
        actions.add(more, BorderLayout.WEST);
        JPanel proceedGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        proceedGroup.setOpaque(false);
        reviewTotal = textLabel("Total: " + price(BigDecimal.ZERO), 17, true, TOTAL_ACCENT);
        proceedGroup.add(reviewTotal);
        RoundedActionButton proceed = primaryButton("Proceed to Details \u2192",
                220, 44);
        proceed.addActionListener(event -> {
            if (!cart.isEmpty()) {
                showPage("DETAILS");
            }
        });
        proceedGroup.add(proceed);
        actions.add(proceedGroup, BorderLayout.EAST);
        page.add(actions, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildDetailsPage() {
        WelcomeBackgroundPanel page = new WelcomeBackgroundPanel(welcomeBackground);
        page.setLayout(new BorderLayout(0, 16));
        page.setBorder(BorderFactory.createEmptyBorder(27, 24, 20, 24));
        JLabel title = textLabel("Customer & Pickup Details", 25, true, PRIMARY);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        page.add(title, BorderLayout.NORTH);

        TowHitchCore.RoundedPanel form = roundedPanel(CARD, 16);
        form.setLayout(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(BORDER, 16),
                BorderFactory.createEmptyBorder(24, 28, 24, 28)));
        form.setBackground(CARD);
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(540, 380));
        detailsFormPanel = form;
        JPanel formContent = new JPanel();
        formContent.setOpaque(false);
        formContent.setLayout(new BoxLayout(formContent, BoxLayout.Y_AXIS));
        nameField = field("Full Name");
        contactField = field("Contact Number");
        contactField.setText("+63 9");
        vehicleField = field("Vehicle Model / Consultation Notes");
        pickupField = field("MM-DD-YYYY");
        fullNameError = validationLabel();
        contactError = validationLabel();
        vehicleError = validationLabel();
        pickupError = validationLabel();
        addFormField(formContent, "Full Name", nameField, fullNameError);
        addFormField(formContent, "Contact Number", contactField, contactError);
        addFormField(formContent, "Vehicle Model / Consultation Notes",
                vehicleField, vehicleError);
        JPanel dateInput = roundedPanel(CANVAS, 10);
        dateInput.setLayout(new BorderLayout(0, 0));
        dateInput.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(BORDER, 10),
                BorderFactory.createEmptyBorder(0, 8, 0, 5)));
        dateInput.setPreferredSize(new Dimension(470, 36));
        dateInput.setMinimumSize(new Dimension(200, 36));
        dateInput.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        pickupField.setRoundedStyle(false);
        pickupField.setOpaque(false);
        pickupField.setBorder(BorderFactory.createEmptyBorder(5, 2, 5, 2));
        dateInput.add(pickupField, BorderLayout.CENTER);
        JButton calendarToggle = new JButton(new CalendarGlyphIcon());
        calendarToggle.setToolTipText("Show pickup calendar");
        calendarToggle.setPreferredSize(new Dimension(34, 34));
        calendarToggle.setMinimumSize(new Dimension(34, 34));
        calendarToggle.setMaximumSize(new Dimension(34, 34));
        calendarToggle.setOpaque(false);
        calendarToggle.setContentAreaFilled(false);
        calendarToggle.setBorderPainted(false);
        calendarToggle.setFocusPainted(false);
        calendarToggle.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        calendarToggle.addActionListener(event -> toggleCalendar());
        dateInput.add(calendarToggle, BorderLayout.EAST);
        addFormField(formContent, "Preferred Pickup Date", dateInput, pickupError);
        calendarPanel = buildCalendar();
        formContent.add(calendarPanel);
        calendarPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        calendarNaturalHeight = Math.min(290, calendarPanel.getPreferredSize().height);
        calendarCurrentHeight = 0;
        calendarPanel.setPreferredSize(new Dimension(470, 0));
        calendarPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 0));
        calendarPanel.setVisible(false);
        detailsNotice = validationLabel();
        detailsNotice.setAlignmentX(Component.LEFT_ALIGNMENT);
        formContent.add(detailsNotice);
        GridBagConstraints formConstraints = new GridBagConstraints();
        formConstraints.gridx = 0;
        formConstraints.gridy = 0;
        formConstraints.weightx = 1.0;
        formConstraints.anchor = GridBagConstraints.NORTHWEST;
        formConstraints.fill = GridBagConstraints.HORIZONTAL;
        form.add(formContent, formConstraints);

        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        GridBagConstraints formHolderConstraints = new GridBagConstraints();
        formHolderConstraints.gridx = 0;
        formHolderConstraints.gridy = 0;
        formHolderConstraints.weightx = 1.0;
        formHolderConstraints.weighty = 1.0;
        formHolderConstraints.anchor = GridBagConstraints.CENTER;
        holder.add(form, formHolderConstraints);
        page.add(holder, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        RoundedActionButton back = secondaryButton("\u2190 Back to Review", 180, 44);
        back.addActionListener(event -> {
            refreshReviewPage();
            showPage("REVIEW");
        });
        actions.add(back, BorderLayout.WEST);
        RoundedActionButton place = primaryButton("Place Order", 220, 44);
        place.addActionListener(event -> placeWalkInOrder());
        actions.add(place, BorderLayout.EAST);
        page.add(actions, BorderLayout.SOUTH);

        pickupField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                syncCalendarFromText();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                syncCalendarFromText();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                syncCalendarFromText();
            }
        });
        return page;
    }

    private void toggleCalendar() {
        if (calendarPanel == null || detailsFormPanel == null) return;
        if (calendarAnimationTimer != null && calendarAnimationTimer.isRunning()) {
            calendarAnimationTimer.stop();
        }
        calendarExpanded = !calendarExpanded;
        final boolean expand = calendarExpanded;
        final int startHeight = calendarCurrentHeight;
        final int targetHeight = expand ? calendarNaturalHeight : 0;
        if (expand) calendarPanel.setVisible(true);
        final long startedAt = System.nanoTime();
        final long durationNanos = 180_000_000L;
        calendarAnimationTimer = new Timer(12, event -> {
            double progress = Math.min(1.0,
                    (double) (System.nanoTime() - startedAt) / durationNanos);
            double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
            calendarCurrentHeight = (int) Math.round(startHeight
                    + (targetHeight - startHeight) * eased);
            calendarPanel.setPreferredSize(new Dimension(470, calendarCurrentHeight));
            calendarPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    calendarCurrentHeight));
            detailsFormPanel.setPreferredSize(new Dimension(540,
                    380 + calendarCurrentHeight));
            calendarPanel.revalidate();
            detailsFormPanel.revalidate();
            detailsFormPanel.repaint();
            if (progress >= 1.0) {
                calendarAnimationTimer.stop();
                if (!expand) calendarPanel.setVisible(false);
            }
        });
        calendarAnimationTimer.start();
    }

    private static final class CalendarDateButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final LocalDate date;
        private final boolean selected;
        private final boolean today;

        private CalendarDateButton(LocalDate date, boolean selected, boolean enabled) {
            super("");
            this.date = date;
            this.selected = selected;
            today = date.equals(LocalDate.now());
            setEnabled(enabled);
            setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 12));
            setPreferredSize(new Dimension(34, 28));
            setMinimumSize(new Dimension(28, 26));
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
                g.setStroke(new java.awt.BasicStroke(1.5f));
                g.drawRoundRect(1, 1, Math.max(0, width - 2),
                        Math.max(0, height - 2), 10, 10);
            }
            g.setFont(getFont());
            g.setColor(!isEnabled() ? new Color(0xC4BEB4)
                    : selected ? Color.WHITE : PRIMARY);
            java.awt.FontMetrics metrics = g.getFontMetrics();
            String label = Integer.toString(date.getDayOfMonth());
            int x = (getWidth() - metrics.stringWidth(label)) / 2;
            int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            g.drawString(label, x, y);
            g.dispose();
        }
    }

    private static final class CalendarGlyphIcon implements Icon {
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
            g.setStroke(new java.awt.BasicStroke(1.4f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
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

    private JPanel buildCalendar() {
        JPanel calendar = roundedPanel(Color.WHITE, 14);
        calendar.setLayout(new BorderLayout(0, 7));
        calendar.setOpaque(false);
        calendar.setBackground(Color.WHITE);
        calendar.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(new Color(0xE2DCD0), 14),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        JPanel monthBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 7, 0));
        monthBar.setOpaque(false);
        JButton previous = miniButton("\u2039", PRIMARY, 32, 28);
        previous.addActionListener(event -> {
            calendarMonth = calendarMonth.minusMonths(1);
            refreshCalendar();
        });
        JButton next = miniButton("\u203A", PRIMARY, 32, 28);
        next.addActionListener(event -> {
            calendarMonth = calendarMonth.plusMonths(1);
            refreshCalendar();
        });
        String[] monthNames = new String[12];
        for (int month = 1; month <= 12; month++) {
            monthNames[month - 1] = java.time.Month.of(month).getDisplayName(
                    java.time.format.TextStyle.FULL, Locale.ENGLISH);
        }
        calendarMonthSelector = new WarmComboBox<>(monthNames);
        calendarMonthSelector.setPreferredSize(new Dimension(125, 28));
        calendarMonthSelector.setFont(new Font("SansSerif", Font.PLAIN, 11));
        Integer[] years = new Integer[5];
        int firstYear = LocalDate.now().getYear();
        for (int i = 0; i < years.length; i++) {
            years[i] = firstYear + i;
        }
        calendarYearSelector = new WarmComboBox<>(years);
        calendarYearSelector.setPreferredSize(new Dimension(100, 28));
        calendarYearSelector.setMinimumSize(new Dimension(100, 28));
        calendarYearSelector.setMaximumSize(new Dimension(100, 28));
        calendarYearSelector.setBorder(BorderFactory.createCompoundBorder(
                calendarYearSelector.getBorder(),
                BorderFactory.createEmptyBorder(0, 7, 0, 7)));
        calendarYearSelector.setFont(new Font("SansSerif", Font.PLAIN, 11));
        calendarMonthSelector.addActionListener(event -> {
            Object selectedYear = calendarYearSelector.getSelectedItem();
            if (!updatingCalendarSelectors && selectedYear instanceof Integer
                    && calendarMonthSelector.getSelectedIndex() >= 0) {
                calendarMonth = YearMonth.of((Integer) selectedYear,
                        calendarMonthSelector.getSelectedIndex() + 1);
                refreshCalendar();
            }
        });
        calendarYearSelector.addActionListener(event -> {
            if (!updatingCalendarSelectors && calendarYearSelector.getSelectedItem() != null) {
                calendarMonth = YearMonth.of((Integer) calendarYearSelector.getSelectedItem(),
                        calendarMonthSelector.getSelectedIndex() + 1);
                refreshCalendar();
            }
        });
        monthBar.add(previous);
        monthBar.add(calendarMonthSelector);
        monthBar.add(calendarYearSelector);
        monthBar.add(next);
        calendar.add(monthBar, BorderLayout.NORTH);

        JPanel weekdays = new JPanel(new GridLayout(1, 7, 3, 3));
        weekdays.setOpaque(false);
        for (String day : new String[] {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            JLabel label = textLabel(day, 11, true, new Color(0x8C857B));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            weekdays.add(label);
        }
        JPanel daysHost = new JPanel(new BorderLayout(0, 4));
        daysHost.setOpaque(false);
        daysHost.add(weekdays, BorderLayout.NORTH);
        calendarGrid = new JPanel(new GridLayout(0, 7, 3, 3));
        calendarGrid.setOpaque(false);
        daysHost.add(calendarGrid, BorderLayout.CENTER);
        calendar.add(daysHost, BorderLayout.CENTER);
        calendar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));
        refreshCalendar();
        return calendar;
    }

    private void refreshCalendar() {
        if (calendarGrid == null || calendarMonthSelector == null
                || calendarYearSelector == null) {
            return;
        }
        updatingCalendarSelectors = true;
        calendarMonthSelector.setSelectedIndex(calendarMonth.getMonthValue() - 1);
        calendarYearSelector.setSelectedItem(calendarMonth.getYear());
        updatingCalendarSelectors = false;
        calendarGrid.removeAll();
        LocalDate first = calendarMonth.atDay(1);
        int offset = first.getDayOfWeek().getValue() % 7;
        for (int i = 0; i < offset; i++) {
            calendarGrid.add(new JLabel());
        }
        LocalDate today = LocalDate.now();
        for (int day = 1; day <= calendarMonth.lengthOfMonth(); day++) {
            LocalDate date = calendarMonth.atDay(day);
            JButton dateButton = new CalendarDateButton(
                    date, date.equals(selectedPickupDate), !date.isBefore(today));
            dateButton.addActionListener(event -> {
                selectedPickupDate = date;
                pickupField.setText(DATE_FORMAT.format(date));
                setValidation(pickupError, "");
                calendarMonth = YearMonth.from(date);
                refreshCalendar();
            });
            calendarGrid.add(dateButton);
        }
        calendarGrid.revalidate();
        calendarGrid.repaint();
    }

    private void syncCalendarFromText() {
        String text = pickupField.getText().trim();
        try {
            LocalDate date = LocalDate.parse(text, DATE_FORMAT);
            if (!date.isBefore(LocalDate.now())) {
                selectedPickupDate = date;
                calendarMonth = YearMonth.from(date);
                setValidation(pickupError, "");
            } else {
                selectedPickupDate = null;
                setValidation(pickupError, "Pickup date cannot be in the past.");
            }
        } catch (DateTimeParseException e) {
            selectedPickupDate = null;
            if (text.isEmpty()) {
                setValidation(pickupError, "");
            } else if (text.length() >= 10) {
                setValidation(pickupError, "Enter pickup date as MM-DD-YYYY.");
            }
        }
        if (calendarGrid != null) {
            refreshCalendar();
        }
    }

    private void refreshCatalog() {
        try {
            List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
            List<TowHitchCore.TrashEntry> trash = TowHitchCore.loadTrash();
            Set<String> trashed = new HashSet<>();
            for (TowHitchCore.TrashEntry entry : trash) {
                if ("F".equalsIgnoreCase(entry.category)
                        || "Finished Goods".equalsIgnoreCase(entry.category)) {
                    trashed.add(entry.itemName.toLowerCase(Locale.ROOT));
                }
            }
            activeProducts.clear();
            for (TowHitchCore.InventoryItem item : inventory) {
                if ("F".equals(item.type)
                        && !trashed.contains(item.itemName.toLowerCase(Locale.ROOT))) {
                    activeProducts.put(item.itemName.toLowerCase(Locale.ROOT), item);
                }
            }
            for (CartLine line : cart.values()) {
                TowHitchCore.InventoryItem latest =
                        activeProducts.get(line.itemName.toLowerCase(Locale.ROOT));
                if (latest != null) {
                    line.itemName = latest.itemName;
                    line.unitPrice = latest.unitPrice;
                }
            }
            if (catalogNotice != null) {
                catalogNotice.setText(" ");
            }
            refreshProductGrid();
            refreshKioskBar();
            refreshReviewPage();
        } catch (java.io.IOException e) {
            if (catalogNotice != null) {
                catalogNotice.setText("Catalog refresh failed: " + e.getMessage());
            }
        }
    }

    private void refreshProductGrid() {
        if (productGrid == null) {
            return;
        }
        productGrid.removeAll();
        List<TowHitchCore.InventoryItem> products =
                new ArrayList<>(activeProducts.values());
        products.sort(Comparator.comparing(item -> item.itemName.toLowerCase(Locale.ROOT)));
        String query = searchField == null ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (TowHitchCore.InventoryItem item : products) {
            if (!query.isEmpty()
                    && !item.itemName.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            productGrid.add(productCard(item));
            shown++;
        }
        if (shown == 0) {
            JLabel empty = textLabel(products.isEmpty()
                            ? "No active Finished Goods are available."
                            : "No products match your search.",
                    13, false, MUTED);
            productGrid.add(empty);
        }
        productGrid.revalidate();
        productGrid.repaint();
    }

    private JPanel productCard(TowHitchCore.InventoryItem item) {
        TowHitchCore.RoundedPanel card = roundedPanel(CARD, 16);
        card.setLayout(new BorderLayout(0, 5));
        card.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(BORDER, 16),
                BorderFactory.createEmptyBorder(12, 12, 14, 12)));
        card.add(photoFrame(item.itemName, 110), BorderLayout.NORTH);
        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        JLabel name = textLabel(item.itemName, 15, true, PRIMARY);
        name.setToolTipText(item.itemName);
        details.add(name);
        String fullDescription = productDescription(item.itemName);
        Font descriptionFont = new Font("SansSerif", Font.PLAIN, 12);
        JLabel description = new JLabel(fullDescription);
        description.setFont(descriptionFont);
        description.setForeground(new Color(110, 105, 97));
        description.setToolTipText(fullDescription);
        description.setMinimumSize(new Dimension(0, 22));
        description.setPreferredSize(new Dimension(226, 22));
        description.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        details.add(Box.createVerticalStrut(3));
        details.add(description);
        details.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(details, BorderLayout.CENTER);

        String key = item.itemName.toLowerCase(Locale.ROOT);
        CartLine line = cart.get(key);
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        footer.add(textLabel(price(item.unitPrice), 14, true, PRIMARY), BorderLayout.NORTH);
        if (line == null) {
            RoundedActionButton add =
                    primaryButton("+ Add to Order", 250, 38);
            add.setMinimumSize(new Dimension(0, 38));
            add.setPreferredSize(new Dimension(250, 38));
            add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            add.setAlignmentX(Component.LEFT_ALIGNMENT);
            add.addActionListener(event -> addToOrder(item));
            footer.add(add, BorderLayout.SOUTH);
        } else {
            JPanel stepper = new JPanel(new FlowLayout(FlowLayout.CENTER, 7, 0));
            stepper.setOpaque(false);
            stepper.add(miniButton("\u2212", PRIMARY, 34, 34,
                    event -> changeQuantity(key, -1)));
            JLabel count = textLabel(Integer.toString(line.quantity), 13, true, PRIMARY);
            count.setHorizontalAlignment(SwingConstants.CENTER);
            count.setPreferredSize(new Dimension(25, 34));
            count.setMinimumSize(new Dimension(25, 34));
            count.setMaximumSize(new Dimension(25, 34));
            stepper.add(count);
            stepper.add(miniButton("+", PRIMARY, 34, 34,
                    event -> changeQuantity(key, 1)));
            stepper.setMinimumSize(new Dimension(0, 38));
            stepper.setPreferredSize(new Dimension(250, 38));
            stepper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            footer.add(stepper, BorderLayout.SOUTH);
        }
        card.add(footer, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(250, 267));
        card.setMinimumSize(new Dimension(0, 267));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 267));
        return card;
    }

    private String productDescription(String productName) {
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

    private JPanel photoFrame(String productName, int height) {
        JPanel photo = new ProductPhotoPanel(loadProductImage(productName), "Product Photo");
        photo.setPreferredSize(new Dimension(200, height));
        photo.setMinimumSize(new Dimension(120, height));
        return photo;
    }

    private BufferedImage loadProductImage(String productName) {
        String key = productName.toLowerCase(Locale.ROOT);
        if (productImages.containsKey(key)) {
            return productImages.get(key);
        }
        String baseName = productImageBaseName(productName);
        if (baseName == null) {
            return null;
        }
        String[] extensions = {".png", ".jpg", ".jpeg", ".webp", ".jfif"};
        Path workingDirectory = Paths.get("").toAbsolutePath();
        Path[] searchRoots = {
            workingDirectory,
            workingDirectory.resolve("resources"),
            workingDirectory.resolve("images"),
            workingDirectory.resolve("assets"),
            workingDirectory.resolve("src").resolve("main").resolve("resources")
        };
        for (Path root : searchRoots) {
            for (String extension : extensions) {
                Path candidate = root.resolve(baseName + extension);
                if (!Files.isRegularFile(candidate)) {
                    continue;
                }
                try {
                    BufferedImage image = ImageIO.read(candidate.toFile());
                    if (image != null) {
                        BufferedImage trimmed = trimWhiteMargins(image, 6);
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

    private String productImageBaseName(String productName) {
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

    private BufferedImage trimWhiteMargins(BufferedImage source, int breathingMargin) {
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
                boolean nearWhite = red > 235 && green > 235 && blue > 235;
                if (nearWhite) {
                    alpha = 0;
                }
                int preparedPixel = (alpha << 24) | (pixel & 0x00FFFFFF);
                prepared.setRGB(x, y, preparedPixel);
                if (alpha > 8) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return prepared;
        }
        minX = Math.max(0, minX - breathingMargin);
        minY = Math.max(0, minY - breathingMargin);
        maxX = Math.min(prepared.getWidth() - 1, maxX + breathingMargin);
        maxY = Math.min(prepared.getHeight() - 1, maxY + breathingMargin);
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        if (width == prepared.getWidth() && height == prepared.getHeight()) {
            return prepared;
        }
        BufferedImage trimmed = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = trimmed.createGraphics();
        g.drawImage(prepared, -minX, -minY, null);
        g.dispose();
        return trimmed;
    }

    private JPanel buildReviewLine(String key, CartLine line) {
        TowHitchCore.RoundedPanel card = roundedPanel(CARD, 16);
        card.setLayout(new BorderLayout(13, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(BORDER, 16),
                BorderFactory.createEmptyBorder(11, 12, 11, 12)));
        card.add(photoFrame(line.itemName, 86), BorderLayout.WEST);
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(textLabel(line.itemName, 14, true, PRIMARY));
        info.add(Box.createVerticalStrut(4));
        info.add(textLabel(price(line.unitPrice) + " each", 11, false, MUTED));
        JPanel stepper = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        stepper.setOpaque(false);
        stepper.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        stepper.add(miniButton("\u2212", PRIMARY, 30, 27,
                event -> changeQuantity(key, -1)));
        JLabel qty = textLabel(Integer.toString(line.quantity), 12, true, PRIMARY);
        qty.setHorizontalAlignment(SwingConstants.CENTER);
        qty.setPreferredSize(new Dimension(23, 27));
        stepper.add(qty);
        stepper.add(miniButton("+", PRIMARY, 30, 27,
                event -> changeQuantity(key, 1)));
        stepper.add(miniButton("\u00D7", DANGER, 30, 27,
                event -> removeFromCart(key)));
        info.add(stepper);
        card.add(info, BorderLayout.CENTER);
        JLabel subtotal = textLabel(price(line.unitPrice.multiply(
                BigDecimal.valueOf(line.quantity))), 13, true, PRIMARY);
        card.add(subtotal, BorderLayout.EAST);
        card.setMaximumSize(new Dimension(680, 118));
        return card;
    }

    private void refreshReviewPage() {
        if (reviewLines == null) {
            return;
        }
        reviewLines.removeAll();
        if (cart.isEmpty()) {
            reviewLines.add(textLabel("Your order is empty. Add items from the catalog.",
                    13, false, MUTED));
        } else {
            for (Map.Entry<String, CartLine> entry : cart.entrySet()) {
                reviewLines.add(buildReviewLine(entry.getKey(), entry.getValue()));
                reviewLines.add(Box.createVerticalStrut(9));
            }
        }
        if (reviewTotal != null) {
            reviewTotal.setText("Total: " + price(cartTotal()));
        }
        reviewLines.revalidate();
        reviewLines.repaint();
    }

    private void addToOrder(TowHitchCore.InventoryItem product) {
        String key = product.itemName.toLowerCase(Locale.ROOT);
        CartLine line = cart.get(key);
        if (line == null) {
            cart.put(key, new CartLine(product.itemName, 1, product.unitPrice));
        } else {
            line.quantity++;
            line.unitPrice = product.unitPrice;
        }
        refreshCartViews();
    }

    private void changeQuantity(String key, int delta) {
        CartLine line = cart.get(key);
        if (line == null) {
            return;
        }
        line.quantity += delta;
        if (line.quantity < 1) {
            cart.remove(key);
        }
        refreshCartViews();
    }

    private void removeFromCart(String key) {
        cart.remove(key);
        refreshCartViews();
    }

    private void refreshCartViews() {
        refreshProductGrid();
        refreshKioskBar();
        refreshReviewPage();
    }

    private void refreshKioskBar() {
        if (catalogTotal == null || reviewButton == null) {
            return;
        }
        int count = 0;
        for (CartLine line : cart.values()) {
            count += line.quantity;
        }
        catalogTotal.setText("Order Total: " + price(cartTotal()));
        catalogItemCount.setText(count + (count == 1 ? " item" : " items"));
        reviewButton.setEnabled(count > 0);
    }

    private void placeWalkInOrder() {
        setValidation(fullNameError, "");
        setValidation(contactError, "");
        setValidation(vehicleError, "");
        setValidation(pickupError, "");
        setValidation(detailsNotice, "");
        boolean valid = true;
        String customerName = nameField.getText().trim();
        String contactNumber = contactField.getText().trim();
        String vehicleNotes = vehicleField.getText().trim();
        String pickupText = pickupField.getText().trim();
        LocalDate pickupDate = null;
        if (customerName.isEmpty()) {
            setValidation(fullNameError, "Full Name is required.");
            valid = false;
        }
        if (isMissingContactNumber(contactNumber)) {
            setValidation(contactError, "Contact Number is required.");
            valid = false;
        } else if (!isValidPhilippineMobileNumber(contactNumber)) {
            setValidation(contactError, "Enter a valid 11-digit mobile number.");
            valid = false;
        }
        if (vehicleNotes.isEmpty()) {
            setValidation(vehicleError, "Vehicle Model / Consultation Notes is required.");
            valid = false;
        }
        if (pickupText.isEmpty()) {
            setValidation(pickupError, "Preferred Pickup Date is required.");
            valid = false;
        } else {
            try {
                pickupDate = LocalDate.parse(pickupText, DATE_FORMAT);
                if (pickupDate.isBefore(LocalDate.now())) {
                    setValidation(pickupError, "Pickup date cannot be in the past.");
                    valid = false;
                }
            } catch (DateTimeParseException e) {
                setValidation(pickupError, "Enter pickup date as MM-DD-YYYY.");
                valid = false;
            }
        }
        if (cart.isEmpty()) {
            setValidation(detailsNotice, "Add at least one product before placing an order.");
            valid = false;
        }
        if (!valid) {
            return;
        }

        showOrderConfirmation(customerName, contactNumber, pickupDate);
    }

    private boolean isMissingContactNumber(String contactNumber) {
        String normalized = normalizeContactNumber(contactNumber);
        return normalized.isEmpty() || "+63".equals(normalized)
                || "+639".equals(normalized) || "09".equals(normalized);
    }

    private boolean isValidPhilippineMobileNumber(String contactNumber) {
        String normalized = normalizeContactNumber(contactNumber);
        return normalized.matches("09[0-9]{9}")
                || normalized.matches("\\+639[0-9]{9}");
    }

    private String normalizeContactNumber(String contactNumber) {
        return contactNumber.trim().replaceAll("[\\s()-]", "");
    }

    private void showOrderConfirmation(String customerName, String contactNumber,
                                      LocalDate pickupDate) {
        JDialog dialog = new JDialog(frame, "Confirm Your Order",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        dialog.getRootPane().setOpaque(false);

        DimmedOverlay overlay = new DimmedOverlay();
        TowHitchCore.RoundedPanel card = roundedPanel(CARD, 18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(BORDER, 18),
                BorderFactory.createEmptyBorder(27, 30, 25, 30)));
        card.setPreferredSize(new Dimension(540, 520));
        JLabel title = textLabel("Confirm Your Order", 23, true, PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(18));
        addConfirmationRow(card, "Customer Name", customerName);
        addConfirmationRow(card, "Contact Number", contactNumber);
        addConfirmationRow(card, "Preferred Pickup Date", DATE_FORMAT.format(pickupDate));
        addConfirmationRow(card, "Payment Method", "Cash");
        card.add(Box.createVerticalStrut(10));
        JLabel itemsTitle = textLabel("Order Items", 13, true, PRIMARY);
        itemsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(itemsTitle);
        JPanel itemRows = new JPanel();
        itemRows.setOpaque(false);
        itemRows.setLayout(new BoxLayout(itemRows, BoxLayout.Y_AXIS));
        for (CartLine line : cart.values()) {
            JPanel item = new JPanel(new BorderLayout(12, 0));
            item.setOpaque(false);
            item.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
            item.add(textLabel(line.quantity + "x " + line.itemName,
                    12, false, PRIMARY), BorderLayout.WEST);
            item.add(textLabel(price(line.unitPrice.multiply(
                    BigDecimal.valueOf(line.quantity))), 12, true, PRIMARY),
                    BorderLayout.EAST);
            itemRows.add(item);
        }
        JScrollPane itemsScroll = createScrollPane(itemRows);
        itemsScroll.setPreferredSize(new Dimension(470, 135));
        itemsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 135));
        itemsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(itemsScroll);
        card.add(Box.createVerticalStrut(8));
        addConfirmationRow(card, "Total Amount", price(cartTotal()), TOTAL_ACCENT);
        card.add(Box.createVerticalStrut(16));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        RoundedActionButton cancel = secondaryButton("Cancel", 120, 40);
        cancel.addActionListener(event -> dialog.dispose());
        RoundedActionButton confirm = primaryButton("Confirm Order", 160, 40);
        confirm.addActionListener(event -> {
            dialog.dispose();
            submitConfirmedOrder(customerName, contactNumber, pickupDate);
        });
        actions.add(cancel);
        actions.add(confirm);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(actions);

        overlay.add(card);
        dialog.setContentPane(overlay);
        dialog.setSize(frame.getSize());
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }

    private void addConfirmationRow(JPanel card, String label, String value) {
        addConfirmationRow(card, label, value, PRIMARY);
    }

    private void addConfirmationRow(JPanel card, String label, String value, Color valueColor) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        row.add(textLabel(label, 12, false, MUTED), BorderLayout.WEST);
        row.add(textLabel(value, 12, true, valueColor), BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(row);
    }

    private void submitConfirmedOrder(String customerName, String contactNumber,
                                      LocalDate pickupDate) {
        try {
            Map<String, TowHitchCore.InventoryItem> latestByName = new HashMap<>();
            for (TowHitchCore.InventoryItem item : loadActiveProducts()) {
                latestByName.put(item.itemName.toLowerCase(Locale.ROOT), item);
            }
            List<TowHitchCore.CustomerOrder> orders = TowHitchCore.loadCustomerOrders();
            List<CartLine> receiptLines = new ArrayList<>();
            String timestamp = LocalDateTime.now().format(TIMESTAMP);
            String vehicleNotes = vehicleField.getText().trim();
            List<TowHitchCore.OrderItem> orderItems = new ArrayList<>();
            for (CartLine line : cart.values()) {
                TowHitchCore.InventoryItem product =
                        latestByName.get(line.itemName.toLowerCase(Locale.ROOT));
                if (product == null) {
                    setValidation(detailsNotice, line.itemName
                            + " is no longer available. Return to the catalog and remove it.");
                    return;
                }
                line.itemName = product.itemName;
                line.unitPrice = product.unitPrice;
                orderItems.add(new TowHitchCore.OrderItem(
                        product.itemName, line.quantity, product.unitPrice));
                receiptLines.add(new CartLine(product.itemName, line.quantity, product.unitPrice));
            }
            String primaryOrderCode = nextOrderCode(orders);
            orders.add(new TowHitchCore.CustomerOrder(primaryOrderCode, timestamp, customerName,
                    orderItems, contactNumber, pickupDate.toString(),
                    "Walk-In", "PENDING", vehicleNotes));
            TowHitchCore.saveCustomerOrders(orders);
            String historyWarning = "";
            try {
                TowHitchCore.appendHistory("Placed customer order: " + primaryOrderCode
                        + " - " + cart.size() + " item(s) for " + customerName
                        + " - Walk-In kiosk");
            } catch (java.io.IOException e) {
                historyWarning = "Order saved, but its activity notification could not be recorded: "
                        + e.getMessage();
            }
            showReceipt(primaryOrderCode, customerName, contactNumber,
                    DATE_FORMAT.format(pickupDate), receiptLines, cartTotal(), historyWarning);
        } catch (java.io.IOException e) {
            setValidation(detailsNotice, "Unable to place order: " + e.getMessage());
        }
    }

    private List<TowHitchCore.InventoryItem> loadActiveProducts()
            throws java.io.IOException {
        List<TowHitchCore.InventoryItem> inventory = TowHitchCore.loadInventory();
        Set<String> trashed = new HashSet<>();
        for (TowHitchCore.TrashEntry entry : TowHitchCore.loadTrash()) {
            if ("F".equalsIgnoreCase(entry.category)
                    || "Finished Goods".equalsIgnoreCase(entry.category)) {
                trashed.add(entry.itemName.toLowerCase(Locale.ROOT));
            }
        }
        List<TowHitchCore.InventoryItem> active = new ArrayList<>();
        for (TowHitchCore.InventoryItem item : inventory) {
            if ("F".equals(item.type)
                    && !trashed.contains(item.itemName.toLowerCase(Locale.ROOT))) {
                active.add(item);
            }
        }
        return active;
    }

    private void showReceipt(String orderCode, String customerName, String contactNumber,
                             String pickupDate, List<CartLine> lines, BigDecimal total,
                             String historyWarning) {
        receiptPanel.removeAll();
        WelcomeBackgroundPanel page = new WelcomeBackgroundPanel(welcomeBackground);
        page.setLayout(new GridBagLayout());
        TowHitchCore.RoundedPanel slip = roundedPanel(CARD, 16);
        slip.setLayout(new BoxLayout(slip, BoxLayout.Y_AXIS));
        slip.setBorder(BorderFactory.createCompoundBorder(
                new TowHitchCore.RoundedBorder(BORDER, 16),
                BorderFactory.createEmptyBorder(28, 36, 28, 36)));
        slip.setPreferredSize(new Dimension(680, 650));

        JLabel brand = textLabel("TOW HITCH BY 5-21", 11, true, MUTED);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(brand);
        JLabel address = textLabel(
                "12, 170 Sampaguita, Deparo 2, Caloocan, 1420 Metro Manila",
                12, false, MUTED);
        address.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(address);
        JLabel shopContact = textLabel("Contact: 0905 702 9806", 12, false, MUTED);
        shopContact.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(shopContact);
        slip.add(Box.createVerticalStrut(12));
        JLabel number = textLabel("Order #" + orderCode, 34, true, PRIMARY);
        number.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(number);
        slip.add(Box.createVerticalStrut(5));
        JLabel subtitle = textLabel(
                "Please take a photo of this order slip for pickup reference",
                12, false, MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(subtitle);
        slip.add(Box.createVerticalStrut(22));
        JPanel details = new JPanel(new GridLayout(0, 2, 12, 8));
        details.setOpaque(false);
        addReceiptDetail(details, "Customer Name", customerName);
        addReceiptDetail(details, "Contact Number", contactNumber);
        addReceiptDetail(details, "Date Ordered", LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd \u2022 hh:mm a", Locale.ENGLISH)));
        addReceiptDetail(details, "Preferred Pickup Date", pickupDate);
        addReceiptDetail(details, "Payment Method", "Cash (Pay on Pickup)");
        slip.add(details);
        slip.add(Box.createVerticalStrut(18));

        JPanel itemRows = new JPanel();
        itemRows.setOpaque(false);
        itemRows.setLayout(new BoxLayout(itemRows, BoxLayout.Y_AXIS));
        for (CartLine line : lines) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
            row.add(textLabel(line.quantity + " \u00D7  " + line.itemName,
                    12, true, PRIMARY), BorderLayout.CENTER);
            row.add(textLabel(price(line.unitPrice.multiply(
                    BigDecimal.valueOf(line.quantity))), 12, false, PRIMARY),
                    BorderLayout.EAST);
            itemRows.add(row);
        }
        JScrollPane itemScroll = createScrollPane(itemRows);
        itemScroll.setPreferredSize(new Dimension(590,
                Math.min(150, Math.max(50, lines.size() * 38))));
        itemScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        slip.add(itemScroll);
        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(12, 0, 8, 0)));
        totalRow.add(textLabel("Total Amount", 14, true, PRIMARY), BorderLayout.WEST);
        totalRow.add(textLabel(price(total), 18, true, new Color(22, 163, 74)),
                BorderLayout.EAST);
        slip.add(totalRow);
        if (!historyWarning.isEmpty()) {
            JLabel warning = textLabel(historyWarning, 10, false, DANGER);
            warning.setAlignmentX(Component.CENTER_ALIGNMENT);
            slip.add(warning);
        }
        JLabel pickupNote = textLabel(
                "Please present this order slip upon pickup. Valid for order reference only.",
                10, false, MUTED);
        pickupNote.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(Box.createVerticalStrut(5));
        slip.add(pickupNote);
        receiptCountdown = textLabel(
                "Returning to Welcome Screen in 60 seconds...", 11, false, MUTED);
        receiptCountdown.setAlignmentX(Component.CENTER_ALIGNMENT);
        slip.add(Box.createVerticalStrut(10));
        slip.add(receiptCountdown);
        slip.add(Box.createVerticalStrut(12));
        RoundedActionButton done =
                primaryButton("Done / New Customer", 250, 42);
        done.setAlignmentX(Component.CENTER_ALIGNMENT);
        done.addActionListener(event -> returnToWelcome());
        slip.add(done);

        page.add(slip);
        receiptPanel.add(page, BorderLayout.CENTER);
        receiptPanel.revalidate();
        receiptPanel.repaint();
        showPage("RECEIPT");
        if (receiptTimer != null) {
            receiptTimer.stop();
        }
        receiptSeconds = 60;
        receiptTimer = new Timer(1000, (ActionEvent event) -> {
            receiptSeconds--;
            if (receiptSeconds <= 0) {
                returnToWelcome();
            } else {
                receiptCountdown.setText("Returning to Welcome Screen in "
                        + receiptSeconds + " seconds...");
            }
        });
        receiptTimer.start();
    }

    private void addReceiptDetail(JPanel details, String label, String value) {
        details.add(textLabel(label, 11, false, MUTED));
        details.add(textLabel(value, 12, true, PRIMARY));
    }

    private void cancelAndWelcome() {
        clearWalkIn();
        showPage("WELCOME");
    }

    private void returnToWelcome() {
        clearWalkIn();
        showPage("WELCOME");
    }

    private void clearWalkIn() {
        if (receiptTimer != null) {
            receiptTimer.stop();
            receiptTimer = null;
        }
        if (calendarAnimationTimer != null) {
            calendarAnimationTimer.stop();
            calendarAnimationTimer = null;
        }
        calendarExpanded = false;
        calendarCurrentHeight = 0;
        if (calendarPanel != null) {
            calendarPanel.setPreferredSize(new Dimension(470, 0));
            calendarPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 0));
            calendarPanel.setVisible(false);
        }
        if (detailsFormPanel != null) {
            detailsFormPanel.setPreferredSize(new Dimension(540, 380));
        }
        cart.clear();
        if (nameField != null) nameField.setText("");
        if (contactField != null) contactField.setText("+63 9");
        if (vehicleField != null) vehicleField.setText("");
        if (vehicleError != null) setValidation(vehicleError, "");
        if (pickupField != null) pickupField.setText("");
        if (searchField != null) searchField.setText("");
        selectedPickupDate = null;
        calendarMonth = YearMonth.now();
        if (fullNameError != null) setValidation(fullNameError, "");
        if (contactError != null) setValidation(contactError, "");
        if (pickupError != null) setValidation(pickupError, "");
        if (detailsNotice != null) setValidation(detailsNotice, "");
        refreshCartViews();
        refreshCalendar();
        refreshCatalog();
    }

    private void showPage(String name) {
        ((CardLayout) pageHost.getLayout()).show(pageHost, name);
    }

    private void addFormField(JPanel parent, String label, Component input, JLabel error) {
        JLabel fieldLabel = textLabel(label, 11, true, PRIMARY);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (input instanceof javax.swing.JComponent) {
            ((javax.swing.JComponent) input).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        parent.add(fieldLabel);
        parent.add(Box.createVerticalStrut(4));
        parent.add(input);
        if (error != null) {
            error.setAlignmentX(Component.LEFT_ALIGNMENT);
            parent.add(error);
        }
        parent.add(Box.createVerticalStrut(8));
    }

    private HintField field(String placeholder) {
        HintField input = new HintField(placeholder, 24);
        input.setBackground(CANVAS);
        input.setPreferredSize(new Dimension(470, 36));
        input.setMinimumSize(new Dimension(200, 36));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        input.setRoundedStyle(true);
        input.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        return input;
    }

    private JLabel validationLabel() {
        JLabel label = textLabel(" ", 10, false, DANGER);
        label.setPreferredSize(new Dimension(450, 15));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));
        return label;
    }

    private void setValidation(JLabel label, String message) {
        if (label != null) {
            label.setText(message == null || message.isEmpty() ? " " : message);
        }
    }

    private RoundedActionButton primaryButton(String text, int width, int height) {
        RoundedActionButton button = new RoundedActionButton(text, PRIMARY, Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setPreferredSize(new Dimension(width, height));
        button.setMinimumSize(new Dimension(Math.min(width, 120), height));
        button.setMaximumSize(new Dimension(width, height));
        return button;
    }

    private RoundedActionButton secondaryButton(String text, int width, int height) {
        RoundedActionButton button = new RoundedActionButton(text, PHOTO, PRIMARY);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(width, height));
        button.setMinimumSize(new Dimension(width, height));
        button.setMaximumSize(new Dimension(width, height));
        return button;
    }

    private JButton miniButton(String text, Color foreground, int width, int height) {
        return miniButton(text, foreground, width, height, null);
    }

    private JButton miniButton(String text, Color foreground, int width, int height,
                               java.awt.event.ActionListener action) {
        RoundedActionButton button = new RoundedActionButton(text, PHOTO, foreground);
        button.setPreferredSize(new Dimension(width, height));
        button.setMinimumSize(new Dimension(width, height));
        button.setMaximumSize(new Dimension(width, height));
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        if (action != null) {
            button.addActionListener(action);
        }
        return button;
    }

    private JScrollPane createScrollPane(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        JScrollBar verticalBar = scroll.getVerticalScrollBar();
        if (verticalBar != null) {
            verticalBar.setUI(new TowHitchCore.MinimalScrollBarUI(theme));
            verticalBar.setPreferredSize(new Dimension(6, 0));
            verticalBar.setUnitIncrement(24);
            verticalBar.setBlockIncrement(120);
        }
        JScrollBar horizontalBar = scroll.getHorizontalScrollBar();
        if (horizontalBar != null) {
            horizontalBar.setUI(new TowHitchCore.MinimalScrollBarUI(theme));
            horizontalBar.setPreferredSize(new Dimension(0, 6));
        }
        return scroll;
    }

    private TowHitchCore.RoundedPanel roundedPanel(Color background, int radius) {
        TowHitchCore.RoundedPanel panel = new TowHitchCore.RoundedPanel(radius);
        panel.setBackground(background);
        return panel;
    }

    private JLabel textLabel(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private String price(BigDecimal value) {
        return TowHitchCore.formatPrice(value);
    }

    private BigDecimal cartTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (CartLine line : cart.values()) {
            total = total.add(line.unitPrice.multiply(BigDecimal.valueOf(line.quantity)));
        }
        return total;
    }

    private String nextOrderCode(List<TowHitchCore.CustomerOrder> orders) {
        int maximum = 0;
        for (TowHitchCore.CustomerOrder order : orders) {
            Matcher matcher = ORDER_CODE.matcher(order.orderId);
            if (matcher.matches()) {
                try {
                    maximum = Math.max(maximum, Integer.parseInt(matcher.group(1)));
                } catch (NumberFormatException ignored) {
                    // Ignore codes beyond the supported integer range.
                }
            }
        }
        return String.format(Locale.US, "CO-%03d", maximum + 1);
    }

    private static final class CartLine {
        private String itemName;
        private int quantity;
        private BigDecimal unitPrice;

        private CartLine(String itemName, int quantity, BigDecimal unitPrice) {
            this.itemName = itemName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }
    }

    private static final class ProductEmblem extends JPanel {
        private static final long serialVersionUID = 1L;

        private ProductEmblem() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2;
            int cy = Math.max(34, getHeight() / 2 - 4);
            g.setColor(new Color(0xB8B1A5));
            g.setStroke(new java.awt.BasicStroke(2.2f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.drawRoundRect(cx - 29, cy - 15, 58, 31, 11, 11);
            g.drawLine(cx - 18, cy + 16, cx - 18, cy + 23);
            g.drawLine(cx + 18, cy + 16, cx + 18, cy + 23);
            g.drawLine(cx - 26, cy + 23, cx + 26, cy + 23);
            g.drawOval(cx - 7, cy - 7, 14, 14);
            g.drawLine(cx, cy - 15, cx, cy - 25);
            g.drawLine(cx - 5, cy - 25, cx + 5, cy - 25);
            g.dispose();
        }
    }

    private static final class HintField extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String hint;
        private boolean roundedStyle;

        private HintField(String hint, int columns) {
            super(columns);
            this.hint = hint;
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setForeground(PRIMARY);
            setCaretColor(PRIMARY);
            setOpaque(false);
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent event) {
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent event) {
                    repaint();
                }
            });
            getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent event) {
                    repaint();
                }

                @Override
                public void removeUpdate(DocumentEvent event) {
                    repaint();
                }

                @Override
                public void changedUpdate(DocumentEvent event) {
                    repaint();
                }
            });
        }

        private void setRoundedStyle(boolean enabled) {
            roundedStyle = enabled;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D background = (Graphics2D) graphics.create();
            background.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (roundedStyle) {
                background.setColor(getBackground());
                background.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                background.setColor(BORDER);
                background.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            }
            background.dispose();
            super.paintComponent(graphics);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(MUTED);
                g.setFont(getFont());
                g.drawString(hint, getInsets().left + 1,
                        (getHeight() + g.getFontMetrics().getAscent()
                                - g.getFontMetrics().getDescent()) / 2);
                g.dispose();
            }
        }
    }

    private static final class RoundedActionButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final Color normalForeground;

        private RoundedActionButton(String text, Color fill, Color foreground) {
            super(text);
            normalForeground = foreground;
            setBackground(fill);
            setForeground(foreground);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = isEnabled() ? getBackground() : PHOTO;
            if (isEnabled() && getModel().isPressed()) {
                fill = fill.darker();
            } else if (isEnabled() && getModel().isRollover()
                    && !PRIMARY.equals(fill)) {
                fill = fill.brighter();
            }
            g.setColor(fill);
            Object arcValue = getClientProperty("cornerArc");
            int arc = arcValue instanceof Integer ? (Integer) arcValue : 20;
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g.setColor(BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g.dispose();
            setForeground(isEnabled() ? normalForeground : MUTED);
            super.paintComponent(graphics);
        }
    }

    private static final class WarmComboBox<E> extends JComboBox<E> {
        private static final long serialVersionUID = 1L;

        private WarmComboBox(E[] values) {
            super(values);
            setFont(new Font("SansSerif", Font.BOLD, 11));
            setForeground(PRIMARY);
            setBackground(CANVAS);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 6));
            setRenderer(new WarmComboRenderer());
            setUI(new BasicComboBoxUI() {
                @Override
                public void paintCurrentValueBackground(Graphics graphics,
                        java.awt.Rectangle bounds, boolean hasFocus) {
                }

                @Override
                protected JButton createArrowButton() {
                    ChevronButton arrow = new ChevronButton();
                    arrow.setPreferredSize(new Dimension(25, 24));
                    arrow.setMinimumSize(new Dimension(25, 24));
                    arrow.setMaximumSize(new Dimension(25, 24));
                    return arrow;
                }

                @Override
                protected BasicComboPopup createPopup() {
                    final boolean dark = UIManager.getBoolean("TowHitch.darkMode");
                    final Color card = dark ? new Color(0x211F1C) : CARD;
                    final Color border = dark ? new Color(0x38342F) : new Color(0xDDD7CC);
                    return new BasicComboPopup(comboBox) {
                        private static final long serialVersionUID = 1L;

                        @Override
                        protected JScrollPane createScroller() {
                            JScrollPane popupScroller = super.createScroller();
                            TowHitchCore.ThemeController popupTheme =
                                    new TowHitchCore.ThemeController();
                            popupTheme.setDark(dark);
                            JScrollBar verticalBar = popupScroller.getVerticalScrollBar();
                            if (verticalBar != null) {
                                verticalBar.setUI(
                                        new TowHitchCore.MinimalScrollBarUI(popupTheme));
                                verticalBar.setPreferredSize(new Dimension(6, 0));
                            }
                            JScrollBar horizontalBar = popupScroller.getHorizontalScrollBar();
                            if (horizontalBar != null) {
                                horizontalBar.setUI(
                                        new TowHitchCore.MinimalScrollBarUI(popupTheme));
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
                            JScrollBar scrollBar = scroller.getVerticalScrollBar();
                            if (scrollBar != null) {
                                TowHitchCore.ThemeController popupTheme =
                                        new TowHitchCore.ThemeController();
                                popupTheme.setDark(dark);
                                scrollBar.setUI(
                                        new TowHitchCore.MinimalScrollBarUI(popupTheme));
                                scrollBar.setPreferredSize(new Dimension(6, 0));
                            }
                        }

                        @Override
                        protected void configureList() {
                            super.configureList();
                            list.setOpaque(false);
                            list.setBackground(card);
                            list.setForeground(dark ? new Color(0xF4F0E8) : PRIMARY);
                            list.setSelectionBackground(dark
                                    ? new Color(0x34302B) : new Color(0xF4F0E8));
                            list.setSelectionForeground(dark
                                    ? new Color(0xF4F0E8) : PRIMARY);
                            list.setFixedCellHeight(34);
                            list.setBorder(BorderFactory.createEmptyBorder());
                        }

                        @Override
                        protected void paintComponent(Graphics graphics) {
                            Graphics2D g = (Graphics2D) graphics.create();
                            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                            g.setColor(card);
                            g.fillRoundRect(0, 0, getWidth() - 1,
                                    getHeight() - 1, 12, 12);
                            g.setColor(border);
                            g.drawRoundRect(0, 0, getWidth() - 1,
                                    getHeight() - 1, 12, 12);
                            g.dispose();
                        }

                        @Override
                        public void show(Component invoker, int x, int y) {
                            super.show(invoker, x, y + 4);
                        }
                    };
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(CANVAS);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
            Graphics2D outline = (Graphics2D) graphics.create();
            outline.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            outline.setColor(new Color(0xDDD7CC));
            outline.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            outline.dispose();
        }
    }

    private static final class WarmComboRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;
        private boolean popupCell;
        private Color cellBackground = CARD;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, selected, false);
            boolean dark = UIManager.getBoolean("TowHitch.darkMode");
            popupCell = index >= 0;
            cellBackground = selected ? dark ? new Color(0x34302B)
                    : new Color(0xF4F0E8) : dark ? new Color(0x211F1C) : CARD;
            setFont(new Font("SansSerif", Font.BOLD, 11));
            setForeground(dark ? new Color(0xF4F0E8) : PRIMARY);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (popupCell) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(cellBackground);
                g.fillRoundRect(4, 1, getWidth() - 8,
                        getHeight() - 2, 8, 8);
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    private static final class ChevronButton extends JButton {
        private static final long serialVersionUID = 1L;

        private ChevronButton() {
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
            g.setColor(PRIMARY);
            g.setStroke(new java.awt.BasicStroke(1.7f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            int x = getWidth() / 2;
            int y = getHeight() / 2 - 2;
            g.drawLine(x - 4, y, x, y + 4);
            g.drawLine(x, y + 4, x + 4, y);
            g.dispose();
        }
    }

}
