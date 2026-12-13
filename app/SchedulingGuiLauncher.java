import java.awt.Dimension;
import java.awt.Toolkit;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Starts the existing SmartClass GUI with the pure Java scheduling algorithms.
 */
public final class SchedulingGuiLauncher {

    private SchedulingGuiLauncher() {
    }

    /**
     * Opens SmartClass using {@link SchedulingAdapter} instead of the legacy solver.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            SmartClassGUI gui = new SmartClassGUI(new SchedulingAdapter());
            JFrame frame = new JFrame("SmartClass - Class Schedule and Conflict Detection");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(gui.buildContent());

            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            frame.setSize(Math.min(1240, screen.width - 60), Math.min(900, screen.height - 80));
            frame.setMinimumSize(new Dimension(
                    Math.min(980, screen.width - 60), Math.min(680, screen.height - 80)));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gui.centerDivider();
        });
    }
}
