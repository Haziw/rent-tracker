package my.um.wix1002.rentTracker;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Main Swing UI application for Rent Tracker using CardLayout and plain arrays.
 */
public class MainApp extends JFrame {
    private static final String CARD_HOME = "HOME";
    private static final String CARD_LANDLORD = "LANDLORD";
    private static final String CARD_TENANT = "TENANT";
    private static final String CARD_ASK_AI = "ASK_AI";

    private static final Color HEADER_BG = new Color(45, 83, 102);
    private static final Color PAGE_BG = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color INK_PRIMARY = new Color(35, 61, 80);
    private static final Color INK_MUTED = new Color(101, 118, 135);
    private static final Color LINE_COLOR = new Color(223, 231, 235);

    private static final Color PRIMARY_BTN_BG = new Color(45, 83, 102);
    private static final Color PRIMARY_BTN_HOVER = new Color(33, 67, 85);
    private static final Color SECONDARY_BTN_BG = new Color(237, 243, 245);
    private static final Color SECONDARY_BTN_HOVER = new Color(223, 233, 237);
    private static final Color DANGER_BG = new Color(251, 231, 228);
    private static final Color DANGER_HOVER = new Color(255, 218, 213);
    private static final Color DANGER_FG = new Color(164, 63, 62);

    private static final Dimension ROW_CHIP_SIZE = new Dimension(126, 34);

