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
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Main Swing UI application for Rent Tracker using CardLayout and plain arrays.
 * Integrates cleanly with RentalManager, FileStorage, and AiAssistant when present.
 */
public class MainApp extends JFrame {
    private static final String CARD_HOME = "HOME";
    private static final String CARD_LANDLORD = "LANDLORD";
    private static final String CARD_TENANT = "TENANT";
    private static final String CARD_ASK_AI = "ASK_AI";

    private static final Color HEADER_BG = new Color(45, 83, 102);
    private static final Color PAGE_BG = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color FIELD_BG = new Color(248, 250, 252);
    private static final Color INK_PRIMARY = new Color(35, 61, 80);
    private static final Color INK_MUTED = new Color(92, 110, 128);
    private static final Color LINE_COLOR = new Color(214, 224, 230);

    private static final Color PRIMARY_BTN_BG = new Color(45, 83, 102);
    private static final Color PRIMARY_BTN_HOVER = new Color(33, 67, 85);
    private static final Color SECONDARY_BTN_BG = new Color(235, 242, 245);
    private static final Color SECONDARY_BTN_HOVER = new Color(220, 231, 236);
    private static final Color DANGER_BG = new Color(251, 231, 228);
    private static final Color DANGER_HOVER = new Color(255, 218, 213);
    private static final Color DANGER_FG = new Color(164, 63, 62);

    private static final Dimension ROW_CHIP_SIZE = new Dimension(132, 36);
    private static final Dimension INPUT_BOX_SIZE = new Dimension(270, 44);

