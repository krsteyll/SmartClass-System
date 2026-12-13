import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class SmartClassGUI {

    private static final String[] COLUMNS = {"Subject", "Section", "Days", "Start", "End"};
    private static final int COL_SUBJECT = 0, COL_SECTION = 1, COL_DAYS = 2, COL_START = 3, COL_END = 4;

    private final SolverEngine engine;

    private JPanel root;
    private JSplitPane mainSplit;
    private JPanel leftSide, summaryBox, explanationBox, detailHolder;
    private JButton selToggle, expToggle;
    private boolean selOn = false, expOn = true;
    private DefaultTableModel tableModel;
    private JTable table;
    private JButton executeButton;
    private JLabel totalValue, validValue, statusValue;
    private JLabel counterLabel;
    private JButton prevButton, nextButton;
    private TimetablePanel timetable;
    private JTextArea summaryArea, explanationArea;

    private SolveResult result;
    private int index;

    public SmartClassGUI(SolverEngine engine) {
        this.engine = engine;
    }

    JPanel buildContent() {
        root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(Theme.BG);
        body.setBorder(new EmptyBorder(16, 20, 18, 20));

        JPanel inputCard = buildInputCard();
        JPanel resultsCard = buildResultsCard();
        inputCard.setMinimumSize(new Dimension(0, 120));
        resultsCard.setMinimumSize(new Dimension(0, 120));
        mainSplit = Theme.split(JSplitPane.VERTICAL_SPLIT, inputCard, resultsCard, 0.4);
        body.add(mainSplit, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        resetResults();
        return root;
    }

    void centerDivider() {
        mainSplit.setDividerLocation(0.44);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, Theme.MAROON_DARK, getWidth(), 0, Theme.MAROON));
                g2.fillRect(0, 0, getWidth(), getHeight() - 3);
                g2.setColor(Theme.GOLD);
                g2.fillRect(0, getHeight() - 3, getWidth(), 3);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(16, 24, 19, 24));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("SmartClass");
        title.setFont(Theme.title(26));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("A Class Schedule and Conflict Detection System");
        subtitle.setFont(Theme.ui(Font.PLAIN, 14));
        subtitle.setForeground(new Color(0xF0D9DE));
        titles.add(title);
        titles.add(Box.createVerticalStrut(2));
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JLabel tag = new JLabel("Discrete Structures 2  |  Group 9");
        tag.setFont(Theme.ui(Font.PLAIN, 12));
        tag.setForeground(new Color(0xE3C58A));
        tag.setVerticalAlignment(SwingConstants.TOP);
        header.add(tag, BorderLayout.EAST);
        return header;
    }

    private JPanel buildInputCard() {
        JPanel card = new Theme.Card(new BorderLayout(0, 10), 14);

        JTextArea problem = new JTextArea(
                "Choosing one section per subject by hand is slow because some sections overlap. "
              + "Enter your sections, then press Execute: SmartClass counts the combinations "
              + "(Fundamental Counting Principle) and uses recursion with backtracking to list "
              + "only the schedules with no overlapping classes.");
        problem.setEditable(false);
        problem.setFocusable(false);
        problem.setLineWrap(true);
        problem.setWrapStyleWord(true);
        problem.setOpaque(false);
        problem.setFont(Theme.ui(Font.PLAIN, 12));
        problem.setForeground(Theme.TEXT);
        problem.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        JPanel problemBox = new JPanel(new BorderLayout(0, 4));
        problemBox.setOpaque(false);
        problemBox.add(Theme.heading("Problem"), BorderLayout.NORTH);
        problemBox.add(problem, BorderLayout.CENTER);
        card.add(problemBox, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(COLUMNS, 0);
        table = new JTable(tableModel);
        Theme.styleTable(table);
        Theme.installDayPicker(table, 2);
        javax.swing.JScrollPane tableScroll = Theme.scroll(table);
        tableScroll.setPreferredSize(new Dimension(400, 220));
        tableScroll.setMinimumSize(new Dimension(300, 150));
        card.add(tableScroll, BorderLayout.CENTER);

        JButton addButton = Theme.button("Add Row", Theme.ButtonStyle.SECONDARY);
        addButton.setFont(Theme.action(13));
        addButton.addActionListener(e -> onAddRow());
        JButton deleteButton = Theme.button("Delete Row", Theme.ButtonStyle.SECONDARY);
        deleteButton.setFont(Theme.action(13));
        deleteButton.addActionListener(e -> onDeleteRow());
        JButton deleteAllButton = Theme.button("Delete All", Theme.ButtonStyle.SECONDARY);
        deleteAllButton.setFont(Theme.action(13));
        deleteAllButton.addActionListener(e -> onDeleteAll());
        JButton sampleButton = Theme.button("Load Sample", Theme.ButtonStyle.SECONDARY);
        sampleButton.setFont(Theme.action(13));
        sampleButton.addActionListener(e -> onLoadSample());

        executeButton = Theme.button("Execute", Theme.ButtonStyle.PRIMARY);
        executeButton.setFont(Theme.action(15));
        executeButton.setPreferredSize(new Dimension(140, 40));
        executeButton.addActionListener(e -> onExecute());

        JPanel left = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(addButton);
        left.add(deleteButton);
        left.add(deleteAllButton);
        left.add(sampleButton);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(executeButton, BorderLayout.EAST);
        card.add(bar, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildResultsCard() {
        JPanel card = new Theme.Card(new BorderLayout(0, 12), 14);
        selToggle = Theme.button("Selected schedule", Theme.ButtonStyle.SECONDARY);
        selToggle.setToolTipText("Show or hide the selected schedule as text");
        selToggle.addActionListener(e -> {
            selOn = !selOn;
            Theme.setStyle(selToggle, selOn ? Theme.ButtonStyle.PRIMARY : Theme.ButtonStyle.SECONDARY);
            updateDetails();
        });
        expToggle = Theme.button("Explanation", Theme.ButtonStyle.SECONDARY);
        expToggle.setToolTipText("Show or hide the step-by-step explanation");
        Theme.setStyle(expToggle, expOn ? Theme.ButtonStyle.PRIMARY : Theme.ButtonStyle.SECONDARY);
        expToggle.addActionListener(e -> {
            expOn = !expOn;
            Theme.setStyle(expToggle, expOn ? Theme.ButtonStyle.PRIMARY : Theme.ButtonStyle.SECONDARY);
            updateDetails();
        });
        JPanel toggles = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        toggles.setOpaque(false);
        toggles.add(selToggle);
        toggles.add(expToggle);
        JPanel headingRow = new JPanel(new BorderLayout());
        headingRow.setOpaque(false);
        headingRow.add(Theme.heading("Results"), BorderLayout.WEST);
        headingRow.add(toggles, BorderLayout.EAST);
        card.add(headingRow, BorderLayout.NORTH);

        totalValue = new JLabel("-");
        validValue = new JLabel("-");
        statusValue = new JLabel("-");
        JPanel tiles = new JPanel(new GridLayout(1, 3, 10, 0));
        tiles.setOpaque(false);
        tiles.add(tile("TOTAL COMBINATIONS (T)", totalValue));
        tiles.add(tile("VALID SCHEDULES", validValue));
        tiles.add(tile("STATUS", statusValue));

        prevButton = Theme.button("Previous", Theme.ButtonStyle.SECONDARY);
        prevButton.addActionListener(e -> showSchedule(index - 1));
        nextButton = Theme.button("Next", Theme.ButtonStyle.SECONDARY);
        nextButton.addActionListener(e -> showSchedule(index + 1));
        counterLabel = new JLabel("", SwingConstants.CENTER);
        counterLabel.setFont(Theme.ui(Font.BOLD, 14));
        counterLabel.setForeground(Theme.MAROON);

        JPanel nav = new JPanel(new BorderLayout(10, 0));
        nav.setOpaque(false);
        nav.add(prevButton, BorderLayout.WEST);
        nav.add(counterLabel, BorderLayout.CENTER);
        nav.add(nextButton, BorderLayout.EAST);

        timetable = new TimetablePanel();
        JPanel timetableBox = new JPanel(new BorderLayout());
        timetableBox.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        javax.swing.JScrollPane timetableScroll = Theme.scroll(timetable);
        timetableScroll.setBorder(null);
        timetableScroll.setHorizontalScrollBarPolicy(javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        timetableScroll.getVerticalScrollBar().setUnitIncrement(24);
        timetableBox.add(timetableScroll, BorderLayout.CENTER);

        leftSide = new JPanel(new BorderLayout(0, 8));
        leftSide.setOpaque(false);
        leftSide.add(nav, BorderLayout.NORTH);
        leftSide.add(timetableBox, BorderLayout.CENTER);

        summaryArea = Theme.outputArea();
        explanationArea = Theme.outputArea();
        explanationArea.setFont(Theme.mono(Font.PLAIN, 13));
        summaryBox = titled("Selected schedule", Theme.scroll(summaryArea));
        explanationBox = titled("Explanation (step by step)", Theme.scroll(explanationArea));

        detailHolder = new JPanel(new BorderLayout());
        detailHolder.setOpaque(false);

        JPanel middle = new JPanel(new BorderLayout(0, 12));
        middle.setOpaque(false);
        middle.add(tiles, BorderLayout.NORTH);
        middle.add(detailHolder, BorderLayout.CENTER);
        updateDetails();
        card.add(middle, BorderLayout.CENTER);
        return card;
    }

    private void updateDetails() {
        detailHolder.removeAll();
        Component details = null;
        final JSplitPane stacked;
        if (selOn && expOn) {
            stacked = Theme.split(JSplitPane.VERTICAL_SPLIT, summaryBox, explanationBox, 0.4);
            stacked.setDividerSize(10);
            details = stacked;
        } else {
            stacked = null;
            details = selOn ? summaryBox : expOn ? explanationBox : null;
        }
        if (details == null) {
            detailHolder.add(leftSide, BorderLayout.CENTER);
        } else {
            final JSplitPane side = Theme.split(JSplitPane.HORIZONTAL_SPLIT, leftSide, details, 0.62);
            side.setDividerSize(10);
            detailHolder.add(side, BorderLayout.CENTER);
            SwingUtilities.invokeLater(() -> {
                side.setDividerLocation(0.62);
                if (stacked != null) {
                    stacked.setDividerLocation(0.4);
                }
            });
        }
        detailHolder.revalidate();
        detailHolder.repaint();
    }

    private JPanel tile(String caption, JLabel value) {
        JPanel t = new Theme.Card(new BorderLayout(0, 0), Theme.MAROON_TINT, 12, 8);
        JLabel cap = new JLabel(caption);
        cap.setFont(Theme.ui(Font.BOLD, 11));
        cap.setForeground(Theme.MUTED);
        value.setFont(Theme.ui(Font.BOLD, 20));
        value.setForeground(Theme.MAROON);
        t.add(cap, BorderLayout.NORTH);
        t.add(value, BorderLayout.CENTER);
        return t;
    }

    private JPanel titled(String title, Component content) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(title);
        l.setFont(Theme.ui(Font.BOLD, 12));
        l.setForeground(Theme.MUTED);
        p.add(l, BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    private void loadSampleRows() {
        tableModel.setRowCount(0);
        String[][] sample = {
                {"DS2", "A", "Mon,Wed", "8:00 AM", "9:30 AM"},
                {"DS2", "B", "Tue,Thu", "8:00 AM", "9:30 AM"},
                {"OOP", "A", "Mon,Wed", "9:00 AM", "10:30 AM"},
                {"OOP", "B", "Tue,Thu", "10:00 AM", "11:30 AM"},
                {"OOP", "C", "Fri", "8:00 AM", "11:00 AM"},
                {"Ethics", "A", "Wed", "10:00 AM", "11:30 AM"},
                {"Ethics", "B", "Fri", "1:00 PM", "2:30 PM"},
                {"PE", "A", "Tue", "8:00 AM", "10:00 AM"},
                {"PE", "B", "Sat", "8:00 AM", "10:00 AM"}
        };
        for (String[] row : sample) {
            tableModel.addRow(row);
        }
    }

    private void stopEditing() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private void onLoadSample() {
        stopEditing();
        if (tableModel.getRowCount() > 0) {
            int answer = JOptionPane.showConfirmDialog(root,
                    "Replace the current rows with the sample data?",
                    "Load Sample", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
        }
        loadSampleRows();
        resetResults();
    }

    private void onAddRow() {
        stopEditing();
        tableModel.addRow(new Object[]{"", "", "", "", ""});
        final int last = tableModel.getRowCount() - 1;
        table.setRowSelectionInterval(last, last);
        SwingUtilities.invokeLater(() -> {
            table.scrollRectToVisible(table.getCellRect(last, 0, true));
            table.editCellAt(last, 0);
            Component editor = table.getEditorComponent();
            if (editor != null) {
                editor.requestFocusInWindow();
            }
        });
    }

    private void onDeleteRow() {
        stopEditing();
        if (tableModel.getRowCount() == 0) {
            info("Delete Row", "There are no rows to delete.");
            return;
        }
        int[] selected = table.getSelectedRows();
        if (selected.length == 0) {
            info("Delete Row", "Select the row(s) you want to delete first.");
            return;
        }
        for (int i = selected.length - 1; i >= 0; i--) {
            tableModel.removeRow(selected[i]);
        }
    }

    private void onDeleteAll() {
        stopEditing();
        int count = tableModel.getRowCount();
        if (count == 0) {
            info("Delete All", "There are no rows to delete.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(root,
                "Delete all " + count + " row" + (count == 1 ? "" : "s") + "? This cannot be undone.",
                "Delete All", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        tableModel.setRowCount(0);
        resetResults();
    }

    // VALIDATE-ENTRY for every row: empty cells, unknown days, invalid times, and end time after start time.
    // Then groups the rows by subject. Rows with the same subject and section name are treated as
    // different meetings of ONE section (for example a lecture and a lab).
    private List<List<ClassSection>> validateAndBuild() {
        int rows = tableModel.getRowCount();
        if (rows == 0) {
            warn("No input", "Please add at least one subject and section.");
            return null;
        }

        Map<String, String> subjectSpelling = new LinkedHashMap<String, String>();
        Map<String, Integer> seenSections = new HashMap<String, Integer>();
        Map<String, String> sectionSpelling = new HashMap<String, String>();
        Map<String, List<Integer>> sectionRows = new HashMap<String, List<Integer>>();
        Map<String, List<ClassSection.Meeting>> sectionMeetings = new HashMap<String, List<ClassSection.Meeting>>();
        String[][] v = new String[rows][COLUMNS.length];

        for (int r = 0; r < rows; r++) {
            int n = r + 1;
            for (int c = 0; c < COLUMNS.length; c++) {
                Object cell = tableModel.getValueAt(r, c);
                v[r][c] = cell == null ? "" : cell.toString().trim();
                if (v[r][c].isEmpty()) {
                    return reject(r, c, "Missing value",
                            "Row " + n + ": please fill in the \"" + COLUMNS[c] + "\" column.");
                }
            }

            String subjectKey = v[r][COL_SUBJECT].toLowerCase();
            if (!subjectSpelling.containsKey(subjectKey)) {
                subjectSpelling.put(subjectKey, v[r][COL_SUBJECT]);
            }
            String sectionKey = subjectKey + "|" + v[r][COL_SECTION].toLowerCase();
            if (!seenSections.containsKey(sectionKey)) {
                seenSections.put(sectionKey, n);
                sectionSpelling.put(sectionKey, v[r][COL_SECTION]);
            }

            try {
                ClassSection.parseDays(v[r][COL_DAYS]);
            } catch (IllegalArgumentException ex) {
                return reject(r, COL_DAYS, "Invalid days", "Row " + n + ": " + ex.getMessage());
            }
            int start, end;
            try {
                start = ClassSection.toMinutes(v[r][COL_START]);
            } catch (IllegalArgumentException ex) {
                return reject(r, COL_START, "Invalid start time", "Row " + n + ": " + ex.getMessage());
            }
            try {
                end = ClassSection.toMinutes(v[r][COL_END]);
            } catch (IllegalArgumentException ex) {
                return reject(r, COL_END, "Invalid end time", "Row " + n + ": " + ex.getMessage());
            }
            if (start >= end) {
                return reject(r, COL_END, "Invalid time range",
                        "Row " + n + ": the end time (" + v[r][COL_END] + ") must be after the start time ("
                        + v[r][COL_START] + ").");
            }

            ClassSection.Meeting meeting = ClassSection.meeting(v[r][COL_DAYS], v[r][COL_START], v[r][COL_END]);
            List<ClassSection.Meeting> mine = sectionMeetings.get(sectionKey);
            List<Integer> mineRows = sectionRows.get(sectionKey);
            if (mine == null) {
                mine = new ArrayList<ClassSection.Meeting>();
                mineRows = new ArrayList<Integer>();
                sectionMeetings.put(sectionKey, mine);
                sectionRows.put(sectionKey, mineRows);
            }
            for (int k = 0; k < mine.size(); k++) {
                if (mine.get(k).overlaps(meeting)) {
                    return reject(r, COL_DAYS, "Overlapping meetings",
                            "Row " + n + " and row " + (mineRows.get(k) + 1) + " are both "
                            + subjectSpelling.get(subjectKey) + " section " + sectionSpelling.get(sectionKey)
                            + ", but their times overlap.\nRows with the same subject and section name are "
                            + "treated as different meetings of ONE section (for example a lecture and a lab).\n"
                            + "If these are different sections, give them different section names.");
                }
            }
            mine.add(meeting);
            mineRows.add(r);
        }

        Map<String, List<ClassSection>> groups = new LinkedHashMap<String, List<ClassSection>>();
        Map<String, ClassSection> built = new HashMap<String, ClassSection>();
        for (int r = 0; r < rows; r++) {
            String subjectKey = v[r][COL_SUBJECT].toLowerCase();
            String subject = subjectSpelling.get(subjectKey);
            String sectionKey = subjectKey + "|" + v[r][COL_SECTION].toLowerCase();
            String sectionName = sectionSpelling.get(sectionKey);
            if (!built.containsKey(sectionKey)) {
                ClassSection s = ClassSection.of(subject, sectionName, sectionMeetings.get(sectionKey));
                built.put(sectionKey, s);
                List<ClassSection> list = groups.get(subject);
                if (list == null) {
                    list = new ArrayList<ClassSection>();
                    groups.put(subject, list);
                }
                list.add(s);
            }
            ClassSection.Meeting m = ClassSection.meeting(v[r][COL_DAYS], v[r][COL_START], v[r][COL_END]);
            tableModel.setValueAt(subject, r, COL_SUBJECT);
            tableModel.setValueAt(sectionName, r, COL_SECTION);
            tableModel.setValueAt(m.daysText(), r, COL_DAYS);
            tableModel.setValueAt(ClassSection.formatMinutes(m.getStart()), r, COL_START);
            tableModel.setValueAt(ClassSection.formatMinutes(m.getEnd()), r, COL_END);
        }
        return new ArrayList<List<ClassSection>>(groups.values());
    }

    private List<List<ClassSection>> reject(int row, int col, String title, String message) {
        warn(title, message);
        table.changeSelection(row, col, false, false);
        table.requestFocusInWindow();
        return null;
    }

    private void warn(String title, String message) {
        JOptionPane.showMessageDialog(root, message, title, JOptionPane.WARNING_MESSAGE);
    }

    private void info(String title, String message) {
        JOptionPane.showMessageDialog(root, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    // Validates the input first, then runs the solver in the background so the window stays responsive.
    private void onExecute() {
        stopEditing();
        final List<List<ClassSection>> subjects = validateAndBuild();
        if (subjects == null) {
            return;
        }
        setBusy(true);

        new SwingWorker<SolveResult, Void>() {
            @Override
            protected SolveResult doInBackground() {
                return engine.solve(subjects);
            }

            @Override
            protected void done() {
                try {
                    showResult(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(root,
                            "The scheduler stopped with an error:\n" + cause,
                            "Execution error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        executeButton.setEnabled(!busy);
        executeButton.setText(busy ? "Running..." : "Execute");
        root.setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    private void resetResults() {
        result = null;
        index = 0;
        setTile(totalValue, "-");
        setTile(validValue, "-");
        setTile(statusValue, "Ready");
        summaryArea.setText("Add your sections above (or press Load Sample), then press Execute.");
        explanationArea.setText("The step-by-step counting and conflict checking will appear here.");
        timetable.showMessage("Press Execute to generate schedules.");
        counterLabel.setText("No results yet");
        prevButton.setEnabled(false);
        nextButton.setEnabled(false);
    }

    private void showResult(SolveResult res) {
        result = res;
        index = 0;

        boolean none = res.getValidCount() == 0;
        setTile(totalValue, String.format("%,d", res.getTotal()));
        setTile(validValue, String.format("%,d", res.getValidCount()) + (res.isTruncated() ? "+" : ""));
        setTile(statusValue, none ? "Conflicts only" : res.isTruncated() ? "Limit reached" : "Done");

        StringBuilder log = new StringBuilder();
        for (String line : res.getLog()) {
            log.append(line).append('\n');
        }
        explanationArea.setText(log.toString());
        explanationArea.setCaretPosition(0);

        showSchedule(0);
    }

    private void showSchedule(int i) {
        if (result == null) {
            return;
        }
        int n = result.getValidCount();
        if (n == 0) {
            timetable.showMessage("No conflict-free schedule exists\nfor these sections.");
            counterLabel.setText("Schedule 0 of 0");
            prevButton.setEnabled(false);
            nextButton.setEnabled(false);
            summaryArea.setText("No valid schedules.\n\nEvery combination of "
                    + String.format("%,d", result.getTotal()) + " has at least one pair of overlapping "
                    + "classes. Try different sections, days or times.");
            summaryArea.setCaretPosition(0);
            return;
        }
        index = Math.max(0, Math.min(i, n - 1));
        List<ClassSection> schedule = result.getSchedules().get(index);

        timetable.showSchedule(schedule);
        counterLabel.setText("Schedule " + (index + 1) + " of " + String.format("%,d", n)
                + (result.isTruncated() ? "+" : ""));
        prevButton.setEnabled(index > 0);
        nextButton.setEnabled(index < n - 1);

        StringBuilder sb = new StringBuilder();
        sb.append("Schedule ").append(index + 1).append(" of ").append(n).append("\n\n");
        for (ClassSection s : schedule) {
            boolean first = true;
            for (ClassSection.Meeting m : s.getMeetings()) {
                if (first) {
                    sb.append(s.getSubject()).append("\tSec ").append(s.getName());
                } else {
                    sb.append("\t");
                }
                sb.append('\t').append(m.daysText()).append('\t').append(m.timeText()).append('\n');
                first = false;
            }
        }
        summaryArea.setText(sb.toString());
        summaryArea.setCaretPosition(0);
    }

    private void setTile(JLabel label, String text) {
        label.setText(text);
        label.setFont(Theme.ui(Font.BOLD, text.length() > 16 ? 14 : text.length() > 10 ? 17 : 20));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();

            SolverEngine engine = new ReferenceSolver();

            SmartClassGUI gui = new SmartClassGUI(engine);
            JFrame frame = new JFrame("SmartClass - Class Schedule and Conflict Detection");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(gui.buildContent());

            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            frame.setSize(Math.min(1240, screen.width - 60), Math.min(900, screen.height - 80));
            frame.setMinimumSize(new Dimension(Math.min(980, screen.width - 60), Math.min(680, screen.height - 80)));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gui.centerDivider();
        });
    }
}
