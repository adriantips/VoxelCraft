package com.minecraft.creator.emulator;

import com.minecraft.client.GameLauncher;
import com.minecraft.creator.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Hosts the in-editor game emulator. The emulator runs the <em>real</em> game in
 * a background thread inside this JVM (see {@link GameLauncher}); because the
 * project ships no JAWT/lwjgl3-awt bridge, the game draws into its own top-level
 * GLFW window rather than this panel's surface. This panel therefore shows the
 * session status and surfaces lifecycle controls; the live game appears in the
 * companion window.
 */
public final class EmulatorPanel extends JPanel {

    private final JLabel title = new JLabel("Emulator", SwingConstants.LEFT);
    private final JLabel status = new JLabel("Idle — press Run ▶ to launch the game with your mod.",
            SwingConstants.CENTER);
    private final Consumer<String> console;

    private GameLauncher.Session session;
    private Timer watchdog;
    private Runnable onStopped = () -> {
    };
    private Runnable onToggleExpand = () -> {
    };

    public EmulatorPanel(Consumer<String> console) {
        super(new BorderLayout());
        this.console = console != null ? console : s -> {
        };
        setBackground(Theme.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        title.setForeground(Theme.TEXT);
        title.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        header.add(title, BorderLayout.WEST);
        JLabel expandHint = new JLabel("double-click to expand  ");
        expandHint.setForeground(Color.decode("#808080"));
        header.add(expandHint, BorderLayout.EAST);
        header.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onToggleExpand.run();
                }
            }
        });

        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(Theme.BACKGROUND);
        status.setForeground(Theme.TEXT);
        center.add(status, new GridBagConstraints());

        add(header, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    /** Called when the session ends (for any reason) so the host can relayout. */
    public void setOnStopped(Runnable r) {
        this.onStopped = r != null ? r : () -> {
        };
    }

    /** Called when the header is double-clicked (toggle full/side-by-side). */
    public void setOnToggleExpand(Runnable r) {
        this.onToggleExpand = r != null ? r : () -> {
        };
    }

    public boolean isRunning() {
        return session != null && session.isRunning();
    }

    /**
     * Launches the game with the temp mods dir already prepared by the caller.
     * The game thread is created in {@code group} so the console can attribute
     * its output.
     */
    public void start(Path modsDir, int width, int height, long seed, ThreadGroup group) {
        if (isRunning()) {
            return;
        }
        setStatus("Launching emulator…");
        session = GameLauncher.launchEmbedded(modsDir, Math.max(640, width), Math.max(480, height),
                seed, group);
        watchdog = new Timer(250, e -> poll());
        watchdog.start();
    }

    private void poll() {
        if (session == null) {
            return;
        }
        if (session.isReady() && session.isRunning()) {
            setStatus("<html><center>Game running in the emulator window.<br>"
                    + "Edit your mod and press <b>Hot Reload</b> (Ctrl+Shift+H) to apply changes "
                    + "without restarting.</center></html>");
        }
        if (!session.isRunning()) {
            Throwable err = session.error();
            stopWatchdog();
            session = null;
            if (err != null) {
                setStatus("Emulator stopped after an error — see console.");
            } else {
                setStatus("Emulator stopped. Press Run ▶ to launch again.");
            }
            SwingUtilities.invokeLater(onStopped);
        }
    }

    /** Stops the game and waits briefly for the thread to finish. */
    public void stop() {
        stopWatchdog();
        if (session != null) {
            console.accept("[INFO] Stopping emulator…");
            session.stopAndJoin(2000);
            session = null;
        }
        setStatus("Emulator stopped. Press Run ▶ to launch again.");
    }

    private void stopWatchdog() {
        if (watchdog != null) {
            watchdog.stop();
            watchdog = null;
        }
    }

    private void setStatus(String text) {
        SwingUtilities.invokeLater(() -> status.setText(text));
    }
}
