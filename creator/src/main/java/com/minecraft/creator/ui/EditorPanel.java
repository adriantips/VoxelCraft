package com.minecraft.creator.ui;

import com.minecraft.creator.Theme;
import org.fife.ui.autocomplete.AutoCompletion;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextAreaEditorKit;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.fife.ui.rtextarea.SearchContext;
import org.fife.ui.rtextarea.SearchEngine;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabbed code editor built on RSyntaxTextArea. Each tab is one file with syntax
 * highlighting, the dark theme, code folding, bracket matching, mod-API
 * autocomplete and a dirty (•) indicator. Hosts a hideable find/replace bar.
 */
public final class EditorPanel extends JPanel {

    private final JTabbedPane tabs = new JTabbedPane();
    private final List<Tab> openTabs = new ArrayList<>();
    private final FindBar findBar = new FindBar();
    private int fontSize = 14;

    private static final class Tab {
        Path file;
        RSyntaxTextArea area;
        RTextScrollPane scroll;
        boolean dirty;
    }

    public EditorPanel() {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(tabs, BorderLayout.CENTER);
        add(findBar, BorderLayout.SOUTH);
        findBar.setVisible(false);
    }

    public boolean hasOpenFile() {
        return tabs.getSelectedIndex() >= 0;
    }

    public Path activeFile() {
        int i = tabs.getSelectedIndex();
        return i >= 0 ? openTabs.get(i).file : null;
    }

