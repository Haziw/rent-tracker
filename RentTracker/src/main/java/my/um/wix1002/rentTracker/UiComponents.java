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

/**
 * Custom rounded Swing widgets and shared UI styling helpers for Rent Tracker.
 */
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

    static final Dimension ROW_CHIP_SIZE = new Dimension(132, 36);
    static final Dimension INPUT_BOX_SIZE = new Dimension(270, 44);

    private UiComponents() {
    }

    static JLabel createLabel(String text, Font font, Color color, boolean centered) {
        JLabel lbl = new JLabel(text, centered ? SwingConstants.CENTER : SwingConstants.LEFT);
        lbl.setFont(font);
        lbl.setForeground(color);
        if (centered) {
            lbl.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        }
        return lbl;
    }

    static JButton createPrimaryButton(String text) {
        RoundedButton btn = new RoundedButton(text, PRIMARY_BTN_BG, PRIMARY_BTN_HOVER, Color.WHITE, 14);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        return btn;
    }

    static JButton createSecondaryButton(String text) {
        RoundedButton btn = new RoundedButton(
                text, SECONDARY_BTN_BG, SECONDARY_BTN_HOVER, INK_PRIMARY, 14
        );
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        return btn;
    }

    static JButton createRowButton(String text, Color baseColor, Color hoverColor, Color textColor) {
        RoundedButton btn = new RoundedButton(text, baseColor, hoverColor, textColor, 16);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setPreferredSize(ROW_CHIP_SIZE);
        btn.setMinimumSize(ROW_CHIP_SIZE);
        btn.setMaximumSize(ROW_CHIP_SIZE);
        btn.setBorder(new EmptyBorder(4, 10, 4, 10));
        return btn;
    }

    static JLabel createStatusBadge(String status) {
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

    static class CircleButton extends JButton {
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

    static class RoundedFieldPanel extends JPanel {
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

    static class RoundedButton extends JButton {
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

    static class RoundedBadgeLabel extends JLabel {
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

    static class RoundedCardPanel extends JPanel {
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
}