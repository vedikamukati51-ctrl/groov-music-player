package com.groov.player;

import com.groov.player.ui.GroovFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Font;

/**
 * Entry point for GROOV Music Player.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                applyComfortableFonts();
                GroovFrame frame = new GroovFrame();
                frame.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Failed to start GROOV: " + e.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void applyComfortableFonts() {
        FontUIResource base = new FontUIResource("SansSerif", Font.PLAIN, 15);
        FontUIResource bold = new FontUIResource("SansSerif", Font.BOLD, 15);
        String[] keys = {
                "Button.font", "ToggleButton.font", "Label.font", "TextField.font",
                "Table.font", "List.font", "Menu.font", "MenuItem.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "ScrollPane.font"
        };
        for (String key : keys) {
            UIManager.put(key, base);
        }
        UIManager.put("TableHeader.font", bold);
    }
}
