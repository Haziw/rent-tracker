package my.um.wix1002.rentTracker;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Thin Swing UI layer for Rent Tracker using an explicit JFrame instance.
 * Delegates unit/payment logic to RentalManager, file I/O to FileStorage,
 * AI queries to AIHelper, and catches domain exceptions for UI display.
 */
public class MainApp {
    private static final String CARD_HOME = "HOME";
    private static final String CARD_LANDLORD = "LANDLORD";
    private static final String CARD_TENANT = "TENANT";
    private static final String CARD_ASK_AI = "ASK_AI";

    private static final String RECEIPTS_DIR_NAME = "receipts";
    private static final String STORAGE_FILE_NAME = "rent_tracker_data.txt";
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final JFrame frame = new JFrame();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);

    private final RentalManager rentalManager;
    private final FileStorage fileStorage;
    private final AIHelper aiHelper;

    private Property activeTenantUnit = null;
    private YearMonth selectedBillingMonth = YearMonth.now();

    // Landlord UI state
    private final JPanel landlordListPanel = new JPanel();
    private final JLabel landlordUnitCountLabel = new JLabel("0 units");
    private final JLabel landlordMonthLabel = new JLabel("");

    // Tenant UI state
    private final JLabel tenantActiveUnitLabel = new JLabel("Unit -");
    private final JLabel tenantInfoLabel = new JLabel("");
    private final JPanel tenantHistoryPanel = new JPanel();
    private final JTextField tenantMonthField = createCenteredField(YearMonth.now().format(MONTH_FORMAT));
    private final JTextField tenantAmountField = createCenteredField("");
    private final JLabel tenantSelectedReceiptLabel = new JLabel("No file selected");
    private String pendingReceiptPath = "";

    // Ask AI UI state
    private final JComboBox<String> aiUnitSelector = new JComboBox<>();
    private final JTextArea aiPromptArea = new JTextArea(2, 28);
    private final JLabel aiScopeLabel = new JLabel("Scope: Active unit only");
    private JTextArea aiResponseArea = new JTextArea();

    public MainApp() {  // Constructor
        frame.setTitle("Rent Tracker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1160, 760);
        frame.setMinimumSize(new Dimension(900, 620));
        frame.setLocationRelativeTo(null);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        ensureReceiptsFolder();  // 2. call ensureReceiptsFolder method (line 120)

        this.rentalManager = new RentalManager();
        this.fileStorage = new FileStorage(STORAGE_FILE_NAME);
        this.aiHelper = new AIHelper();

        loadDataOnStartup();  // 3. call loadDataOnStartup method (line 126)

        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(UiComponents.PAGE_BG);

        frame.add(buildHeaderBar(), BorderLayout.NORTH);  // 4. call buildHeaderBar method (line 162)

        cardContainer.setBackground(UiComponents.PAGE_BG);
        cardContainer.add(buildHomeScreen(), CARD_HOME);
        cardContainer.add(buildLandlordScreen(), CARD_LANDLORD);
        cardContainer.add(buildTenantScreen(), CARD_TENANT);
        cardContainer.add(buildAskAiScreen(), CARD_ASK_AI);

        frame.add(cardContainer, BorderLayout.CENTER);
        showScreen(CARD_HOME);  // 5. call buildHomeScreen method (line 172)
    }

    public void showWindow() {  // Makes the main window visible
        frame.setVisible(true);
    }

    private void ensureReceiptsFolder() {  // Creates the receipts directory if it doesn't exist
        File receiptsDir = new File(RECEIPTS_DIR_NAME);
        if (!receiptsDir.exists()) {
            receiptsDir.mkdirs();
        }
    }

    private void loadDataOnStartup() {  // Loads saved units from storage into the manager
        try {
            Property[] loaded = fileStorage.loadUnits();
            rentalManager.setUnits(loaded);
        } catch (Exception ex) {
            showError("Failed to load data: " + ex.getMessage());
        }
    }

    private void saveData() {  // Saves units from manager to storage
        try {
            fileStorage.saveUnits(rentalManager.getUnits());
        } catch (IOException ex) {
            showError("Failed to save data: " + ex.getMessage());
        }
    }

    private void showError(String message) {  // Displays an error message dialog
        String text = (message == null || message.trim().isEmpty()) ? "An unexpected error occurred." : message.trim();
        JOptionPane.showMessageDialog(frame, text, "Notice", JOptionPane.WARNING_MESSAGE);
    }

    private void showScreen(String screenName) {  // Switches between the 4 main screens (Home, Landlord, Tenant, Ask AI)
        if (CARD_LANDLORD.equals(screenName)) {
            selectedBillingMonth = YearMonth.now();
            refreshLandlordUnits();
        } else if (CARD_TENANT.equals(screenName)) {
            refreshTenantView();  // (line 611)
        } else if (CARD_ASK_AI.equals(screenName)) {
            refreshAskAiUnits();  // (line 831)
        }
        cardLayout.show(cardContainer, screenName);
    }

    private JPanel buildHeaderBar() {  // Builds the top app header bar
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiComponents.HEADER_BG);
        header.setBorder(new EmptyBorder(15, 40, 15, 40));

        header.add(UiComponents.createLabel("Rent Tracker", new Font("SansSerif", Font.BOLD, 20), Color.WHITE, false), BorderLayout.WEST);
        header.add(UiComponents.createLabel("Clear monthly rent & receipts", new Font("SansSerif", Font.PLAIN, 15), new Color(225, 236, 241), false), BorderLayout.EAST);
        return header;
    }

    private JPanel buildHomeScreen() {  // Builds the home screen with 3 navigation cards
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(36, 48, 36, 48));
        JPanel heroPanel = new JPanel();
        heroPanel.setLayout(new BoxLayout(heroPanel, BoxLayout.Y_AXIS));
        heroPanel.setBackground(UiComponents.PAGE_BG);
        heroPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel title = UiComponents.createLabel("Rent, without guesswork.", new Font("Serif", Font.BOLD, 40), UiComponents.INK_PRIMARY, true);
        title.setBorder(new EmptyBorder(8, 0, 8, 0));

        heroPanel.add(UiComponents.createLabel("RENT TRACKER", new Font("SansSerif", Font.BOLD, 14), UiComponents.INK_MUTED, true));
        heroPanel.add(title);
        heroPanel.add(UiComponents.createLabel("Simple tracking for landlords, tenants, and active unit checks.",
                new Font("SansSerif", Font.PLAIN, 17), UiComponents.INK_MUTED, true));

        JPanel cardsGrid = new JPanel(new GridLayout(1, 3, 20, 20));
        cardsGrid.setBackground(UiComponents.PAGE_BG);
        cardsGrid.setPreferredSize(new Dimension(930, 255));
        cardsGrid.setMaximumSize(new Dimension(980, 275));

        cardsGrid.add(createCenteredRoleCard("Landlord", "Manage units, check monthly status, and verify receipts.", "Landlord ->",
                e -> showScreen(CARD_LANDLORD)));  // 6. call buildLandlordScreen method (line 235)
        cardsGrid.add(createCenteredRoleCard("Tenant", "Sign in with unit number and password to submit rent.", "Tenant ->",
                e -> promptTenantLogin()));  // 6. call promptTenantLogin method (line 472)
        cardsGrid.add(createCenteredRoleCard("ASK AI", "Select a unit and check its payment status or details.", "ASK AI ->",
                e -> showScreen(CARD_ASK_AI)));  // 6. call buildAskAiScreen method (line 734)
        JPanel centerStage = new JPanel();
        centerStage.setLayout(new BoxLayout(centerStage, BoxLayout.Y_AXIS));
        centerStage.setBackground(UiComponents.PAGE_BG);
        centerStage.add(Box.createVerticalStrut(46));
        centerStage.add(wrapFlowCenter(cardsGrid));
        centerStage.add(Box.createVerticalGlue());

        root.add(heroPanel, BorderLayout.NORTH);
        root.add(centerStage, BorderLayout.CENTER);
        return root;
    }

    private JPanel createCenteredRoleCard(String headingText, String descriptionText, String buttonText, ActionListener action) {  // Builds an individual navigation card
        UiComponents.RoundedCardPanel card = new UiComponents.RoundedCardPanel(18);
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(22, 20, 22, 20));

        JTextArea desc = new JTextArea(descriptionText);
        desc.setEditable(false);
        desc.setFocusable(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setBackground(UiComponents.CARD_BG);
        desc.setForeground(UiComponents.INK_MUTED);
        desc.setFont(new Font("SansSerif", Font.PLAIN, 15));
        desc.setBorder(new EmptyBorder(6, 6, 6, 6));

        JButton btn = UiComponents.createPrimaryButton(buttonText);
        btn.addActionListener(action);

        card.add(UiComponents.createLabel(headingText, new Font("SansSerif", Font.BOLD, 20), UiComponents.INK_PRIMARY, true), BorderLayout.NORTH);
        card.add(desc, BorderLayout.CENTER);
        card.add(wrapFlowCenter(btn), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildLandlordScreen() {  // Builds the landlord management screen
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(24, 0, 24, 0));

        JPanel topArea = new JPanel(new BorderLayout(0, 14));
        topArea.setBackground(UiComponents.PAGE_BG);
        topArea.setBorder(new EmptyBorder(0, 48, 0, 48));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UiComponents.PAGE_BG);

        JButton backBtn = UiComponents.createSecondaryButton("<- Back");
        backBtn.addActionListener(e -> showScreen(CARD_HOME));

        JButton newUnitBtn = UiComponents.createPrimaryButton("+ New unit");
        newUnitBtn.addActionListener(e -> openNewUnitDialog());  // 6a. call openNewUnitDialog method (line 443)

        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(newUnitBtn, BorderLayout.EAST);

        JPanel leftTitleStack = new JPanel();
        leftTitleStack.setLayout(new BoxLayout(leftTitleStack, BoxLayout.Y_AXIS));
        leftTitleStack.setBackground(UiComponents.PAGE_BG);

        landlordUnitCountLabel.setForeground(UiComponents.INK_MUTED);
        landlordUnitCountLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        landlordUnitCountLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        leftTitleStack.add(UiComponents.createLabel("Rental units", new Font("Serif", Font.BOLD, 32), UiComponents.INK_PRIMARY, false));
        leftTitleStack.add(landlordUnitCountLabel);

        JPanel monthSliderBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        monthSliderBar.setBackground(UiComponents.PAGE_BG);

        JButton prevMonthBtn = UiComponents.createSecondaryButton("<- Prev");
        prevMonthBtn.addActionListener(e -> {
            selectedBillingMonth = selectedBillingMonth.minusMonths(1);
            refreshLandlordUnits();
        });

        landlordMonthLabel.setForeground(UiComponents.INK_PRIMARY);
        landlordMonthLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        landlordMonthLabel.setBorder(new EmptyBorder(0, 8, 0, 8));

        JButton nextMonthBtn = UiComponents.createSecondaryButton("Next ->");
        nextMonthBtn.addActionListener(e -> {
            selectedBillingMonth = selectedBillingMonth.plusMonths(1);
            refreshLandlordUnits();
        });

        JButton currentMonthBtn = UiComponents.createSecondaryButton("Current");
        currentMonthBtn.addActionListener(e -> {
            selectedBillingMonth = YearMonth.now();
            refreshLandlordUnits();
        });

        monthSliderBar.add(prevMonthBtn);
        monthSliderBar.add(landlordMonthLabel);
        monthSliderBar.add(nextMonthBtn);
        monthSliderBar.add(currentMonthBtn);

        JPanel titleAndMonthRow = new JPanel(new BorderLayout());
        titleAndMonthRow.setBackground(UiComponents.PAGE_BG);
        titleAndMonthRow.add(leftTitleStack, BorderLayout.WEST);
        titleAndMonthRow.add(monthSliderBar, BorderLayout.EAST);

        topArea.add(topBar, BorderLayout.NORTH);
        topArea.add(titleAndMonthRow, BorderLayout.SOUTH);

        landlordListPanel.setLayout(new BoxLayout(landlordListPanel, BoxLayout.Y_AXIS));
        landlordListPanel.setBackground(UiComponents.PAGE_BG);
        landlordListPanel.setBorder(new EmptyBorder(4, 48, 12, 48));

        JScrollPane scrollPane = new JScrollPane(landlordListPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getViewport().setBackground(UiComponents.PAGE_BG);

        root.add(topArea, BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);
        return root;
    }

    private void refreshLandlordUnits() {  // Refreshes the landlord unit list for the selected month
        landlordListPanel.removeAll();
        String activeMonthStr = selectedBillingMonth.format(MONTH_FORMAT);
        landlordMonthLabel.setText("Month: " + activeMonthStr);

        Property[] unitList = rentalManager.getUnits();
        int count = rentalManager.getUnitCount();  // 6c. call getUnitCount method (in RentalManager class)
        landlordUnitCountLabel.setText(count + (count == 1 ? " unit" : " units") + "  |  Month " + activeMonthStr);

        if (count == 0) {
            UiComponents.RoundedCardPanel emptyCard = new UiComponents.RoundedCardPanel(14);
            emptyCard.setLayout(new BorderLayout());
            emptyCard.setBorder(new EmptyBorder(24, 24, 24, 24));
            emptyCard.add(UiComponents.createLabel("No rental units available. Click '+ New unit' to add one.",
                    new Font("SansSerif", Font.PLAIN, 15), UiComponents.INK_MUTED, false), BorderLayout.CENTER);
            landlordListPanel.add(emptyCard);
        } else {
            for (int i = 0; i < count; i++) {
                if (unitList[i] != null) {
                    landlordListPanel.add(createLandlordUnitRow(unitList[i], activeMonthStr));  // 6d. call createLandlordUnitRow method (line 341)
                    landlordListPanel.add(Box.createVerticalStrut(12));
                }
            }
        }

        landlordListPanel.revalidate();
        landlordListPanel.repaint();
    }

    private JPanel createLandlordUnitRow(Property unit, String activeMonthStr) {  // Builds a single landlord unit row/card
        UiComponents.RoundedCardPanel row = new UiComponents.RoundedCardPanel(14);
        row.setLayout(new BorderLayout(16, 0));
        row.setBorder(new EmptyBorder(16, 22, 16, 22));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        PaymentRecord monthRecord = rentalManager.findPaymentForMonth(unit, activeMonthStr);  // 6f. call findPaymentForMonth method (in RentalManager class)
        String status = (monthRecord == null) ? PaymentRecord.STATUS_UNPAID : monthRecord.getStatus();

        JPanel leftInfo = new JPanel();
        leftInfo.setLayout(new BoxLayout(leftInfo, BoxLayout.Y_AXIS));
        leftInfo.setBackground(UiComponents.CARD_BG);

        String tenantDisplay = unit.getTenantName().isEmpty() ? "Unassigned" : unit.getTenantName();
        String paidInfo = (monthRecord == null) ? "Unpaid for " + activeMonthStr : "Paid RM " + String.format("%.2f", monthRecord.getAmount());

        JLabel detailLabel = UiComponents.createLabel("Tenant: " + tenantDisplay + "  |  Rent: RM " + String.format("%.2f", unit.getMonthlyRent())
                + "  |  " + paidInfo, new Font("SansSerif", Font.PLAIN, 14), UiComponents.INK_MUTED, false);
        detailLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        leftInfo.add(UiComponents.createLabel("Unit " + unit.getUnitId(), new Font("SansSerif", Font.BOLD, 17), UiComponents.INK_PRIMARY, false));
        leftInfo.add(detailLabel);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setBackground(UiComponents.CARD_BG);

        if (monthRecord != null && monthRecord.hasReceiptImage()) {
            JButton receiptBtn = UiComponents.createRowButton("View receipt", UiComponents.SECONDARY_BTN_BG, UiComponents.SECONDARY_BTN_HOVER, UiComponents.INK_PRIMARY);
            receiptBtn.addActionListener(e -> showReceiptPreview(monthRecord.getReceiptImagePath()));  // 6g. call showReceiptPreview method (line 718)
            actionsPanel.add(receiptBtn);
        }

        if (monthRecord != null && PaymentRecord.STATUS_PENDING.equals(status)) {
            JButton verifyBtn = UiComponents.createRowButton("Verify payment", UiComponents.PRIMARY_BTN_BG, UiComponents.PRIMARY_BTN_HOVER, Color.WHITE);

            verifyBtn.addActionListener(e -> {
                try {
                    rentalManager.verifyPayment(unit.getUnitId(), activeMonthStr);
                    saveData();  // (line 135)
                    refreshLandlordUnits();  // (line 311)
                } catch (InvalidPaymentException ex) {
                    showError(ex.getMessage());
                }
            });

            actionsPanel.add(verifyBtn);
        }

        JButton deleteBtn = UiComponents.createRowButton("Delete", UiComponents.DANGER_BG, UiComponents.DANGER_HOVER, UiComponents.DANGER_FG);

        deleteBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(frame, "Delete Unit " + unit.getUnitId() + " and its payment records?", "Confirm Delete", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    rentalManager.removeUnit(unit.getUnitId());
                    if (activeTenantUnit == unit) {
                        activeTenantUnit = null;
                    }
                    saveData();  // (line 135)
                    refreshLandlordUnits();  // (line 311)
                } catch (RuntimeException ex) {
                    showError(ex.getMessage());
                }
            }
        });

        actionsPanel.add(deleteBtn);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightGroup.setBackground(UiComponents.CARD_BG);
        rightGroup.add(UiComponents.createStatusBadge(status));
        rightGroup.add(actionsPanel);

        row.add(leftInfo, BorderLayout.WEST);
        row.add(rightGroup, BorderLayout.EAST);
        return row;
    }

    private JPanel buildFormPanel(String[] labels, Component[] fields) {  // Builds a Swing form panel from labels and fields
        JPanel form = new JPanel(new java.awt.GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.0;
            form.add(UiComponents.createLabel(labels[i], new Font("SansSerif", Font.BOLD, 15), UiComponents.INK_PRIMARY, false), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            fields[i].setFont(new Font("SansSerif", Font.PLAIN, 15));
            form.add(fields[i], gbc);
        }
        return form;
    }

    private void openNewUnitDialog() {  // Opens dialog to add a new rental unit (House, Shop, or Office)
        JComboBox<String> typeComboBox = new JComboBox<>(new String[]{"House", "Shop", "Office"});
        JTextField unitNumberField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);
        JTextField tenantNameField = new JTextField(16);
        JTextField rentField = new JTextField(16);

        JPanel form = buildFormPanel(
                new String[]{"Property type:", "Unit number:", "Password:", "Tenant name:", "Monthly rent (RM):"},
                new Component[]{typeComboBox, unitNumberField, passwordField, tenantNameField, rentField}
        );

        int result = JOptionPane.showConfirmDialog(frame, form, "New Rental Unit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String selectedType = (String) typeComboBox.getSelectedItem();
            String unitNumber = unitNumberField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();
            String tenantName = tenantNameField.getText().trim();
            double rent = Double.parseDouble(rentField.getText().trim());

            if (unitNumber.isEmpty()) {
                showError("Please enter a unit number.");
                return;
            }
            if (rent <= 0) {
                showError("Monthly rent must be greater than 0.");
                return;
            }

            Property created;
            if ("Shop".equalsIgnoreCase(selectedType)) {
                created = new Shop(unitNumber, password, rent, tenantName);
            } else if ("Office".equalsIgnoreCase(selectedType)) {
                created = new Office(unitNumber, password, rent, tenantName);
            } else {
                created = new House(unitNumber, password, rent, tenantName);
            }

            rentalManager.addUnit(created);
            saveData();
            refreshLandlordUnits();
        } catch (NumberFormatException ex) {
            showError("Please enter a valid number for monthly rent.");
        } catch (DuplicateUnitException | StorageFullException ex) {
            showError(ex.getMessage());
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }
    
    private void promptTenantLogin() {  // Opens tenant login dialog and authenticates
        JTextField unitNumberField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);

        JPanel panel = buildFormPanel(new String[]{"Your unit number:", "Password:"}, new Component[]{unitNumberField, passwordField});

        int option = JOptionPane.showConfirmDialog(frame, panel, "Tenant Access", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String unitNumber = unitNumberField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            Property matched = rentalManager.authenticateTenant(unitNumber, password);  // 6a. call authenticateTenant method (in RentalManager class)
            if (matched == null) {
                showError("Invalid unit number or password.");
                return;
            }

            activeTenantUnit = matched;
            pendingReceiptPath = "";
            tenantSelectedReceiptLabel.setText("No file selected");
            tenantMonthField.setText(YearMonth.now().format(MONTH_FORMAT));
            tenantAmountField.setText(String.format("%.2f", matched.getMonthlyRent()));
            showScreen(CARD_TENANT);  // 6b. call buildTenantScreen method (line 499)
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    private JPanel buildTenantScreen() {  // Builds the tenant payment screen
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(24, 48, 28, 48));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UiComponents.PAGE_BG);

        JButton backBtn = UiComponents.createSecondaryButton("<- Back");
        backBtn.addActionListener(e -> {
            activeTenantUnit = null;
            showScreen(CARD_HOME);
        });
        topBar.add(backBtn, BorderLayout.WEST);

        JPanel headerInfo = new JPanel();
        headerInfo.setLayout(new BoxLayout(headerInfo, BoxLayout.Y_AXIS));
        headerInfo.setBackground(UiComponents.PAGE_BG);
        headerInfo.setBorder(new EmptyBorder(12, 0, 4, 0));

        tenantActiveUnitLabel.setForeground(UiComponents.INK_PRIMARY);
        tenantActiveUnitLabel.setFont(new Font("Serif", Font.BOLD, 32));

        tenantInfoLabel.setForeground(UiComponents.INK_MUTED);
        tenantInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        tenantInfoLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        headerInfo.add(tenantActiveUnitLabel);
        headerInfo.add(tenantInfoLabel);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(UiComponents.PAGE_BG);
        topSection.add(topBar, BorderLayout.NORTH);
        topSection.add(headerInfo, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 24, 24));
        columns.setBackground(UiComponents.PAGE_BG);
        columns.add(buildSubmitPaymentCard());  // 6c. call buildSubmitPaymentCard method (line 541)
        columns.add(buildPaymentHistoryCard());  // 6h. call buildPaymentHistoryCard method (line 592)

        root.add(topSection, BorderLayout.NORTH);
        root.add(columns, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSubmitPaymentCard() {  // Builds the tenant payment submission card
        UiComponents.RoundedCardPanel card = new UiComponents.RoundedCardPanel(18);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel title = UiComponents.createLabel("Submit a payment", new Font("SansSerif", Font.BOLD, 20), UiComponents.INK_PRIMARY, true);
        title.setBorder(new EmptyBorder(0, 0, 12, 0));

        JPanel fieldsPanel = new JPanel();
        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));
        fieldsPanel.setBackground(UiComponents.CARD_BG);

        Font labelFont = new Font("SansSerif", Font.BOLD, 15);
        fieldsPanel.add(Box.createVerticalStrut(12));
        fieldsPanel.add(UiComponents.createLabel("Payment month (YYYY-MM)", labelFont, UiComponents.INK_PRIMARY, true));
        fieldsPanel.add(Box.createVerticalStrut(4));
        fieldsPanel.add(wrapInRoundedInputBox(tenantMonthField));

        fieldsPanel.add(Box.createVerticalStrut(8));
        fieldsPanel.add(UiComponents.createLabel("Amount (RM)", labelFont, UiComponents.INK_PRIMARY, true));
        fieldsPanel.add(Box.createVerticalStrut(4));
        fieldsPanel.add(wrapInRoundedInputBox(tenantAmountField));

        fieldsPanel.add(Box.createVerticalStrut(8));
        fieldsPanel.add(UiComponents.createLabel("Receipt image", labelFont, UiComponents.INK_PRIMARY, true));
        fieldsPanel.add(Box.createVerticalStrut(4));

        JButton chooseFileBtn = UiComponents.createSecondaryButton("Choose File");
        chooseFileBtn.setFont(labelFont);
        chooseFileBtn.setPreferredSize(UiComponents.INPUT_BOX_SIZE);
        chooseFileBtn.setMinimumSize(UiComponents.INPUT_BOX_SIZE);
        chooseFileBtn.setMaximumSize(UiComponents.INPUT_BOX_SIZE);
        chooseFileBtn.addActionListener(e -> chooseAndCopyReceipt());  // 6d. call chooseAndCopyReceipt method (line 669)
        fieldsPanel.add(wrapFlowCenter(chooseFileBtn));

        fieldsPanel.add(Box.createVerticalStrut(3));
        tenantSelectedReceiptLabel.setForeground(UiComponents.INK_MUTED);
        tenantSelectedReceiptLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tenantSelectedReceiptLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        fieldsPanel.add(tenantSelectedReceiptLabel);

        JButton submitBtn = UiComponents.createPrimaryButton("Submit payment");
        submitBtn.setFont(labelFont);
        submitBtn.addActionListener(e -> handleSubmitPayment());  // 6f. call handleSubmitPayment method (line 696)

        card.add(title, BorderLayout.NORTH);
        card.add(fieldsPanel, BorderLayout.CENTER);
        card.add(wrapFlowCenter(submitBtn), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPaymentHistoryCard() {  // Builds the tenant payment history card
        UiComponents.RoundedCardPanel card = new UiComponents.RoundedCardPanel(18);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        tenantHistoryPanel.setLayout(new BoxLayout(tenantHistoryPanel, BoxLayout.Y_AXIS));
        tenantHistoryPanel.setBackground(UiComponents.CARD_BG);

        JScrollPane scroll = new JScrollPane(tenantHistoryPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(UiComponents.CARD_BG);

        card.add(UiComponents.createLabel("Payment history", new Font("SansSerif", Font.BOLD, 20), UiComponents.INK_PRIMARY, true), BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void refreshTenantView() {  // Refreshes the tenant's payment history view
        tenantHistoryPanel.removeAll();

        if (activeTenantUnit == null) {
            tenantActiveUnitLabel.setText("Unit -");
            tenantInfoLabel.setText("Sign in with your unit number and password to view details.");
        } else {
            tenantActiveUnitLabel.setText("Unit " + activeTenantUnit.getUnitId());
            String tenantDisplay = activeTenantUnit.getTenantName().isEmpty() ? "-" : activeTenantUnit.getTenantName();
            tenantInfoLabel.setText("Tenant: " + tenantDisplay + "  |  Monthly rent: RM " + String.format("%.2f", activeTenantUnit.getMonthlyRent()));

            int count = activeTenantUnit.getPaymentCount();
            if (count == 0) {
                tenantHistoryPanel.add(UiComponents.createLabel("No payment records submitted yet.", new Font("SansSerif", Font.PLAIN, 15), UiComponents.INK_MUTED, true));
            } else {
                for (int i = count - 1; i >= 0; i--) {
                    tenantHistoryPanel.add(createHistoryRow(activeTenantUnit.getPaymentAt(i)));
                    tenantHistoryPanel.add(Box.createVerticalStrut(10));
                }
            }
        }

        tenantHistoryPanel.revalidate();
        tenantHistoryPanel.repaint();
    }

    private JPanel createHistoryRow(PaymentRecord record) {  // Builds a single payment history row
        UiComponents.RoundedCardPanel item = new UiComponents.RoundedCardPanel(14);
        item.setLayout(new BorderLayout(10, 4));
        item.setBorder(new EmptyBorder(12, 16, 12, 16));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(UiComponents.CARD_BG);

        left.add(UiComponents.createLabel(record.getBillingMonth() + "  -  RM " + String.format("%.2f", record.getAmount()),
                new Font("SansSerif", Font.BOLD, 15), UiComponents.INK_PRIMARY, false));
        left.add(UiComponents.createLabel(record.hasReceiptImage() ? "Receipt attached" : "No receipt attached",
                new Font("SansSerif", Font.PLAIN, 13), UiComponents.INK_MUTED, false));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(UiComponents.CARD_BG);
        right.add(UiComponents.createStatusBadge(record.getStatus()));

        if (record.hasReceiptImage()) {
            JButton viewBtn = UiComponents.createRowButton("View receipt", UiComponents.SECONDARY_BTN_BG, UiComponents.SECONDARY_BTN_HOVER, UiComponents.INK_PRIMARY);
            viewBtn.addActionListener(e -> showReceiptPreview(record.getReceiptImagePath()));  // (line 718)
            right.add(viewBtn);
        }

        item.add(left, BorderLayout.WEST);
        item.add(right, BorderLayout.EAST);
        return item;
    }

    private void chooseAndCopyReceipt() {  // Opens file chooser and copies receipt into receipts/
        if (activeTenantUnit == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File sourceFile = chooser.getSelectedFile();
        if (sourceFile == null || !sourceFile.exists()) {
            return;
        }

        ensureReceiptsFolder();  // 6e. call ensureReceiptsFolder method (line 120)
        String safeFileName = "unit_" + activeTenantUnit.getUnitId() + "_" + System.currentTimeMillis() + "_" + sourceFile.getName().replaceAll("\\s+", "_");
        File destinationFile = new File(RECEIPTS_DIR_NAME, safeFileName);

        try {
            Files.copy(sourceFile.toPath(), destinationFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            pendingReceiptPath = destinationFile.getPath();
            tenantSelectedReceiptLabel.setText(destinationFile.getName());
        } catch (IOException ex) {
            showError("Failed to copy receipt image: " + ex.getMessage());
        }
    }

    private void handleSubmitPayment() {  // Handles tenant payment submission logic
        if (activeTenantUnit == null) {
            return;
        }

        try {
            String month = tenantMonthField.getText().trim();
            double amount = Double.parseDouble(tenantAmountField.getText().trim());

            rentalManager.submitPayment(activeTenantUnit.getUnitId(), month, amount, pendingReceiptPath);  // 6g. call submitPayment method (in RentalManager class)

            pendingReceiptPath = "";
            tenantSelectedReceiptLabel.setText("No file selected");
            saveData();  // (line 135)
            refreshTenantView();  // (line 611)

            JOptionPane.showMessageDialog(frame, "Payment submitted for Unit " + activeTenantUnit.getUnitId() + ".", "Submitted", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            showError("Please enter a valid payment amount.");
        } catch (InvalidPaymentException | StorageFullException ex) {
            showError(ex.getMessage());
        }
    }

    private void showReceiptPreview(String imagePath) {  // Displays a receipt image
        File file = new File(imagePath);
        if (!file.exists()) {
            showError("Receipt image not found: " + imagePath);
            return;
        }

        ImageIcon rawIcon = new ImageIcon(file.getAbsolutePath());
        int origW = Math.max(1, rawIcon.getIconWidth());
        int origH = Math.max(1, rawIcon.getIconHeight());
        double scale = Math.min(1.0, Math.min(540.0 / origW, 420.0 / origH));

        Image scaledImg = rawIcon.getImage().getScaledInstance(Math.max(1, (int) Math.round(origW * scale)), Math.max(1, (int) Math.round(origH * scale)), Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(frame, new JLabel(new ImageIcon(scaledImg)), "Receipt: " + file.getName(), JOptionPane.PLAIN_MESSAGE);
    }

    private JPanel buildAskAiScreen() {  // Builds the AI chat screen UI
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(24, 48, 28, 48));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UiComponents.PAGE_BG);

        JButton backBtn = UiComponents.createSecondaryButton("<- Back");
        backBtn.addActionListener(e -> showScreen(CARD_HOME));
        topBar.add(backBtn, BorderLayout.WEST);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setBackground(UiComponents.PAGE_BG);
        titleGroup.setAlignmentX(Component.CENTER_ALIGNMENT);

        aiScopeLabel.setForeground(UiComponents.INK_MUTED);
        aiScopeLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        aiScopeLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        titleGroup.add(UiComponents.createLabel("ASK AI", new Font("Serif", Font.BOLD, 32), UiComponents.INK_PRIMARY, true));
        titleGroup.add(aiScopeLabel);

        aiUnitSelector.setFont(new Font("SansSerif", Font.BOLD, 15));
        aiUnitSelector.setBackground(UiComponents.CARD_BG);
        aiUnitSelector.setForeground(UiComponents.INK_PRIMARY);
        aiUnitSelector.setPreferredSize(new Dimension(180, 36));
        aiUnitSelector.addActionListener(e -> syncSelectedAiUnit());

        JPanel unitSelectRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        unitSelectRow.setBackground(UiComponents.PAGE_BG);
        unitSelectRow.add(UiComponents.createLabel("Select unit:", new Font("SansSerif", Font.BOLD, 15), UiComponents.INK_PRIMARY, false));
        unitSelectRow.add(aiUnitSelector);

        JPanel headerStack = new JPanel();
        headerStack.setLayout(new BoxLayout(headerStack, BoxLayout.Y_AXIS));
        headerStack.setBackground(UiComponents.PAGE_BG);
        headerStack.add(topBar);
        headerStack.add(titleGroup);
        headerStack.add(Box.createVerticalStrut(6));
        headerStack.add(unitSelectRow);

        UiComponents.RoundedCardPanel outerCard = new UiComponents.RoundedCardPanel(22);
        outerCard.setLayout(new BorderLayout());
        outerCard.setBorder(new EmptyBorder(18, 22, 18, 22));
        outerCard.setPreferredSize(new Dimension(820, 380));
        outerCard.setMaximumSize(new Dimension(880, 430));

        // Kawasan jawapan AI di tengah-tengah kad (di atas kotak soalan)
        if (aiResponseArea == null) {
            aiResponseArea = new JTextArea();
        }
        aiResponseArea.setEditable(false);
        aiResponseArea.setLineWrap(true);
        aiResponseArea.setWrapStyleWord(true);
        aiResponseArea.setOpaque(false);
        aiResponseArea.setBackground(UiComponents.FIELD_BG);
        aiResponseArea.setForeground(UiComponents.INK_PRIMARY);
        aiResponseArea.setFont(new Font("SansSerif", Font.PLAIN, 15));
        aiResponseArea.setText("Ask a question about the selected unit below.");

        JScrollPane responseScroll = new JScrollPane(aiResponseArea);
        responseScroll.setBorder(BorderFactory.createEmptyBorder());
        responseScroll.setOpaque(false);
        responseScroll.getViewport().setOpaque(false);

        UiComponents.RoundedFieldPanel responseBox = new UiComponents.RoundedFieldPanel(18);
        responseBox.setLayout(new BorderLayout());
        responseBox.setBorder(new EmptyBorder(12, 14, 12, 14));
        responseBox.add(responseScroll, BorderLayout.CENTER);

        JPanel replyCenterArea = new JPanel(new BorderLayout());
        replyCenterArea.setBackground(UiComponents.CARD_BG);
        replyCenterArea.setBorder(new EmptyBorder(4, 6, 4, 6));
        replyCenterArea.add(responseBox, BorderLayout.CENTER);

        outerCard.add(replyCenterArea, BorderLayout.CENTER);

        UiComponents.RoundedFieldPanel composerBox = new UiComponents.RoundedFieldPanel(18);
        composerBox.setLayout(new BorderLayout(10, 0));
        composerBox.setBorder(new EmptyBorder(10, 14, 10, 12));

        aiPromptArea.setLineWrap(true);
        aiPromptArea.setWrapStyleWord(true);
        aiPromptArea.setOpaque(false);
        aiPromptArea.setBackground(UiComponents.FIELD_BG);
        aiPromptArea.setForeground(UiComponents.INK_PRIMARY);
        aiPromptArea.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JScrollPane promptScroll = new JScrollPane(aiPromptArea);
        promptScroll.setBorder(BorderFactory.createEmptyBorder());
        promptScroll.setOpaque(false);
        promptScroll.getViewport().setOpaque(false);
        promptScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        promptScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        UiComponents.CircleButton sendCircleBtn = new UiComponents.CircleButton(">", UiComponents.PRIMARY_BTN_BG, UiComponents.PRIMARY_BTN_HOVER, Color.WHITE, 44);
        sendCircleBtn.setFont(new Font("SansSerif", Font.BOLD, 16));
        sendCircleBtn.addActionListener(e -> handleAskAiSubmit());  // 6a. call handleAskAiSubmit method (line 860)

        JPanel sendBottomAlign = new JPanel(new BorderLayout());
        sendBottomAlign.setOpaque(false);
        sendBottomAlign.add(sendCircleBtn, BorderLayout.SOUTH);

        composerBox.add(promptScroll, BorderLayout.CENTER);
        composerBox.add(sendBottomAlign, BorderLayout.EAST);

        JPanel bottomComposerArea = new JPanel(new BorderLayout());
        bottomComposerArea.setBackground(UiComponents.CARD_BG);
        bottomComposerArea.setBorder(new EmptyBorder(12, 6, 4, 6));
        bottomComposerArea.add(composerBox, BorderLayout.CENTER);

        outerCard.add(bottomComposerArea, BorderLayout.SOUTH);

        JPanel centerStage = new JPanel();
        centerStage.setLayout(new BoxLayout(centerStage, BoxLayout.Y_AXIS));
        centerStage.setBackground(UiComponents.PAGE_BG);
        centerStage.add(Box.createVerticalStrut(12));
        centerStage.add(wrapFlowCenter(outerCard));
        centerStage.add(Box.createVerticalGlue());

        root.add(headerStack, BorderLayout.NORTH);
        root.add(centerStage, BorderLayout.CENTER);
        return root;
    }

    private void refreshAskAiUnits() {  // Loads units into the AI dropdown
        aiUnitSelector.removeAllItems();
        Property[] unitList = rentalManager.getUnits();
        int count = rentalManager.getUnitCount();
        for (int i = 0; i < count; i++) {
            if (unitList[i] != null) {
                aiUnitSelector.addItem(unitList[i].getUnitId());
            }
        }

        if (activeTenantUnit != null) {
            aiUnitSelector.setSelectedItem(activeTenantUnit.getUnitId());
        } else if (aiUnitSelector.getItemCount() > 0) {
            aiUnitSelector.setSelectedIndex(0);
        }
        syncSelectedAiUnit();
    }

    private void syncSelectedAiUnit() {  // Syncs the selected AI unit and updates scope label
        Object selected = aiUnitSelector.getSelectedItem();
        if (selected != null) {
            Property chosen = rentalManager.findUnitById(selected.toString());  // 6c. call findUnitById method (in RentalManager class)
            if (chosen != null) {
                activeTenantUnit = chosen;
            }
        }
        aiScopeLabel.setText(activeTenantUnit != null ? "Selected unit: Unit " + activeTenantUnit.getUnitId() : "No unit available");
    }

    private void handleAskAiSubmit() {
        syncSelectedAiUnit();
        if (activeTenantUnit == null) {
            showError("No unit available. Add a unit first.");
            return;
        }

        String prompt = aiPromptArea.getText().trim();
        String question = prompt.isEmpty() ? "Summarize payment status." : prompt;
        String unitContext = activeTenantUnit.getSummary();
        String fullPrompt = "Unit info: " + unitContext + " | Question: " + question;

        String reply;
        try {
            reply = aiHelper.askAI(fullPrompt);
        } catch (AIServiceException ex) {
            reply = "Fallback summary (" + ex.getMessage() + "):\n" + unitContext;
        }

        // Letak terus di dalam skrin ASK_AI (bukan JOptionPane)
        aiResponseArea.setText(reply);
        aiResponseArea.setCaretPosition(0);
    }
    

    private JTextField createCenteredField(String initialText) {  // Creates a centered JTextField
        JTextField field = new JTextField(initialText);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setFont(new Font("SansSerif", Font.BOLD, 17));
        field.setForeground(UiComponents.INK_PRIMARY);
        field.setBackground(UiComponents.FIELD_BG);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return field;
    }

    private JPanel wrapInRoundedInputBox(JTextField field) {  // Wraps a text field in a rounded panel
        UiComponents.RoundedFieldPanel box = new UiComponents.RoundedFieldPanel(14);
        box.setLayout(new BorderLayout());
        box.setPreferredSize(UiComponents.INPUT_BOX_SIZE);
        box.setMinimumSize(UiComponents.INPUT_BOX_SIZE);
        box.setMaximumSize(UiComponents.INPUT_BOX_SIZE);
        box.add(field, BorderLayout.CENTER);
        return wrapFlowCenter(box);
    }

    private JPanel wrapFlowCenter(Component comp) {  // Wraps a component in a centered flow panel
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.setOpaque(false);
        wrapper.add(comp);
        return wrapper;
    }

    public static void main(String[] args) {  // Entry point
        SwingUtilities.invokeLater(() -> {
            MainApp app = new MainApp();  // 1. Call MainApp constructor (line 85)
            app.showWindow();  // 7. Call showWindow method (line 116)
        });
    }
}