package com.minecraft.creator.console;

import com.minecraft.creator.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;

/**
 * Coloured console (a {@link JTextPane}) showing game/build output. Lines are
 * coloured by prefix, auto-scrolls unless the user scrolled up, and offers
 * clear / copy / substring-filter / wrap controls.
 */
public final class ConsolePanel extends JPanel {

    private final JTextPane textPane = new JTextPane();
    private final JScrollPane scroll;
    private final JTextField filterField = new JTextField(16);
    private final JCheckBox wrapBox = new JCheckBox("Wrap");
    private final List<String> allLines = new ArrayList<>();
    private boolean wrap = false;

    public ConsolePanel() {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        textPane.setEditable(false);
        textPane.setBackground(Theme.BACKGROUND);
        textPane.setForeground(Theme.TEXT);
        textPane.setFont(Theme.monospaced(13));
        // A no-wrap wrapper so horizontal scrolling works when wrap is off.
        JPanel noWrap = new JPanel(new BorderLayout());
        noWrap.setBackground(Theme.BACKGROUND);
        noWrap.add(textPane, BorderLayout.CENTER);
        scroll = new JScrollPane(wrap ? textPane : noWrap);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        add(toolbar(), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel toolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        bar.setBackground(Theme.SURFACE);
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> clear());
        JButton copy = new JButton("Copy All");
        copy.addActionListener(e -> copyAll());
        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setForeground(Theme.TEXT);
        filterField.getDocument().addDocumentListener(new SimpleDocListener(this::reRender));
        wrapBox.setBackground(Theme.SURFACE);
        wrapBox.setForeground(Theme.TEXT);
        wrapBox.addActionListener(e -> {
            wrap = wrapBox.isSelected();
            reRender();
        });
        bar.add(clear);
        bar.add(copy);
        bar.add(filterLabel);
        bar.add(filterField);
        bar.add(wrapBox);
        return bar;
    }

    /** Thread-safe sink for console output. */
    public void append(String line) {
        SwingUtilities.invokeLater(() -> {
            allLines.add(line);
            if (matchesFilter(line)) {
                writeLine(line);
            }
        });
    }

    public void clear() {
        allLines.clear();
        textPane.setText("");
    }

    private void copyAll() {
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(String.join("\n", allLines)), null);
    }

    private boolean matchesFilter(String line) {
        String f = filterField.getText().trim();
        return f.isEmpty() || line.toLowerCase().contains(f.toLowerCase());
    }

    private void reRender() {
        textPane.setText("");
        for (String line : allLines) {
            if (matchesFilter(line)) {
                writeLine(line);
            }
        }
    }

    private void writeLine(String line) {
        StyledDocument doc = textPane.getStyledDocument();
        SimpleAttributeSet style = styleFor(line);
        boolean atBottom = isScrolledToBottom();
        try {
            doc.insertString(doc.getLength(), line + "\n", style);
        } catch (BadLocationException ignored) {
            // ignore
        }
        if (atBottom) {
            textPane.setCaretPosition(doc.getLength());
        }
    }

    private boolean isScrolledToBottom() {
        var sb = scroll.getVerticalScrollBar();
        return sb.getValue() + sb.getVisibleAmount() >= sb.getMaximum() - 4;
    }

    private SimpleAttributeSet styleFor(String line) {
        SimpleAttributeSet s = new SimpleAttributeSet();
        Color color = Theme.TEXT;
        boolean italic = false;
        if (line.startsWith("[WARN]")) {
            color = Theme.WARN;
        } else if (line.startsWith("[ERROR]")) {
            color = Theme.ERROR;
        } else if (line.startsWith("[Hot reload]") || line.startsWith("[Build]")) {
            color = Theme.RELOAD;
        } else if (line.contains("GL_") || line.toLowerCase().contains("lwjgl")
                || line.toLowerCase().contains("opengl error")) {
            color = Theme.ERROR;
            italic = true;
        }
        StyleConstants.setForeground(s, color);
        StyleConstants.setItalic(s, italic);
        StyleConstants.setFontFamily(s, Font.MONOSPACED);
        return s;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(600, 200);
    }

    /** Minimal DocumentListener firing one runnable on any change. */
    private record SimpleDocListener(Runnable onChange) implements javax.swing.event.DocumentListener {
        @Override
        public void insertUpdate(javax.swing.event.DocumentEvent e) {
            onChange.run();
        }

        @Override
        public void removeUpdate(javax.swing.event.DocumentEvent e) {
            onChange.run();
        }

        @Override
        public void changedUpdate(javax.swing.event.DocumentEvent e) {
            onChange.run();
        }
    }
}
