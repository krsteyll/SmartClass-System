import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;

class TimetablePanel extends JPanel implements Scrollable {

    private static final Color[] PALETTE = {
            new Color(0x8B2635), new Color(0xB7791F), new Color(0x2C7A7B), new Color(0x4A5A78),
            new Color(0x7B3F75), new Color(0x5F7A2E), new Color(0xC05621), new Color(0x2B6CB0)
    };

    private List<ClassSection> schedule = Collections.emptyList();
    private String message = "Press Execute to generate schedules.";
    private final Map<String, Color> subjectColors = new HashMap<String, Color>();

    private static final int MIN_HOUR_HEIGHT = 52;
    private static final int GRID_TOP = 30, GRID_BOTTOM = 6;

    TimetablePanel() {
        setBackground(Theme.CARD);
        setMinimumSize(new Dimension(300, 120));
    }

    private int[] hourRange() {
        int minStart = Integer.MAX_VALUE, maxEnd = 0;
        for (ClassSection s : schedule) {
            for (ClassSection.Meeting m : s.getMeetings()) {
                minStart = Math.min(minStart, m.getStart());
                maxEnd = Math.max(maxEnd, m.getEnd());
            }
        }
        int firstHour = minStart / 60;
        int lastHour = (maxEnd + 59) / 60;
        if (lastHour - firstHour < 6) {
            lastHour = Math.min(24, firstHour + 6);
            firstHour = Math.max(0, lastHour - 6);
        }
        return new int[]{firstHour, lastHour};
    }