    private static final String RECEIPTS_DIR_NAME = "receipts";
    private static final int MAX_UNITS = 100;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);

    // Temporary plain-array storage until RentalManager / FileStorage are wired in.
    private final Property[] units = new Property[MAX_UNITS];
    private int unitCount = 0;
    private Property activeTenantUnit = null;

    // Active billing month for the Landlord monthly slider (defaults to current calendar month).
    private YearMonth selectedBillingMonth = YearMonth.now();

    // Landlord UI references
    private final JPanel landlordListPanel = new JPanel();
    private final JLabel landlordUnitCountLabel = new JLabel("0 units");
    private final JLabel landlordMonthLabel = new JLabel("");

    // Tenant UI references
    private final JLabel tenantActiveUnitLabel = new JLabel("Unit -");
    private final JLabel tenantInfoLabel = new JLabel("");
    private final JPanel tenantHistoryPanel = new JPanel();
    private final JTextField tenantMonthField = new JTextField(YearMonth.now().format(MONTH_FORMAT));
    private final JTextField tenantAmountField = new JTextField();
    private final JTextField tenantNoteField = new JTextField("Bank transfer");
    private final JLabel tenantSelectedReceiptLabel = new JLabel("No file selected");
    private String pendingReceiptPath = "";

    // Ask AI UI references (scoped to active tenant unit only; no portfolio briefing)
    private final JTextArea aiPromptArea = new JTextArea(4, 30);
    private final JTextArea aiResponseArea = new JTextArea(8, 34);
    private final JLabel aiScopeLabel = new JLabel("Scope: Active unit only");

    public MainApp() {
        setTitle("Rent Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 740);
        setMinimumSize(new Dimension(860, 580));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        ensureReceiptsFolder();
        seedSampleUnits();

        setLayout(new BorderLayout());
        getContentPane().setBackground(PAGE_BG);

        add(buildHeaderBar(), BorderLayout.NORTH);

        cardContainer.setBackground(PAGE_BG);
        cardContainer.add(buildHomeScreen(), CARD_HOME);
        cardContainer.add(buildLandlordScreen(), CARD_LANDLORD);
        cardContainer.add(buildTenantScreen(), CARD_TENANT);
        cardContainer.add(buildAskAiScreen(), CARD_ASK_AI);

        add(cardContainer, BorderLayout.CENTER);
        showScreen(CARD_HOME);
    }

    /**
     * Ensures the external receipts folder exists outside the Java package.
     */
    private void ensureReceiptsFolder() {
        File receiptsDir = new File(RECEIPTS_DIR_NAME);
        if (!receiptsDir.exists()) {
            receiptsDir.mkdirs();
        }
    }

    /**
     * Populates initial sample units in the plain array for standalone UI testing.
     */
    private void seedSampleUnits() {
        YearMonth current = YearMonth.now();
        YearMonth previous = current.minusMonths(1);
        String currentStr = current.format(MONTH_FORMAT);
        String prevStr = previous.format(MONTH_FORMAT);

        House u1 = new House("RT-101", "pass101", 1800.00, "Amina Rahman", 3, true);
        u1.addPayment(new PaymentRecord(
                prevStr, 1800.00, "Bank transfer", PaymentRecord.STATUS_VERIFIED, ""
        ));
        u1.addPayment(new PaymentRecord(
                currentStr, 1800.00, "Instant transfer", PaymentRecord.STATUS_VERIFIED, ""
        ));
        addUnitInternal(u1);

        House u2 = new House("RT-202", "pass202", 1450.00, "Daniel Lim", 2, false);
        u2.addPayment(new PaymentRecord(
                prevStr, 1450.00, "Online transfer", PaymentRecord.STATUS_VERIFIED, ""
        ));
        u2.addPayment(new PaymentRecord(
                currentStr, 1450.00, "Online transfer", PaymentRecord.STATUS_PENDING, ""
        ));
        addUnitInternal(u2);

        House u3 = new House("RT-303", "pass303", 2200.00, "Sofia Tan", 3, true);
        u3.addPayment(new PaymentRecord(
                prevStr, 2200.00, "DuitNow QR", PaymentRecord.STATUS_VERIFIED, ""
        ));
        addUnitInternal(u3);
    }

    private boolean addUnitInternal(Property unit) {
        if (unit == null || unitCount >= units.length) {
            return false;
        }
        units[unitCount] = unit;
        unitCount++;
        return true;
    }

    private Property findUnitById(String unitId) {
        if (unitId == null) {
            return null;
        }
        String target = unitId.trim();
        for (int i = 0; i < unitCount; i++) {
            if (units[i] != null && units[i].getUnitId().equalsIgnoreCase(target)) {
                return units[i];
            }
        }
        return null;
    }

    private void removeUnitAtIndex(int index) {
        if (index < 0 || index >= unitCount) {
            return;
        }
        for (int i = index; i < unitCount - 1; i++) {
            units[i] = units[i + 1];
        }
        units[unitCount - 1] = null;
        unitCount--;
    }

    /**
     * Finds the latest payment record for a specific billing month on the given unit.
     */
    private PaymentRecord findPaymentForMonth(Property unit, String billingMonth) {
        if (unit == null || billingMonth == null) {
            return null;
        }
        int count = unit.getPaymentCount();
        for (int i = count - 1; i >= 0; i--) {
            PaymentRecord rec = unit.getPaymentAt(i);
            if (rec != null && rec.getBillingMonth().equalsIgnoreCase(billingMonth.trim())) {
                return rec;
            }
        }
        return null;
    }

    private void showScreen(String screenName) {
        if (CARD_LANDLORD.equals(screenName)) {
            selectedBillingMonth = YearMonth.now();
            refreshLandlordUnits();
        } else if (CARD_TENANT.equals(screenName)) {
            refreshTenantView();
        } else if (CARD_ASK_AI.equals(screenName)) {
            refreshAskAiScope();
        }
        cardLayout.show(cardContainer, screenName);
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(new EmptyBorder(14, 36, 14, 36));

        JLabel brandLabel = new JLabel("Rent Tracker");
        brandLabel.setForeground(Color.WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 19));

        JLabel captionLabel = new JLabel("A clearer way to manage rent");
        captionLabel.setForeground(new Color(220, 233, 238));
        captionLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        header.add(brandLabel, BorderLayout.WEST);
        header.add(captionLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildHomeScreen() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(PAGE_BG);
        root.setBorder(new EmptyBorder(40, 48, 40, 48));

        JPanel heroPanel = new JPanel();
        heroPanel.setLayout(new BoxLayout(heroPanel, BoxLayout.Y_AXIS));
        heroPanel.setBackground(PAGE_BG);
        heroPanel.setBorder(new EmptyBorder(0, 0, 32, 0));

        JLabel eyebrow = new JLabel("PROPERTY MANAGEMENT, SIMPLIFIED");
        eyebrow.setForeground(INK_MUTED);
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 11));

        JLabel title = new JLabel("Rent, without the guesswork.");
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("Serif", Font.BOLD, 42));
        title.setBorder(new EmptyBorder(6, 0, 10, 0));

        JLabel subtitle = new JLabel(
                "One clear place for landlords and tenants to track payments and receipts."
        );
        subtitle.setForeground(INK_MUTED);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 16));

        heroPanel.add(eyebrow);
        heroPanel.add(title);
        heroPanel.add(subtitle);

        JPanel cardsGrid = new JPanel(new GridLayout(1, 3, 22, 22));
        cardsGrid.setBackground(PAGE_BG);

        cardsGrid.add(createRoleCard(
                "For landlords",
                "Manage rental units, review monthly receipts, and verify payments.",
                "Landlord ->",
                e -> showScreen(CARD_LANDLORD)
        ));

        cardsGrid.add(createRoleCard(
                "For tenants",
                "Sign in with your unit number and password to submit payments and receipts.",
                "Tenant ->",
                e -> promptTenantLogin()
        ));

        cardsGrid.add(createRoleCard(
                "Unit assistant",
                "Ask questions about your active unit payment status without exposing other units.",
                "ASK AI ->",
                e -> showScreen(CARD_ASK_AI)
        ));

        root.add(heroPanel, BorderLayout.NORTH);
        root.add(cardsGrid, BorderLayout.CENTER);
        return root;
    }

    private JPanel createRoleCard(
            String headingText,
            String descriptionText,
            String buttonText,
            java.awt.event.ActionListener action
    ) {
        RoundedCardPanel card = new RoundedCardPanel(16);
        card.setLayout(new BorderLayout(0, 20));
        card.setBorder(new EmptyBorder(26, 26, 26, 26));

        JPanel textGroup = new JPanel();
        textGroup.setLayout(new BoxLayout(textGroup, BoxLayout.Y_AXIS));
        textGroup.setBackground(CARD_BG);

        JLabel heading = new JLabel(headingText);
        heading.setForeground(INK_PRIMARY);
        heading.setFont(new Font("SansSerif", Font.BOLD, 19));

        JTextArea desc = new JTextArea(descriptionText);
        desc.setEditable(false);
        desc.setFocusable(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setBackground(CARD_BG);
        desc.setForeground(INK_MUTED);
        desc.setFont(new Font("SansSerif", Font.PLAIN, 14));
        desc.setBorder(new EmptyBorder(10, 0, 0, 0));

        textGroup.add(heading);
        textGroup.add(desc);

        JButton btn = createPrimaryButton(buttonText);
        btn.addActionListener(action);

        card.add(textGroup, BorderLayout.CENTER);
        card.add(btn, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildLandlordScreen() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(PAGE_BG);
        root.setBorder(new EmptyBorder(24, 0, 24, 0));

        JPanel topArea = new JPanel(new BorderLayout(0, 14));
        topArea.setBackground(PAGE_BG);
        topArea.setBorder(new EmptyBorder(0, 48, 0, 48));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(PAGE_BG);

        JButton backBtn = createSecondaryButton("<- Back");
        backBtn.addActionListener(e -> showScreen(CARD_HOME));

        JButton newUnitBtn = createPrimaryButton("+ New unit");
        newUnitBtn.addActionListener(e -> openNewUnitDialog());

        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(newUnitBtn, BorderLayout.EAST);

        JPanel titleAndMonthRow = new JPanel(new BorderLayout());
        titleAndMonthRow.setBackground(PAGE_BG);

        JPanel leftTitleStack = new JPanel();
        leftTitleStack.setLayout(new BoxLayout(leftTitleStack, BoxLayout.Y_AXIS));
        leftTitleStack.setBackground(PAGE_BG);

        JLabel heading = new JLabel("Rental units");
        heading.setForeground(INK_PRIMARY);
        heading.setFont(new Font("Serif", Font.BOLD, 30));

        landlordUnitCountLabel.setForeground(INK_MUTED);
        landlordUnitCountLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        landlordUnitCountLabel.setBorder(new EmptyBorder(3, 0, 0, 0));

        leftTitleStack.add(heading);
        leftTitleStack.add(landlordUnitCountLabel);

        // Monthly slider controls (slide left for previous months, right for next months)
        JPanel monthSliderBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        monthSliderBar.setBackground(PAGE_BG);

        JButton prevMonthBtn = createSecondaryButton("<- Prev");
        prevMonthBtn.addActionListener(e -> {
            selectedBillingMonth = selectedBillingMonth.minusMonths(1);
            refreshLandlordUnits();
        });

        landlordMonthLabel.setForeground(INK_PRIMARY);
        landlordMonthLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        landlordMonthLabel.setBorder(new EmptyBorder(0, 8, 0, 8));

        JButton nextMonthBtn = createSecondaryButton("Next ->");
        nextMonthBtn.addActionListener(e -> {
            selectedBillingMonth = selectedBillingMonth.plusMonths(1);
            refreshLandlordUnits();
        });

        JButton currentMonthBtn = createSecondaryButton("Current");
        currentMonthBtn.addActionListener(e -> {
            selectedBillingMonth = YearMonth.now();
            refreshLandlordUnits();
        });

        monthSliderBar.add(prevMonthBtn);
        monthSliderBar.add(landlordMonthLabel);
        monthSliderBar.add(nextMonthBtn);
        monthSliderBar.add(currentMonthBtn);

        titleAndMonthRow.add(leftTitleStack, BorderLayout.WEST);
        titleAndMonthRow.add(monthSliderBar, BorderLayout.EAST);

        topArea.add(topBar, BorderLayout.NORTH);
        topArea.add(titleAndMonthRow, BorderLayout.SOUTH);

        landlordListPanel.setLayout(new BoxLayout(landlordListPanel, BoxLayout.Y_AXIS));
        landlordListPanel.setBackground(PAGE_BG);
        landlordListPanel.setBorder(new EmptyBorder(4, 48, 12, 48));

        JScrollPane scrollPane = new JScrollPane(landlordListPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getViewport().setBackground(PAGE_BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);

        root.add(topArea, BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);
        return root;
    }

    /**
     * Rebuilds the landlord unit cards for the currently selected billing month.
     */
    private void refreshLandlordUnits() {
        landlordListPanel.removeAll();
        String activeMonthStr = selectedBillingMonth.format(MONTH_FORMAT);
        landlordMonthLabel.setText("Month: " + activeMonthStr);
        landlordUnitCountLabel.setText(
                unitCount + (unitCount == 1 ? " unit" : " units")
                        + "  |  Viewing billing month " + activeMonthStr
        );

        if (unitCount == 0) {
            RoundedCardPanel emptyCard = new RoundedCardPanel(14);
            emptyCard.setLayout(new BorderLayout());
            emptyCard.setBorder(new EmptyBorder(24, 24, 24, 24));
            JLabel emptyMsg = new JLabel("No rental units yet. Click '+ New unit' to add one.");
            emptyMsg.setForeground(INK_MUTED);
            emptyCard.add(emptyMsg, BorderLayout.CENTER);
            landlordListPanel.add(emptyCard);
        } else {
            for (int i = 0; i < unitCount; i++) {
                final int unitIndex = i;
                final Property unit = units[i];
                landlordListPanel.add(createLandlordUnitRow(unit, unitIndex, activeMonthStr));
                landlordListPanel.add(Box.createVerticalStrut(12));
            }
        }

        landlordListPanel.revalidate();
        landlordListPanel.repaint();
    }

    private JPanel createLandlordUnitRow(Property unit, int unitIndex, String activeMonthStr) {
        RoundedCardPanel row = new RoundedCardPanel(14);
        row.setLayout(new BorderLayout(16, 0));
        row.setBorder(new EmptyBorder(16, 22, 16, 22));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        PaymentRecord monthRecord = findPaymentForMonth(unit, activeMonthStr);
        String status = (monthRecord == null)
                ? PaymentRecord.STATUS_UNPAID
                : monthRecord.getStatus();

        JPanel leftInfo = new JPanel();
        leftInfo.setLayout(new BoxLayout(leftInfo, BoxLayout.Y_AXIS));
        leftInfo.setBackground(CARD_BG);

        JLabel unitLabel = new JLabel("Unit " + unit.getUnitId());
        unitLabel.setForeground(INK_PRIMARY);
        unitLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        String tenantDisplay = unit.getTenantName().isEmpty() ? "Unassigned" : unit.getTenantName();
        String paidInfo = (monthRecord == null)
                ? "No payment submitted for " + activeMonthStr
                : "Submitted: RM " + String.format("%.2f", monthRecord.getAmount())
                + (monthRecord.getNote().isEmpty() ? "" : " (" + monthRecord.getNote() + ")");

        JLabel detailLabel = new JLabel(
                "Tenant: " + tenantDisplay
                        + "   |   Monthly: RM " + String.format("%.2f", unit.getMonthlyRent())
                        + "   |   " + paidInfo
        );
        detailLabel.setForeground(INK_MUTED);
        detailLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detailLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        leftInfo.add(unitLabel);
        leftInfo.add(detailLabel);

        // Uniformly sized rounded status pill + rounded action buttons on the right
        JLabel statusBadge = createUniformStatusBadge(status);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setBackground(CARD_BG);

        if (monthRecord != null && monthRecord.hasReceiptImage()) {
            JButton receiptBtn = createUniformRowButton(
                    "View receipt", SECONDARY_BTN_BG, SECONDARY_BTN_HOVER, INK_PRIMARY
            );
            receiptBtn.addActionListener(e -> showReceiptPreview(monthRecord.getReceiptImagePath()));
            actionsPanel.add(receiptBtn);
        }

        if (monthRecord != null && PaymentRecord.STATUS_PENDING.equals(status)) {
            JButton verifyBtn = createUniformRowButton(
                    "Verify payment", PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE
            );
            verifyBtn.addActionListener(e -> {
                monthRecord.markVerified();
                refreshLandlordUnits();
            });
            actionsPanel.add(verifyBtn);
        }

        JButton deleteBtn = createUniformRowButton(
                "Delete", DANGER_BG, DANGER_HOVER, DANGER_FG
        );
        deleteBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Delete Unit " + unit.getUnitId() + " and its payment records?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                removeUnitAtIndex(unitIndex);
                if (activeTenantUnit == unit) {
                    activeTenantUnit = null;
                }
                refreshLandlordUnits();
            }
        });
        actionsPanel.add(deleteBtn);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightGroup.setBackground(CARD_BG);
        rightGroup.add(statusBadge);
        rightGroup.add(actionsPanel);

        row.add(leftInfo, BorderLayout.WEST);
        row.add(rightGroup, BorderLayout.EAST);
        return row;
    }

    /**
     * Opens a dialog to create a new unit using Unit Number and Password (no unit name).
     */
    private void openNewUnitDialog() {
        JTextField unitNumberField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);
        JTextField tenantNameField = new JTextField(16);
        JTextField rentField = new JTextField(16);
        JSpinner bedroomsSpinner = new JSpinner(new SpinnerNumberModel(2, 0, 20, 1));
        JCheckBox furnishedCheck = new JCheckBox("Furnished");

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(form, gbc, 0, "Unit number:", unitNumberField);
        addFormRow(form, gbc, 1, "Password:", passwordField);
        addFormRow(form, gbc, 2, "Tenant name:", tenantNameField);
        addFormRow(form, gbc, 3, "Monthly rent (RM):", rentField);
        addFormRow(form, gbc, 4, "Bedrooms:", bedroomsSpinner);
        addFormRow(form, gbc, 5, "Furnishing:", furnishedCheck);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "New Rental Unit",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String unitNumber = unitNumberField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        String tenantName = tenantNameField.getText().trim();
        String rentText = rentField.getText().trim();

        if (unitNumber.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unit number and password are required.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (findUnitById(unitNumber) != null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unit " + unitNumber + " already exists.",
                    "Duplicate Unit",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        double rent;
        try {
            rent = Double.parseDouble(rentText);
            if (rent < 0) {
                throw new NumberFormatException("Negative rent");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid non-negative monthly rent.",
                    "Invalid Amount",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        int bedrooms = (Integer) bedroomsSpinner.getValue();
        boolean furnished = furnishedCheck.isSelected();

        House created = new House(unitNumber, password, rent, tenantName, bedrooms, furnished);
        if (!addUnitInternal(created)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unit storage is full.",
                    "Storage Full",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        refreshLandlordUnits();
    }

    /**
     * Prompts the user for Unit Number and Password before opening the Tenant view.
     */
    private void promptTenantLogin() {
        JTextField unitNumberField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(panel, gbc, 0, "Your unit number:", unitNumberField);
        addFormRow(panel, gbc, 1, "Password:", passwordField);

        int option = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Tenant Access",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String unitNumber = unitNumberField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        Property matched = findUnitById(unitNumber);
        if (matched == null || !matched.matchesPassword(password)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Invalid unit number or password.",
                    "Access Denied",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        activeTenantUnit = matched;
        pendingReceiptPath = "";
        tenantSelectedReceiptLabel.setText("No file selected");
        tenantMonthField.setText(YearMonth.now().format(MONTH_FORMAT));
        tenantAmountField.setText(String.format("%.2f", matched.getMonthlyRent()));
        showScreen(CARD_TENANT);
    }

    private JPanel buildTenantScreen() {
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(PAGE_BG);
        root.setBorder(new EmptyBorder(24, 48, 28, 48));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(PAGE_BG);

        JButton backBtn = createSecondaryButton("<- Back");
        backBtn.addActionListener(e -> {
            activeTenantUnit = null;
            showScreen(CARD_HOME);
        });

        JButton switchUnitBtn = createSecondaryButton("Switch unit");
        switchUnitBtn.addActionListener(e -> promptTenantLogin());

        topBar.add(backBtn, BorderLayout.WEST);
        topBar.add(switchUnitBtn, BorderLayout.EAST);

        JPanel headerInfo = new JPanel();
        headerInfo.setLayout(new BoxLayout(headerInfo, BoxLayout.Y_AXIS));
        headerInfo.setBackground(PAGE_BG);
        headerInfo.setBorder(new EmptyBorder(12, 0, 6, 0));

        tenantActiveUnitLabel.setForeground(INK_PRIMARY);
        tenantActiveUnitLabel.setFont(new Font("Serif", Font.BOLD, 30));

        tenantInfoLabel.setForeground(INK_MUTED);
        tenantInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tenantInfoLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        headerInfo.add(tenantActiveUnitLabel);
        headerInfo.add(tenantInfoLabel);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(PAGE_BG);
        topSection.add(topBar, BorderLayout.NORTH);
        topSection.add(headerInfo, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 22, 22));
        columns.setBackground(PAGE_BG);
        columns.add(buildSubmitPaymentCard());
        columns.add(buildPaymentHistoryCard());

        root.add(topSection, BorderLayout.NORTH);
        root.add(columns, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSubmitPaymentCard() {
        RoundedCardPanel card = new RoundedCardPanel(16);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Submit a payment");
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        JPanel fieldsPanel = new JPanel();
        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));
        fieldsPanel.setBackground(CARD_BG);

        fieldsPanel.add(createFieldLabel("Payment month (YYYY-MM)"));
        fieldsPanel.add(tenantMonthField);
        fieldsPanel.add(Box.createVerticalStrut(12));

        fieldsPanel.add(createFieldLabel("Amount (RM)"));
        fieldsPanel.add(tenantAmountField);
        fieldsPanel.add(Box.createVerticalStrut(12));

        fieldsPanel.add(createFieldLabel("Reference note"));
        fieldsPanel.add(tenantNoteField);
        fieldsPanel.add(Box.createVerticalStrut(12));

        fieldsPanel.add(createFieldLabel("Receipt image"));
        JPanel fileRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        fileRow.setBackground(CARD_BG);
        JButton chooseFileBtn = createSecondaryButton("Choose File");
        chooseFileBtn.addActionListener(e -> chooseAndCopyReceipt());
        tenantSelectedReceiptLabel.setForeground(INK_MUTED);
        tenantSelectedReceiptLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        fileRow.add(chooseFileBtn);
        fileRow.add(tenantSelectedReceiptLabel);
        fieldsPanel.add(fileRow);

        JButton submitBtn = createPrimaryButton("Submit payment");
        submitBtn.addActionListener(e -> handleSubmitPayment());

        card.add(title, BorderLayout.NORTH);
        card.add(fieldsPanel, BorderLayout.CENTER);
        card.add(submitBtn, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPaymentHistoryCard() {
        RoundedCardPanel card = new RoundedCardPanel(16);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Payment history");
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        tenantHistoryPanel.setLayout(new BoxLayout(tenantHistoryPanel, BoxLayout.Y_AXIS));
        tenantHistoryPanel.setBackground(CARD_BG);

        JScrollPane scroll = new JScrollPane(tenantHistoryPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(CARD_BG);

        card.add(title, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void refreshTenantView() {
        tenantHistoryPanel.removeAll();

        if (activeTenantUnit == null) {
            tenantActiveUnitLabel.setText("Unit -");
            tenantInfoLabel.setText("Please sign in with your unit number and password.");
        } else {
            tenantActiveUnitLabel.setText("Unit " + activeTenantUnit.getUnitId());
            String tenantDisplay = activeTenantUnit.getTenantName().isEmpty()
                    ? "-" : activeTenantUnit.getTenantName();
            tenantInfoLabel.setText(
                    "Tenant: " + tenantDisplay + "   |   Monthly rent: RM "
                            + String.format("%.2f", activeTenantUnit.getMonthlyRent())
            );

            int count = activeTenantUnit.getPaymentCount();
            if (count == 0) {
                JLabel none = new JLabel("No payment records submitted yet.");
                none.setForeground(INK_MUTED);
                tenantHistoryPanel.add(none);
            } else {
                for (int i = count - 1; i >= 0; i--) {
                    PaymentRecord rec = activeTenantUnit.getPaymentAt(i);
                    tenantHistoryPanel.add(createHistoryRow(rec));
                    tenantHistoryPanel.add(Box.createVerticalStrut(10));
                }
            }
        }

        tenantHistoryPanel.revalidate();
        tenantHistoryPanel.repaint();
    }

    private JPanel createHistoryRow(PaymentRecord record) {
        RoundedCardPanel item = new RoundedCardPanel(12);
        item.setLayout(new BorderLayout(10, 4));
        item.setBorder(new EmptyBorder(12, 14, 12, 14));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(CARD_BG);

        JLabel topLine = new JLabel(
                record.getBillingMonth() + "  -  RM " + String.format("%.2f", record.getAmount())
        );
        topLine.setForeground(INK_PRIMARY);
        topLine.setFont(new Font("SansSerif", Font.BOLD, 13));

        JLabel noteLine = new JLabel(record.getNote().isEmpty() ? "No note" : record.getNote());
        noteLine.setForeground(INK_MUTED);
        noteLine.setFont(new Font("SansSerif", Font.PLAIN, 12));

        left.add(topLine);
        left.add(noteLine);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(CARD_BG);
        right.add(createStatusBadge(record.getStatus()));

        if (record.hasReceiptImage()) {
            JButton viewBtn = createSecondaryButton("View receipt");
            viewBtn.addActionListener(e -> showReceiptPreview(record.getReceiptImagePath()));
            right.add(viewBtn);
        }

        item.add(left, BorderLayout.WEST);
        item.add(right, BorderLayout.EAST);
        return item;
    }

    /**
     * Copies a selected receipt image into the external receipts folder and stores its path.
     */
    private void chooseAndCopyReceipt() {
        if (activeTenantUnit == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        int option = chooser.showOpenDialog(this);
        if (option != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File sourceFile = chooser.getSelectedFile();
        if (sourceFile == null || !sourceFile.exists()) {
            return;
        }

        ensureReceiptsFolder();
        String safeFileName = "unit_" + activeTenantUnit.getUnitId() + "_"
                + System.currentTimeMillis() + "_" + sourceFile.getName().replaceAll("\\s+", "_");
        File destinationFile = new File(RECEIPTS_DIR_NAME, safeFileName);

        try {
            Files.copy(
                    sourceFile.toPath(),
                    destinationFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );
            pendingReceiptPath = destinationFile.getPath();
            tenantSelectedReceiptLabel.setText(destinationFile.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to copy receipt image: " + ex.getMessage(),
                    "File Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void handleSubmitPayment() {
        if (activeTenantUnit == null) {
            return;
        }

        String month = tenantMonthField.getText().trim();
        String amountText = tenantAmountField.getText().trim();
        String note = tenantNoteField.getText().trim();

        if (month.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a payment month.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount < 0) {
                throw new NumberFormatException("Negative amount");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid payment amount.",
                    "Invalid Amount",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        PaymentRecord newRecord = new PaymentRecord(
                month,
                amount,
                note,
                PaymentRecord.STATUS_PENDING,
                pendingReceiptPath
        );

        if (!activeTenantUnit.addPayment(newRecord)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Payment history limit reached for this unit.",
                    "Storage Full",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        pendingReceiptPath = "";
        tenantSelectedReceiptLabel.setText("No file selected");
        tenantNoteField.setText("");
        refreshTenantView();

        JOptionPane.showMessageDialog(
                this,
                "Payment submitted for Unit " + activeTenantUnit.getUnitId() + ".",
                "Submitted",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Displays a scaled receipt image preview in a dialog.
     */
    private void showReceiptPreview(String imagePath) {
        File file = new File(imagePath);
        if (!file.exists()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Receipt image not found: " + imagePath,
                    "Missing File",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        ImageIcon rawIcon = new ImageIcon(file.getAbsolutePath());
        int maxW = 540;
        int maxH = 420;
        int origW = Math.max(1, rawIcon.getIconWidth());
        int origH = Math.max(1, rawIcon.getIconHeight());

        double scale = Math.min((double) maxW / origW, (double) maxH / origH);
        scale = Math.min(1.0, scale);
        int targetW = Math.max(1, (int) Math.round(origW * scale));
        int targetH = Math.max(1, (int) Math.round(origH * scale));

        Image scaledImg = rawIcon.getImage().getScaledInstance(
                targetW, targetH, Image.SCALE_SMOOTH
        );
        JLabel imgLabel = new JLabel(new ImageIcon(scaledImg));
        JOptionPane.showMessageDialog(
                this,
                imgLabel,
                "Receipt: " + file.getName(),
                JOptionPane.PLAIN_MESSAGE
        );
    }

    /**
     * Builds the ASK AI view without any portfolio-wide briefing so other units remain private.
     */
    private JPanel buildAskAiScreen() {
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(PAGE_BG);
        root.setBorder(new EmptyBorder(24, 48, 28, 48));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(PAGE_BG);

        JButton backBtn = createSecondaryButton("<- Back");
        backBtn.addActionListener(e -> showScreen(CARD_HOME));
        topBar.add(backBtn, BorderLayout.WEST);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setBackground(PAGE_BG);
        titleGroup.setBorder(new EmptyBorder(12, 0, 6, 0));

        JLabel title = new JLabel("ASK AI");
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("Serif", Font.BOLD, 30));

        aiScopeLabel.setForeground(INK_MUTED);
        aiScopeLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        aiScopeLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        titleGroup.add(title);
        titleGroup.add(aiScopeLabel);

        JPanel headerStack = new JPanel(new BorderLayout());
        headerStack.setBackground(PAGE_BG);
        headerStack.add(topBar, BorderLayout.NORTH);
        headerStack.add(titleGroup, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 22, 22));
        columns.setBackground(PAGE_BG);

        RoundedCardPanel leftCard = new RoundedCardPanel(16);
        leftCard.setLayout(new BorderLayout(0, 12));
        leftCard.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel promptTitle = new JLabel("What would you like to know?");
        promptTitle.setForeground(INK_PRIMARY);
        promptTitle.setFont(new Font("SansSerif", Font.BOLD, 17));

        aiPromptArea.setLineWrap(true);
        aiPromptArea.setWrapStyleWord(true);
        aiPromptArea.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JButton askBtn = createPrimaryButton("Check my unit status");
        askBtn.addActionListener(e -> handleUnitOnlyAssistantQuery());

        leftCard.add(promptTitle, BorderLayout.NORTH);
        leftCard.add(new JScrollPane(aiPromptArea), BorderLayout.CENTER);
        leftCard.add(askBtn, BorderLayout.SOUTH);

        RoundedCardPanel rightCard = new RoundedCardPanel(16);
        rightCard.setLayout(new BorderLayout(0, 12));
        rightCard.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel answerTitle = new JLabel("Unit response");
        answerTitle.setForeground(INK_PRIMARY);
        answerTitle.setFont(new Font("SansSerif", Font.BOLD, 17));

        aiResponseArea.setEditable(false);
        aiResponseArea.setLineWrap(true);
        aiResponseArea.setWrapStyleWord(true);
        aiResponseArea.setBackground(PAGE_BG);
        aiResponseArea.setForeground(INK_PRIMARY);
        aiResponseArea.setFont(new Font("SansSerif", Font.PLAIN, 13));

        rightCard.add(answerTitle, BorderLayout.NORTH);
        rightCard.add(new JScrollPane(aiResponseArea), BorderLayout.CENTER);

        columns.add(leftCard);
        columns.add(rightCard);

        root.add(headerStack, BorderLayout.NORTH);
        root.add(columns, BorderLayout.CENTER);
        return root;
    }

    private void refreshAskAiScope() {
        if (activeTenantUnit != null) {
            aiScopeLabel.setText("Active unit: Unit " + activeTenantUnit.getUnitId()
                    + " (other units are not shown)");
            aiResponseArea.setText("Ready to answer questions for Unit "
                    + activeTenantUnit.getUnitId() + " only.");
        } else {
            aiScopeLabel.setText("No active unit selected (portfolio overview is disabled)");
            aiResponseArea.setText("Please sign in via Tenant first so only your own unit "
                    + "details are checked.");
        }
    }

    /**
     * Generates a unit-scoped response without exposing other units or portfolio summaries.
     */
    private void handleUnitOnlyAssistantQuery() {
        if (activeTenantUnit == null) {
            aiResponseArea.setText(
                    "No active unit session found. Please open Tenant, enter your unit number "
                            + "and password, and try again."
            );
            return;
        }

        String latestStatus = activeTenantUnit.getLatestPaymentStatus();
        PaymentRecord latest = activeTenantUnit.getLatestPayment();

        StringBuilder sb = new StringBuilder();
        sb.append("Unit: ").append(activeTenantUnit.getUnitId()).append("\n");
        sb.append("Latest Status: ").append(latestStatus).append("\n");
        sb.append("Monthly Rent: RM ")
                .append(String.format("%.2f", activeTenantUnit.getMonthlyRent()))
                .append("\n");
        sb.append("Total Records for This Unit: ")
                .append(activeTenantUnit.getPaymentCount())
                .append("\n\n");

        if (latest != null) {
            sb.append("Most Recent Record: ")
                    .append(latest.getBillingMonth())
                    .append(" (RM ")
                    .append(String.format("%.2f", latest.getAmount()))
                    .append(", ")
                    .append(latest.getStatus())
                    .append(").\n");
        }

        String q = aiPromptArea.getText().trim();
        if (!q.isEmpty()) {
            sb.append("Your question: ").append(q);
        }

        aiResponseArea.setText(sb.toString());
    }

    private void addFormRow(
            JPanel panel,
            GridBagConstraints gbc,
            int row,
            String labelText,
            Component field
    ) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        JLabel lbl = new JLabel(labelText);
        lbl.setForeground(INK_PRIMARY);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(INK_PRIMARY);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        return lbl;
    }

    private JLabel createStatusBadge(String status) {
        String normalized = (status == null) ? PaymentRecord.STATUS_UNPAID : status.toUpperCase();
        RoundedBadgeLabel badge = new RoundedBadgeLabel(normalized, 16);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setBorder(new EmptyBorder(5, 11, 5, 11));
        applyStatusColors(badge, normalized);
        return badge;
    }

    private JLabel createUniformStatusBadge(String status) {
        String normalized = (status == null) ? PaymentRecord.STATUS_UNPAID : status.toUpperCase();
        RoundedBadgeLabel badge = new RoundedBadgeLabel(normalized, 16);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setPreferredSize(ROW_CHIP_SIZE);
        badge.setMinimumSize(ROW_CHIP_SIZE);
        badge.setMaximumSize(ROW_CHIP_SIZE);
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        applyStatusColors(badge, normalized);
        return badge;
    }

    private void applyStatusColors(JLabel badge, String normalized) {
        if (PaymentRecord.STATUS_VERIFIED.equals(normalized)) {
            badge.setBackground(new Color(223, 242, 232));
            badge.setForeground(new Color(23, 105, 68));
        } else if (PaymentRecord.STATUS_PENDING.equals(normalized)) {
            badge.setBackground(new Color(255, 240, 207));
            badge.setForeground(new Color(144, 97, 21));
        } else {
            badge.setBackground(DANGER_BG);
            badge.setForeground(DANGER_FG);
        }
    }

    private JButton createUniformRowButton(
            String text,
            Color baseColor,
            Color hoverColor,
            Color textColor
    ) {
        RoundedButton btn = new RoundedButton(text, baseColor, hoverColor, textColor, 16);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setPreferredSize(ROW_CHIP_SIZE);
        btn.setMinimumSize(ROW_CHIP_SIZE);
        btn.setMaximumSize(ROW_CHIP_SIZE);
        btn.setBorder(new EmptyBorder(4, 10, 4, 10));
        return btn;
    }

    private JButton createPrimaryButton(String text) {
        RoundedButton btn = new RoundedButton(text, PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE, 12);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBorder(new EmptyBorder(10, 16, 10, 16));
        return btn;
    }

    private JButton createSecondaryButton(String text) {
        RoundedButton btn = new RoundedButton(
                text, SECONDARY_BTN_BG, SECONDARY_BTN_HOVER, INK_PRIMARY, 12
        );
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private JButton createDangerButton(String text) {
        RoundedButton btn = new RoundedButton(text, DANGER_BG, DANGER_HOVER, DANGER_FG, 12);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        return btn;
    }

    /**
     * Custom JButton painted with smooth rounded corners and hover feedback.
     */
    private static class RoundedButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private final int cornerRadius;
        private boolean hovered = false;

        RoundedButton(
                String text,
                Color baseColor,
                Color hoverColor,
                Color textColor,
                int cornerRadius
        ) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.cornerRadius = cornerRadius;

            setForeground(textColor);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fill = !isEnabled()
                    ? baseColor.darker()
                    : (hovered ? hoverColor : baseColor);

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /**
     * Pill-shaped status badge painted with smooth rounded corners.
     */
    private static class RoundedBadgeLabel extends JLabel {
        private final int cornerRadius;

        RoundedBadgeLabel(String text, int cornerRadius) {
            super(text);
            this.cornerRadius = cornerRadius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Rounded card panel painted cleanly using Java2D.
     */
    private static class RoundedCardPanel extends JPanel {
        private final int arcRadius;

        RoundedCardPanel(int arcRadius) {
            this.arcRadius = arcRadius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(CARD_BG);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arcRadius, arcRadius);

            g2.setColor(LINE_COLOR);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, arcRadius, arcRadius);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainApp app = new MainApp();
            app.setVisible(true);
        });
    }
}