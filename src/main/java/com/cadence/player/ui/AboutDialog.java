package com.cadence.player.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Displays application identity, version, supported formats, and keyboard shortcuts.
 */
public class AboutDialog extends JDialog {

    public AboutDialog(JFrame owner) {
        super(owner, "About GROOV", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel(BrandAssets.createLogoIcon(72));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("GROOV");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Version 1.0.0  •  Desktop Local Audio Player");
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(logo);
        header.add(Box.createVerticalStrut(10));
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);

        JLabel details = new JLabel("<html><div style='width:340px; line-height:1.45;'>"
                + "<b>Supported Formats:</b> MP3, WAV, AIFF, AU &amp; M3U Playlists<br>"
                + "<b>Runtime:</b> Java " + System.getProperty("java.version") + " (Swing / Java Sound API)<br><br>"
                + "<b>Keyboard Shortcuts:</b><br>"
                + "• <b>Space</b> — Play / Pause<br>"
                + "• <b>Left / Right</b> — Seek -5s / +5s<br>"
                + "• <b>Ctrl+Up / Ctrl+Down</b> — Volume +5% / -5%<br>"
                + "• <b>Ctrl+O</b> — Open Music Files<br>"
                + "• <b>Ctrl+F</b> — Search Library"
                + "</div></html>");

        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dispose());
        JPanel footer = new JPanel();
        footer.add(closeBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(details, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        setMinimumSize(new Dimension(420, 360));
        pack();
        setLocationRelativeTo(owner);
    }
}
