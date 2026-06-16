package com.minecraft.creator.ui;

import com.minecraft.creator.Theme;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.io.File;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Problems table populated from the last compile's diagnostics. Each row is a
 * severity, message and {@code File:Line}; clicking a row jumps to that location
 * via the registered open callback.
 */
public final class ProblemsPanel extends javax.swing.JPanel {

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Severity", "Message", "File:Line"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final List<File> rowFiles = new java.util.ArrayList<>();
    private final List<Integer> rowLines = new java.util.ArrayList<>();
    private BiConsumer<File, Integer> openCallback = (f, l) -> {
    };

    public ProblemsPanel() {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        table.setBackground(Theme.BACKGROUND);
        table.setForeground(Theme.TEXT);
        table.setGridColor(Theme.BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(20);
        table.getColumnModel().getColumn(0).setMaxWidth(90);
        table.getColumnModel().getColumn(0).setCellRenderer(new SeverityRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0 && row < rowFiles.size() && rowFiles.get(row) != null) {
                    openCallback.accept(rowFiles.get(row), rowLines.get(row));
                }
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void setOpenCallback(BiConsumer<File, Integer> cb) {
        this.openCallback = cb;
    }

    public void clear() {
        model.setRowCount(0);
        rowFiles.clear();
        rowLines.clear();
    }

    /** Replaces the table contents from a fresh compile result. */
    public void setDiagnostics(List<Diagnostic<? extends JavaFileObject>> diagnostics) {
        clear();
        for (Diagnostic<? extends JavaFileObject> d : diagnostics) {
            String severity = switch (d.getKind()) {
                case ERROR -> "ERROR";
                case WARNING, MANDATORY_WARNING -> "WARN";
                default -> "INFO";
            };
            File file = d.getSource() != null ? new File(d.getSource().toUri()) : null;
            int line = (int) d.getLineNumber();
            String loc = file != null ? file.getName() + ":" + line : "";
            model.addRow(new Object[]{severity, d.getMessage(null), loc});
            rowFiles.add(file);
            rowLines.add(line);
        }
    }

    public int problemCount() {
        return model.getRowCount();
    }

    /** Colours the severity cell red / amber / blue. */
    private static final class SeverityRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            String s = String.valueOf(value);
            Color color = switch (s) {
                case "ERROR" -> Theme.ERROR;
                case "WARN" -> Theme.WARN;
                default -> Theme.ACCENT;
            };
            c.setForeground(color);
            return c;
        }
    }
}
