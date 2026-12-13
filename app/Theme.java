import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;

final class Theme {

    private Theme() { }

    static final Color MAROON_DARK = new Color(0x4A0F1C);
    static final Color MAROON = new Color(0x7B1E2E);
    static final Color MAROON_LIGHT = new Color(0x9C2F41);
    static final Color MAROON_TINT = new Color(0xF5E6E9);
    static final Color GOLD = new Color(0xC9A24B);
    static final Color BG = new Color(0xF7F4F3);
    static final Color CARD = Color.WHITE;
    static final Color BORDER = new Color(0xE4D8DA);
    static final Color TEXT = new Color(0x2B2124);
    static final Color MUTED = new Color(0x7D6E72);
    static final Color ROW_ALT = new Color(0xFBF8F8);

    static final String UI_FAMILY = pickFamily("Segoe UI", "Inter", "Helvetica Neue", "Roboto", "SansSerif");
    static final String MONO_FAMILY = pickFamily("Consolas", "Menlo", "DejaVu Sans Mono", "Monospaced");

    static Font ui(int style, int size) {
        return new Font(UI_FAMILY, style, size);
    }

    static Font mono(int style, int size) {
        return new Font(MONO_FAMILY, style, size);
    }

    private static final Font LEXEND_DECA_BOLD = loadBundled("LexendDeca-Bold.ttf");
    private static final Font ROBOTO_MONO_SEMIBOLD = loadBundled("RobotoMono-SemiBold.ttf");
    private static final Font ATKINSON_REGULAR = loadBundled("AtkinsonHyperlegible-Regular.ttf");
    private static final Font ATKINSON_BOLD = loadBundled("AtkinsonHyperlegible-Bold.ttf");
    private static final Font CANTARELL_REGULAR = loadBundled("Cantarell-Regular.ttf");

    static Font title(int size) {
        return sized(LEXEND_DECA_BOLD, Font.BOLD, size);
    }

    static Font action(int size) {
        return sized(ROBOTO_MONO_SEMIBOLD, Font.BOLD, size);
    }

    static Font schedule(boolean bold, int size) {
        return bold ? sized(ATKINSON_BOLD, Font.BOLD, size) : sized(ATKINSON_REGULAR, Font.PLAIN, size);
    }

    static Font reading(int size) {
        return sized(CANTARELL_REGULAR, Font.PLAIN, size);
    }

    private static Font sized(Font bundled, int fallbackStyle, int size) {
        return bundled != null ? bundled.deriveFont((float) size) : ui(fallbackStyle, size);
    }

    private static Font loadBundled(String fileName) {
        try (InputStream in = Theme.class.getResourceAsStream("/fonts/" + fileName)) {
            if (in != null) {
                return register(Font.createFont(Font.TRUETYPE_FONT, in));
            }
        } catch (Exception ignored) {
        }
        java.util.List<File> bases = new java.util.ArrayList<File>();
        bases.add(new File(System.getProperty("user.dir", ".")));
        try {
            File here = new File(Theme.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            bases.add(here.isDirectory() ? here : here.getParentFile());
        } catch (Exception ignored) {
        }
        String[] folders = {"fonts", "src/fonts", "../fonts", "../src/fonts"};
        for (File base : bases) {
            for (String folder : folders) {
                File f = new File(new File(base, folder), fileName);
                if (f.isFile()) {
                    try {
                        return register(Font.createFont(Font.TRUETYPE_FONT, f));
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        System.err.println("SmartClass: font file not found: " + fileName + " (using the default font)");
        return null;
    }

    private static Font register(Font f) {
        GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
        return f;
    }

    private static String pickFamily(String... names) {
        Set<String> installed = new HashSet<String>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : names) {
            if (installed.contains(n)) {
                return n;
            }
        }
        return names[names.length - 1];
    }

    static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", ui(Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", ui(Font.BOLD, 13));
        UIManager.put("Panel.background", CARD);
        UIManager.put("Button.font", ui(Font.BOLD, 13));
        UIManager.put("ToolTip.font", ui(Font.PLAIN, 12));
        UIManager.put("Label.font", ui(Font.PLAIN, 13));
    }

    static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ui(Font.BOLD, 15));
        l.setForeground(MAROON);
        return l;
    }

