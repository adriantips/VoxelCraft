package com.minecraft.creator.ui;

import com.minecraft.creator.Theme;
import com.minecraft.creator.project.ModProject;

import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Left-hand project explorer: a {@link JTree} rooted at the mod project folder
 * showing {@code src/}, {@code resources/} and {@code build/}. Double-clicking a
 * {@code .java}/{@code .json} file opens it; a right-click context menu offers
 * file/package operations; a {@link WatchService} refreshes the tree when files
 * change outside the IDE.
 */
public final class FileTreePanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project"));
    private final Consumer<Path> openFile;
    private ModProject project;
    private Thread watchThread;
    private volatile boolean watching;
    private final Timer refreshDebounce;

    public FileTreePanel(Consumer<Path> openFile) {
        super(new BorderLayout());
        this.openFile = openFile != null ? openFile : p -> {
        };
        setBackground(Theme.SURFACE);

        tree.setBackground(Theme.SURFACE);
        tree.setForeground(Theme.TEXT);
        tree.setCellRenderer(new FileRenderer());
        tree.setRootVisible(true);
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybePopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybePopup(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openSelected();
                }
            }
        });

        refreshDebounce = new Timer(300, e -> refresh());
        refreshDebounce.setRepeats(false);

        add(new JScrollPane(tree), BorderLayout.CENTER);
    }

    public void setProject(ModProject project) {
        this.project = project;
        refresh();
        startWatcher();
    }

    /** Rebuilds the tree from disk, preserving the selected path's expansion. */
    public void refresh() {
        if (project == null) {
            tree.setModel(new DefaultTreeModel(new DefaultMutableTreeNode("No project")));
            return;
        }
        DefaultMutableTreeNode root = node(project.root);
        addChildren(root, project.root);
        tree.setModel(new DefaultTreeModel(root));
        expandRow0();
    }

    private void expandRow0() {
        for (int i = 0; i < Math.min(2, tree.getRowCount()); i++) {
            tree.expandRow(i);
        }
    }

    private static DefaultMutableTreeNode node(Path p) {
        return new DefaultMutableTreeNode(p);
    }

    private void addChildren(DefaultMutableTreeNode parent, Path dir) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        List<Path> entries = new ArrayList<>();
        try (var stream = Files.list(dir)) {
            stream.forEach(entries::add);
        } catch (IOException e) {
            return;
        }
        // Directories first, then files; alphabetical within each.
        entries.sort(Comparator.comparing((Path p) -> Files.isDirectory(p) ? 0 : 1)
                .thenComparing(p -> p.getFileName().toString().toLowerCase()));
        for (Path entry : entries) {
            DefaultMutableTreeNode child = node(entry);
            parent.add(child);
            if (Files.isDirectory(entry)) {
                addChildren(child, entry);
            }
        }
    }

    private Path selectedPath() {
        TreePath tp = tree.getSelectionPath();
        if (tp == null) {
            return project != null ? project.root : null;
        }
        Object obj = ((DefaultMutableTreeNode) tp.getLastPathComponent()).getUserObject();
        return obj instanceof Path p ? p : (project != null ? project.root : null);
    }

    /** The directory to act on: the selection itself if a folder, else its parent. */
    private Path selectedDir() {
        Path p = selectedPath();
        if (p == null) {
            return null;
        }
        return Files.isDirectory(p) ? p : p.getParent();
    }

    private void openSelected() {
        Path p = selectedPath();
        if (p != null && Files.isRegularFile(p)) {
            String name = p.getFileName().toString();
            if (name.endsWith(".java") || name.endsWith(".json") || name.endsWith(".gradle")
                    || name.endsWith(".txt") || name.endsWith(".md")) {
                openFile.accept(p);
            }
        }
    }

    // ---- context menu --------------------------------------------------------

    private void maybePopup(MouseEvent e) {
        if (!e.isPopupTrigger() || project == null) {
            return;
        }
        int row = tree.getClosestRowForLocation(e.getX(), e.getY());
        if (row >= 0) {
            tree.setSelectionRow(row);
        }
        contextMenu().show(tree, e.getX(), e.getY());
    }

    private JPopupMenu contextMenu() {
        JPopupMenu menu = new JPopupMenu();
        menu.add(item("New File", this::newFile));
        menu.add(item("New Class", this::newClass));
        menu.add(item("New Package", this::newPackage));
        menu.addSeparator();
        menu.add(item("Rename", this::rename));
        menu.add(item("Delete", this::delete));
        menu.addSeparator();
        menu.add(item("Reveal in Explorer", this::reveal));
        return menu;
    }

    private JMenuItem item(String label, Runnable action) {
        JMenuItem mi = new JMenuItem(label);
        mi.addActionListener(e -> action.run());
        return mi;
    }

    private void newFile() {
        Path dir = selectedDir();
        if (dir == null) {
            return;
        }
        String name = prompt("New file name:", "untitled.txt");
        if (name != null) {
            create(dir.resolve(name), "");
        }
    }

    private void newClass() {
        Path dir = selectedDir();
        if (dir == null) {
            return;
        }
        String name = prompt("New class name:", "MyClass");
        if (name == null) {
            return;
        }
        if (name.endsWith(".java")) {
            name = name.substring(0, name.length() - 5);
        }
        String pkg = packageFor(dir);
        StringBuilder body = new StringBuilder();
        if (!pkg.isEmpty()) {
            body.append("package ").append(pkg).append(";\n\n");
        }
        body.append("public class ").append(name).append(" {\n\n}\n");
        Path file = dir.resolve(name + ".java");
        create(file, body.toString());
        if (Files.exists(file)) {
            openFile.accept(file);
        }
    }

    private void newPackage() {
        Path src = project.srcMainJava();
        String pkg = prompt("New package (e.g. com.me.mymod):", packageFor(selectedDir()));
        if (pkg == null || pkg.isBlank()) {
            return;
        }
        Path dir = src.resolve(pkg.trim().replace('.', '/'));
        try {
            Files.createDirectories(dir);
            refresh();
        } catch (IOException e) {
            error("Could not create package: " + e.getMessage());
        }
    }

    private void rename() {
        Path p = selectedPath();
        if (p == null || p.equals(project.root)) {
            return;
        }
        String name = prompt("Rename to:", p.getFileName().toString());
        if (name == null || name.isBlank()) {
            return;
        }
        try {
            Files.move(p, p.resolveSibling(name));
            refresh();
        } catch (IOException e) {
            error("Could not rename: " + e.getMessage());
        }
    }

    private void delete() {
        Path p = selectedPath();
        if (p == null || p.equals(project.root)) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Delete " + p.getFileName() + "?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            deleteRecursively(p);
            refresh();
        } catch (IOException e) {
            error("Could not delete: " + e.getMessage());
        }
    }

    private void reveal() {
        Path dir = selectedDir();
        if (dir == null || !Desktop.isDesktopSupported()) {
            return;
        }
        try {
            Desktop.getDesktop().open(dir.toFile());
        } catch (IOException e) {
            error("Could not open: " + e.getMessage());
        }
    }

    // ---- helpers -------------------------------------------------------------

    /** Derives a package name from a directory under {@code src/main/java}. */
    private String packageFor(Path dir) {
        if (dir == null || project == null) {
            return "";
        }
        Path src = project.srcMainJava();
        if (dir.startsWith(src) && !dir.equals(src)) {
            return src.relativize(dir).toString().replace('\\', '/').replace('/', '.');
        }
        return "";
    }

    private void create(Path file, String content) {
        try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) {
                Files.writeString(file, content);
            }
            refresh();
        } catch (IOException e) {
            error("Could not create file: " + e.getMessage());
        }
    }

    private static void deleteRecursively(Path p) throws IOException {
        if (Files.isDirectory(p)) {
            try (var stream = Files.list(p)) {
                for (Path child : (Iterable<Path>) stream::iterator) {
                    deleteRecursively(child);
                }
            }
        }
        Files.deleteIfExists(p);
    }

    private String prompt(String message, String initial) {
        String s = JOptionPane.showInputDialog(this, message, initial);
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "File tree", JOptionPane.ERROR_MESSAGE);
    }

    // ---- watch service -------------------------------------------------------

    private void startWatcher() {
        watching = false;
        if (watchThread != null) {
            watchThread.interrupt();
        }
        if (project == null) {
            return;
        }
        watching = true;
        watchThread = new Thread(this::watchLoop, "filetree-watch");
        watchThread.setDaemon(true);
        watchThread.start();
    }

    private void watchLoop() {
        try (WatchService ws = project.root.getFileSystem().newWatchService()) {
            registerAll(project.root, ws);
            while (watching) {
                WatchKey key = ws.take();
                key.pollEvents();
                key.reset();
                SwingUtilities.invokeLater(refreshDebounce::restart);
            }
        } catch (IOException | InterruptedException ignored) {
            // watcher stopped
        }
    }

    private void registerAll(Path root, WatchService ws) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            for (Path dir : (Iterable<Path>) stream.filter(Files::isDirectory)::iterator) {
                try {
                    dir.register(ws, StandardWatchEventKinds.ENTRY_CREATE,
                            StandardWatchEventKinds.ENTRY_DELETE,
                            StandardWatchEventKinds.ENTRY_MODIFY);
                } catch (IOException ignored) {
                    // skip dirs we cannot watch
                }
            }
        }
    }

    /** Dark-theme renderer showing the file name (not the full path). */
    private static final class FileRenderer extends DefaultTreeCellRenderer {
        @Override
        public Component getTreeCellRendererComponent(JTree t, Object value, boolean sel,
                                                      boolean expanded, boolean leaf, int row,
                                                      boolean focus) {
            JLabel label = (JLabel) super.getTreeCellRendererComponent(
                    t, value, sel, expanded, leaf, row, focus);
            Object obj = ((DefaultMutableTreeNode) value).getUserObject();
            if (obj instanceof Path p) {
                label.setText(p.getFileName() == null ? p.toString() : p.getFileName().toString());
            }
            label.setForeground(sel ? Theme.BACKGROUND : Theme.TEXT);
            setBackgroundNonSelectionColor(Theme.SURFACE);
            setBackgroundSelectionColor(Theme.ACCENT);
            setTextNonSelectionColor(Theme.TEXT);
            return label;
        }
    }
}