    /** Opens a file (focusing it if already open). */
    public void openFile(Path file) {
        for (int i = 0; i < openTabs.size(); i++) {
            if (openTabs.get(i).file.equals(file)) {
                tabs.setSelectedIndex(i);
                return;
            }
        }
        Tab tab = new Tab();
        tab.file = file;
        tab.area = newArea(file);
        try {
            tab.area.setText(Files.exists(file) ? Files.readString(file) : "");
        } catch (IOException e) {
            tab.area.setText("// could not read: " + e.getMessage());
        }
        tab.area.setCaretPosition(0);
        tab.area.discardAllEdits();
        tab.scroll = new RTextScrollPane(tab.area);
        tab.scroll.setLineNumbersEnabled(true);

        int index = openTabs.size();
        openTabs.add(tab);
        tabs.addTab(file.getFileName().toString(), tab.scroll);
        tabs.setTabComponentAt(index, new TabHeader(file.getFileName().toString(), () -> closeTab(tab)));
        tabs.setSelectedIndex(index);

        tab.area.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                markDirty(tab);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                markDirty(tab);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                markDirty(tab);
            }
        });
    }

    private RSyntaxTextArea newArea(Path file) {
        RSyntaxTextArea area = new RSyntaxTextArea(24, 80);
        String name = file.getFileName().toString();
        area.setSyntaxEditingStyle(name.endsWith(".json")
                ? SyntaxConstants.SYNTAX_STYLE_JSON : SyntaxConstants.SYNTAX_STYLE_JAVA);
        area.setCodeFoldingEnabled(true);
        area.setAutoIndentEnabled(true);
        area.setBracketMatchingEnabled(true);
        area.setAnimateBracketMatching(true);
        area.setTabSize(4);
        area.setTabsEmulated(true);
        area.setLineWrap(false);
        area.setFont(Theme.monospaced(fontSize));
        applyDarkTheme(area);

        if (name.endsWith(".java")) {
            AutoCompletion ac = new AutoCompletion(ModApiCompletions.create());
            ac.setAutoActivationEnabled(true);
            ac.install(area);
        }
        installShortcuts(area);
        return area;
    }

    private static void applyDarkTheme(RSyntaxTextArea area) {
        try (InputStream in = EditorPanel.class.getResourceAsStream(
                "/org/fife/ui/rsyntaxtextarea/themes/dark.xml")) {
            if (in != null) {
                org.fife.ui.rsyntaxtextarea.Theme theme = org.fife.ui.rsyntaxtextarea.Theme.load(in);
                theme.apply(area);
            }
        } catch (IOException ignored) {
            area.setBackground(Theme.BACKGROUND);
            area.setForeground(Theme.TEXT);
        }
    }

    private void installShortcuts(RSyntaxTextArea area) {
        int menu = Toolkit();
        // Ctrl+/ toggles a line comment (built-in RSTA action).
        area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, menu),
                RSyntaxTextAreaEditorKit.rstaToggleCommentAction);
        // Ctrl+D duplicates the current line.
        area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_D, menu), "duplicateLine");
        area.getActionMap().put("duplicateLine", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                duplicateLine(area);
            }
        });
        // Ctrl+F shows the find bar.
        area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_F, menu), "showFind");
        area.getActionMap().put("showFind", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showFindBar();
            }
        });
    }

    private static int Toolkit() {
        return java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    }

    private static void duplicateLine(RSyntaxTextArea area) {
        try {
            int caret = area.getCaretPosition();
            int line = area.getLineOfOffset(caret);
            int start = area.getLineStartOffset(line);
            int end = area.getLineEndOffset(line);
            String text = area.getText(start, end - start);
            if (!text.endsWith("\n")) {
                text = text + "\n";
            }
            area.insert(text, end);
            area.setCaretPosition(Math.min(caret + text.length(), area.getDocument().getLength()));
        } catch (BadLocationException ignored) {
            // ignore
        }
    }

    private void markDirty(Tab tab) {
        if (!tab.dirty) {
            tab.dirty = true;
            updateTitle(tab);
        }
    }

    private void updateTitle(Tab tab) {
        int index = openTabs.indexOf(tab);
        if (index < 0) {
            return;
        }
        String title = (tab.dirty ? "• " : "") + tab.file.getFileName();
        tabs.setTabComponentAt(index, new TabHeader(title, () -> closeTab(tab)));
    }

    public void saveActive() {
        int i = tabs.getSelectedIndex();
        if (i >= 0) {
            save(openTabs.get(i));
        }
    }

    public void saveAll() {
        for (Tab tab : openTabs) {
            if (tab.dirty) {
                save(tab);
            }
        }
    }

    private void save(Tab tab) {
        try {
            Files.createDirectories(tab.file.getParent());
            Files.writeString(tab.file, tab.area.getText());
            tab.dirty = false;
            updateTitle(tab);
        } catch (IOException e) {
            System.err.println("Could not save " + tab.file + ": " + e.getMessage());
        }
    }

    private void closeTab(Tab tab) {
        int index = openTabs.indexOf(tab);
        if (index >= 0) {
            openTabs.remove(index);
            tabs.removeTabAt(index);
        }
    }

    /** Opens {@code file} and moves the caret to {@code line} (1-based). */
    public void gotoLine(Path file, int line) {
        openFile(file);
        int i = tabs.getSelectedIndex();
        if (i < 0) {
            return;
        }
        RSyntaxTextArea area = openTabs.get(i).area;
        try {
            int offset = area.getLineStartOffset(Math.max(0, line - 1));
            area.setCaretPosition(offset);
        } catch (BadLocationException ignored) {
            // ignore
        }
        area.requestFocusInWindow();
    }

    public void setFontSize(int size) {
        this.fontSize = Math.max(8, size);
        for (Tab tab : openTabs) {
            tab.area.setFont(Theme.monospaced(fontSize));
        }
    }

    public void adjustFontSize(int delta) {
        setFontSize(fontSize + delta);
    }

    public void showFindBar() {
        findBar.setVisible(true);
        findBar.focusFind();
        revalidate();
    }

    private RSyntaxTextArea activeArea() {
        int i = tabs.getSelectedIndex();
        return i >= 0 ? openTabs.get(i).area : null;
    }

    /** Inline find / replace bar driven by RSTA's SearchEngine. */
    private final class FindBar extends JPanel {
        private final JTextField findField = new JTextField(18);
        private final JTextField replaceField = new JTextField(18);

        FindBar() {
            super(new FlowLayout(FlowLayout.LEFT, 4, 2));
            setBackground(Theme.SURFACE);
            setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
            JLabel find = new JLabel("Find:");
            find.setForeground(Theme.TEXT);
            JLabel repl = new JLabel("Replace:");
            repl.setForeground(Theme.TEXT);
            add(find);
            add(findField);
            add(button("Next", e -> search(true)));
            add(button("Prev", e -> search(false)));
            add(repl);
            add(replaceField);
            add(button("Replace", e -> replace(false)));
            add(button("All", e -> replace(true)));
            add(button("Close", e -> {
                setVisible(false);
                EditorPanel.this.revalidate();
            }));
        }

        void focusFind() {
            findField.requestFocusInWindow();
        }

        private void search(boolean forward) {
            RSyntaxTextArea area = activeArea();
            if (area == null) {
                return;
            }
            SearchContext ctx = new SearchContext(findField.getText());
            ctx.setSearchForward(forward);
            ctx.setMatchCase(false);
            SearchEngine.find(area, ctx);
        }

        private void replace(boolean all) {
            RSyntaxTextArea area = activeArea();
            if (area == null) {
                return;
            }
            SearchContext ctx = new SearchContext(findField.getText());
            ctx.setReplaceWith(replaceField.getText());
            ctx.setMatchCase(false);
            if (all) {
                SearchEngine.replaceAll(area, ctx);
            } else {
                SearchEngine.replace(area, ctx);
            }
        }

        private JButton button(String text, java.awt.event.ActionListener l) {
            JButton b = new JButton(text);
            b.addActionListener(l);
            return b;
        }
    }

    /** Tab header with a title label and a small close button. */
    private static final class TabHeader extends JPanel {
        TabHeader(String title, Runnable onClose) {
            super(new FlowLayout(FlowLayout.LEFT, 4, 0));
            setOpaque(false);
            JLabel label = new JLabel(title);
            label.setForeground(Theme.TEXT);
            JButton close = new JButton("×");
            close.setMargin(new java.awt.Insets(0, 4, 0, 4));
            close.setBorder(BorderFactory.createEmptyBorder());
            close.setContentAreaFilled(false);
            close.setForeground(Theme.TEXT);
            close.addActionListener(e -> onClose.run());
            add(label);
            add(close);
        }
    }
}