    static JLabel caption(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ui(Font.PLAIN, 12));
        l.setForeground(MUTED);
        return l;
    }

    static class Card extends JPanel {
        private final Color fill;
        private final int arc;

        Card(LayoutManager layout, int padding) {
            this(layout, CARD, 16, padding);
        }

        Card(LayoutManager layout, Color fill, int arc, int padding) {
            super(layout);
            this.fill = fill;
            this.arc = arc;
            setOpaque(false);
            setBorder(new EmptyBorder(padding, padding, padding, padding));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    enum ButtonStyle { PRIMARY, SECONDARY }

    static JButton button(String text, ButtonStyle style) {
        return new RoundButton(text, style);
    }

    static void setStyle(JButton b, ButtonStyle style) {
        if (b instanceof RoundButton) {
            ((RoundButton) b).style = style;
            b.repaint();
        }
    }

    private static final class RoundButton extends JButton {
        private ButtonStyle style;
        private boolean hover = false;

        RoundButton(String text, ButtonStyle style) {
            super(text);
            this.style = style;
            setFont(ui(Font.BOLD, 13));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 18, 8, 18));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), arc = 12;

            Color fill, textColor, outline = null;
            if (!isEnabled()) {
                fill = style == ButtonStyle.PRIMARY ? new Color(0xC9B5BA) : new Color(0xF3EEEF);
                textColor = style == ButtonStyle.PRIMARY ? Color.WHITE : new Color(0xB5A5A9);
            } else if (style == ButtonStyle.PRIMARY) {
                fill = getModel().isPressed() ? MAROON_DARK : (hover ? MAROON_LIGHT : MAROON);
                textColor = Color.WHITE;
            } else {
                fill = getModel().isPressed() ? new Color(0xEBD3D8) : (hover ? MAROON_TINT : CARD);
                textColor = MAROON;
                outline = MAROON;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            if (outline != null) {
                g2.setColor(outline);
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
            if (isFocusOwner() && isEnabled()) {
                g2.setColor(GOLD);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(2, 2, w - 5, h - 5, arc - 3, arc - 3);
            }
            g2.setFont(getFont());
            g2.setColor(textColor);
            FontMetrics fm = g2.getFontMetrics();
            int x = (w - fm.stringWidth(getText())) / 2;
            int y = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), x, y);
            g2.dispose();
        }
    }

    static JTextArea outputArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(reading(14));
        area.setTabSize(6);
        area.setForeground(TEXT);
        area.setBackground(CARD);
        area.setMargin(new java.awt.Insets(8, 10, 8, 10));
        return area;
    }

    static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(new LineBorder(BORDER, 1));
        sp.getViewport().setBackground(CARD);
        styleScrollBar(sp.getVerticalScrollBar());
        styleScrollBar(sp.getHorizontalScrollBar());
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private static void styleScrollBar(JScrollBar bar) {
        bar.setUI(new SlimScrollBarUI());
        bar.setPreferredSize(bar.getOrientation() == JScrollBar.VERTICAL
                ? new Dimension(12, 0) : new Dimension(0, 12));
        bar.setBackground(CARD);
    }

    private static final class SlimScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(0xD3BFC4);
            trackColor = CARD;
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging || isThumbRollover() ? MAROON_LIGHT : thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
    }

    static JSplitPane split(int orientation, Component first, Component second, double weight) {
        JSplitPane sp = new JSplitPane(orientation, first, second);
        sp.setUI(new BasicSplitPaneUI() {
            @Override public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    @Override public void paint(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(BG);
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        g2.setColor(new Color(0xCDB6BB));
                        boolean horizontalBar = getWidth() > getHeight();
                        int cx = getWidth() / 2, cy = getHeight() / 2;
                        for (int i = -1; i <= 1; i++) {
                            int x = horizontalBar ? cx + i * 8 : cx;
                            int y = horizontalBar ? cy : cy + i * 8;
                            g2.fillOval(x - 2, y - 2, 4, 4);
                        }
                        g2.dispose();
                    }
                };
            }
        });
        sp.setBorder(null);
        sp.setDividerSize(14);
        sp.setResizeWeight(weight);
        sp.setContinuousLayout(true);
        sp.setBackground(BG);
        return sp;
    }

    static void styleTable(JTable table) {
        table.setFont(schedule(false, 14));
        table.setForeground(TEXT);
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xF0E6E8));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(MAROON_TINT);
        table.setSelectionForeground(MAROON_DARK);
        table.setFillsViewportHeight(true);
        table.setBackground(CARD);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, false, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setFont(schedule(col < 2, 14));
                if (selected) {
                    setBackground(MAROON_TINT);
                    setForeground(MAROON_DARK);
                } else {
                    setBackground(row % 2 == 0 ? CARD : ROW_ALT);
                    setForeground(TEXT);
                }
                return this;
            }
        });

        JTextField editorField = new JTextField();
        editorField.setFont(schedule(false, 14));
        editorField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(MAROON, 2), new EmptyBorder(0, 8, 0, 8)));
        editorField.setSelectionColor(MAROON_TINT);
        editorField.setSelectedTextColor(MAROON_DARK);
        table.setDefaultEditor(Object.class, new DefaultCellEditor(editorField));

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 34));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, false, false, row, col);
                setBackground(MAROON);
                setForeground(Color.WHITE);
                setFont(Theme.action(13));
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(LEFT);
                return this;
            }
        });
    }
    static void installDayPicker(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellEditor(new DayPickerEditor());
    }

    private static final String[] FULL_DAYS =
            {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

    private static final class DayToggle extends JToggleButton {
        private boolean hover = false;

        DayToggle(String text) {
            super(text);
            setFont(schedule(false, 14));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setHorizontalAlignment(LEFT);
            setFocusable(false);
            setBorder(new EmptyBorder(6, 14, 6, 14));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override public Dimension getPreferredSize() { return new Dimension(170, 32); }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), arc = 10;
            boolean on = isSelected();
            g2.setColor(on ? (hover ? MAROON_LIGHT : MAROON) : (hover ? MAROON_TINT : CARD));
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setColor(on ? MAROON : BORDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            if (isFocusOwner()) {
                g2.setColor(GOLD);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(2, 2, w - 5, h - 5, arc - 3, arc - 3);
            }
            g2.setFont(on ? schedule(true, 14) : schedule(false, 14));
            g2.setColor(on ? Color.WHITE : TEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), 14, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private static final class DayPickerEditor extends AbstractCellEditor implements TableCellEditor {
        private final JLabel shown = new JLabel();
        private final DayToggle[] toggles = new DayToggle[FULL_DAYS.length];
        private final JPopupMenu popup = new JPopupMenu();
        private boolean finished = true;

        DayPickerEditor() {
            shown.setOpaque(true);
            shown.setBackground(CARD);
            shown.setForeground(TEXT);
            shown.setFont(schedule(false, 14));
            shown.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(MAROON, 2), new EmptyBorder(0, 8, 0, 8)));

            JPanel list = new JPanel();
            list.setOpaque(false);
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            for (int i = 0; i < toggles.length; i++) {
                toggles[i] = new DayToggle(FULL_DAYS[i]);
                toggles[i].addActionListener(e -> shown.setText(currentText()));
                list.add(toggles[i]);
                list.add(javax.swing.Box.createVerticalStrut(4));
            }
            JButton done = button("Done", ButtonStyle.PRIMARY);
            done.setFont(action(13));
            done.setFocusable(false);
            done.addActionListener(e -> popup.setVisible(false));
            done.setAlignmentX(Component.LEFT_ALIGNMENT);
            list.add(javax.swing.Box.createVerticalStrut(4));
            list.add(done);
            for (DayToggle t : toggles) {
                t.setAlignmentX(Component.LEFT_ALIGNMENT);
            }

            popup.setBorder(new LineBorder(BORDER, 1));
            popup.setBackground(CARD);
            JPanel box = new JPanel(new java.awt.BorderLayout());
            box.setBackground(CARD);
            box.setBorder(new EmptyBorder(10, 10, 10, 10));
            box.add(list, java.awt.BorderLayout.CENTER);
            popup.add(box);
            popup.addPopupMenuListener(new PopupMenuListener() {
                @Override public void popupMenuWillBecomeVisible(PopupMenuEvent e) { }
                @Override public void popupMenuCanceled(PopupMenuEvent e) { }
                @Override public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                    commit();
                }
            });
        }

        private void commit() {
            if (!finished) {
                finished = true;
                fireEditingStopped();
            }
        }

        private String currentText() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < toggles.length; i++) {
                if (toggles[i].isSelected()) {
                    sb.append(sb.length() == 0 ? "" : ",").append(ClassSection.DAY_NAMES[i]);
                }
            }
            return sb.toString();
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean selected,
                                                     final int row, final int col) {
            for (DayToggle t : toggles) {
                t.setSelected(false);
            }
            if (value != null) {
                for (String token : value.toString().trim().split("[,;/\\s]+")) {
                    int idx = token.isEmpty() ? -1 : ClassSection.dayIndex(token);
                    if (idx >= 0) {
                        toggles[idx].setSelected(true);
                    }
                }
            }
            shown.setText(currentText());
            finished = false;
            final JTable t = table;
            javax.swing.SwingUtilities.invokeLater(() -> {
                if (!finished && t.isEditing() && t.getEditingRow() == row && t.getEditingColumn() == col) {
                    Rectangle r = t.getCellRect(row, col, true);
                    popup.show(t, r.x, r.y + r.height);
                }
            });
            return shown;
        }

        @Override
        public Object getCellEditorValue() {
            return currentText();
        }

        @Override
        public boolean stopCellEditing() {
            if (popup.isVisible()) {
                popup.setVisible(false);
            } else {
                commit();
            }
            return true;
        }

        @Override
        public void cancelCellEditing() {
            finished = true;
            if (popup.isVisible()) {
                popup.setVisible(false);
            }
            super.cancelCellEditing();
        }
    }
}
