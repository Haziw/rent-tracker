package my.um.wix1002.rentTracker;

import java.awt.BorderLayout; //awal boy
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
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
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

public class MainApp {
    private static final String CARD_HOME = "HOME";
    private static final String CARD_LANDLORD = "LANDLORD";
    private static final String CARD_TENANT = "TENANT";
    private static final String CARD_ASK_AI = "ASK_AI";
    private static final String NO_FILE_TEXT = "No file selected";
    private static final int MAX_REMINDER_CHIPS = 6;
    private static final String AI_HINT_TEXT = "Ask a question about the selected unit below.";
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final JFrame frame = new JFrame("Rent Tracker");
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);

    private final RentalManager manager = new RentalManager();
    private final FileStorage storage = new FileStorage();
    private final AIHelper aiHelper = new AIHelper();

    private YearMonth selectedMonth = YearMonth.now();
    private Property tenantUnit = null;
    private String pendingReceiptPath = "";

    private final JPanel landlordListPanel = new JPanel();
    private final JLabel landlordCountLabel = new JLabel();
    private final JLabel landlordMonthLabel = new JLabel();

    private final JLabel tenantUnitLabel = new JLabel("Unit -");
    private final JLabel tenantInfoLabel = new JLabel();
    private final JPanel tenantHistoryPanel = new JPanel();
    private final JPanel tenantReminderPanel = new JPanel(new BorderLayout());
    private final JTextField tenantMonthField = createCenteredField();
    private final JTextField tenantAmountField = createCenteredField();
    private final JLabel receiptLabel = new JLabel(NO_FILE_TEXT);

    private final JComboBox<String> aiUnitSelector = new JComboBox<>();
    private final JLabel aiScopeLabel = new JLabel();
    private final JTextArea aiPromptArea = new JTextArea(2, 28);
    private final JTextArea aiResponseArea = new JTextArea(AI_HINT_TEXT);
    private final JButton aiSendButton = UiComponents.createCircleButton(">");

    public MainApp() {
        loadData();

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1160, 760);
        frame.setMinimumSize(new Dimension(900, 620));
        frame.setLocationRelativeTo(null);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.getContentPane().setBackground(UiComponents.PAGE_BG);
        frame.add(buildHeader(), BorderLayout.NORTH);

        cardContainer.setBackground(UiComponents.PAGE_BG);
        cardContainer.add(buildHomeScreen(), CARD_HOME);
        cardContainer.add(buildLandlordScreen(), CARD_LANDLORD);
        cardContainer.add(buildTenantScreen(), CARD_TENANT);
        cardContainer.add(buildAskAiScreen(), CARD_ASK_AI);
        frame.add(cardContainer, BorderLayout.CENTER);

        showScreen(CARD_HOME);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainApp().frame.setVisible(true));
    }

    private void loadData() {
        try {
            storage.load(manager);
        } catch (IOException ex) {
            showError("Failed to load data: " + ex.getMessage());
        }
    }

    private void saveData() {
        try {
            storage.save(manager);
        } catch (IOException ex) {
            showError("Failed to save data: " + ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "Notice", JOptionPane.WARNING_MESSAGE);
    }

    private void showScreen(String screenName) {
        if (CARD_LANDLORD.equals(screenName)) {
            selectedMonth = YearMonth.now();
            refreshLandlordUnits();
        } else if (CARD_TENANT.equals(screenName)) {
            refreshTenantView();
        } else if (CARD_ASK_AI.equals(screenName)) {
            refreshAiUnits();
        }
        cardLayout.show(cardContainer, screenName);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiComponents.HEADER_BG);
        header.setBorder(new EmptyBorder(15, 40, 15, 40));
        header.add(UiComponents.createLabel("Rent Tracker", UiComponents.sans(Font.BOLD, 20), Color.WHITE, false), BorderLayout.WEST);
        header.add(UiComponents.createLabel("Clear monthly rent & receipts", UiComponents.sans(Font.PLAIN, 15), new Color(225, 236, 241), false), BorderLayout.EAST);
        return header;
    }

    private JPanel buildHomeScreen() {
        JLabel title = UiComponents.createLabel("Rent, without guesswork.", UiComponents.serif(40), UiComponents.INK_PRIMARY, true);
        title.setBorder(new EmptyBorder(8, 0, 8, 0));

        JPanel hero = new JPanel();
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBackground(UiComponents.PAGE_BG);
        hero.add(UiComponents.createLabel("RENT TRACKER", UiComponents.sans(Font.BOLD, 14), UiComponents.INK_MUTED, true));
        hero.add(title);
        hero.add(UiComponents.createLabel("Simple tracking for landlords, tenants, and active unit checks.", UiComponents.sans(Font.PLAIN, 17), UiComponents.INK_MUTED, true));

        JPanel cards = new JPanel(new GridLayout(1, 3, 20, 20));
        cards.setBackground(UiComponents.PAGE_BG);
        cards.setPreferredSize(new Dimension(930, 255));
        cards.setMaximumSize(new Dimension(980, 275));
        cards.add(createRoleCard("LANDLORD", "Manage units, check monthly status, and verify receipts.", "Landlord ->", e -> showScreen(CARD_LANDLORD)));
        cards.add(createRoleCard("TENANT", "Sign in with unit number and password to submit rent.", "Tenant ->", e -> promptTenantLogin()));
        cards.add(createRoleCard("ASK AI", "Select a unit and check its payment status or details.", "Ask AI ->", e -> showScreen(CARD_ASK_AI)));

        JPanel stage = new JPanel();
        stage.setLayout(new BoxLayout(stage, BoxLayout.Y_AXIS));
        stage.setBackground(UiComponents.PAGE_BG);
        stage.add(Box.createVerticalStrut(46));
        stage.add(wrapCentered(cards));
        stage.add(Box.createVerticalStrut(40));
        stage.add(buildHowItWorks());
        stage.add(Box.createVerticalGlue());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(36, 48, 36, 48));
        root.add(hero, BorderLayout.NORTH);
        root.add(createScroll(stage), BorderLayout.CENTER);
        return root;
    }

    private JPanel buildHowItWorks() {
        String[] roles = {"LANDLORD", "TENANT", "LANDLORD"};
        String[] titles = {"Add your units", "Submit the rent", "Verify the payment"};
        String[] details = {
            "Create a house, shop, or office unit and give the tenant a password.",
            "Sign in with the unit number, pick the month, and attach the receipt.",
            "Check the receipt, mark it verified, and track every month at a glance."
        };

        JPanel steps = new JPanel(new GridLayout(1, 3, 20, 20));
        steps.setOpaque(false);
        steps.setPreferredSize(new Dimension(930, 170));
        steps.setMaximumSize(new Dimension(980, 190));
        for (int i = 0; i < titles.length; i++) {
            steps.add(createStepCard(i + 1, roles[i], titles[i], details[i]));
        }

        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setOpaque(false);
        section.add(UiComponents.createLabel("HOW IT WORKS", UiComponents.sans(Font.BOLD, 14), UiComponents.INK_MUTED, true));
        section.add(Box.createVerticalStrut(4));
        section.add(UiComponents.createLabel("Three simple steps from a new unit to a verified payment.", UiComponents.sans(Font.PLAIN, 15), UiComponents.INK_MUTED, true));
        section.add(Box.createVerticalStrut(16));
        section.add(wrapCentered(steps));
        return section;
    }

    private JPanel createStepCard(int number, String role, String title, String detail) {
        JLabel numberBadge = UiComponents.createChip(String.valueOf(number), UiComponents.PRIMARY_BTN_BG, Color.WHITE, 32);
        numberBadge.setFont(UiComponents.sans(Font.BOLD, 14));
        numberBadge.setBorder(new EmptyBorder(0, 0, 0, 0));
        UiComponents.fixSize(numberBadge, new Dimension(32, 32));

        boolean tenantStep = "TENANT".equals(role);
        JLabel roleTag = UiComponents.createChip(role, tenantStep ? new Color(223, 242, 232) : UiComponents.SECONDARY_BTN_BG,
                tenantStep ? UiComponents.OK_FG : UiComponents.INK_PRIMARY, 14);
        JPanel tagHolder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        tagHolder.setOpaque(false);
        tagHolder.add(roleTag);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(numberBadge, BorderLayout.WEST);
        top.add(tagHolder, BorderLayout.EAST);

        JPanel text = new JPanel(new BorderLayout(0, 4));
        text.setOpaque(false);
        text.add(UiComponents.createLabel(title, UiComponents.sans(Font.BOLD, 17), UiComponents.INK_PRIMARY, false), BorderLayout.NORTH);
        text.add(createWrappedText(detail), BorderLayout.CENTER);

        JPanel card = UiComponents.createFieldBox(16);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.add(top, BorderLayout.NORTH);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JPanel createRoleCard(String heading, String description, String buttonText, ActionListener action) {
        JTextArea body = createWrappedText(description);
        body.setBorder(new EmptyBorder(6, 6, 6, 6));

        JButton button = UiComponents.createPrimaryButton(buttonText);
        button.addActionListener(action);

        JPanel card = UiComponents.createCard(18);
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(22, 20, 22, 20));
        card.add(UiComponents.createLabel(heading, UiComponents.sans(Font.BOLD, 20), UiComponents.INK_PRIMARY, true), BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(wrapCentered(button), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildLandlordScreen() {
        JButton backButton = UiComponents.createSecondaryButton("<- Back");
        backButton.addActionListener(e -> showScreen(CARD_HOME));
        JButton newUnitButton = UiComponents.createPrimaryButton("+ New unit");
        newUnitButton.addActionListener(e -> openNewUnitDialog());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UiComponents.PAGE_BG);
        topBar.add(backButton, BorderLayout.WEST);
        topBar.add(newUnitButton, BorderLayout.EAST);

        landlordCountLabel.setForeground(UiComponents.INK_MUTED);
        landlordCountLabel.setFont(UiComponents.sans(Font.PLAIN, 15));
        landlordCountLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setBackground(UiComponents.PAGE_BG);
        titleStack.add(UiComponents.createLabel("Rental units", UiComponents.serif(32), UiComponents.INK_PRIMARY, false));
        titleStack.add(landlordCountLabel);

        JButton prevButton = UiComponents.createSecondaryButton("<- Prev");
        prevButton.addActionListener(e -> showMonth(selectedMonth.minusMonths(1)));
        JButton nextButton = UiComponents.createSecondaryButton("Next ->");
        nextButton.addActionListener(e -> showMonth(selectedMonth.plusMonths(1)));
        JButton currentButton = UiComponents.createSecondaryButton("Current");
        currentButton.addActionListener(e -> showMonth(YearMonth.now()));

        landlordMonthLabel.setForeground(UiComponents.INK_PRIMARY);
        landlordMonthLabel.setFont(UiComponents.sans(Font.BOLD, 16));
        landlordMonthLabel.setBorder(new EmptyBorder(0, 8, 0, 8));

        JPanel monthBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        monthBar.setBackground(UiComponents.PAGE_BG);
        monthBar.add(prevButton);
        monthBar.add(landlordMonthLabel);
        monthBar.add(nextButton);
        monthBar.add(currentButton);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setBackground(UiComponents.PAGE_BG);
        titleRow.add(titleStack, BorderLayout.WEST);
        titleRow.add(monthBar, BorderLayout.EAST);

        JPanel topArea = new JPanel(new BorderLayout(0, 14));
        topArea.setBackground(UiComponents.PAGE_BG);
        topArea.setBorder(new EmptyBorder(0, 48, 0, 48));
        topArea.add(topBar, BorderLayout.NORTH);
        topArea.add(titleRow, BorderLayout.SOUTH);

        landlordListPanel.setLayout(new BoxLayout(landlordListPanel, BoxLayout.Y_AXIS));
        landlordListPanel.setBackground(UiComponents.PAGE_BG);
        landlordListPanel.setBorder(new EmptyBorder(4, 48, 12, 48));

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(24, 0, 24, 0));
        root.add(topArea, BorderLayout.NORTH);
        root.add(createScroll(landlordListPanel), BorderLayout.CENTER);
        return root;
    }

    private void showMonth(YearMonth month) {
        selectedMonth = month;
        refreshLandlordUnits();
    }

    private void refreshLandlordUnits() {
        String month = selectedMonth.format(MONTH_FORMAT);
        int count = manager.getUnitCount();
        landlordMonthLabel.setText("Month: " + month);
        landlordCountLabel.setText(count + (count == 1 ? " unit" : " units") + "  |  Month " + month);

        landlordListPanel.removeAll();
        if (count == 0) {
            JPanel emptyCard = UiComponents.createCard(14);
            emptyCard.setLayout(new BorderLayout());
            emptyCard.setBorder(new EmptyBorder(24, 24, 24, 24));
            emptyCard.add(UiComponents.createLabel("No rental units available. Click '+ New unit' to add one.", UiComponents.sans(Font.PLAIN, 15), UiComponents.INK_MUTED, false), BorderLayout.CENTER);
            landlordListPanel.add(emptyCard);
        } else {
            for (int i = 0; i < count; i++) {
                landlordListPanel.add(createUnitRow(manager.getUnitAt(i), month));
                landlordListPanel.add(Box.createVerticalStrut(12));
            }
        }
        landlordListPanel.revalidate();
        landlordListPanel.repaint();
    }

    private JPanel createUnitRow(Property unit, String month) {
        PaymentRecord record = manager.findPayment(unit, month);
        String status = record == null ? PaymentRecord.STATUS_UNPAID : record.getStatus();
        String paidInfo = record == null ? "Unpaid for " + month : String.format("Paid RM %.2f", record.getAmount());

        JLabel detailLabel = UiComponents.createLabel(String.format("Tenant: %s  |  Rent: RM %.2f  |  %s", unit.getTenantName(), unit.getMonthlyRent(), paidInfo),
                UiComponents.sans(Font.PLAIN, 14), UiComponents.INK_MUTED, false);
        detailLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(UiComponents.CARD_BG);
        info.add(UiComponents.createLabel("Unit " + unit.getUnitId(), UiComponents.sans(Font.BOLD, 17), UiComponents.INK_PRIMARY, false));
        info.add(detailLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UiComponents.CARD_BG);

        if (record != null && record.hasReceipt()) {
            actions.add(createReceiptButton(record));
        }
        if (PaymentRecord.STATUS_PENDING.equals(status)) {
            JButton verifyButton = UiComponents.createRowButton("Verify payment", UiComponents.PRIMARY_BTN_BG, UiComponents.PRIMARY_BTN_HOVER, Color.WHITE);
            verifyButton.addActionListener(e -> verifyPayment(unit, month));
            actions.add(verifyButton);
        }
        JButton deleteButton = UiComponents.createRowButton("Delete", UiComponents.DANGER_BG, UiComponents.DANGER_HOVER, UiComponents.DANGER_FG);
        deleteButton.addActionListener(e -> deleteUnit(unit));
        actions.add(deleteButton);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setBackground(UiComponents.CARD_BG);
        right.add(UiComponents.createStatusBadge(status));
        right.add(actions);

        JPanel row = UiComponents.createCard(14);
        row.setLayout(new BorderLayout(16, 0));
        row.setBorder(new EmptyBorder(16, 22, 16, 22));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        row.add(info, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JButton createReceiptButton(PaymentRecord record) {
        JButton button = UiComponents.createRowButton("View receipt", UiComponents.SECONDARY_BTN_BG, UiComponents.SECONDARY_BTN_HOVER, UiComponents.INK_PRIMARY);
        button.addActionListener(e -> showReceiptPreview(record.getReceiptPath()));
        return button;
    }

    private void verifyPayment(Property unit, String month) {
        try {
            manager.verifyPayment(unit.getUnitId(), month);
            saveData();
            refreshLandlordUnits();
        } catch (InvalidPaymentException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteUnit(Property unit) {
        int choice = JOptionPane.showConfirmDialog(frame, "Delete Unit " + unit.getUnitId() + " and its payment records?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        manager.removeUnit(unit.getUnitId());
        if (tenantUnit == unit) {
            tenantUnit = null;
        }
        saveData();
        refreshLandlordUnits();
    }

    private void openNewUnitDialog() {
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"House", "Shop", "Office"});
        JTextField unitField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);
        JTextField tenantField = new JTextField(16);
        JTextField rentField = new JTextField(16);
        JPanel form = buildForm(new String[]{"Property type:", "Unit number:", "Password:", "Tenant name:", "Monthly rent (RM):"},
                new Component[]{typeBox, unitField, passwordField, tenantField, rentField});

        if (JOptionPane.showConfirmDialog(frame, form, "New Rental Unit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        String unitId = unitField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        if (unitId.isEmpty() || password.isEmpty()) {
            showError("Please enter a unit number and a password.");
            return;
        }
        double rent;
        try {
            rent = Double.parseDouble(rentField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Please enter a valid number for monthly rent.");
            return;
        }
        if (rent <= 0) {
            showError("Monthly rent must be greater than 0.");
            return;
        }

        try {
            manager.addUnit(RentalManager.createUnit((String) typeBox.getSelectedItem(), unitId, password, rent, tenantField.getText()));
            saveData();
            refreshLandlordUnits();
        } catch (DuplicateUnitException | StorageFullException ex) {
            showError(ex.getMessage());
        }
    }

    private void promptTenantLogin() {
        JTextField unitField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);
        JPanel form = buildForm(new String[]{"Your unit number:", "Password:"}, new Component[]{unitField, passwordField});

        if (JOptionPane.showConfirmDialog(frame, form, "Tenant Access", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        Property unit = manager.login(unitField.getText(), new String(passwordField.getPassword()));
        if (unit == null) {
            showError("Invalid unit number or password.");
            return;
        }
        tenantUnit = unit;
        pendingReceiptPath = "";
        receiptLabel.setText(NO_FILE_TEXT);
        tenantMonthField.setText(YearMonth.now().format(MONTH_FORMAT));
        tenantAmountField.setText(String.format(Locale.US, "%.2f", unit.getMonthlyRent()));
        showScreen(CARD_TENANT);
    }

    private JPanel buildTenantScreen() {
        JButton backButton = UiComponents.createSecondaryButton("<- Back");
        backButton.addActionListener(e -> {
            tenantUnit = null;
            showScreen(CARD_HOME);
        });
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UiComponents.PAGE_BG);
        topBar.add(backButton, BorderLayout.WEST);

        tenantUnitLabel.setForeground(UiComponents.INK_PRIMARY);
        tenantUnitLabel.setFont(UiComponents.serif(32));
        tenantInfoLabel.setForeground(UiComponents.INK_MUTED);
        tenantInfoLabel.setFont(UiComponents.sans(Font.PLAIN, 15));
        tenantInfoLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel headerInfo = new JPanel();
        headerInfo.setLayout(new BoxLayout(headerInfo, BoxLayout.Y_AXIS));
        headerInfo.setBackground(UiComponents.PAGE_BG);
        headerInfo.setBorder(new EmptyBorder(12, 0, 4, 0));
        headerInfo.add(tenantUnitLabel);
        headerInfo.add(tenantInfoLabel);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(UiComponents.PAGE_BG);
        topSection.add(topBar, BorderLayout.NORTH);
        topSection.add(headerInfo, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 24, 24));
        columns.setBackground(UiComponents.PAGE_BG);
        tenantReminderPanel.setOpaque(false);
        JPanel rightColumn = new JPanel(new BorderLayout(0, 16));
        rightColumn.setOpaque(false);
        rightColumn.add(tenantReminderPanel, BorderLayout.NORTH);
        rightColumn.add(buildHistoryCard(), BorderLayout.CENTER);
        columns.add(buildSubmitPaymentCard());
        columns.add(rightColumn);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(24, 48, 28, 48));
        root.add(topSection, BorderLayout.NORTH);
        root.add(columns, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSubmitPaymentCard() {
        Font labelFont = UiComponents.sans(Font.BOLD, 15);

        JButton chooseButton = UiComponents.createSecondaryButton("Choose File");
        chooseButton.setFont(labelFont);
        UiComponents.fixSize(chooseButton, UiComponents.INPUT_BOX_SIZE);
        chooseButton.addActionListener(e -> chooseReceipt());

        receiptLabel.setForeground(UiComponents.INK_MUTED);
        receiptLabel.setFont(UiComponents.sans(Font.PLAIN, 14));
        receiptLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setBackground(UiComponents.CARD_BG);
        fields.add(Box.createVerticalStrut(12));
        fields.add(UiComponents.createLabel("Payment month (YYYY-MM)", labelFont, UiComponents.INK_PRIMARY, true));
        fields.add(Box.createVerticalStrut(4));
        fields.add(wrapInputBox(tenantMonthField));
        fields.add(Box.createVerticalStrut(8));
        fields.add(UiComponents.createLabel("Amount (RM)", labelFont, UiComponents.INK_PRIMARY, true));
        fields.add(Box.createVerticalStrut(4));
        fields.add(wrapInputBox(tenantAmountField));
        fields.add(Box.createVerticalStrut(8));
        fields.add(UiComponents.createLabel("Receipt image", labelFont, UiComponents.INK_PRIMARY, true));
        fields.add(Box.createVerticalStrut(4));
        fields.add(wrapCentered(chooseButton));
        fields.add(Box.createVerticalStrut(3));
        fields.add(receiptLabel);

        JLabel title = UiComponents.createLabel("Submit a payment", UiComponents.sans(Font.BOLD, 20), UiComponents.INK_PRIMARY, true);
        title.setBorder(new EmptyBorder(0, 0, 12, 0));

        JButton submitButton = UiComponents.createPrimaryButton("Submit payment");
        submitButton.setFont(labelFont);
        submitButton.addActionListener(e -> submitPayment());

        JPanel card = UiComponents.createCard(18);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));
        card.add(title, BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        card.add(wrapCentered(submitButton), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildHistoryCard() {
        tenantHistoryPanel.setLayout(new BoxLayout(tenantHistoryPanel, BoxLayout.Y_AXIS));
        tenantHistoryPanel.setBackground(UiComponents.CARD_BG);

        JPanel card = UiComponents.createCard(18);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));
        card.add(UiComponents.createLabel("Payment history", UiComponents.sans(Font.BOLD, 20), UiComponents.INK_PRIMARY, true), BorderLayout.NORTH);
        card.add(createScroll(tenantHistoryPanel), BorderLayout.CENTER);
        return card;
    }

    private void refreshReminder() {
        tenantReminderPanel.removeAll();
        if (tenantUnit != null) {
            tenantReminderPanel.add(buildReminderCard(manager.findUnpaidMonths(tenantUnit), manager.findPendingMonths(tenantUnit)), BorderLayout.CENTER);
        }
        tenantReminderPanel.revalidate();
        tenantReminderPanel.repaint();
    }

    private JPanel buildReminderCard(String[] unpaid, String[] pending) {
        Color fill;
        Color line;
        Color accent;
        Color chipBackground;
        String iconText;
        String title;
        String subtitle;
        String hint;
        String[] chipMonths;

        if (unpaid.length > 0) {
            fill = UiComponents.ALERT_BG;
            line = UiComponents.ALERT_LINE;
            accent = UiComponents.ALERT_FG;
            chipBackground = UiComponents.ALERT_CHIP_BG;
            iconText = "!";
            title = "Payment reminder";
            subtitle = String.format("%d %s unpaid  |  RM %,.2f outstanding", unpaid.length, unpaid.length == 1 ? "month" : "months", unpaid.length * tenantUnit.getMonthlyRent());
            hint = pending.length > 0 ? "Waiting for approval: " + String.join(", ", pending) : "Submit a payment on the left to clear it.";
            chipMonths = unpaid;
        } else if (pending.length > 0) {
            fill = UiComponents.WAIT_BG;
            line = UiComponents.WAIT_LINE;
            accent = UiComponents.WAIT_FG;
            chipBackground = UiComponents.WAIT_CHIP_BG;
            iconText = "...";
            title = "Waiting for approval";
            subtitle = pending.length == 1 ? "Your payment was submitted. The landlord will verify it soon."
                    : pending.length + " payments were submitted. The landlord will verify them soon.";
            hint = "It will show as VERIFIED in your history once approved.";
            chipMonths = pending;
        } else {
            fill = UiComponents.OK_BG;
            line = UiComponents.OK_LINE;
            accent = UiComponents.OK_FG;
            chipBackground = Color.WHITE;
            iconText = "OK";
            title = "All paid up";
            subtitle = "Nothing outstanding. Thank you!";
            hint = "";
            chipMonths = new String[0];
        }

        JLabel icon = UiComponents.createChip(iconText, Color.WHITE, accent, 36);
        icon.setFont(UiComponents.sans(Font.BOLD, 14));
        icon.setBorder(new EmptyBorder(0, 0, 0, 0));
        UiComponents.fixSize(icon, new Dimension(36, 36));
        JPanel iconHolder = new JPanel(new BorderLayout());
        iconHolder.setOpaque(false);
        iconHolder.add(icon, BorderLayout.NORTH);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.add(UiComponents.createLabel(title, UiComponents.sans(Font.BOLD, 17), accent, false));
        JLabel subtitleLabel = UiComponents.createLabel(subtitle, UiComponents.sans(Font.PLAIN, 14), accent, false);
        subtitleLabel.setBorder(new EmptyBorder(2, 0, 0, 0));
        text.add(subtitleLabel);

        if (chipMonths.length > 0) {
            JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            chips.setOpaque(false);
            chips.setBorder(new EmptyBorder(10, 0, 0, 0));
            chips.setAlignmentX(Component.LEFT_ALIGNMENT);
            int shown = Math.min(chipMonths.length, MAX_REMINDER_CHIPS);
            for (int i = 0; i < shown; i++) {
                chips.add(UiComponents.createChip(chipMonths[i], chipBackground, accent, 14));
            }
            if (chipMonths.length > shown) {
                chips.add(UiComponents.createChip("+" + (chipMonths.length - shown) + " more", Color.WHITE, accent, 14));
            }
            text.add(chips);
        }
        if (!hint.isEmpty()) {
            JLabel hintLabel = UiComponents.createLabel(hint, UiComponents.sans(Font.PLAIN, 13), UiComponents.INK_MUTED, false);
            hintLabel.setBorder(new EmptyBorder(8, 0, 0, 0));
            text.add(hintLabel);
        }

        JPanel card = UiComponents.createTintedCard(fill, line, 18);
        card.setLayout(new BorderLayout(14, 0));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.add(iconHolder, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private void refreshTenantView() {
        refreshReminder();
        tenantHistoryPanel.removeAll();
        if (tenantUnit == null) {
            tenantUnitLabel.setText("Unit -");
            tenantInfoLabel.setText("Sign in with your unit number and password to view details.");
        } else {
            tenantUnitLabel.setText("Unit " + tenantUnit.getUnitId());
            tenantInfoLabel.setText(String.format("Tenant: %s  |  Monthly rent: RM %.2f", tenantUnit.getTenantName(), tenantUnit.getMonthlyRent()));
            if (tenantUnit.getPaymentCount() == 0) {
                tenantHistoryPanel.add(UiComponents.createLabel("No payment records submitted yet.", UiComponents.sans(Font.PLAIN, 15), UiComponents.INK_MUTED, true));
            }
            for (int i = tenantUnit.getPaymentCount() - 1; i >= 0; i--) {
                tenantHistoryPanel.add(createHistoryRow(tenantUnit.getPaymentAt(i)));
                tenantHistoryPanel.add(Box.createVerticalStrut(10));
            }
        }
        tenantHistoryPanel.revalidate();
        tenantHistoryPanel.repaint();
    }

    private JPanel createHistoryRow(PaymentRecord record) {
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(UiComponents.CARD_BG);
        info.add(UiComponents.createLabel(String.format("%s  -  RM %.2f", record.getBillingMonth(), record.getAmount()), UiComponents.sans(Font.BOLD, 15), UiComponents.INK_PRIMARY, false));
        info.add(UiComponents.createLabel(record.hasReceipt() ? "Receipt attached" : "No receipt attached", UiComponents.sans(Font.PLAIN, 13), UiComponents.INK_MUTED, false));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(UiComponents.CARD_BG);
        right.add(UiComponents.createStatusBadge(record.getStatus()));
        if (record.hasReceipt()) {
            right.add(createReceiptButton(record));
        }

        JPanel row = UiComponents.createCard(14);
        row.setLayout(new BorderLayout(10, 4));
        row.setBorder(new EmptyBorder(12, 16, 12, 16));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        row.add(info, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private void chooseReceipt() {
        if (tenantUnit == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (png, jpg, jpeg, gif)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File source = chooser.getSelectedFile();
        try {
            pendingReceiptPath = storage.saveReceipt(source, tenantUnit.getUnitId());
            receiptLabel.setText(source.getName());
        } catch (IOException ex) {
            showError("Failed to copy receipt: " + ex.getMessage());
        }
    }

    private void submitPayment() {
        if (tenantUnit == null) {
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(tenantAmountField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Please enter a valid payment amount.");
            return;
        }
        try {
            manager.submitPayment(tenantUnit.getUnitId(), tenantMonthField.getText(), amount, pendingReceiptPath);
        } catch (InvalidPaymentException | StorageFullException ex) {
            showError(ex.getMessage());
            return;
        }
        pendingReceiptPath = "";
        receiptLabel.setText(NO_FILE_TEXT);
        saveData();
        refreshTenantView();
        JOptionPane.showMessageDialog(frame, "Payment submitted for Unit " + tenantUnit.getUnitId() + ".", "Submitted", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showReceiptPreview(String receiptPath) {
        File file = storage.findReceipt(receiptPath);
        if (!file.isFile()) {
            showError("Receipt image not found: " + receiptPath);
            return;
        }
        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
        if (icon.getIconWidth() <= 0 || icon.getIconHeight() <= 0) {
            showError("Receipt is not a valid image: " + file.getName());
            return;
        }
        double scale = Math.min(1.0, Math.min(540.0 / icon.getIconWidth(), 420.0 / icon.getIconHeight()));
        int width = Math.max(1, (int) Math.round(icon.getIconWidth() * scale));
        int height = Math.max(1, (int) Math.round(icon.getIconHeight() * scale));
        Image scaled = icon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(frame, new JLabel(new ImageIcon(scaled)), "Receipt: " + file.getName(), JOptionPane.PLAIN_MESSAGE);
    }

    private JPanel buildAskAiScreen() {
        JButton backButton = UiComponents.createSecondaryButton("<- Back");
        backButton.addActionListener(e -> showScreen(CARD_HOME));
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UiComponents.PAGE_BG);
        topBar.add(backButton, BorderLayout.WEST);

        aiScopeLabel.setForeground(UiComponents.INK_MUTED);
        aiScopeLabel.setFont(UiComponents.sans(Font.PLAIN, 15));
        aiScopeLabel.setBorder(new EmptyBorder(4, 0, 0, 0));
        aiScopeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setBackground(UiComponents.PAGE_BG);
        titleGroup.add(UiComponents.createLabel("ASK AI", UiComponents.serif(32), UiComponents.INK_PRIMARY, true));
        titleGroup.add(aiScopeLabel);

        aiUnitSelector.setFont(UiComponents.sans(Font.BOLD, 15));
        aiUnitSelector.setBackground(UiComponents.CARD_BG);
        aiUnitSelector.setForeground(UiComponents.INK_PRIMARY);
        aiUnitSelector.setPreferredSize(new Dimension(180, 36));
        aiUnitSelector.addActionListener(e -> updateAiScope());

        JPanel selectRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        selectRow.setBackground(UiComponents.PAGE_BG);
        selectRow.add(UiComponents.createLabel("Select unit:", UiComponents.sans(Font.BOLD, 15), UiComponents.INK_PRIMARY, false));
        selectRow.add(aiUnitSelector);

        JPanel headerStack = new JPanel();
        headerStack.setLayout(new BoxLayout(headerStack, BoxLayout.Y_AXIS));
        headerStack.setBackground(UiComponents.PAGE_BG);
        headerStack.add(topBar);
        headerStack.add(titleGroup);
        headerStack.add(Box.createVerticalStrut(6));
        headerStack.add(selectRow);

        styleTextArea(aiResponseArea);
        aiResponseArea.setEditable(false);
        JScrollPane responseScroll = createScroll(aiResponseArea);
        responseScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        JPanel responseBox = UiComponents.createFieldBox(18);
        responseBox.setLayout(new BorderLayout());
        responseBox.setBorder(new EmptyBorder(12, 14, 12, 14));
        responseBox.add(responseScroll, BorderLayout.CENTER);

        styleTextArea(aiPromptArea);
        aiSendButton.addActionListener(e -> sendAiQuestion());
        JPanel sendAlign = new JPanel(new BorderLayout());
        sendAlign.setOpaque(false);
        sendAlign.add(aiSendButton, BorderLayout.SOUTH);

        JPanel composerBox = UiComponents.createFieldBox(18);
        composerBox.setLayout(new BorderLayout(10, 0));
        composerBox.setBorder(new EmptyBorder(10, 14, 10, 12));
        composerBox.add(createScroll(aiPromptArea), BorderLayout.CENTER);
        composerBox.add(sendAlign, BorderLayout.EAST);

        JPanel composerArea = new JPanel(new BorderLayout());
        composerArea.setOpaque(false);
        composerArea.setBorder(new EmptyBorder(12, 0, 0, 0));
        composerArea.add(composerBox, BorderLayout.CENTER);

        JPanel outerCard = UiComponents.createCard(22);
        outerCard.setLayout(new BorderLayout());
        outerCard.setBorder(new EmptyBorder(18, 22, 18, 22));
        outerCard.setPreferredSize(new Dimension(820, 380));
        outerCard.setMaximumSize(new Dimension(880, 430));
        outerCard.add(responseBox, BorderLayout.CENTER);
        outerCard.add(composerArea, BorderLayout.SOUTH);

        JPanel stage = new JPanel();
        stage.setLayout(new BoxLayout(stage, BoxLayout.Y_AXIS));
        stage.setBackground(UiComponents.PAGE_BG);
        stage.add(Box.createVerticalStrut(12));
        stage.add(wrapCentered(outerCard));
        stage.add(Box.createVerticalGlue());

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UiComponents.PAGE_BG);
        root.setBorder(new EmptyBorder(24, 48, 28, 48));
        root.add(headerStack, BorderLayout.NORTH);
        root.add(stage, BorderLayout.CENTER);
        return root;
    }

    private void refreshAiUnits() {
        aiUnitSelector.removeAllItems();
        for (int i = 0; i < manager.getUnitCount(); i++) {
            aiUnitSelector.addItem(manager.getUnitAt(i).getUnitId());
        }
        updateAiScope();
    }

    private Property selectedAiUnit() {
        Object selected = aiUnitSelector.getSelectedItem();
        return selected == null ? null : manager.findUnit(selected.toString());
    }

    private void updateAiScope() {
        Property unit = selectedAiUnit();
        aiScopeLabel.setText(unit == null ? "No unit available" : "Selected unit: Unit " + unit.getUnitId());
    }

    private void sendAiQuestion() {
        Property unit = selectedAiUnit();
        if (unit == null) {
            showError("No unit available. Add a unit first.");
            return;
        }
        String question = aiPromptArea.getText().trim();
        String report = unit.getReport();
        String prompt = "Unit info:\n" + report + "\n\nQuestion: " + (question.isEmpty() ? "Summarize payment status." : question);

        aiSendButton.setEnabled(false);
        aiResponseArea.setText("Thinking...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return aiHelper.ask(prompt, report);
            }

            @Override
            protected void done() {
                try {
                    aiResponseArea.setText(get());
                } catch (InterruptedException | ExecutionException ex) {
                    aiResponseArea.setText("AI unavailable.\n\n" + report);
                }
                aiResponseArea.setCaretPosition(0);
                aiSendButton.setEnabled(true);
            }
        }.execute();
    }

    private JPanel buildForm(String[] labels, Component[] fields) {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.0;
            form.add(UiComponents.createLabel(labels[i], UiComponents.sans(Font.BOLD, 15), UiComponents.INK_PRIMARY, false), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            fields[i].setFont(UiComponents.sans(Font.PLAIN, 15));
            form.add(fields[i], gbc);
        }
        return form;
    }

    private static JTextArea createWrappedText(String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(UiComponents.INK_MUTED);
        area.setFont(UiComponents.sans(Font.PLAIN, 15));
        return area;
    }

    private static JTextField createCenteredField() {
        JTextField field = new JTextField();
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setFont(UiComponents.sans(Font.BOLD, 17));
        field.setForeground(UiComponents.INK_PRIMARY);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return field;
    }

    private static void styleTextArea(JTextArea area) {
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(UiComponents.INK_PRIMARY);
        area.setFont(UiComponents.sans(Font.PLAIN, 15));
    }

    private static JScrollPane createScroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private static JPanel wrapInputBox(JTextField field) {
        JPanel box = UiComponents.createFieldBox(14);
        box.setLayout(new BorderLayout());
        UiComponents.fixSize(box, UiComponents.INPUT_BOX_SIZE);
        box.add(field, BorderLayout.CENTER);
        return wrapCentered(box);
    }

    private static JPanel wrapCentered(Component component) {
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.setOpaque(false);
        wrapper.add(component);
        return wrapper;
    }
}