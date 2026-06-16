package com.minecraft.creator.ui;

import com.minecraft.creator.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;

/** Small About dialog for the mod creator. */
public final class AboutDialog extends JDialog {

    public AboutDialog(Frame owner) {
        super(owner, "About", true);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JLabel body = new JLabel("<html><div style='width:320px;text-align:center'>"
                + "<h2 style='color:#569cd6'>Minecraft Mod Creator</h2>"
                + "<p style='color:#d4d4d4'>A standalone IDE for building mods against the "
                + "Minecraft Classic clone: code editor, in-editor game emulator, console, "
                + "terminal and one-click jar packaging.</p>"
                + "<p style='color:#808080'>Part of the MinecraftRemake project.</p></div></html>");
        body.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        add(body, BorderLayout.CENTER);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bar.setBackground(Theme.SURFACE);
        JButton ok = new JButton("OK");
        ok.addActionListener(e -> dispose());
        bar.add(ok);
        add(bar, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }
}
