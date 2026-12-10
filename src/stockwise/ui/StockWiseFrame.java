package stockwise.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import stockwise.algorithms.MergeSort;
import stockwise.model.Product;
import stockwise.service.InventoryService;

/**
 * The main StockWise window. It uses a sidebar and CardLayout so each screen
 * appears in the same content area, similar to a modern dashboard.
 *
 * Visual theme: clean white surfaces, thin borders, rounded cards, a black primary
 * button, pill badges, and red accents for low stock. Only the look was changed:
 * every service call, handler, and screen behaves exactly as before.
 */
public class StockWiseFrame extends JFrame {
    // ---- Theme palette (existing names kept, values restyled) ----
    private static final Color SIDEBAR_COLOR = new Color(250, 250, 250);
    private static final Color PAGE_COLOR = Color.WHITE;
    private static final Color CARD_COLOR = Color.WHITE;
    private static final Color DARK_TEXT = new Color(9, 9, 11);
    private static final Color ACCENT_COLOR = new Color(9, 9, 11);          // primary (black)

    private static final Color MUTED_TEXT = new Color(113, 113, 122);
    private static final Color SUBTLE_TEXT = new Color(82, 82, 91);
    private static final Color BORDER_COLOR = new Color(228, 228, 231);
    private static final Color INPUT_BORDER = new Color(212, 212, 216);
    private static final Color SOFT_FILL = new Color(244, 244, 245);
    private static final Color ROW_LINE = new Color(240, 240, 243);
    private static final Color DANGER_COLOR = new Color(224, 28, 72);
    private static final Color DANGER_DARK = new Color(159, 18, 57);
    private static final Color DANGER_SOFT = new Color(252, 232, 236);
    private static final Color DANGER_LINE = new Color(244, 170, 186);

    private final InventoryService service;
    private final CardLayout pageLayout;
    private final JPanel pagePanel;
    private final JLabel pageTitleLabel;
    private final JLabel pageSubtitleLabel;
    private final JLabel dashboardSummaryLabel;
    private final JLabel structureLabel;
    private final JLabel reportSummaryLabel;
    private final JLabel totalProductsValueLabel;
    private final JLabel lowStockValueLabel;
    private final JLabel totalSalesValueLabel;
    private final JLabel totalStockValueLabel;
    private final DefaultTableModel productTableModel;
    private final DefaultTableModel inventoryTableModel;
    private final JPanel lowStockAlertHolder;
    private final JPanel lowStockBadgePanel;
    private final Map<String, ModernButton> navigationButtons = new LinkedHashMap<>();

    private final JTextField productIdField;
    private final JTextField productNameField;
    private final JTextField categoryField;
    private final JTextField priceField;
    private final JTextField stockField;
    private final JTextField saleIdField;
    private final JTextField saleUnitsField;
    private final JTextField searchField;
    private final JComboBox<String> productSortCombo;

    public StockWiseFrame(InventoryService service) {
        // GUI theme: set fonts/colors used by pop-ups before any component is created.
        installTheme();

        this.service = service;
        pageLayout = new CardLayout();
        pagePanel = new JPanel(pageLayout);
        pageTitleLabel = new JLabel("Dashboard");
        pageSubtitleLabel = new JLabel(subtitleFor("Dashboard"));
        dashboardSummaryLabel = new JLabel();
        structureLabel = new JLabel();
        reportSummaryLabel = new JLabel();
        totalProductsValueLabel = new JLabel("0");
        lowStockValueLabel = new JLabel("0");
        totalSalesValueLabel = new JLabel("0");
        totalStockValueLabel = new JLabel("0");
        productTableModel = createProductTableModel();
        inventoryTableModel = createInventoryTableModel();
        lowStockAlertHolder = new JPanel(new BorderLayout());
        lowStockBadgePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

        productIdField = createField();
        productNameField = createField();
        categoryField = createField();
        priceField = createField();
        stockField = createField();
        saleIdField = createField();
        saleUnitsField = createField();
        searchField = new ModernField(true, new LineIcon(IconKind.SEARCH, 18, MUTED_TEXT));
        productSortCombo = new JComboBox<String>(new String[]{
                "Display order", "Product ID", "Product name", "Category", "Unit price", "Stock quantity"});
        productSortCombo.setToolTipText("Stable Merge Sort of complete product records by the selected field.");
        productSortCombo.setPreferredSize(new Dimension(190, 38));

        // GUI: configure the main application window (title, size, and startup position).
        setTitle("StockWise - Sales and Inventory Management");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);