    private static final String RECEIPTS_DIR_NAME = "receipts";
    private static final String STORAGE_FILE_NAME = "rent_tracker_data.txt";
    private static final int MAX_UNITS = 100;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);

    // Plain-array storage for units
    private final Property[] units = new Property[MAX_UNITS];
    private int unitCount = 0;
    private Property activeTenantUnit = null;

    // Optional teammate module instances (resolved at runtime if present)
    private Object rentalManagerInstance = null;
    private Object fileStorageInstance = null;
    private Object aiAssistantInstance = null;

    // Active billing month for the Landlord monthly slider (defaults to current calendar month).
    private YearMonth selectedBillingMonth = YearMonth.now();

    // Landlord UI references
    private final JPanel landlordListPanel = new JPanel();
    private final JLabel landlordUnitCountLabel = new JLabel("0 units");
    private final JLabel landlordMonthLabel = new JLabel("");

    // Tenant UI references (no switch-unit button, no reference note field)
    private final JLabel tenantActiveUnitLabel = new JLabel("Unit -");
    private final JLabel tenantInfoLabel = new JLabel("");
    private final JPanel tenantHistoryPanel = new JPanel();
    private final JTextField tenantMonthField = createCenteredField(YearMonth.now().format(MONTH_FORMAT));
    private final JTextField tenantAmountField = createCenteredField("");
    private final JLabel tenantSelectedReceiptLabel = new JLabel("No file selected");
    private String pendingReceiptPath = "";

    // Ask AI UI references (unit selector + bottom composer bar with circular "->" button)
    private final JComboBox<String> aiUnitSelector = new JComboBox<>();
    private final JTextArea aiPromptArea = new JTextArea(2, 28);
    private final JLabel aiScopeLabel = new JLabel("Scope: Active unit only");

    public MainApp() {
        setTitle("Rent Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1160, 760);
        setMinimumSize(new Dimension(900, 620));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        ensureReceiptsFolder();
        initTeammateModules();
        loadStoredDataIfAvailable();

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
     * Instantiates teammate modules when their compiled classes exist in the classpath.
     */
    private void initTeammateModules() {
        rentalManagerInstance = tryInstantiate("RentalManager");
        fileStorageInstance = tryInstantiate("FileStorage");
        aiAssistantInstance = tryInstantiate("AiAssistant");
    }

    private Object tryInstantiate(String className) {
        try {
            Class<?> cls = Class.forName(className);
            try {
                Constructor<?> noArg = cls.getDeclaredConstructor();
                noArg.setAccessible(true);
                return noArg.newInstance();
            } catch (NoSuchMethodException ignored) {
                for (Constructor<?> ctor : cls.getDeclaredConstructors()) {
                    Class<?>[] params = ctor.getParameterTypes();
                    if (params.length == 1 && params[0] == String.class) {
                        ctor.setAccessible(true);
                        return ctor.newInstance(STORAGE_FILE_NAME);
                    }
                    if (params.length == 1 && params[0] == Property[].class) {
                        ctor.setAccessible(true);
                        return ctor.newInstance((Object) units);
                    }
                }
            }
        } catch (ClassNotFoundException ignored) {
            // Teammate class not added yet; fallback logic handles it safely.
        } catch (InvocationTargetException ite) {
            Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
            showDomainMessage(cause.getMessage(), "Module Notice", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ignored) {
            // Safe fallback if constructor differs.
        }
        return null;
    }

    /**
     * Loads persisted data via FileStorage if available and imports Property[] into units[].
     */
    private void loadStoredDataIfAvailable() {
        if (fileStorageInstance == null) {
            return;
        }
        String[] loadMethods = {"loadUnits", "loadFromFile", "loadAll", "readUnits", "load"};
        for (String methodName : loadMethods) {
            try {
                Method m = findCompatibleMethod(fileStorageInstance.getClass(), methodName, STORAGE_FILE_NAME);
                if (m != null) {
                    Object res = invokeFlexible(fileStorageInstance, m, STORAGE_FILE_NAME);
                    importUnitsFromObject(res);
                    return;
                }
            } catch (InvocationTargetException ite) {
                Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                showDomainMessage(cause.getMessage(), "Storage Notice", JOptionPane.WARNING_MESSAGE);
                return;
            } catch (Exception ignored) {
                // Try next candidate method name.
            }
        }
    }

    /**
     * Persists current plain array state via FileStorage if available.
     */
    private void persistDataIfAvailable() {
        if (fileStorageInstance == null) {
            return;
        }
        Property[] snapshot = new Property[unitCount];
        for (int i = 0; i < unitCount; i++) {
            snapshot[i] = units[i];
        }

        String[] saveMethods = {"saveUnits", "saveToFile", "saveAll", "writeUnits", "save"};
        for (String methodName : saveMethods) {
            try {
                Method m = findTwoArgOrOneArgSaveMethod(fileStorageInstance.getClass(), methodName);
                if (m != null) {
                    if (m.getParameterCount() == 2) {
                        m.invoke(fileStorageInstance, STORAGE_FILE_NAME, snapshot);
                    } else if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == Property[].class) {
                        m.invoke(fileStorageInstance, (Object) snapshot);
                    } else if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == String.class) {
                        m.invoke(fileStorageInstance, STORAGE_FILE_NAME);
                    }
                    return;
                }
            } catch (InvocationTargetException ite) {
                Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                showDomainMessage(cause.getMessage(), "Storage Error", JOptionPane.ERROR_MESSAGE);
                return;
            } catch (Exception ignored) {
                // Try next candidate method name.
            }
        }
    }

    private void importUnitsFromObject(Object loaded) {
        if (!(loaded instanceof Property[])) {
            return;
        }
        Property[] arr = (Property[]) loaded;
        unitCount = 0;
        for (int i = 0; i < arr.length && unitCount < units.length; i++) {
            if (arr[i] != null) {
                units[unitCount] = arr[i];
                unitCount++;
            }
        }
    }

    private Method findCompatibleMethod(Class<?> cls, String name, String arg) {
        for (Method m : cls.getMethods()) {
            if (m.getName().equals(name)) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 0 || (p.length == 1 && p[0] == String.class)) {
                    return m;
                }
            }
        }
        return null;
    }

    private Method findTwoArgOrOneArgSaveMethod(Class<?> cls, String name) {
        for (Method m : cls.getMethods()) {
            if (m.getName().equals(name)) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 2 && p[0] == String.class && p[1] == Property[].class) {
                    return m;
                }
                if (p.length == 1 && (p[0] == Property[].class || p[0] == String.class)) {
                    return m;
                }
            }
        }
        return null;
    }

    private Object invokeFlexible(Object target, Method m, String arg) throws Exception {
        if (m.getParameterCount() == 0) {
            return m.invoke(target);
        }
        return m.invoke(target, arg);
    }

    private void showDomainMessage(String message, String title, int messageType) {
        String safeMsg = (message == null || message.trim().isEmpty())
                ? "Operation could not be completed."
                : message.trim();
        JOptionPane.showMessageDialog(this, safeMsg, title, messageType);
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
            refreshAskAiUnits();
        }
        cardLayout.show(cardContainer, screenName);
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(new EmptyBorder(15, 40, 15, 40));

        JLabel brandLabel = new JLabel("Rent Tracker");
        brandLabel.setForeground(Color.WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 20));

        JLabel captionLabel = new JLabel("Clear monthly rent & receipts");
        captionLabel.setForeground(new Color(225, 236, 241));
        captionLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));

        header.add(brandLabel, BorderLayout.WEST);
        header.add(captionLabel, BorderLayout.EAST);
        return header;
    }

    /**
     * Builds a compact, centered 3-card dashboard placed slightly lower toward the middle.
     */
    private JPanel buildHomeScreen() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(PAGE_BG);
        root.setBorder(new EmptyBorder(36, 48, 36, 48));

        JPanel heroPanel = new JPanel();
        heroPanel.setLayout(new BoxLayout(heroPanel, BoxLayout.Y_AXIS));
        heroPanel.setBackground(PAGE_BG);
        heroPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel eyebrow = new JLabel("RENT TRACKER", SwingConstants.CENTER);
        eyebrow.setAlignmentX(Component.CENTER_ALIGNMENT);
        eyebrow.setForeground(INK_MUTED);
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 14));

        JLabel title = new JLabel("Rent, without guesswork.", SwingConstants.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("Serif", Font.BOLD, 40));
        title.setBorder(new EmptyBorder(8, 0, 8, 0));

        JLabel subtitle = new JLabel(
                "Simple tracking for landlords, tenants, and active unit checks.",
                SwingConstants.CENTER
        );
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setForeground(INK_MUTED);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 17));

        heroPanel.add(eyebrow);
        heroPanel.add(title);
        heroPanel.add(subtitle);

        JPanel cardsGrid = new JPanel(new GridLayout(1, 3, 20, 20));
        cardsGrid.setBackground(PAGE_BG);
        cardsGrid.setPreferredSize(new Dimension(930, 255));
        cardsGrid.setMaximumSize(new Dimension(980, 275));

        cardsGrid.add(createCenteredRoleCard(
                "Landlord",
                "Manage units, check monthly status, and verify receipts.",
                "Landlord ->",
                e -> showScreen(CARD_LANDLORD)
        ));

        cardsGrid.add(createCenteredRoleCard(
                "Tenant",
                "Sign in with unit number and password to submit rent.",
                "Tenant ->",
                e -> promptTenantLogin()
        ));

        cardsGrid.add(createCenteredRoleCard(
                "ASK AI",
                "Select a unit and check its payment status or details.",
                "ASK AI ->",
                e -> showScreen(CARD_ASK_AI)
        ));

        JPanel cardsWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        cardsWrapper.setBackground(PAGE_BG);
        cardsWrapper.add(cardsGrid);

        JPanel centerStage = new JPanel();
        centerStage.setLayout(new BoxLayout(centerStage, BoxLayout.Y_AXIS));
        centerStage.setBackground(PAGE_BG);
        centerStage.add(Box.createVerticalStrut(46));
        centerStage.add(cardsWrapper);
        centerStage.add(Box.createVerticalGlue());

        root.add(heroPanel, BorderLayout.NORTH);
        root.add(centerStage, BorderLayout.CENTER);
        return root;
    }

    private JPanel createCenteredRoleCard(
            String headingText,
            String descriptionText,
            String buttonText,
            java.awt.event.ActionListener action
    ) {
        RoundedCardPanel card = new RoundedCardPanel(18);
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(22, 20, 22, 20));

        JLabel heading = new JLabel(headingText, SwingConstants.CENTER);
        heading.setForeground(INK_PRIMARY);
        heading.setFont(new Font("SansSerif", Font.BOLD, 20));

        JTextArea desc = new JTextArea(descriptionText);
        desc.setEditable(false);
        desc.setFocusable(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setBackground(CARD_BG);
        desc.setForeground(INK_MUTED);
        desc.setFont(new Font("SansSerif", Font.PLAIN, 15));
        desc.setBorder(new EmptyBorder(6, 6, 6, 6));
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel centerBox = new JPanel(new BorderLayout());
        centerBox.setBackground(CARD_BG);
        centerBox.add(desc, BorderLayout.CENTER);

        JButton btn = createPrimaryButton(buttonText);
        btn.addActionListener(action);

        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        btnWrap.setBackground(CARD_BG);
        btnWrap.add(btn);

        card.add(heading, BorderLayout.NORTH);
        card.add(centerBox, BorderLayout.CENTER);
        card.add(btnWrap, BorderLayout.SOUTH);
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
        heading.setFont(new Font("Serif", Font.BOLD, 32));

        landlordUnitCountLabel.setForeground(INK_MUTED);
        landlordUnitCountLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        landlordUnitCountLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        leftTitleStack.add(heading);
        leftTitleStack.add(landlordUnitCountLabel);

        JPanel monthSliderBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        monthSliderBar.setBackground(PAGE_BG);

        JButton prevMonthBtn = createSecondaryButton("<- Prev");
        prevMonthBtn.addActionListener(e -> {
            selectedBillingMonth = selectedBillingMonth.minusMonths(1);
            refreshLandlordUnits();
        });

        landlordMonthLabel.setForeground(INK_PRIMARY);
        landlordMonthLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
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
                        + "  |  Month " + activeMonthStr
        );

        if (unitCount == 0) {
            RoundedCardPanel emptyCard = new RoundedCardPanel(14);
            emptyCard.setLayout(new BorderLayout());
            emptyCard.setBorder(new EmptyBorder(24, 24, 24, 24));
            JLabel emptyMsg = new JLabel("No rental units available. Click '+ New unit' to add one.");
            emptyMsg.setForeground(INK_MUTED);
            emptyMsg.setFont(new Font("SansSerif", Font.PLAIN, 15));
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
        unitLabel.setFont(new Font("SansSerif", Font.BOLD, 17));

        String tenantDisplay = unit.getTenantName().isEmpty() ? "Unassigned" : unit.getTenantName();
        String paidInfo = (monthRecord == null)
                ? "Unpaid for " + activeMonthStr
                : "Paid RM " + String.format("%.2f", monthRecord.getAmount());

        JLabel detailLabel = new JLabel(
                "Tenant: " + tenantDisplay
                        + "  |  Rent: RM " + String.format("%.2f", unit.getMonthlyRent())
                        + "  |  " + paidInfo
        );
        detailLabel.setForeground(INK_MUTED);
        detailLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        detailLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        leftInfo.add(unitLabel);
        leftInfo.add(detailLabel);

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
                persistDataIfAvailable();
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
                persistDataIfAvailable();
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
     * Opens a dialog to create a new unit without bedrooms or furnishing fields.
     */
    private void openNewUnitDialog() {
        JTextField unitNumberField = new JTextField(16);
        unitNumberField.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JPasswordField passwordField = new JPasswordField(16);
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JTextField tenantNameField = new JTextField(16);
        tenantNameField.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JTextField rentField = new JTextField(16);
        rentField.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(form, gbc, 0, "Unit number:", unitNumberField);
        addFormRow(form, gbc, 1, "Password:", passwordField);
        addFormRow(form, gbc, 2, "Tenant name:", tenantNameField);
        addFormRow(form, gbc, 3, "Monthly rent (RM):", rentField);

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

        House created = new House(unitNumber, password, rent, tenantName, 0, false);
        if (!addUnitInternal(created)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unit storage is full.",
                    "Storage Full",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        persistDataIfAvailable();
        refreshLandlordUnits();
    }

    /**
     * Prompts the user for Unit Number and Password before opening the Tenant view.
     */
    private void promptTenantLogin() {
        JTextField unitNumberField = new JTextField(16);
        unitNumberField.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JPasswordField passwordField = new JPasswordField(16);
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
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
        topBar.add(backBtn, BorderLayout.WEST);

        JPanel headerInfo = new JPanel();
        headerInfo.setLayout(new BoxLayout(headerInfo, BoxLayout.Y_AXIS));
        headerInfo.setBackground(PAGE_BG);
        headerInfo.setBorder(new EmptyBorder(12, 0, 4, 0));

        tenantActiveUnitLabel.setForeground(INK_PRIMARY);
        tenantActiveUnitLabel.setFont(new Font("Serif", Font.BOLD, 32));

        tenantInfoLabel.setForeground(INK_MUTED);
        tenantInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        tenantInfoLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        headerInfo.add(tenantActiveUnitLabel);
        headerInfo.add(tenantInfoLabel);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(PAGE_BG);
        topSection.add(topBar, BorderLayout.NORTH);
        topSection.add(headerInfo, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 24, 24));
        columns.setBackground(PAGE_BG);
        columns.add(buildSubmitPaymentCard());
        columns.add(buildPaymentHistoryCard());

        root.add(topSection, BorderLayout.NORTH);
        root.add(columns, BorderLayout.CENTER);
        return root;
    }

    /**
     * Builds the payment submission card with tuned spacing between title, fields, and receipt.
     */
    private JPanel buildSubmitPaymentCard() {
        RoundedCardPanel card = new RoundedCardPanel(18);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel title = new JLabel("Submit a payment", SwingConstants.CENTER);
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setBorder(new EmptyBorder(0, 0, 12, 0));

        JPanel fieldsPanel = new JPanel();
        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));
        fieldsPanel.setBackground(CARD_BG);

        fieldsPanel.add(Box.createVerticalStrut(12));
        fieldsPanel.add(createCenteredFieldLabel("Payment month (YYYY-MM)"));
        fieldsPanel.add(Box.createVerticalStrut(4));
        fieldsPanel.add(wrapInRoundedInputBox(tenantMonthField));

        fieldsPanel.add(Box.createVerticalStrut(8));
        fieldsPanel.add(createCenteredFieldLabel("Amount (RM)"));
        fieldsPanel.add(Box.createVerticalStrut(4));
        fieldsPanel.add(wrapInRoundedInputBox(tenantAmountField));

        fieldsPanel.add(Box.createVerticalStrut(8));
        fieldsPanel.add(createCenteredFieldLabel("Receipt image"));
        fieldsPanel.add(Box.createVerticalStrut(4));

        JButton chooseFileBtn = createSecondaryButton("Choose File");
        chooseFileBtn.setFont(new Font("SansSerif", Font.BOLD, 15));
        chooseFileBtn.setPreferredSize(INPUT_BOX_SIZE);
        chooseFileBtn.setMinimumSize(INPUT_BOX_SIZE);
        chooseFileBtn.setMaximumSize(INPUT_BOX_SIZE);
        chooseFileBtn.addActionListener(e -> chooseAndCopyReceipt());

        JPanel fileBtnWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        fileBtnWrap.setBackground(CARD_BG);
        fileBtnWrap.add(chooseFileBtn);
        fieldsPanel.add(fileBtnWrap);

        fieldsPanel.add(Box.createVerticalStrut(3));
        tenantSelectedReceiptLabel.setForeground(INK_MUTED);
        tenantSelectedReceiptLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tenantSelectedReceiptLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        fieldsPanel.add(tenantSelectedReceiptLabel);

        JButton submitBtn = createPrimaryButton("Submit payment");
        submitBtn.setFont(new Font("SansSerif", Font.BOLD, 15));
        submitBtn.addActionListener(e -> handleSubmitPayment());

        JPanel submitWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        submitWrap.setBackground(CARD_BG);
        submitWrap.add(submitBtn);

        card.add(title, BorderLayout.NORTH);
        card.add(fieldsPanel, BorderLayout.CENTER);
        card.add(submitWrap, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPaymentHistoryCard() {
        RoundedCardPanel card = new RoundedCardPanel(18);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel title = new JLabel("Payment history", SwingConstants.CENTER);
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));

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
            tenantInfoLabel.setText("Sign in with your unit number and password to view details.");
        } else {
            tenantActiveUnitLabel.setText("Unit " + activeTenantUnit.getUnitId());
            String tenantDisplay = activeTenantUnit.getTenantName().isEmpty()
                    ? "-" : activeTenantUnit.getTenantName();
            tenantInfoLabel.setText(
                    "Tenant: " + tenantDisplay + "  |  Monthly rent: RM "
                            + String.format("%.2f", activeTenantUnit.getMonthlyRent())
            );

            int count = activeTenantUnit.getPaymentCount();
            if (count == 0) {
                JLabel none = new JLabel("No payment records submitted yet.", SwingConstants.CENTER);
                none.setForeground(INK_MUTED);
                none.setFont(new Font("SansSerif", Font.PLAIN, 15));
                none.setAlignmentX(Component.CENTER_ALIGNMENT);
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
        RoundedCardPanel item = new RoundedCardPanel(14);
        item.setLayout(new BorderLayout(10, 4));
        item.setBorder(new EmptyBorder(12, 16, 12, 16));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(CARD_BG);

        JLabel topLine = new JLabel(
                record.getBillingMonth() + "  -  RM " + String.format("%.2f", record.getAmount())
        );
        topLine.setForeground(INK_PRIMARY);
        topLine.setFont(new Font("SansSerif", Font.BOLD, 15));

        JLabel subLine = new JLabel(
                record.hasReceiptImage() ? "Receipt attached" : "No receipt attached"
        );
        subLine.setForeground(INK_MUTED);
        subLine.setFont(new Font("SansSerif", Font.PLAIN, 13));

        left.add(topLine);
        left.add(subLine);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(CARD_BG);
        right.add(createUniformStatusBadge(record.getStatus()));

        if (record.hasReceiptImage()) {
            JButton viewBtn = createUniformRowButton(
                    "View receipt", SECONDARY_BTN_BG, SECONDARY_BTN_HOVER, INK_PRIMARY
            );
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
                "",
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
        persistDataIfAvailable();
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
     * Builds the ASK AI screen with a unit selector and bottom composer bar.
     */
    private JPanel buildAskAiScreen() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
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
        titleGroup.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("ASK AI", SwingConstants.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setForeground(INK_PRIMARY);
        title.setFont(new Font("Serif", Font.BOLD, 32));

        aiScopeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        aiScopeLabel.setForeground(INK_MUTED);
        aiScopeLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        aiScopeLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        titleGroup.add(title);
        titleGroup.add(aiScopeLabel);

        JPanel unitSelectRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        unitSelectRow.setBackground(PAGE_BG);

        JLabel selectLabel = new JLabel("Select unit:");
        selectLabel.setForeground(INK_PRIMARY);
        selectLabel.setFont(new Font("SansSerif", Font.BOLD, 15));

        aiUnitSelector.setFont(new Font("SansSerif", Font.BOLD, 15));
        aiUnitSelector.setBackground(CARD_BG);
        aiUnitSelector.setForeground(INK_PRIMARY);
        aiUnitSelector.setPreferredSize(new Dimension(180, 36));
        aiUnitSelector.addActionListener(e -> syncSelectedAiUnit());

        unitSelectRow.add(selectLabel);
        unitSelectRow.add(aiUnitSelector);

        JPanel headerStack = new JPanel();
        headerStack.setLayout(new BoxLayout(headerStack, BoxLayout.Y_AXIS));
        headerStack.setBackground(PAGE_BG);
        headerStack.add(topBar);
        headerStack.add(titleGroup);
        headerStack.add(Box.createVerticalStrut(6));
        headerStack.add(unitSelectRow);

        RoundedCardPanel outerCard = new RoundedCardPanel(22);
        outerCard.setLayout(new BorderLayout());
        outerCard.setBorder(new EmptyBorder(18, 22, 18, 22));
        outerCard.setPreferredSize(new Dimension(820, 380));
        outerCard.setMaximumSize(new Dimension(880, 430));

        RoundedFieldPanel composerBox = new RoundedFieldPanel(18);
        composerBox.setLayout(new BorderLayout(10, 0));
        composerBox.setBorder(new EmptyBorder(10, 14, 10, 12));

        aiPromptArea.setLineWrap(true);
        aiPromptArea.setWrapStyleWord(true);
        aiPromptArea.setOpaque(false);
        aiPromptArea.setBackground(FIELD_BG);
        aiPromptArea.setForeground(INK_PRIMARY);
        aiPromptArea.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JScrollPane promptScroll = new JScrollPane(aiPromptArea);
        promptScroll.setBorder(BorderFactory.createEmptyBorder());
        promptScroll.setOpaque(false);
        promptScroll.getViewport().setOpaque(false);
        promptScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        promptScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        CircleButton sendCircleBtn = new CircleButton(
                "->", PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE, 44
        );
        sendCircleBtn.setFont(new Font("SansSerif", Font.BOLD, 16));
        sendCircleBtn.addActionListener(e -> handleAskAiSubmit());

        JPanel sendBottomAlign = new JPanel(new BorderLayout());
        sendBottomAlign.setOpaque(false);
        sendBottomAlign.add(sendCircleBtn, BorderLayout.SOUTH);

        composerBox.add(promptScroll, BorderLayout.CENTER);
        composerBox.add(sendBottomAlign, BorderLayout.EAST);

        JPanel bottomComposerArea = new JPanel(new BorderLayout());
        bottomComposerArea.setBackground(CARD_BG);
        bottomComposerArea.setBorder(new EmptyBorder(12, 6, 4, 6));
        bottomComposerArea.add(composerBox, BorderLayout.CENTER);

        outerCard.add(bottomComposerArea, BorderLayout.SOUTH);

        JPanel outerWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        outerWrap.setBackground(PAGE_BG);
        outerWrap.add(outerCard);

        JPanel centerStage = new JPanel();
        centerStage.setLayout(new BoxLayout(centerStage, BoxLayout.Y_AXIS));
        centerStage.setBackground(PAGE_BG);
        centerStage.add(Box.createVerticalStrut(12));
        centerStage.add(outerWrap);
        centerStage.add(Box.createVerticalGlue());

        root.add(headerStack, BorderLayout.NORTH);
        root.add(centerStage, BorderLayout.CENTER);
        return root;
    }

    /**
     * Populates the ASK AI unit dropdown from the current plain unit array.
     */
    private void refreshAskAiUnits() {
        aiUnitSelector.removeAllItems();
        for (int i = 0; i < unitCount; i++) {
            if (units[i] != null) {
                aiUnitSelector.addItem(units[i].getUnitId());
            }
        }

        if (activeTenantUnit != null) {
            aiUnitSelector.setSelectedItem(activeTenantUnit.getUnitId());
        } else if (aiUnitSelector.getItemCount() > 0) {
            aiUnitSelector.setSelectedIndex(0);
        }
        syncSelectedAiUnit();
    }

    private void syncSelectedAiUnit() {
        Object selected = aiUnitSelector.getSelectedItem();
        if (selected != null) {
            Property chosen = findUnitById(selected.toString());
            if (chosen != null) {
                activeTenantUnit = chosen;
            }
        }
        if (activeTenantUnit != null) {
            aiScopeLabel.setText("Selected unit: Unit " + activeTenantUnit.getUnitId());
        } else {
            aiScopeLabel.setText("No unit available");
        }
    }

    /**
     * Invokes teammate's AiAssistant scoped strictly to the selected unit when available.
     */
    private void handleAskAiSubmit() {
        syncSelectedAiUnit();
        if (activeTenantUnit == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "No unit available. Add a unit first.",
                    "ASK AI",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String prompt = aiPromptArea.getText().trim();
        if (prompt.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a question for Unit " + activeTenantUnit.getUnitId() + ".",
                    "ASK AI",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        if (aiAssistantInstance != null) {
            Object reply = invokeAiAssistant(activeTenantUnit, prompt);
            if (reply != null) {
                JOptionPane.showMessageDialog(
                        this,
                        reply.toString(),
                        "ASK AI - Unit " + activeTenantUnit.getUnitId(),
                        JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }
        }

        JOptionPane.showMessageDialog(
                this,
                "AiAssistant module is not connected yet.\nSelected unit scope: Unit "
                        + activeTenantUnit.getUnitId(),
                "ASK AI",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private Object invokeAiAssistant(Property unit, String prompt) {
        String[] candidateMethods = {"ask", "answer", "respond", "chat", "query"};
        for (String name : candidateMethods) {
            for (Method m : aiAssistantInstance.getClass().getMethods()) {
                if (!m.getName().equals(name)) {
                    continue;
                }
                Class<?>[] p = m.getParameterTypes();
                try {
                    if (p.length == 2 && p[0].isAssignableFrom(Property.class) && p[1] == String.class) {
                        return m.invoke(aiAssistantInstance, unit, prompt);
                    }
                    if (p.length == 2 && p[0] == String.class && p[1] == String.class) {
                        return m.invoke(aiAssistantInstance, unit.getUnitId(), prompt);
                    }
                    if (p.length == 1 && p[0] == String.class) {
                        return m.invoke(aiAssistantInstance, prompt);
                    }
                } catch (InvocationTargetException ite) {
                    Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                    return cause.getMessage();
                } catch (Exception ignored) {
                    // Try next matching overload.
                }
            }
        }
        return null;
    }

    private JTextField createCenteredField(String initialText) {
        JTextField field = new JTextField(initialText);
        field.setHorizontalAlignment(SwingConstants.CENTER);
        field.setFont(new Font("SansSerif", Font.BOLD, 17));
        field.setForeground(INK_PRIMARY);
        field.setBackground(FIELD_BG);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return field;
    }

    private JPanel wrapInRoundedInputBox(JTextField field) {
        RoundedFieldPanel box = new RoundedFieldPanel(14);
        box.setLayout(new BorderLayout());
        box.setPreferredSize(INPUT_BOX_SIZE);
        box.setMinimumSize(INPUT_BOX_SIZE);
        box.setMaximumSize(INPUT_BOX_SIZE);
        box.add(field, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.setBackground(CARD_BG);
        wrapper.add(box);
        return wrapper;
    }

    private JLabel createCenteredFieldLabel(String text) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setForeground(INK_PRIMARY);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 15));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        return lbl;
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
        lbl.setFont(new Font("SansSerif", Font.BOLD, 15));
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private JLabel createUniformStatusBadge(String status) {
        String normalized = (status == null) ? PaymentRecord.STATUS_UNPAID : status.toUpperCase();
        RoundedBadgeLabel badge = new RoundedBadgeLabel(normalized, 16);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setFont(new Font("SansSerif", Font.BOLD, 12));
        badge.setPreferredSize(ROW_CHIP_SIZE);
        badge.setMinimumSize(ROW_CHIP_SIZE);
        badge.setMaximumSize(ROW_CHIP_SIZE);
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));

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
        return badge;
    }

    private JButton createUniformRowButton(
            String text,
            Color baseColor,
            Color hoverColor,
            Color textColor
    ) {
        RoundedButton btn = new RoundedButton(text, baseColor, hoverColor, textColor, 16);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setPreferredSize(ROW_CHIP_SIZE);
        btn.setMinimumSize(ROW_CHIP_SIZE);
        btn.setMaximumSize(ROW_CHIP_SIZE);
        btn.setBorder(new EmptyBorder(4, 10, 4, 10));
        return btn;
    }

    private JButton createPrimaryButton(String text) {
        RoundedButton btn = new RoundedButton(text, PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE, 14);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        return btn;
    }

    private JButton createSecondaryButton(String text) {
        RoundedButton btn = new RoundedButton(
                text, SECONDARY_BTN_BG, SECONDARY_BTN_HOVER, INK_PRIMARY, 14
        );
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        return btn;
    }

    /**
     * Circular action button used for the bottom-right "->" send trigger.
     */
    private static class CircleButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private boolean hovered = false;

        CircleButton(
                String text,
                Color baseColor,
                Color hoverColor,
                Color textColor,
                int diameter
        ) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;

            Dimension size = new Dimension(diameter, diameter);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);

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
            g2.setColor(hovered ? hoverColor : baseColor);
            g2.fillOval(0, 0, getWidth(), getHeight());
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /**
     * Compact rounded input box so text fields have smooth corners and clean proportions.
     */
    private static class RoundedFieldPanel extends JPanel {
        private final int arcRadius;

        RoundedFieldPanel(int arcRadius) {
            this.arcRadius = arcRadius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(FIELD_BG);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arcRadius, arcRadius);

            g2.setColor(LINE_COLOR);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, arcRadius, arcRadius);

            g2.dispose();
            super.paintComponent(g);
        }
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