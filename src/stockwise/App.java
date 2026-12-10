package stockwise;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import stockwise.service.InventoryService;
import stockwise.ui.StockWiseFrame;

/** Starts the graphical application. */
public final class App {
    private App() { }

    public static void main(String[] args) {
        // Start Swing on its event-dispatch thread, apply the native look, then show the main frame.
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    // Uses the computer's normal button and window style.
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {
                    // The application can still run if the style cannot be changed.
                }
                new StockWiseFrame(new InventoryService()).setVisible(true);
            }
        });
    }
}
