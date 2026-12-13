import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

/**
 * SmartClassGUI - a simple first version of the SmartClass window.
 *
 * What works now:
 *   - the window with a title and a short problem description
 *   - the input table (Subject, Section, Days, Start, End) with Add Row and Delete Row
 *   - the Execute button, which checks that no cell is empty
 *   - the Results and Explanation areas
 *
 * What is NOT connected yet:
 *   - the algorithms. Execute currently only shows how many sections it read for each subject.
 *     Look for "TODO" in onExecute() and runScheduler(): that is where the code for
 *     Algorithm 1 (count) and Algorithm 2 (generate valid schedules) goes.
 *   - the weekly timetable with Next and Previous buttons
 *   - time and day validation (the rules are in Section 10 of the documentation)
 *
 * Compile and run:
 *     javac SmartClassGUI.java
 *     java SmartClassGUI
 */
public class SmartClassGUI {

    private static final String[] COLUMNS = {"Subject", "Section", "Days", "Start", "End"};

    private JPanel root;
    private JSplitPane split;
    private DefaultTableModel tableModel;
    private JTable table;
    private JLabel totalLabel;
    private JTextArea resultsArea;
    private JTextArea explanationArea;

    // ---------------------------------------------------------------------------------
    // Building the window
    // ---------------------------------------------------------------------------------

    /** Builds everything that goes inside the window. */
    JPanel buildContent() {
        root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        root.add(buildHeader(), BorderLayout.NORTH);

        split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildInputPanel(), buildResultsPanel());
        split.setResizeWeight(0.5);
        split.setBorder(null);
        root.add(split, BorderLayout.CENTER);