        add(createMainPanel());
        highlightNavigation("Dashboard");
        refreshScreen();
    }

    private JPanel createMainPanel() {
        // GUI: assemble the full window: left navigation sidebar and right workspace.
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(PAGE_COLOR);
        mainPanel.add(createSidebar(), BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(PAGE_COLOR);
        workspace.add(createTopBar(), BorderLayout.NORTH);
        workspace.add(createPages(), BorderLayout.CENTER);
        mainPanel.add(workspace, BorderLayout.CENTER);
        return mainPanel;
    }

    private JPanel createSidebar() {
        // GUI: create the left sidebar, StockWise brand, and screen navigation buttons.
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setBackground(SIDEBAR_COLOR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_COLOR));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(26, 22, 22, 22));
        brand.add(new LogoTile(), BorderLayout.WEST);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel("StockWise");
        brandName.setFont(uiFont(Font.BOLD, 19));
        brandName.setForeground(DARK_TEXT);
        JLabel brandTag = new JLabel("Sales & Inventory");
        brandTag.setFont(uiFont(Font.PLAIN, 12));
        brandTag.setForeground(MUTED_TEXT);
        brandText.add(brandName);
        brandText.add(brandTag);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(4, 14, 14, 14));
        addNavigationButton(navigation, "Dashboard", "Dashboard", IconKind.GRID);
        addNavigationButton(navigation, "Products", "Products", IconKind.BOX);
        addNavigationButton(navigation, "Sales Transactions", "Sales Transactions", IconKind.TREND);
        addNavigationButton(navigation, "Inventory", "Inventory", IconKind.LAYERS);
        addNavigationButton(navigation, "Product Search", "Product Search", IconKind.SEARCH);
        addNavigationButton(navigation, "Reports", "Reports", IconKind.CHART);
        addNavigationButton(navigation, "Structure Demo", "Structure Demo", IconKind.TREE);

        JPanel navigationHolder = new JPanel(new BorderLayout());
        navigationHolder.setOpaque(false);
        navigationHolder.add(navigation, BorderLayout.NORTH);
        sidebar.add(navigationHolder, BorderLayout.CENTER);
        return sidebar;
    }

    private void addNavigationButton(JPanel navigation, String text, String pageName, IconKind icon) {
        // GUI: each sidebar button switches the workspace to the named screen.
        ModernButton button = new ModernButton(text, ButtonStyle.NAV);
        button.setIcon(new LineIcon(icon, 18, null));
        button.setIconTextGap(12);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new Dimension(200, 42));
        button.addActionListener(event -> showPage(pageName));
        navigationButtons.put(pageName, button);
        navigation.add(button);
        navigation.add(javax.swing.Box.createVerticalStrut(4));
    }

    private void highlightNavigation(String pageName) {
        // GUI navigation: the open screen's sidebar button is shown as selected.
        for (Map.Entry<String, ModernButton> entry : navigationButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(pageName));
        }
    }

    private JPanel createTopBar() {
        // GUI: create the page header (title, short description, and user chip).
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(PAGE_COLOR);
        topBar.setBorder(BorderFactory.createEmptyBorder(30, 32, 8, 32));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        pageTitleLabel.setFont(uiFont(Font.BOLD, 30));
        pageTitleLabel.setForeground(DARK_TEXT);
        pageTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSubtitleLabel.setFont(uiFont(Font.PLAIN, 15));
        pageSubtitleLabel.setForeground(MUTED_TEXT);
        pageSubtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSubtitleLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        titles.add(pageTitleLabel);
        titles.add(pageSubtitleLabel);
        topBar.add(titles, BorderLayout.WEST);

        Pill userChip = new Pill("User  \u25BE", Color.WHITE, DARK_TEXT, BORDER_COLOR, uiFont(Font.BOLD, 14), 8, 16);
        JPanel chipHolder = new JPanel(new BorderLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(userChip, BorderLayout.NORTH);
        topBar.add(chipHolder, BorderLayout.EAST);
        return topBar;
    }

    private JPanel createPages() {
        // GUI: register all seven screens in the CardLayout; only one screen is shown at a time.
        pagePanel.setBackground(PAGE_COLOR);
        pagePanel.add(createDashboardPage(), "Dashboard");
        pagePanel.add(createProductsPage(), "Products");
        pagePanel.add(createSalesPage(), "Sales Transactions");
        pagePanel.add(createInventoryPage(), "Inventory");
        pagePanel.add(createSearchPage(), "Product Search");
        pagePanel.add(createReportsPage(), "Reports");
        pagePanel.add(createStructurePage(), "Structure Demo");
        return pagePanel;
    }

    private JPanel createDashboardPage() {
        // GUI screen: Dashboard metric cards, summary, and Undo/Redo controls.
        JPanel page = createPagePanel();
        JPanel metricPanel = new JPanel(new GridLayout(1, 4, 18, 0));
        metricPanel.setOpaque(false);
        metricPanel.add(createMetricCard("Total Products", totalProductsValueLabel,
                "Products stored", IconKind.BOX, false));
        metricPanel.add(createMetricCard("Low Stock Items", lowStockValueLabel,
                "Need restocking", IconKind.ALERT, true));
        metricPanel.add(createMetricCard("Total Sales", totalSalesValueLabel,
                "Units sold", IconKind.TREND, false));
        metricPanel.add(createMetricCard("Total Stock", totalStockValueLabel,
                "Units available", IconKind.LAYERS, false));
        page.add(metricPanel, BorderLayout.NORTH);

        JPanel overviewCard = createCardPanel(new BorderLayout(0, 16));
        overviewCard.add(createSectionTitle("Stock Status and Recent Action"), BorderLayout.NORTH);
        dashboardSummaryLabel.setVerticalAlignment(SwingConstants.TOP);
        dashboardSummaryLabel.setFont(uiFont(Font.PLAIN, 15));
        dashboardSummaryLabel.setForeground(DARK_TEXT);
        overviewCard.add(dashboardSummaryLabel, BorderLayout.CENTER);
        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionButtons.setOpaque(false);
        ModernButton undoButton = new ModernButton("Undo Latest Action", ButtonStyle.OUTLINE);
        undoButton.addActionListener(event -> undoLatestAction());
        ModernButton redoButton = new ModernButton("Redo Latest Action", ButtonStyle.OUTLINE);
        redoButton.addActionListener(event -> redoLatestAction());
        actionButtons.add(undoButton);
        actionButtons.add(redoButton);
        overviewCard.add(actionButtons, BorderLayout.SOUTH);
        page.add(overviewCard, BorderLayout.CENTER);
        return page;
    }

    private JPanel createProductsPage() {
        // GUI screen: Products form, product table, and Add/Update/Delete buttons.
        JPanel page = createPagePanel();
        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setOpaque(false);

        // Form: a label above each input; Product Name and Category get extra width.
        JPanel formCard = createCardPanel(new GridBagLayout());
        addFormColumn(formCard, 0, "Product ID", productIdField, 1.0);
        addFormColumn(formCard, 1, "Product Name", productNameField, 3.0);
        addFormColumn(formCard, 2, "Category", categoryField, 1.5);
        addFormColumn(formCard, 3, "Price", priceField, 1.0);
        addFormColumn(formCard, 4, "Available Stock", stockField, 1.0);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setOpaque(false);
        ModernButton addButton = new ModernButton("Add Product", ButtonStyle.PRIMARY);
        ModernButton updateButton = new ModernButton("Update by ID", ButtonStyle.OUTLINE);
        ModernButton deleteButton = new ModernButton("Delete Product", ButtonStyle.DANGER);
        addButton.addActionListener(event -> addProduct());
        updateButton.addActionListener(event -> updateProduct());
        deleteButton.addActionListener(event -> deleteProduct());
        productSortCombo.addActionListener(event -> refreshProductTable());
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        GridBagConstraints buttonConstraints = new GridBagConstraints();
        buttonConstraints.gridx = 0;
        GridBagConstraints updateHelpConstraints = new GridBagConstraints();
        updateHelpConstraints.gridx = 0;
        updateHelpConstraints.gridy = 2;
        updateHelpConstraints.gridwidth = 5;
        updateHelpConstraints.weightx = 1.0;
        updateHelpConstraints.fill = GridBagConstraints.HORIZONTAL;
        updateHelpConstraints.anchor = GridBagConstraints.WEST;
        updateHelpConstraints.insets = new Insets(12, 0, 0, 0);
        formCard.add(createMutedLabel("<html>For updates, enter the Product ID and only the fields you want to change. Leave other fields blank.<br>Adding a product still requires all fields.</html>"), updateHelpConstraints);

        buttonConstraints.gridy = 3;
        buttonConstraints.gridwidth = 5;
        buttonConstraints.fill = GridBagConstraints.HORIZONTAL;
        buttonConstraints.insets = new Insets(20, 0, 0, 0);
        formCard.add(buttonPanel, buttonConstraints);
        content.add(formCard, BorderLayout.NORTH);

        JPanel tableCard = createCardPanel(new BorderLayout(0, 16));
        JPanel tableHeader = new JPanel(new BorderLayout(12, 0));
        tableHeader.setOpaque(false);
        tableHeader.add(createSectionTitle("Product List"), BorderLayout.WEST);
        JPanel sortControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sortControls.setOpaque(false);
        sortControls.add(createMutedLabel("Sort by"));
        sortControls.add(productSortCombo);
        tableHeader.add(sortControls, BorderLayout.EAST);
        tableCard.add(tableHeader, BorderLayout.NORTH);
        tableCard.add(createTableFrame(createTable(productTableModel)), BorderLayout.CENTER);
        content.add(tableCard, BorderLayout.CENTER);

        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private JPanel createSalesPage() {
        // GUI screen: Sales Transactions form and Record Transaction button.
        JPanel page = createPagePanel();
        RoundedPanel transactionCard = new RoundedPanel(new GridBagLayout(), 16, CARD_COLOR, BORDER_COLOR) {
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                size.width = 580;
                return size;
            }
        };
        transactionCard.setBorder(BorderFactory.createEmptyBorder(26, 26, 26, 26));
        addRow(transactionCard, createSectionTitle("New Sales Transaction"), 0, 0);
        addRow(transactionCard, createMutedLabel("The system automatically decreases available stock after a valid sale."), 1, 6);
        addRow(transactionCard, createFieldRow("Product ID", saleIdField), 2, 22);
        addRow(transactionCard, createFieldRow("Quantity", saleUnitsField), 3, 16);
        ModernButton recordButton = new ModernButton("Record Transaction", ButtonStyle.PRIMARY);
        recordButton.addActionListener(event -> recordSale());
        addRow(transactionCard, recordButton, 4, 26);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(transactionCard, BorderLayout.WEST);
        page.add(holder, BorderLayout.NORTH);
        return page;
    }

    private JPanel createInventoryPage() {
        // GUI screen: Inventory Monitoring table showing current stock and status.
        JPanel page = createPagePanel();
        JPanel inventoryCard = createCardPanel(new BorderLayout(0, 16));

        // Low-stock alert (hidden when nothing needs restocking); filled in by refreshScreen().
        RoundedPanel alert = new RoundedPanel(new BorderLayout(0, 12), 12, DANGER_SOFT, DANGER_LINE);
        alert.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel alertTitle = new JLabel("Low Stock Alert", new LineIcon(IconKind.ALERT, 18, DANGER_COLOR), SwingConstants.LEFT);
        alertTitle.setIconTextGap(10);
        alertTitle.setFont(uiFont(Font.BOLD, 15));
        alertTitle.setForeground(DANGER_COLOR);
        alert.add(alertTitle, BorderLayout.NORTH);
        lowStockBadgePanel.setOpaque(false);
        alert.add(lowStockBadgePanel, BorderLayout.CENTER);
        lowStockAlertHolder.setOpaque(false);
        lowStockAlertHolder.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        lowStockAlertHolder.add(alert, BorderLayout.CENTER);
        lowStockAlertHolder.setVisible(false);

        JPanel head = new JPanel(new BorderLayout(0, 16));
        head.setOpaque(false);
        head.add(createSectionTitle("Inventory Monitoring"), BorderLayout.NORTH);
        head.add(lowStockAlertHolder, BorderLayout.CENTER);
        inventoryCard.add(head, BorderLayout.NORTH);
        inventoryCard.add(createTableFrame(createTable(inventoryTableModel)), BorderLayout.CENTER);
        page.add(inventoryCard, BorderLayout.CENTER);
        return page;
    }

    private JPanel createSearchPage() {
        // GUI screen: Product Search input, Search button, and matching-results table.
        JPanel page = createPagePanel();
        JPanel searchCard = createCardPanel(new BorderLayout(0, 18));

        JPanel searchHeader = new JPanel(new BorderLayout(0, 14));
        searchHeader.setOpaque(false);
        searchHeader.add(createMutedLabel("Search by exact Product ID or product name (case-insensitive hash-table lookup)."),
                BorderLayout.NORTH);
        JPanel searchBar = new JPanel(new BorderLayout(12, 0));
        searchBar.setOpaque(false);
        searchBar.add(searchField, BorderLayout.CENTER);
        ModernButton searchButton = new ModernButton("Search", ButtonStyle.PRIMARY);
        searchBar.add(searchButton, BorderLayout.EAST);
        searchHeader.add(searchBar, BorderLayout.CENTER);
        searchCard.add(searchHeader, BorderLayout.NORTH);

        DefaultTableModel searchTableModel = new DefaultTableModel(
                new String[]{"Product ID", "Product Name", "Category", "Available Stock", "Price"}, 0);
        JTable searchTable = createTable(searchTableModel);
        searchCard.add(createTableFrame(searchTable), BorderLayout.CENTER);
        searchButton.addActionListener(event -> searchProducts(searchTableModel));
        page.add(searchCard, BorderLayout.CENTER);
        return page;
    }

    private JPanel createReportsPage() {
        // GUI screen: Reports summary and note about features planned for a later phase.
        JPanel page = createPagePanel();
        JPanel reportCard = createCardPanel(new BorderLayout(0, 16));
        reportCard.add(createSectionTitle("Sales and Inventory Report Summary"), BorderLayout.NORTH);
        reportSummaryLabel.setVerticalAlignment(SwingConstants.TOP);
        reportSummaryLabel.setFont(uiFont(Font.PLAIN, 15));
        reportSummaryLabel.setForeground(DARK_TEXT);
        reportCard.add(reportSummaryLabel, BorderLayout.CENTER);
        reportCard.add(createMutedLabel("Use the Products screen to sort complete records by ID, name, category, unit price, or stock."), BorderLayout.SOUTH);
        page.add(reportCard, BorderLayout.CENTER);
        return page;
    }

    private JPanel createStructurePage() {
        // GUI screen: Structure Demo text describing the custom data structures in use.
        JPanel page = createPagePanel();
        JPanel structureCard = createCardPanel(new BorderLayout());
        structureLabel.setVerticalAlignment(SwingConstants.TOP);
        structureLabel.setFont(uiFont(Font.PLAIN, 15));
        structureLabel.setForeground(DARK_TEXT);
        structureCard.add(structureLabel, BorderLayout.CENTER);
        page.add(structureCard, BorderLayout.CENTER);
        return page;
    }

    private JPanel createPagePanel() {
        // GUI helper: shared background, spacing, and margins used by each screen.
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setBackground(PAGE_COLOR);
        page.setBorder(BorderFactory.createEmptyBorder(16, 32, 32, 32));
        return page;
    }

    private JPanel createCardPanel(LayoutManager layout) {
        // GUI helper: shared white card (thin border, rounded corners) used to group controls and information.
        RoundedPanel card = new RoundedPanel(layout, 16, CARD_COLOR, BORDER_COLOR);
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        return card;
    }

    private JPanel createMetricCard(String title, JLabel valueLabel, String caption, IconKind icon, boolean danger) {
        // GUI helper: one Dashboard metric card (title and icon, large value, short caption).
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 16), 16, CARD_COLOR, BORDER_COLOR);
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(uiFont(Font.BOLD, 14));
        titleLabel.setForeground(DARK_TEXT);
        top.add(titleLabel, BorderLayout.WEST);
        top.add(new JLabel(new LineIcon(icon, 20, MUTED_TEXT)), BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        valueLabel.setFont(uiFont(Font.BOLD, 32));
        valueLabel.setForeground(danger ? DANGER_COLOR : DARK_TEXT);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel captionLabel = new JLabel(caption);
        captionLabel.setFont(uiFont(Font.PLAIN, 13));
        captionLabel.setForeground(MUTED_TEXT);
        captionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(valueLabel);
        body.add(captionLabel);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void addFormColumn(JPanel panel, int column, String label, JTextField field, double weight) {
        // GUI helper: place a label directly above its input field in the Products form.
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.weightx = weight;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, column == 0 ? 0 : 7, 0, column == 4 ? 0 : 7);

        constraints.gridy = 0;
        constraints.insets.bottom = 8;
        panel.add(createFormLabel(label), constraints);

        constraints.gridy = 1;
        constraints.insets.bottom = 0;
        panel.add(field, constraints);
    }

    private void addRow(JPanel panel, Component component, int row, int topGap) {
        // GUI helper: stack one full-width row in a single-column card.
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTH;
        constraints.insets = new Insets(topGap, 0, 0, 0);
        panel.add(component, constraints);
    }

    private JPanel createFieldRow(String label, JTextField field) {
        // GUI helper: a label above a text field in the Sales Transactions form.
        JPanel row = new JPanel(new BorderLayout(0, 8));
        row.setOpaque(false);
        row.add(createFormLabel(label), BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    // ------------------------------------------------------------------
    // Theme helpers (appearance only)
    // ------------------------------------------------------------------

    /** Best installed clean sans-serif font. */
    private static final String UI_FONT_FAMILY = pickFontFamily();

    private static String pickFontFamily() {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String family : new String[]{"Inter", "Segoe UI", "Helvetica Neue", "SF Pro Text", "Roboto", "Arial", "DejaVu Sans"}) {
            if (installed.contains(family)) {
                return family;
            }
        }
        return Font.SANS_SERIF;
    }

    private static Font uiFont(int style, int size) {
        return new Font(UI_FONT_FAMILY, style, size);
    }

    private static String subtitleFor(String pageName) {
        // GUI text: short description shown under each page title.
        switch (pageName) {
            case "Dashboard": return "Overview of your stock and recent activity";
            case "Products": return "Manage products and sort records by a selected field";
            case "Sales Transactions": return "Record sales and update stock automatically";
            case "Inventory": return "Monitor current stock levels";
            case "Product Search": return "Find products by ID or name";
            case "Reports": return "Live inventory summary";
            case "Structure Demo": return "See how the custom data structures work";
            default: return "";
        }
    }

    private static void installTheme() {
        // GUI theme: defaults used by anything created later, including the JOptionPane pop-ups.
        Font body = uiFont(Font.PLAIN, 14);
        Font bold = uiFont(Font.BOLD, 14);
        UIManager.put("Label.font", body);
        UIManager.put("Label.foreground", DARK_TEXT);
        UIManager.put("Panel.background", PAGE_COLOR);
        UIManager.put("OptionPane.background", PAGE_COLOR);
        UIManager.put("OptionPane.messageForeground", DARK_TEXT);
        UIManager.put("OptionPane.messageFont", body);
        UIManager.put("OptionPane.buttonFont", bold);
        UIManager.put("Button.font", bold);
        UIManager.put("TextField.font", uiFont(Font.PLAIN, 15));
    }

    private JLabel createSectionTitle(String text) {
        // GUI helper: card heading.
        JLabel label = new JLabel(text);
        label.setFont(uiFont(Font.BOLD, 18));
        label.setForeground(DARK_TEXT);
        return label;
    }

    private JLabel createFormLabel(String text) {
        // GUI helper: small bold label naming an input.
        JLabel label = new JLabel(text);
        label.setFont(uiFont(Font.BOLD, 13));
        label.setForeground(DARK_TEXT);
        return label;
    }

    private JLabel createMutedLabel(String text) {
        // GUI helper: secondary text in a softer grey.
        JLabel label = new JLabel(text);
        label.setFont(uiFont(Font.PLAIN, 14));
        label.setForeground(MUTED_TEXT);
        return label;
    }

    private JTextField createField() {
        // GUI helper: outlined rounded input field.
        return new ModernField(false, null);
    }

    private JScrollPane createScrollPane(Component view) {
        // GUI helper: borderless scroll area with slim rounded scroll bars.
        JScrollPane scrollPane = new JScrollPane(view);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        styleScrollBar(scrollPane.getVerticalScrollBar());
        styleScrollBar(scrollPane.getHorizontalScrollBar());
        return scrollPane;
    }

    private void styleScrollBar(JScrollBar bar) {
        bar.setUI(new ModernScrollBarUI());
        bar.setBackground(Color.WHITE);
        bar.setOpaque(true);
    }

    private JPanel createTableFrame(JTable table) {
        // GUI helper: table inside a thin rounded outline, like the reference design.
        RoundedPanel frame = new RoundedPanel(new BorderLayout(), 12, Color.WHITE, BORDER_COLOR);
        frame.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        frame.add(createScrollPane(table), BorderLayout.CENTER);
        return frame;
    }

    private JTable createTable(DefaultTableModel model) {
        // GUI helper: clean table with hairline row dividers, pill badges, and a quiet header row.
        JTable table = new JTable(model);
        table.setFont(uiFont(Font.PLAIN, 14));
        table.setForeground(DARK_TEXT);
        table.setBackground(Color.WHITE);
        table.setRowHeight(52);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ROW_LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(SOFT_FILL);
        table.setSelectionForeground(DARK_TEXT);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new CellRenderer());

        for (int column = 0; column < table.getColumnCount(); column++) {
            String name = table.getColumnName(column);
            int width = name.equals("Product Name") ? 240 : name.equals("Category") ? 150
                    : name.equals("Available Stock") ? 150 : name.equals("Status") ? 150 : 120;
            table.getColumnModel().getColumn(column).setPreferredWidth(width);
            if (name.equals("Category")) {
                table.getColumnModel().getColumn(column).setCellRenderer(new BadgeRenderer(false));
            } else if (name.equals("Status")) {
                table.getColumnModel().getColumn(column).setCellRenderer(new BadgeRenderer(true));
            }
        }

        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(0, 46));
        header.setBackground(Color.WHITE);
        return table;
    }

    private void updateLowStockAlert(ArrayList<String> lowItems) {
        // GUI display: show a pink alert with one red pill per low/out-of-stock product.
        lowStockBadgePanel.removeAll();
        int shown = Math.min(lowItems.size(), 6);
        for (int i = 0; i < shown; i++) {
            lowStockBadgePanel.add(new Pill(lowItems.get(i), DANGER_COLOR, Color.WHITE, null, uiFont(Font.BOLD, 13), 5, 12));
        }
        if (lowItems.size() > shown) {
            lowStockBadgePanel.add(new Pill("+" + (lowItems.size() - shown) + " more", Color.WHITE, DANGER_DARK,
                    DANGER_LINE, uiFont(Font.BOLD, 13), 5, 12));
        }
        lowStockAlertHolder.setVisible(!lowItems.isEmpty());
        lowStockBadgePanel.revalidate();
        lowStockBadgePanel.repaint();
    }

    // ------------------------------------------------------------------
    // Custom-painted components
    // ------------------------------------------------------------------

    private static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    /** Panel with rounded corners and a thin outline (outline is drawn on top of the children). */
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fill;
        private final Color line;

        RoundedPanel(LayoutManager layout, int radius, Color fill, Color line) {
            super(layout);
            this.radius = radius;
            this.fill = fill;
            this.line = line;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius * 2, radius * 2);
            g2.dispose();
        }

        @Override
        protected void paintChildren(Graphics g) {
            super.paintChildren(g);
            if (line != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                g2.setColor(line);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius * 2, radius * 2);
                g2.dispose();
            }
        }
    }

    /** Fully rounded label used for badges and chips. */
    private static final class Pill extends JLabel {
        private final Color fill;
        private final Color line;

        Pill(String text, Color fill, Color textColor, Color line, Font font, int vertical, int horizontal) {
            super(text);
            this.fill = fill;
            this.line = line;
            setOpaque(false);
            setFont(font);
            setForeground(textColor);
            setBorder(BorderFactory.createEmptyBorder(vertical, horizontal, vertical, horizontal));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            if (line != null) {
                g2.setColor(line);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private enum ButtonStyle { PRIMARY, OUTLINE, DANGER, NAV }

    /** Rounded button with hover and pressed states. */
    private static final class ModernButton extends JButton {
        private final ButtonStyle style;
        private boolean active;

        ModernButton(String text, ButtonStyle style) {
            super(text);
            this.style = style;
            setUI(new BasicButtonUI());
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setMargin(new Insets(0, 0, 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (style == ButtonStyle.NAV) {
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
                setFont(uiFont(Font.PLAIN, 14));
                setForeground(SUBTLE_TEXT);
            } else {
                setBorder(BorderFactory.createEmptyBorder(11, 20, 11, 20));
                setFont(uiFont(Font.BOLD, 14));
                setForeground(style == ButtonStyle.PRIMARY ? Color.WHITE
                        : style == ButtonStyle.DANGER ? DANGER_COLOR : DARK_TEXT);
            }
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? DARK_TEXT : SUBTLE_TEXT);
            setFont(uiFont(active ? Font.BOLD : Font.PLAIN, 14));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            ButtonModel model = getModel();
            boolean pressed = model.isArmed() && model.isPressed();
            boolean hover = model.isRollover();
            Color fill = null;
            Color line = null;
            switch (style) {
                case PRIMARY:
                    fill = pressed ? new Color(63, 63, 70) : hover ? new Color(39, 39, 42) : ACCENT_COLOR;
                    break;
                case OUTLINE:
                    fill = pressed ? BORDER_COLOR : hover ? SOFT_FILL : Color.WHITE;
                    line = BORDER_COLOR;
                    break;
                case DANGER:
                    fill = pressed ? new Color(254, 226, 232) : hover ? new Color(254, 242, 244) : Color.WHITE;
                    line = DANGER_LINE;
                    break;
                case NAV:
                    fill = active ? new Color(236, 236, 239) : (hover || pressed) ? new Color(241, 241, 243) : null;
                    break;
                default:
                    break;
            }
            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            }
            if (line != null) {
                g2.setColor(line);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Rounded text input, outlined (forms) or softly filled with an icon (search). */
    private static final class ModernField extends JTextField {
        private final boolean filled;
        private final Icon leadingIcon;

        ModernField(boolean filled, Icon leadingIcon) {
            this.filled = filled;
            this.leadingIcon = leadingIcon;
            setOpaque(false);
            setFont(uiFont(Font.PLAIN, 15));
            setForeground(DARK_TEXT);
            setCaretColor(DARK_TEXT);
            setSelectionColor(new Color(214, 228, 252));
            setSelectedTextColor(DARK_TEXT);
            setBorder(BorderFactory.createEmptyBorder(12, leadingIcon == null ? 14 : 44, 12, 14));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent event) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent event) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g2.setColor(filled ? SOFT_FILL : Color.WHITE);
            g2.fillRoundRect(0, 0, w, h, 16, 16);
            if (isFocusOwner()) {
                g2.setColor(new Color(9, 9, 11));
                g2.drawRoundRect(0, 0, w, h, 16, 16);
            } else if (!filled) {
                g2.setColor(INPUT_BORDER);
                g2.drawRoundRect(0, 0, w, h, 16, 16);
            }
            if (leadingIcon != null) {
                leadingIcon.paintIcon(this, g2, 16, (getHeight() - leadingIcon.getIconHeight()) / 2);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Black rounded square with a white box icon, used as the app logo. */
    private static final class LogoTile extends JComponent {
        private final Icon icon = new LineIcon(IconKind.BOX, 20, Color.WHITE);

        LogoTile() {
            setPreferredSize(new Dimension(40, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setColor(ACCENT_COLOR);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            icon.paintIcon(this, g2, (getWidth() - 20) / 2, (getHeight() - 20) / 2);
            g2.dispose();
        }
    }

    private enum IconKind { GRID, BOX, TREND, LAYERS, SEARCH, CHART, TREE, DOLLAR, ALERT }

    /** Simple outline icons drawn with vector strokes (no image files needed). */
    private static final class LineIcon implements Icon {
        private final IconKind kind;
        private final int size;
        private final Color fixedColor;

        LineIcon(IconKind kind, int size, Color fixedColor) {
            this.kind = kind;
            this.size = size;
            this.fixedColor = fixedColor;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.translate(x, y);
            double scale = size / 24.0;
            g2.scale(scale, scale);
            g2.setColor(fixedColor != null ? fixedColor : c.getForeground());
            g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (kind) {
                case GRID:
                    g2.draw(new RoundRectangle2D.Float(3, 3, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Float(14, 3, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Float(3, 14, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Float(14, 14, 7, 7, 2, 2));
                    break;
                case BOX:
                    poly(g2, true, 12, 2, 21, 7, 21, 17, 12, 22, 3, 17, 3, 7);
                    poly(g2, false, 3, 7, 12, 12, 21, 7);
                    poly(g2, false, 12, 12, 12, 22);
                    break;
                case TREND:
                    poly(g2, false, 2, 17, 9, 10, 13, 14, 22, 5);
                    poly(g2, false, 16, 5, 22, 5, 22, 11);
                    break;
                case LAYERS:
                    poly(g2, true, 12, 3, 22, 8, 12, 13, 2, 8);
                    poly(g2, false, 2, 12, 12, 17, 22, 12);
                    poly(g2, false, 2, 16, 12, 21, 22, 16);
                    break;
                case SEARCH:
                    g2.draw(new Ellipse2D.Float(3, 3, 14, 14));
                    g2.draw(new Line2D.Float(15, 15, 21, 21));
                    break;
                case CHART:
                    g2.draw(new Line2D.Float(6, 20, 6, 12));
                    g2.draw(new Line2D.Float(12, 20, 12, 4));
                    g2.draw(new Line2D.Float(18, 20, 18, 9));
                    break;
                case TREE:
                    g2.draw(new Ellipse2D.Float(9.5f, 2.5f, 5, 5));
                    g2.draw(new Ellipse2D.Float(3.5f, 16.5f, 5, 5));
                    g2.draw(new Ellipse2D.Float(15.5f, 16.5f, 5, 5));
                    poly(g2, false, 12, 7.5f, 12, 12);
                    poly(g2, false, 6, 16.5f, 6, 12, 18, 12, 18, 16.5f);
                    break;
                case DOLLAR:
                    g2.draw(new Line2D.Float(12, 2, 12, 22));
                    Path2D.Float s = new Path2D.Float();
                    s.moveTo(17, 7);
                    s.curveTo(17, 5, 14.5f, 4.5f, 12, 4.5f);
                    s.curveTo(9, 4.5f, 7, 6, 7, 8.2f);
                    s.curveTo(7, 10.5f, 9, 11.2f, 12, 12);
                    s.curveTo(15, 12.8f, 17, 13.5f, 17, 15.8f);
                    s.curveTo(17, 18, 15, 19.5f, 12, 19.5f);
                    s.curveTo(9.5f, 19.5f, 7, 19, 7, 17);
                    g2.draw(s);
                    break;
                case ALERT:
                    poly(g2, true, 12, 3, 22, 20, 2, 20);
                    poly(g2, false, 12, 9, 12, 14);
                    g2.draw(new Line2D.Float(12, 17.2f, 12, 17.4f));
                    break;
                default:
                    break;
            }
            g2.dispose();
        }

        private static void poly(Graphics2D g2, boolean closed, float... p) {
            Path2D.Float path = new Path2D.Float();
            path.moveTo(p[0], p[1]);
            for (int i = 2; i < p.length; i += 2) {
                path.lineTo(p[i], p[i + 1]);
            }
            if (closed) {
                path.closePath();
            }
            g2.draw(path);
        }
    }

    /** Table body cells: same default behaviour, with comfortable padding and a soft selection colour. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            setBackground(isSelected ? SOFT_FILL : Color.WHITE);
            setForeground(DARK_TEXT);
            return this;
        }
    }

    /** Table header cells: plain bold text with a hairline underneath. */
    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setOpaque(true);
            setBackground(Color.WHITE);
            setForeground(SUBTLE_TEXT);
            setFont(uiFont(Font.BOLD, 13));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                    BorderFactory.createEmptyBorder(0, 14, 0, 14)));
            return this;
        }
    }

    /** Draws a table value as a pill: outlined for categories, coloured for stock status. */
    private static final class BadgeRenderer implements TableCellRenderer {
        private final BadgeCell cell = new BadgeCell();
        private final boolean status;

        BadgeRenderer(boolean status) {
            this.status = status;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString();
            Color rowColor = isSelected ? SOFT_FILL : Color.WHITE;
            if (!status) {
                cell.set(text, Color.WHITE, DARK_TEXT, BORDER_COLOR, rowColor, false);
            } else if ("In Stock".equals(text)) {
                cell.set(text, ACCENT_COLOR, Color.WHITE, null, rowColor, true);
            } else if ("Low Stock".equals(text)) {
                cell.set(text, DANGER_COLOR, Color.WHITE, null, rowColor, true);
            } else if ("Out of Stock".equals(text)) {
                cell.set(text, DANGER_SOFT, DANGER_DARK, DANGER_LINE, rowColor, true);
            } else {
                cell.set(text, Color.WHITE, DARK_TEXT, BORDER_COLOR, rowColor, false);
            }
            return cell;
        }
    }

    private static final class BadgeCell extends JPanel {
        private String text = "";
        private Color pillFill = Color.WHITE;
        private Color pillText = DARK_TEXT;
        private Color pillLine;
        private Color rowColor = Color.WHITE;
        private boolean bold;

        BadgeCell() {
            setOpaque(false);
        }

        void set(String text, Color fill, Color textColor, Color line, Color rowColor, boolean bold) {
            this.text = text;
            this.pillFill = fill;
            this.pillText = textColor;
            this.pillLine = line;
            this.rowColor = rowColor;
            this.bold = bold;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setColor(rowColor);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (!text.isEmpty()) {
                g2.setFont(uiFont(bold ? Font.BOLD : Font.PLAIN, 12));
                FontMetrics metrics = g2.getFontMetrics();
                int pillWidth = metrics.stringWidth(text) + 26;
                int pillHeight = 26;
                int x = 14;
                int y = (getHeight() - pillHeight) / 2;
                g2.setColor(pillFill);
                g2.fillRoundRect(x, y, pillWidth, pillHeight, pillHeight, pillHeight);
                if (pillLine != null) {
                    g2.setColor(pillLine);
                    g2.drawRoundRect(x, y, pillWidth, pillHeight, pillHeight, pillHeight);
                }
                g2.setColor(pillText);
                g2.drawString(text, x + 13, y + (pillHeight - metrics.getHeight()) / 2 + metrics.getAscent());
            }
            g2.dispose();
        }
    }

    /** Slim rounded scroll bar with no arrow buttons. */
    private static final class ModernScrollBarUI extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton button = new JButton();
            Dimension none = new Dimension(0, 0);
            button.setPreferredSize(none);
            button.setMinimumSize(none);
            button.setMaximumSize(none);
            return button;
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            return new Dimension(12, 12);
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            // transparent track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setColor(isThumbRollover() ? new Color(161, 161, 170) : new Color(212, 212, 216));
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2, thumbBounds.width - 4, thumbBounds.height - 4, 8, 8);
            g2.dispose();
        }
    }

    // GUI action: read the form fields, delegate validation/storage to InventoryService,
    // clear the form on success, show a message, then refresh the displayed data.
    private void addProduct() {
        try {
            service.addProduct(productIdField.getText(), productNameField.getText(),
                    categoryField.getText(), priceField.getText(), stockField.getText());
            clearProductFields();
            showInformation("Product added successfully.");
            refreshScreen();
        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    // GUI action: use Product ID to find a record and update only the nonblank fields;
    // show success or validation feedback, then clear the form and refresh the screen.
    private void updateProduct() {
        try {
            service.updateProductFields(productIdField.getText(), productNameField.getText(),
                    categoryField.getText(), priceField.getText(), stockField.getText());
            clearProductFields();
            showInformation("Product updated successfully. Blank fields were left unchanged.");
            refreshScreen();
        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    // GUI action: send the entered ID to InventoryService for deletion, clear fields on success,
    // show feedback, and refresh the tables and summaries.
    private void deleteProduct() {
        try {
            service.deleteProduct(productIdField.getText());
            clearProductFields();
            showInformation("Product deleted successfully.");
            refreshScreen();
        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    // GUI action: send product ID and quantity to InventoryService; on success clear quantity,
    // show feedback, and refresh the stock tables and totals.
    private void recordSale() {
        try {
            service.recordSale(saleIdField.getText(), saleUnitsField.getText());
            saleUnitsField.setText("");
            showInformation("Sale recorded and stock updated.");
            refreshScreen();
        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    // GUI action: clear old results, request matches from InventoryService, then add each match as a table row.
    private void searchProducts(DefaultTableModel searchTableModel) {
        try {
            searchTableModel.setRowCount(0);
            Product[] matches = service.searchProducts(searchField.getText());
            for (Product product : matches) {
                searchTableModel.addRow(createSearchRow(product));
            }
            if (matches.length == 0) {
                showInformation("No product ID or exact product name matched your search.");
            }
        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    // GUI action: called by Undo Latest Action on the Dashboard.
    private void undoLatestAction() {
        try {
            showInformation(service.undoLatestAction());
            refreshScreen();
        } catch (IllegalStateException exception) {
            showWarning(exception.getMessage());
        }
    }

    // GUI action: called by Redo Latest Action on the Dashboard.
    private void redoLatestAction() {
        try {
            showInformation(service.redoLatestAction());
            refreshScreen();
        } catch (IllegalStateException exception) {
            showWarning(exception.getMessage());
        }
    }

    private void showPage(String pageName) {
        // GUI navigation: update the header title and display the selected screen.
        pageTitleLabel.setText(pageName);
        pageSubtitleLabel.setText(subtitleFor(pageName));
        highlightNavigation(pageName);
        pageLayout.show(pagePanel, pageName);
        refreshScreen();
    }

    /** Updates the visible tables and dashboard figures after every action. */
    private void refreshScreen() {
        // GUI refresh: clear and repopulate product/inventory tables from the service,
        // then recalculate the Dashboard, Reports, and Structure Demo labels.
        refreshProductTable();
        inventoryTableModel.setRowCount(0);
        ArrayList<String> lowItems = new ArrayList<>();
        for (Product product : service.getAllProducts()) {
            inventoryTableModel.addRow(createInventoryRow(product));
            if (!"In Stock".equals(getStockStatus(product))) {
                lowItems.add(product.getName() + " (" + product.getStock() + " left)");
            }
        }
        updateLowStockAlert(lowItems);

        totalProductsValueLabel.setText(String.valueOf(service.getProductCount()));
        lowStockValueLabel.setText(String.valueOf(service.getLowStockCount()));
        totalSalesValueLabel.setText(String.valueOf(service.getTotalUnitsSold()));
        totalStockValueLabel.setText(String.valueOf(service.getTotalStock()));

        dashboardSummaryLabel.setText("<html><p><b>Products in the system:</b> " + service.getProductCount()
                + "</p><p style='margin-top:12px'><b>Low or out-of-stock products:</b> " + service.getLowStockCount()
                + "</p><p style='margin-top:12px'><b>Most recent stack action:</b> " + service.getLatestHistoryDescription()
                + "</p><p style='margin-top:12px'>Use the sidebar to manage products, record sales, check inventory, search products, or demonstrate the required data structures.</p></html>");

        structureLabel.setText("<html><h2>Data Structure Demonstration</h2>"
                + "<p><b>Custom Dynamic Array</b></p>"
                + "<p style='margin-top:6px'>Size (stored products): " + service.getProductCount() + "<br>"
                + "Capacity (available slots): " + service.getProductCapacity() + "</p>"
                + "<p style='margin-top:6px'>The capacity doubles when the array becomes full. Products are stored, accessed, removed, and displayed through this custom array.</p>"
                + "<p style='margin-top:16px'><b>Separate-Chaining Hash Indexes</b></p>"
                + "<p style='margin-top:6px'>Product IDs: " + service.getProductIdIndexSize() + " entries / "
                + service.getProductIdIndexCapacity() + " buckets (load factor "
                + String.format("%.2f", service.getProductIdIndexLoadFactor()) + ").<br>"
                + "Distinct names: " + service.getProductNameIndexSize() + " entries / "
                + service.getProductNameIndexCapacity() + " buckets.<br>"
                + "All three indexes rehash above a 0.75 load factor.</p>"
                + "<p style='margin-top:16px'><b>Stable Merge Sort</b></p>"
                + "<p style='margin-top:6px'>The Products screen sorts a display copy by ID, name, category, unit price, or stock. Stored order and undo positions are preserved.</p>"
                + "<p style='margin-top:16px'><b>Action History Stack</b></p>"
                + "<p style='margin-top:6px'>Top action: " + service.getLatestHistoryDescription() + "</p>"
                + "<p style='margin-top:6px'>The undo and redo stacks follow Last-In, First-Out. New changes clear redo history.</p></html>");

        reportSummaryLabel.setText("<html><p><b>Total product records:</b> " + service.getProductCount()
                + "</p><p style='margin-top:12px'><b>Low stock items:</b> " + service.getLowStockCount()
                + "</p><p style='margin-top:12px'><b>Current array capacity:</b> " + service.getProductCapacity()
                + "</p><p style='margin-top:12px'>Product sorting is available from the Products screen. This report is a live inventory summary; sales value and transaction history are not stored.</p></html>");
    }

    private void refreshProductTable() {
        productTableModel.setRowCount(0);
        for (Product product : productsForDisplay()) {
            productTableModel.addRow(createProductRow(product));
        }
    }

    private Product[] productsForDisplay() {
        Product[] displayCopy = service.getAllProducts();
        String selectedField = (String) productSortCombo.getSelectedItem();
        if (selectedField == null || "Display order".equals(selectedField)) return displayCopy;

        Comparator<Product> comparator;
        switch (selectedField) {
            case "Product ID":
                comparator = Comparator.comparing(Product::getProductId, String.CASE_INSENSITIVE_ORDER);
                break;
            case "Product name":
                comparator = Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER);
                break;
            case "Category":
                comparator = Comparator.comparing(Product::getCategory, String.CASE_INSENSITIVE_ORDER);
                break;
            case "Unit price":
                comparator = Comparator.comparingDouble(Product::getPrice);
                break;
            case "Stock quantity":
                comparator = Comparator.comparingInt(Product::getStock);
                break;
            default:
                return displayCopy;
        }
        MergeSort.sort(displayCopy, comparator);
        return displayCopy;
    }

    private DefaultTableModel createProductTableModel() {
        // GUI data setup: columns and editability rules for the Products table.
        return new DefaultTableModel(new String[]{"Product ID", "Product Name", "Category", "Price", "Stock", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private DefaultTableModel createInventoryTableModel() {
        // GUI data setup: columns and editability rules for the Inventory table.
        return new DefaultTableModel(new String[]{"Product ID", "Product Name", "Category", "Available Stock", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private Object[] createProductRow(Product product) {
        // GUI table mapping: product data displayed in each Products table row.
        return new Object[]{product.getProductId(), product.getName(), product.getCategory(),
                String.format("%.2f", product.getPrice()), product.getStock(), getStockStatus(product)};
    }

    private Object[] createInventoryRow(Product product) {
        // GUI table mapping: product data displayed in each Inventory table row.
        return new Object[]{product.getProductId(), product.getName(), product.getCategory(),
                product.getStock(), getStockStatus(product)};
    }

    private Object[] createSearchRow(Product product) {
        // GUI table mapping: product data displayed in each Product Search result row.
        return new Object[]{product.getProductId(), product.getName(), product.getCategory(),
                product.getStock(), String.format("%.2f", product.getPrice())};
    }

    private String getStockStatus(Product product) {
        // GUI display rule: convert stock quantity into the status text shown in the tables.
        if (product.getStock() == 0) return "Out of Stock";
        if (product.getStock() <= 5) return "Low Stock";
        return "In Stock";
    }

    private void clearProductFields() {
        productIdField.setText("");
        productNameField.setText("");
        categoryField.setText("");
        priceField.setText("");
        stockField.setText("");
    }

    private void showInformation(String message) {
        // GUI feedback: show a successful-action or informational popup dialog.
        JOptionPane.showMessageDialog(this, message, "StockWise", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showWarning(String message) {
        // GUI feedback: show a validation or input warning popup dialog.
        JOptionPane.showMessageDialog(this, message, "Check your input", JOptionPane.WARNING_MESSAGE);
    }
}
