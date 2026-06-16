package com.minecraft.creator.terminal;

import com.minecraft.creator.Theme;
import com.pty4j.PtyProcess;
import com.pty4j.PtyProcessBuilder;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * An embedded terminal backed by a pty4j pseudo-terminal. Output is rendered in
 * a monospace {@link JTextPane} by a small VT100/ANSI reader that honours SGR
 * colour codes and drops the cursor-movement escapes a line-oriented console
 * does not need. Keystrokes are forwarded to the pty; Ctrl+C sends SIGINT and
 * Ctrl+D sends EOF.
 */
public final class TerminalPanel extends JPanel {

    private final JTextPane pane = new JTextPane();
    private final StyledDocument doc;
    private PtyProcess process;
    private OutputStream toShell;
    private Color foreground = Theme.TEXT;
    private boolean bold;

    public TerminalPanel(Path workingDir) {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        pane.setEditable(false);
        pane.setBackground(Color.decode("#1e1e1e"));
        pane.setForeground(Theme.TEXT);
        pane.setCaretColor(Theme.TEXT);
        pane.setFont(Theme.monospaced(13));
        doc = pane.getStyledDocument();

        pane.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyPressed(e);
            }

            @Override
            public void keyTyped(KeyEvent e) {
                handleKeyTyped(e);
            }
        });
        pane.setFocusTraversalKeysEnabled(false);

        add(new JScrollPane(pane), BorderLayout.CENTER);
        start(workingDir);
    }

    private void start(Path workingDir) {
        try {
            String[] cmd = shellCommand();
            Map<String, String> env = new HashMap<>(System.getenv());
            env.put("TERM", "xterm-256color");
            PtyProcessBuilder builder = new PtyProcessBuilder()
                    .setCommand(cmd)
                    .setEnvironment(env)
                    .setInitialColumns(120)
                    .setInitialRows(30)
                    .setRedirectErrorStream(true);
            if (workingDir != null) {
                builder.setDirectory(workingDir.toAbsolutePath().toString());
            }
            process = builder.start();
            toShell = process.getOutputStream();
            Thread reader = new Thread(this::pumpOutput, "terminal-reader");
            reader.setDaemon(true);
            reader.start();
        } catch (Throwable t) {
            appendPlain("Could not start terminal: " + t.getMessage()
                    + "\n(The PTY native library may be unavailable on this platform.)\n");
        }
    }

    private static String[] shellCommand() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            String pwsh = System.getenv("SystemRoot");
            Path ps = pwsh == null ? null
                    : Path.of(pwsh, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
            if (ps != null && java.nio.file.Files.exists(ps)) {
                return new String[]{ps.toString()};
            }
            return new String[]{"cmd.exe"};
        }
        String shell = System.getenv("SHELL");
        return new String[]{shell != null && !shell.isBlank() ? shell : "/bin/sh", "-l"};
    }

    private void pumpOutput() {
        byte[] buf = new byte[4096];
        try (InputStream in = process.getInputStream()) {
            int n;
            while ((n = in.read(buf)) != -1) {
                String chunk = new String(buf, 0, n, StandardCharsets.UTF_8);
                String fchunk = chunk;
                SwingUtilities.invokeLater(() -> render(fchunk));
            }
        } catch (IOException ignored) {
            // shell ended
        }
        SwingUtilities.invokeLater(() -> appendPlain("\n[process exited]\n"));
    }

    // ---- minimal ANSI rendering ---------------------------------------------

    /** Parses SGR colour codes, drops other CSI escapes, and appends the rest. */
    private void render(String text) {
        int i = 0;
        StringBuilder run = new StringBuilder();
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == 0x1b && i + 1 < text.length() && text.charAt(i + 1) == '[') {
                flush(run);
                int j = i + 2;
                while (j < text.length() && !isCsiFinal(text.charAt(j))) {
                    j++;
                }
                if (j < text.length()) {
                    char fin = text.charAt(j);
                    if (fin == 'm') {
                        applySgr(text.substring(i + 2, j));
                    }
                    i = j + 1;
                    continue;
                }
                i = j;
            } else if (c == '\r') {
                i++; // collapse CR; the document is line-oriented
            } else {
                run.append(c);
                i++;
            }
        }
        flush(run);
        pane.setCaretPosition(doc.getLength());
    }

    private static boolean isCsiFinal(char c) {
        return c >= 0x40 && c <= 0x7e;
    }

    private void applySgr(String params) {
        if (params.isEmpty()) {
            foreground = Theme.TEXT;
            bold = false;
            return;
        }
        for (String p : params.split(";")) {
            int code;
            try {
                code = Integer.parseInt(p);
            } catch (NumberFormatException e) {
                continue;
            }
            switch (code) {
                case 0 -> {
                    foreground = Theme.TEXT;
                    bold = false;
                }
                case 1 -> bold = true;
                case 22 -> bold = false;
                case 30, 90 -> foreground = Color.decode("#666666");
                case 31, 91 -> foreground = Theme.ERROR;
                case 32, 92 -> foreground = Theme.RELOAD;
                case 33, 93 -> foreground = Theme.WARN;
                case 34, 94 -> foreground = Theme.ACCENT;
                case 35, 95 -> foreground = Color.decode("#c586c0");
                case 36, 96 -> foreground = Color.decode("#4ec9b0");
                case 37, 97 -> foreground = Theme.TEXT;
                case 39 -> foreground = Theme.TEXT;
                default -> {
                    // unsupported attribute, ignore
                }
            }
        }
    }

    private void flush(StringBuilder run) {
        if (run.length() == 0) {
            return;
        }
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, foreground);
        StyleConstants.setBold(style, bold);
        try {
            doc.insertString(doc.getLength(), run.toString(), style);
        } catch (BadLocationException ignored) {
            // ignore
        }
        run.setLength(0);
    }

    private void appendPlain(String text) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, Theme.TEXT);
        try {
            doc.insertString(doc.getLength(), text, style);
        } catch (BadLocationException ignored) {
            // ignore
        }
        pane.setCaretPosition(doc.getLength());
    }

    // ---- input forwarding ----------------------------------------------------

    private void handleKeyPressed(KeyEvent e) {
        if (toShell == null) {
            return;
        }
        if (e.isControlDown()) {
            try {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_C -> {
                        toShell.write(3); // SIGINT
                        toShell.flush();
                        e.consume();
                    }
                    case KeyEvent.VK_D -> {
                        toShell.write(4); // EOF
                        toShell.flush();
                        e.consume();
                    }
                    default -> {
                        // let other ctrl combos through to keyTyped
                    }
                }
            } catch (IOException ignored) {
                // shell closed
            }
        }
    }

    private void handleKeyTyped(KeyEvent e) {
        if (toShell == null) {
            return;
        }
        char c = e.getKeyChar();
        if (c == KeyEvent.CHAR_UNDEFINED) {
            return;
        }
        try {
            if (c == '\n') {
                toShell.write('\r'); // shells expect carriage return on Enter
            } else if (c == '\b') {
                toShell.write(127); // DEL
            } else {
                toShell.write(new String(new char[]{c}).getBytes(StandardCharsets.UTF_8));
            }
            toShell.flush();
        } catch (IOException ignored) {
            // shell closed
        }
    }

    /** Terminates the shell process (called when the tab/IDE closes). */
    public void dispose() {
        if (process != null) {
            process.destroy();
        }
    }
}