    @Override
    public Dimension getPreferredSize() {
        if (schedule.isEmpty()) {
            return new Dimension(300, 100);
        }
        int[] r = hourRange();
        return new Dimension(560, GRID_TOP + GRID_BOTTOM + (r[1] - r[0]) * MIN_HOUR_HEIGHT);
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 24; }
    @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return 120; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
    }

    void showSchedule(List<ClassSection> sections) {
        schedule = new ArrayList<ClassSection>(sections);
        subjectColors.clear();
        for (ClassSection s : schedule) {
            if (!subjectColors.containsKey(s.getSubject())) {
                subjectColors.put(s.getSubject(), PALETTE[subjectColors.size() % PALETTE.length]);
            }
        }
        revalidate();
        repaint();
    }

    void showMessage(String text) {
        schedule = Collections.emptyList();
        message = text;
        subjectColors.clear();
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (schedule.isEmpty()) {
            paintMessage(g2);
            g2.dispose();
            return;
        }

        boolean[] used = new boolean[ClassSection.DAY_NAMES.length];
        int minStart = Integer.MAX_VALUE, maxEnd = 0;
        for (ClassSection s : schedule) {
            for (ClassSection.Meeting m : s.getMeetings()) {
                for (String d : m.getDays()) {
                    used[ClassSection.dayIndex(d)] = true;
                }
                minStart = Math.min(minStart, m.getStart());
                maxEnd = Math.max(maxEnd, m.getEnd());
            }
        }
        List<Integer> shownDays = new ArrayList<Integer>();
        for (int i = 0; i < used.length; i++) {
            if (i < 5 || used[i]) {
                shownDays.add(i);
            }
        }
        int[] range = hourRange();
        int firstHour = range[0];
        int lastHour = range[1];

        int w = getWidth(), h = getHeight();
        int left = 62, top = 30, right = 6, bottom = 6;
        double colW = (w - left - right) / (double) shownDays.size();
        double hourH = (h - top - bottom) / (double) (lastHour - firstHour);

        g2.setColor(Theme.MAROON);
        g2.fillRect(left, 0, w - left - right, top);
        g2.setFont(Theme.ui(Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Color.WHITE);
        for (int c = 0; c < shownDays.size(); c++) {
            String day = ClassSection.DAY_NAMES[shownDays.get(c)];
            int x = (int) (left + c * colW + (colW - fm.stringWidth(day)) / 2);
            g2.drawString(day, x, (top - fm.getHeight()) / 2 + fm.getAscent());
        }

        g2.setFont(Theme.ui(Font.PLAIN, 11));
        fm = g2.getFontMetrics();
        for (int i = 0; i <= lastHour - firstHour; i++) {
            int y = (int) Math.round(top + i * hourH);
            g2.setColor(new Color(0xEFE5E7));
            g2.drawLine(left, y, w - right, y);
            g2.setColor(Theme.MUTED);
            String label = hourLabel(firstHour + i);
            int ly = y + fm.getAscent() / 2 - 1;
            g2.drawString(label, left - 8 - fm.stringWidth(label), ly);
        }
        g2.setColor(new Color(0xEFE5E7));
        for (int c = 0; c <= shownDays.size(); c++) {
            int x = (int) Math.round(left + c * colW);
            g2.drawLine(x, top, x, h - bottom);
        }

        for (ClassSection s : schedule) {
            for (ClassSection.Meeting m : s.getMeetings()) {
                for (int c = 0; c < shownDays.size(); c++) {
                    if (!m.getDays().contains(ClassSection.DAY_NAMES[shownDays.get(c)])) {
                        continue;
                    }
                    double x = left + c * colW + 3;
                    double y = top + (m.getStart() - firstHour * 60) * hourH / 60.0 + 1;
                    double bw = colW - 6;
                    double bh = (m.getEnd() - m.getStart()) * hourH / 60.0 - 2;
                    paintBlock(g2, s, m, x, y, bw, bh);
                }
            }
        }
        g2.dispose();
    }

    private void paintBlock(Graphics2D g2, ClassSection s, ClassSection.Meeting m, double x, double y, double bw, double bh) {
        Shape block = new RoundRectangle2D.Double(x, y, bw, bh, 10, 10);
        Color base = subjectColors.get(s.getSubject());
        g2.setColor(base);
        g2.fill(block);
        g2.setColor(base.darker());
        g2.draw(block);

        Shape oldClip = g2.getClip();
        g2.clip(block);
        g2.setColor(Color.WHITE);

        Font f1 = Theme.ui(Font.BOLD, 12), f2 = Theme.ui(Font.PLAIN, 11), f3 = Theme.ui(Font.PLAIN, 10);
        int h1 = g2.getFontMetrics(f1).getHeight(), h2 = g2.getFontMetrics(f2).getHeight();
        int h3 = g2.getFontMetrics(f3).getHeight();
        String section = "Section " + s.getName();
        String time = compactTime(m);

        String[] lines;
        Font[] fonts;
        if (bh >= 4 + h1 + h2 + h3) {
            lines = new String[]{s.getSubject(), section, time};
            fonts = new Font[]{f1, f2, f3};
        } else if (bh >= 4 + h1 + h3) {
            lines = new String[]{s.getSubject(), section + "  " + time};
            fonts = new Font[]{f1, f3};
        } else {
            lines = new String[]{s.getSubject() + " " + s.getName() + " " + time.replace(" - ", "-")};
            fonts = new Font[]{f3};
        }
        int tx = (int) x + 8;
        int ty = (int) y + 3;
        for (int i = 0; i < lines.length; i++) {
            g2.setFont(fonts[i]);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(lines[i], tx, ty + fm.getAscent());
            ty += fm.getHeight();
        }
        g2.setClip(oldClip);
    }

    private void paintMessage(Graphics2D g2) {
        g2.setFont(Theme.ui(Font.PLAIN, 14));
        g2.setColor(Theme.MUTED);
        FontMetrics fm = g2.getFontMetrics();
        String[] lines = message.split("\n");
        int total = lines.length * fm.getHeight();
        int y = (getHeight() - total) / 2 + fm.getAscent();
        for (String line : lines) {
            g2.drawString(line, (getWidth() - fm.stringWidth(line)) / 2, y);
            y += fm.getHeight();
        }
    }

    private static String compactTime(ClassSection.Meeting m) {
        String a = ClassSection.formatMinutes(m.getStart());
        String b = ClassSection.formatMinutes(m.getEnd());
        if (a.endsWith(b.substring(b.length() - 2))) {
            return a.substring(0, a.length() - 3) + " - " + b;
        }
        return a + " - " + b;
    }

    private static String hourLabel(int hour24) {
        int h12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
        return h12 + (hour24 % 24 < 12 ? " AM" : " PM");
    }
}
