package com.minecraft.creator;

import com.minecraft.creator.build.JarPackager;
import com.minecraft.creator.build.ModCompiler;
import com.minecraft.creator.console.ConsolePanel;
import com.minecraft.creator.console.ConsoleStream;
import com.minecraft.creator.emulator.EmulatorPanel;
import com.minecraft.creator.project.ModProject;
import com.minecraft.creator.settings.Settings;
import com.minecraft.creator.settings.SettingsDialog;
import com.minecraft.creator.terminal.TerminalPanel;
import com.minecraft.creator.ui.AboutDialog;
import com.minecraft.creator.ui.ApiReferencePanel;
import com.minecraft.creator.ui.EditorPanel;
import com.minecraft.creator.ui.FileTreePanel;
import com.minecraft.creator.ui.ProblemsPanel;
import com.minecraft.creator.wizard.NewModWizard;
import com.minecraft.mod.ModLoader;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Top-level IDE window for the Minecraft Mod Creator. Wires the file tree, code
 * editor, console / terminal / problems panels, the embedded game emulator and
 * the compile/package pipeline together behind a menu bar and toolbar.
 */
public final class ModCreatorApp extends JFrame {

    private final Settings settings = Settings.load();

    private final ConsolePanel console = new ConsolePanel();
    private final ProblemsPanel problems = new ProblemsPanel();
    private final EditorPanel editor = new EditorPanel();
    private final FileTreePanel fileTree;
    private final EmulatorPanel emulator;
    private final JTabbedPane bottomTabs = new JTabbedPane();
    private final JTabbedPane terminalTabs = new JTabbedPane();
    private final List<TerminalPanel> terminals = new ArrayList<>();

    // Layout containers.
    private JPanel editorHost;
    private JSplitPane outerSplit;
    private JSplitPane innerSplit;
    private boolean fileTreeVisible = true;
    private boolean bottomVisible = true;

    // Status bar.
    private final JLabel statusLabel = new JLabel("Ready");
    private final JProgressBar progressBar = new JProgressBar();

    // Toolbar run/stop state.
    private JButton runButton;
    private JMenuItem openOutputItem;

    // Emulator layout mode.
    private enum EmuLayout { NONE, SIDE, FULL }

    private EmuLayout emuLayout = EmuLayout.NONE;

    // Console routing: the game runs in this group so its stdout reaches us.
    private final ThreadGroup gameGroup = new ThreadGroup("mc-game");
    private Path tempModsDir;

    private ModProject project;
    private long seed = 210L; // village near spawn — a friendly default test world

    public ModCreatorApp() {
        super("Minecraft Mod Creator");
        this.fileTree = new FileTreePanel(editor::openFile);
        this.emulator = new EmulatorPanel(console::append);

        Theme.applyGlobal();
        installConsoleRedirect();
        try {
            tempModsDir = Files.createTempDirectory("mc-emulator-mods");
            tempModsDir.toFile().deleteOnExit();
        } catch (IOException e) {
            tempModsDir = Path.of(System.getProperty("java.io.tmpdir"), "mc-emulator-mods");
        }

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1280, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BACKGROUND);

