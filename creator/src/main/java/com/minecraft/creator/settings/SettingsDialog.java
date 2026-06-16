package com.minecraft.creator.settings;

import com.minecraft.creator.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;

/**
 * Settings dialog editing the persisted {@link Settings}: game jar path (the
 * compile classpath), mods output dir, JDK home, editor font and the two
 * behaviour toggles. OK saves to disk and fires the apply callback.
 */
public final class SettingsDialog extends JDialog {

    private final Settings settings;
    private final Runnable onApply;

    private final JTextField gameJar = new JTextField(28);
    private final JTextField modsOut = new JTextField(28);
    private final JTextField javaHome = new JTextField(28);
    private final JSpinner fontSize;
    private final JTextField fontFamily = new JTextField(16);
    private final JCheckBox autoSaveOnRun = new JCheckBox("Auto-save on Run");
    private final JCheckBox autoReloadOnSave = new JCheckBox("Auto-reload on save (hot reload)");

    public SettingsDialog(Frame owner, Settings settings, Runnable onApply) {
        super(owner, "Settings", true);
        this.settings = settings;
        this.onApply = onApply != null ? onApply : () -> {
        };
        this.fontSize = new JSpinner(new SpinnerNumberModel(settings.editorFontSize, 8, 48, 1));

        gameJar.setText(settings.gameJarPath);
        modsOut.setText(settings.modsOutputPath);
        javaHome.setText(settings.javaHome);
        fontFamily.setText(settings.editorFontFamily);
        autoSaveOnRun.setSelected(settings.autoSaveOnRun);
        autoReloadOnSave.setSelected(settings.autoReloadOnSave);

        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());
        add(form(), BorderLayout.CENTER);
        add(buttons(), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private JPanel form() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BACKGROUND);
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        int row = 0;
        addPathRow(p, row++, "Game jar path:", gameJar, true);
        addPathRow(p, row++, "Mods output path:", modsOut, false);
        addPathRow(p, row++, "Java home:", javaHome, false);
        addRow(p, row++, "Editor font size:", fontSize);
        addRow(p, row++, "Editor font family:", fontFamily);
        autoSaveOnRun.setOpaque(false);
        autoSaveOnRun.setForeground(Theme.TEXT);
        autoReloadOnSave.setOpaque(false);
        autoReloadOnSave.setForeground(Theme.TEXT);
        GridBagConstraints c1 = gbc(1, row++);
        p.add(autoSaveOnRun, c1);
        GridBagConstraints c2 = gbc(1, row);
        p.add(autoReloadOnSave, c2);
        return p;
    }

    private JPanel buttons() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        bar.setBackground(Theme.SURFACE);
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton ok = new JButton("OK");
        ok.addActionListener(e -> save());
        bar.add(cancel);
        bar.add(ok);
        return bar;
    }

    private void save() {
        settings.gameJarPath = gameJar.getText().trim();
        settings.modsOutputPath = modsOut.getText().trim();
        settings.javaHome = javaHome.getText().trim();
        settings.editorFontSize = (Integer) fontSize.getValue();
        settings.editorFontFamily = fontFamily.getText().trim();
        settings.autoSaveOnRun = autoSaveOnRun.isSelected();
        settings.autoReloadOnSave = autoReloadOnSave.isSelected();
        settings.save();
        onApply.run();
        dispose();
    }

    // ---- layout helpers ------------------------------------------------------

    private void addPathRow(JPanel p, int row, String label, JTextField field, boolean fileNotDir) {
        JLabel l = new JLabel(label);
        l.setForeground(Theme.TEXT);
        p.add(l, gbc(0, row));
        JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        cell.setOpaque(false);
        cell.add(field);
        JButton browse = new JButton("…");
        browse.addActionListener(e -> browse(field, fileNotDir));
        cell.add(browse);
        p.add(cell, gbc(1, row));
    }

    private void addRow(JPanel p, int row, String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setForeground(Theme.TEXT);
        p.add(l, gbc(0, row));
        p.add(field, gbc(1, row));
    }

    private void browse(JTextField field, boolean fileNotDir) {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(fileNotDir ? JFileChooser.FILES_ONLY : JFileChooser.DIRECTORIES_ONLY);
        if (!field.getText().isBlank()) {
            File f = new File(field.getText());
            fc.setCurrentDirectory(f.isDirectory() ? f : f.getParentFile());
        }
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            field.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private GridBagConstraints gbc(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 4);
        return c;
    }
}
