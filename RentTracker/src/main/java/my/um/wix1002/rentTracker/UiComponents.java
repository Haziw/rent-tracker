package my.um.wix1002.rentTracker;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

final class UiComponents {
    static final Color HEADER_BG = new Color(45, 83, 102);
    static final Color PAGE_BG = new Color(245, 247, 250);
    static final Color CARD_BG = Color.WHITE;
    static final Color FIELD_BG = new Color(248, 250, 252);
    static final Color INK_PRIMARY = new Color(35, 61, 80);
    static final Color INK_MUTED = new Color(92, 110, 128);
    static final Color LINE_COLOR = new Color(214, 224, 230);

    static final Color PRIMARY_BTN_BG = new Color(45, 83, 102);
    static final Color PRIMARY_BTN_HOVER = new Color(33, 67, 85);
    static final Color SECONDARY_BTN_BG = new Color(235, 242, 245);
    static final Color SECONDARY_BTN_HOVER = new Color(220, 231, 236);
    static final Color DANGER_BG = new Color(251, 231, 228);
    static final Color DANGER_HOVER = new Color(255, 218, 213);
    static final Color DANGER_FG = new Color(164, 63, 62);

    static final Color ALERT_BG = new Color(255, 247, 230);
    static final Color ALERT_LINE = new Color(240, 214, 160);
    static final Color ALERT_CHIP_BG = new Color(255, 232, 186);
    static final Color ALERT_FG = new Color(144, 97, 21);
    static final Color OK_BG = new Color(236, 247, 241);
    static final Color OK_LINE = new Color(188, 224, 203);
    static final Color OK_FG = new Color(23, 105, 68);
    static final Color WAIT_BG = new Color(234, 243, 249);
    static final Color WAIT_LINE = new Color(190, 212, 226);
    static final Color WAIT_CHIP_BG = new Color(212, 230, 241);
    static final Color WAIT_FG = new Color(33, 67, 85);

    static final Dimension ROW_CHIP_SIZE = new Dimension(132, 36);
    static final Dimension INPUT_BOX_SIZE = new Dimension(270, 44);
    private static final int CIRCLE_SIZE = 44;

    private UiComponents() {
    }

    static Font sans(int style, int size) {
        return new Font("SansSerif", style, size);
    }

    static Font serif(int size) {
        return new Font("Serif", Font.BOLD, size);
    }

    static void fixSize(JComponent component, Dimension size) {
        component.setPreferredSize(size);
        component.setMinimumSize(size);
        component.setMaximumSize(size);
    }

    static JLabel createLabel(String text, Font font, Color color, boolean centered) {
        JLabel label = new JLabel(text, centered ? SwingConstants.CENTER : SwingConstants.LEFT);
        label.setFont(font);
        label.setForeground(color);
        if (centered) {
            label.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        }
        return label;
    }

    static JButton createPrimaryButton(String text) {
        RoundedButton button = new RoundedButton(text, PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE, 14);
        button.setFont(sans(Font.BOLD, 14));
        button.setBorder(new EmptyBorder(10, 18, 10, 18));
        return button;
    }

    static JButton createSecondaryButton(String text) {
        RoundedButton button = new RoundedButton(text, SECONDARY_BTN_BG, SECONDARY_BTN_HOVER, INK_PRIMARY, 14);
        button.setFont(sans(Font.BOLD, 14));
        button.setBorder(new EmptyBorder(9, 16, 9, 16));
        return button;
    }

    static JButton createRowButton(String text, Color baseColor, Color hoverColor, Color textColor) {
        RoundedButton button = new RoundedButton(text, baseColor, hoverColor, textColor, 16);
        button.setFont(sans(Font.BOLD, 12));
        button.setBorder(new EmptyBorder(4, 10, 4, 10));
        fixSize(button, ROW_CHIP_SIZE);
        return button;
    }

    static JButton createCircleButton(String text) {
        RoundedButton button = new RoundedButton(text, PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE, CIRCLE_SIZE);
        button.setFont(sans(Font.BOLD, 16));
        fixSize(button, new Dimension(CIRCLE_SIZE, CIRCLE_SIZE));
        return button;
    }

    static JLabel createStatusBadge(String status) {
        String normalized = status == null ? PaymentRecord.STATUS_UNPAID : status.toUpperCase();
        JLabel badge;
        if (PaymentRecord.STATUS_VERIFIED.equals(normalized)) {
            badge = createChip(normalized, new Color(223, 242, 232), OK_FG, 16);
        } else if (PaymentRecord.STATUS_PENDING.equals(normalized)) {
            badge = createChip(normalized, new Color(255, 240, 207), ALERT_FG, 16);
        } else {
            badge = createChip(normalized, DANGER_BG, DANGER_FG, 16);
        }
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        fixSize(badge, ROW_CHIP_SIZE);
        return badge;
    }

    static JLabel createChip(String text, Color background, Color foreground, int arc) {
        RoundedBadgeLabel chip = new RoundedBadgeLabel(text, arc);
        chip.setHorizontalAlignment(SwingConstants.CENTER);
        chip.setFont(sans(Font.BOLD, 12));
        chip.setBorder(new EmptyBorder(4, 12, 4, 12));
        chip.setBackground(background);
        chip.setForeground(foreground);
        return chip;
    }

    static JPanel createTintedCard(Color fill, Color line, int arc) {
        return new RoundedPanel(fill, line, arc);
    }

    static JPanel createCard(int arc) {
        return new RoundedPanel(CARD_BG, LINE_COLOR, arc);
    }

    static JPanel createFieldBox(int arc) {
        return new RoundedPanel(FIELD_BG, LINE_COLOR, arc);
    }

    private static void enableAntialiasing(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private static class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color line;
        private final int arc;

        RoundedPanel(Color fill, Color line, int arc) {
            this.fill = fill;
            this.line = line;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAntialiasing(g2);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(line);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private final int arc;
        private boolean hovered = false;

        RoundedButton(String text, Color baseColor, Color hoverColor, Color textColor, int arc) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.arc = arc;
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
            enableAntialiasing(g2);
            g2.setColor(!isEnabled() ? baseColor.darker() : (hovered ? hoverColor : baseColor));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedBadgeLabel extends JLabel {
        private final int arc;

        RoundedBadgeLabel(String text, int arc) {
            super(text);
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAntialiasing(g2);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}