        setJMenuBar(buildMenuBar());
        add(buildToolbar(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        editor.setFontSize(settings.editorFontSize);
        problems.setOpenCallback((file, line) -> editor.gotoLine(file.toPath(), line));
        bindFontShortcuts();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }
        });

        console.append("[INFO] Minecraft Mod Creator ready. File → New Mod… to begin.");
    }

    // ---- UI construction -----------------------------------------------------

    private void installConsoleRedirect() {
        System.setOut(new ConsoleStream(System.out, gameGroup, console::append));
        System.setErr(new ConsoleStream(System.err, gameGroup, console::append));
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("File");
        file.add(menuItem("New Mod…", null, this::newMod));
        file.add(menuItem("Open Mod…", null, this::openMod));
        file.addSeparator();
        file.add(menuItem("Save", ctrl(KeyEvent.VK_S), this::save));
        file.add(menuItem("Save All", ctrlShift(KeyEvent.VK_S), e -> editor.saveAll()));
        file.add(menuItem("Settings…", null, this::openSettings));
        file.addSeparator();
        file.add(menuItem("Close Mod", null, this::closeMod));
        file.add(menuItem("Exit", null, e -> shutdown()));
        bar.add(file);

        JMenu run = new JMenu("Run");
        run.add(menuItem("Run / Play", ctrl(KeyEvent.VK_R), this::run));
        run.add(menuItem("Stop", ctrlShift(KeyEvent.VK_R), this::stop));
        run.add(menuItem("Hot Reload", ctrlShift(KeyEvent.VK_H), this::hotReload));
        bar.add(run);

        JMenu build = new JMenu("Build");
        build.add(menuItem("Compile Mod", ctrl(KeyEvent.VK_B), this::compileMod));
        openOutputItem = menuItem("Open Output Folder", null, this::openOutputFolder);
        openOutputItem.setEnabled(false);
        build.add(openOutputItem);
        bar.add(build);

        JMenu view = new JMenu("View");
        view.add(menuItem("Toggle File Tree", null, e -> toggleFileTree()));
        view.add(menuItem("Toggle Console", null, e -> toggleBottom()));
        view.add(menuItem("Toggle Terminal", null, e -> selectBottomTab("Terminal")));
        view.addSeparator();
        view.add(menuItem("Increase Font Size", ctrl(KeyEvent.VK_PLUS), e -> editor.adjustFontSize(1)));
        view.add(menuItem("Decrease Font Size", ctrl(KeyEvent.VK_MINUS), e -> editor.adjustFontSize(-1)));
        bar.add(view);

        JMenu help = new JMenu("Help");
        help.add(menuItem("Mod API Reference", null, e -> showApiReference()));
        help.add(menuItem("About", null, e -> new AboutDialog(this).setVisible(true)));
        bar.add(help);

        return bar;
    }

    private JToolBar buildToolbar() {
        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(Theme.SURFACE);
        tb.add(toolButton("New File", e -> newFileInTree()));
        tb.add(toolButton("Open", e -> openMod(null)));
        tb.add(toolButton("Save", e -> save(null)));
        tb.add(toolButton("Save All", e -> editor.saveAll()));
        tb.addSeparator();
        runButton = toolButton("Run ▶", this::run);
        runButton.setOpaque(true);
        runButton.setBackground(Theme.RUN_GREEN);
        tb.add(runButton);
        tb.add(toolButton("Stop ■", this::stop));
        tb.add(toolButton("Hot Reload ⟳", this::hotReload));
        tb.addSeparator();
        tb.add(toolButton("Compile ⚙", this::compileMod));
        tb.add(toolButton("Open Output", this::openOutputFolder));
        return tb;
    }

    private Component buildCenter() {
        editorHost = new JPanel(new BorderLayout());
        editorHost.setBackground(Theme.BACKGROUND);
        editorHost.add(editor, BorderLayout.CENTER);

        bottomTabs.setBackground(Theme.SURFACE);
        bottomTabs.addTab("Console", console);
        bottomTabs.addTab("Terminal", buildTerminalArea());
        bottomTabs.addTab("Problems", problems);

        innerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorHost, bottomTabs);
        innerSplit.setResizeWeight(1.0);
        innerSplit.setDividerLocation(560);
        innerSplit.setBorder(null);

        outerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, fileTree, innerSplit);
        outerSplit.setDividerLocation(220);
        outerSplit.setBorder(null);

        emulator.setOnStopped(() -> {
            showEditorOnly();
            updateRunButton(false);
        });
        emulator.setOnToggleExpand(this::toggleEmulatorExpand);
        return outerSplit;
    }

    private Component buildTerminalArea() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.SURFACE);
        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(Theme.SURFACE);
        JButton add = new JButton("+");
        add.setToolTipText("New terminal");
        add.addActionListener(e -> newTerminal());
        bar.add(add);
        panel.add(bar, BorderLayout.NORTH);
        panel.add(terminalTabs, BorderLayout.CENTER);
        return panel;
    }

    private Component buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        statusLabel.setForeground(Theme.TEXT);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(200, 16));
        bar.add(statusLabel, BorderLayout.WEST);
        JPanel east = new JPanel();
        east.setOpaque(false);
        east.add(progressBar);
        bar.add(east, BorderLayout.EAST);
        return bar;
    }

    // ---- actions: project ----------------------------------------------------

    private void newMod(ActionEvent e) {
        NewModWizard wizard = new NewModWizard(this);
        wizard.setVisible(true);
        if (wizard.created() != null) {
            openProject(wizard.created());
            console.append("[INFO] Created mod '" + wizard.created().modId + "'.");
        }
    }

    private void openMod(ActionEvent e) {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Open mod project folder");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            openProject(ModProject.open(fc.getSelectedFile().toPath()));
        }
    }

    private void openProject(ModProject p) {
        this.project = p;
        setTitle("Minecraft Mod Creator — " + p.name);
        fileTree.setProject(p);
        if (terminals.isEmpty()) {
            newTerminal();
        }
        // Open the entry source if we can locate it.
        if (p.entryClass != null) {
            Path java = p.srcMainJava().resolve(p.entryClass.replace('.', '/') + ".java");
            if (Files.exists(java)) {
                editor.openFile(java);
            }
        }
        console.append("[INFO] Opened " + p.root);
    }

    private void closeMod(ActionEvent e) {
        if (emulator.isRunning()) {
            stop(null);
        }
        project = null;
        setTitle("Minecraft Mod Creator");
        fileTree.setProject(null);
        console.append("[INFO] Closed mod.");
    }

    private void openSettings(ActionEvent e) {
        new SettingsDialog(this, settings, () -> editor.setFontSize(settings.editorFontSize))
                .setVisible(true);
    }

    private void save(ActionEvent e) {
        editor.saveActive();
        if (settings.autoReloadOnSave && emulator.isRunning()) {
            hotReload(null);
        }
    }

    private void newFileInTree() {
        if (project == null) {
            warn("Open or create a mod first.");
            return;
        }
        selectBottomTab(null);
        // Delegate to the tree's own context action surface.
        console.append("[INFO] Use the file tree's right-click menu to add files.");
    }

    // ---- actions: compile / build -------------------------------------------

    private void compileMod(ActionEvent e) {
        if (!requireProject()) {
            return;
        }
        if (settings.autoSaveOnRun) {
            editor.saveAll();
        }
        compileAsync(() -> {
            try {
                JarPackager.Result r = JarPackager.packageJar(project, settings);
                String size = String.format("%.1f KB", r.sizeBytes() / 1024.0);
                String dest = r.copiedTo() != null ? r.copiedTo().getParent().toString() : "(not copied)";
                console.append("[Build] " + r.jar().getFileName() + " → " + dest + " (" + size + ")");
                if (r.copiedTo() != null) {
                    openOutputItem.setEnabled(true);
                }
            } catch (IOException ex) {
                console.append("[ERROR] Packaging failed: " + ex.getMessage());
            }
        });
    }

    /** Compiles on a worker thread, populating the Problems panel, then runs {@code onSuccess}. */
    private void compileAsync(Runnable onSuccess) {
        showProgress("Compiling…");
        new Thread(() -> {
            StringWriter messages = new StringWriter();
            ModCompiler.Result result = ModCompiler.compile(project, settings, messages);
            SwingUtilities.invokeLater(() -> {
                hideProgress();
                problems.setDiagnostics(result.diagnostics());
                String out = messages.toString().trim();
                if (!out.isEmpty()) {
                    console.append(out);
                }
                if (result.success()) {
                    console.append("[INFO] Compiled " + result.fileCount() + " file(s).");
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                } else {
                    long errors = result.diagnostics().stream()
                            .filter(d -> d.getKind() == javax.tools.Diagnostic.Kind.ERROR).count();
                    console.append("[ERROR] Compilation failed (" + errors + " error(s)).");
                    selectBottomTab("Problems");
                }
            });
        }, "mod-compile").start();
    }

    private void openOutputFolder(ActionEvent e) {
        try {
            Path dir = Path.of(settings.modsOutputPath);
            if (Files.exists(dir) && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile());
            } else {
                warn("Output folder does not exist yet: " + dir);
            }
        } catch (IOException ex) {
            warn("Could not open output folder: " + ex.getMessage());
        }
    }

    // ---- actions: emulator ---------------------------------------------------

    private void run(ActionEvent e) {
        if (!requireProject()) {
            return;
        }
        if (emulator.isRunning()) {
            console.append("[WARN] Emulator already running.");
            return;
        }
        if (settings.autoSaveOnRun) {
            editor.saveAll();
        }
        compileAsync(this::launchEmulator);
    }

    private void launchEmulator() {
        try {
            Path jar = buildJarOnly();
            Path dest = tempModsDir.resolve(jar.getFileName());
            Files.copy(jar, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            showSideBySide();
            emulator.start(tempModsDir, 960, 600, seed, gameGroup);
            updateRunButton(true);
            console.append("[INFO] Emulator launched. The game opens in its own window.");
        } catch (IOException ex) {
            console.append("[ERROR] Could not launch emulator: " + ex.getMessage());
        }
    }

    private void stop(ActionEvent e) {
        if (!emulator.isRunning()) {
            return;
        }
        emulator.stop();
        showEditorOnly();
        updateRunButton(false);
    }

    private void hotReload(ActionEvent e) {
        if (!requireProject()) {
            return;
        }
        if (!emulator.isRunning()) {
            console.append("[WARN] Start the emulator (Run ▶) before hot reloading.");
            return;
        }
        if (settings.autoSaveOnRun) {
            editor.saveAll();
        }
        compileAsync(() -> {
            try {
                Path jar = buildJarOnly();
                Path dest = tempModsDir.resolve(jar.getFileName());
                ModLoader.stageReload(jar, dest);
                ModLoader.requestHotReload();
                console.append("[INFO] Hot reload requested…");
            } catch (IOException ex) {
                console.append("[ERROR] Hot reload failed: " + ex.getMessage());
            }
        });
    }

    /** Packages the mod into its build-dir jar without copying to the mods output. */
    private Path buildJarOnly() throws IOException {
        String saved = settings.modsOutputPath;
        settings.modsOutputPath = "";
        try {
            return JarPackager.packageJar(project, settings).jar();
        } finally {
            settings.modsOutputPath = saved;
        }
    }

    // ---- layout --------------------------------------------------------------

    private void showEditorOnly() {
        emuLayout = EmuLayout.NONE;
        editorHost.removeAll();
        editorHost.add(editor, BorderLayout.CENTER);
        editorHost.revalidate();
        editorHost.repaint();
    }

    private void showSideBySide() {
        emuLayout = EmuLayout.SIDE;
        editorHost.removeAll();
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editor, emulator);
        sp.setResizeWeight(0.4);
        sp.setBorder(null);
        editorHost.add(sp, BorderLayout.CENTER);
        editorHost.revalidate();
        editorHost.repaint();
        SwingUtilities.invokeLater(() -> sp.setDividerLocation(0.4));
    }

    private void showFullEmulator() {
        emuLayout = EmuLayout.FULL;
        editorHost.removeAll();
        editorHost.add(emulator, BorderLayout.CENTER);
        editorHost.revalidate();
        editorHost.repaint();
    }

    private void toggleEmulatorExpand() {
        if (emuLayout == EmuLayout.SIDE) {
            showFullEmulator();
        } else if (emuLayout == EmuLayout.FULL) {
            showSideBySide();
        }
    }

    private void toggleFileTree() {
        fileTreeVisible = !fileTreeVisible;
        fileTree.setVisible(fileTreeVisible);
        outerSplit.setDividerLocation(fileTreeVisible ? 220 : 0);
        outerSplit.revalidate();
    }

    private void toggleBottom() {
        bottomVisible = !bottomVisible;
        bottomTabs.setVisible(bottomVisible);
        innerSplit.setDividerLocation(bottomVisible ? 560 : innerSplit.getHeight());
        innerSplit.revalidate();
    }

    private void selectBottomTab(String title) {
        if (!bottomVisible) {
            toggleBottom();
        }
        if (title != null) {
            for (int i = 0; i < bottomTabs.getTabCount(); i++) {
                if (bottomTabs.getTitleAt(i).equals(title)) {
                    bottomTabs.setSelectedIndex(i);
                    return;
                }
            }
        }
    }

    private void newTerminal() {
        Path dir = project != null ? project.root : Path.of(System.getProperty("user.home"));
        TerminalPanel term = new TerminalPanel(dir);
        terminals.add(term);
        terminalTabs.addTab("Terminal " + terminals.size(), term);
        terminalTabs.setSelectedComponent(term);
        selectBottomTab("Terminal");
    }

    /** Font +/- on the focused window (Ctrl+= and Ctrl+- as well as the menu keys). */
    private void bindFontShortcuts() {
        javax.swing.JComponent root = getRootPane();
        var im = root.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        var am = root.getActionMap();
        im.put(ctrl(KeyEvent.VK_EQUALS), "fontUp");
        im.put(ctrl(KeyEvent.VK_MINUS), "fontDown");
        am.put("fontUp", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                editor.adjustFontSize(1);
            }
        });
        am.put("fontDown", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                editor.adjustFontSize(-1);
            }
        });
    }

    private void showApiReference() {
        // Reuse the editor tabbed pane area is non-trivial; show as a dialog-free tab.
        JFrame ref = new JFrame("Mod API Reference");
        ref.add(new ApiReferencePanel());
        ref.setSize(640, 720);
        ref.setLocationRelativeTo(this);
        ref.setVisible(true);
    }

    // ---- status bar ----------------------------------------------------------

    private void showProgress(String label) {
        statusLabel.setText(label);
        progressBar.setIndeterminate(true);
        progressBar.setVisible(true);
    }

    private void hideProgress() {
        progressBar.setIndeterminate(false);
        progressBar.setVisible(false);
        statusLabel.setText("Ready");
    }

    private void updateRunButton(boolean running) {
        if (runButton != null) {
            runButton.setBackground(running ? Theme.RUN_RED : Theme.RUN_GREEN);
            runButton.setText(running ? "Running ■" : "Run ▶");
        }
    }

    // ---- helpers -------------------------------------------------------------

    private boolean requireProject() {
        if (project == null) {
            warn("Open or create a mod first (File → New Mod…).");
            return false;
        }
        return true;
    }

    private void warn(String message) {
        console.append("[WARN] " + message);
        statusLabel.setText(message);
    }

    private void shutdown() {
        if (emulator.isRunning()) {
            emulator.stop();
        }
        for (TerminalPanel t : terminals) {
            t.dispose();
        }
        dispose();
        System.exit(0);
    }

    private JMenuItem menuItem(String label, KeyStroke accel, Consumer<ActionEvent> action) {
        JMenuItem mi = new JMenuItem(label);
        if (accel != null) {
            mi.setAccelerator(accel);
        }
        mi.addActionListener(action::accept);
        return mi;
    }

    private JButton toolButton(String label, Consumer<ActionEvent> action) {
        JButton b = new JButton(label);
        b.setFocusable(false);
        b.addActionListener(action::accept);
        return b;
    }

    private static KeyStroke ctrl(int key) {
        return KeyStroke.getKeyStroke(key, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());
    }

    private static KeyStroke ctrlShift(int key) {
        return KeyStroke.getKeyStroke(key, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()
                | java.awt.event.InputEvent.SHIFT_DOWN_MASK);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // default L&F is fine
        }
        SwingUtilities.invokeLater(() -> new ModCreatorApp().setVisible(true));
    }
}