        return root;
    }

    /** Gives the input and the results the same height. Call it after the window is visible. */
    void centerDivider() {
        split.setDividerLocation(0.5);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 6));

        JLabel title = new JLabel("SmartClass: A Class Schedule and Conflict Detection System");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        header.add(title, BorderLayout.NORTH);

        JTextArea description = new JTextArea(
                "Choosing sections for several subjects is hard because some combinations have "
                + "overlapping class hours. Enter each subject and its available sections below, "
                + "then press Execute to count the possible combinations and list the schedules "
                + "that have no conflicts.");
        description.setEditable(false);
        description.setOpaque(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFocusable(false);
        header.add(description, BorderLayout.CENTER);

        return header;
    }

    private JPanel buildInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Input: subjects and their sections"));

        tableModel = new DefaultTableModel(COLUMNS, 0);
        // Example rows so the window is not empty when it opens (the same as Data Set 3 in the tests)
        tableModel.addRow(new Object[]{"DS2", "A", "Mon", "8:00 AM", "10:00 AM"});
        tableModel.addRow(new Object[]{"DS2", "B", "Mon", "9:00 AM", "11:00 AM"});
        tableModel.addRow(new Object[]{"OOP", "A", "Mon", "9:00 AM", "11:00 AM"});
        tableModel.addRow(new Object[]{"OOP", "B", "Mon", "10:30 AM", "12:30 PM"});
        tableModel.addRow(new Object[]{"Ethics", "A", "Mon", "1:00 PM", "3:00 PM"});
        tableModel.addRow(new Object[]{"Ethics", "B", "Mon", "11:00 AM", "1:00 PM"});

        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton addButton = new JButton("Add Row");
        addButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onAddRow();
            }
        });

        JButton deleteButton = new JButton("Delete Row");
        deleteButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onDeleteRow();
            }
        });

        JLabel hint = new JLabel("Days example: Mon,Wed     Time example: 8:00 AM");
        hint.setForeground(Color.GRAY);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.add(addButton);
        left.add(deleteButton);
        left.add(hint);

        JButton executeButton = new JButton("Execute");
        executeButton.setFont(executeButton.getFont().deriveFont(Font.BOLD));
        executeButton.setPreferredSize(new Dimension(120, 32));
        executeButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onExecute();
            }
        });

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.add(left, BorderLayout.WEST);
        buttons.add(executeButton, BorderLayout.EAST);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildResultsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Results"));

        totalLabel = new JLabel("Total possible combinations: -");
        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD));
        panel.add(totalLabel, BorderLayout.NORTH);

        resultsArea = newOutputArea();
        explanationArea = newOutputArea();

        JScrollPane resultsScroll = new JScrollPane(resultsArea);
        resultsScroll.setBorder(BorderFactory.createTitledBorder("Valid schedules"));
        JScrollPane explanationScroll = new JScrollPane(explanationArea);
        explanationScroll.setBorder(BorderFactory.createTitledBorder("Explanation"));

        JPanel areas = new JPanel(new GridLayout(1, 2, 10, 0));
        areas.add(resultsScroll);
        areas.add(explanationScroll);
        panel.add(areas, BorderLayout.CENTER);

        return panel;
    }

    private JTextArea newOutputArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setMargin(new java.awt.Insets(4, 6, 4, 6));
        return area;
    }

    // ---------------------------------------------------------------------------------
    // Button actions
    // ---------------------------------------------------------------------------------

    private void stopEditing() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private void onAddRow() {
        stopEditing();
        tableModel.addRow(new Object[]{"", "", "", "", ""});
        int last = tableModel.getRowCount() - 1;
        table.setRowSelectionInterval(last, last);
        table.scrollRectToVisible(table.getCellRect(last, 0, true));
    }

    private void onDeleteRow() {
        stopEditing();
        int[] selected = table.getSelectedRows();
        if (selected.length == 0) {
            JOptionPane.showMessageDialog(root, "Select the row(s) you want to delete first.",
                    "Delete Row", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        for (int i = selected.length - 1; i >= 0; i--) { // from the bottom so the indexes stay correct
            tableModel.removeRow(selected[i]);
        }
    }

    private void onExecute() {
        stopEditing();

        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(root, "Please add at least one subject and section.",
                    "No input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Basic check: no empty cells.
        // TODO: also check the days and times (see VALIDATE-ENTRY in Section 10).
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            for (int c = 0; c < COLUMNS.length; c++) {
                String value = String.valueOf(tableModel.getValueAt(r, c)).trim();
                if (value.isEmpty()) {
                    JOptionPane.showMessageDialog(root,
                            "Row " + (r + 1) + ": please fill in the \"" + COLUMNS[c] + "\" column.",
                            "Incomplete row", JOptionPane.WARNING_MESSAGE);
                    table.changeSelection(r, c, false, false);
                    return;
                }
            }
        }

        runScheduler(readRows());
    }

    // ---------------------------------------------------------------------------------
    // Connection point for the algorithms
    // ---------------------------------------------------------------------------------

    /** Reads the table into a plain array: one row per section, columns as in COLUMNS. */
    private String[][] readRows() {
        String[][] data = new String[tableModel.getRowCount()][COLUMNS.length];
        for (int r = 0; r < data.length; r++) {
            for (int c = 0; c < COLUMNS.length; c++) {
                data[r][c] = String.valueOf(tableModel.getValueAt(r, c)).trim();
            }
        }
        return data;
    }

    /**
     * TODO: replace the body of this method with the real work:
     *   1. turn the rows into Section objects and group them by subject
     *   2. total = Algorithm 1 (count the combinations)        -> totalLabel
     *   3. schedules = Algorithm 2 (generate valid schedules)  -> resultsArea
     *   4. the step-by-step text returned by the algorithm     -> explanationArea
     *
     * For now it only summarizes what was read from the table.
     */
    private void runScheduler(String[][] data) {
        Map<String, Integer> sectionsPerSubject = new LinkedHashMap<String, Integer>();
        for (String[] row : data) {
            Integer count = sectionsPerSubject.get(row[0]);
            sectionsPerSubject.put(row[0], count == null ? 1 : count + 1);
        }

        totalLabel.setText("Total possible combinations: (not connected yet)");

        StringBuilder results = new StringBuilder();
        results.append("The scheduling algorithm is not connected yet.\n\n");
        results.append("Read ").append(data.length).append(" section(s) for ")
               .append(sectionsPerSubject.size()).append(" subject(s):\n");
        for (Map.Entry<String, Integer> entry : sectionsPerSubject.entrySet()) {
            results.append("  ").append(entry.getKey()).append(": ")
                   .append(entry.getValue()).append(" section(s)\n");
        }
        resultsArea.setText(results.toString());
        resultsArea.setCaretPosition(0);

        explanationArea.setText("The step-by-step explanation of the counting and the conflict "
                + "checking will appear here once the algorithms are connected.");
        explanationArea.setCaretPosition(0);
    }

    // ---------------------------------------------------------------------------------
    // Start-up
    // ---------------------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {
                    // keep the default look if the system look is not available
                }
                SmartClassGUI gui = new SmartClassGUI();
                JFrame frame = new JFrame("SmartClass");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(gui.buildContent());
                frame.setSize(900, 700);
                frame.setMinimumSize(new Dimension(700, 520));
                frame.setLocationRelativeTo((Component) null);
                frame.setVisible(true);
                gui.centerDivider();
            }
        });
    }
}