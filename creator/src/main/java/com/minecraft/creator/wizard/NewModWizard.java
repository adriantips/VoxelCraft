package com.minecraft.creator.wizard;

import com.minecraft.creator.Theme;
import com.minecraft.creator.project.ModProject;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Three-step New Mod wizard: identity, location and template. On Finish it lays
 * out the standard project on disk (sources, {@code mod.json}, {@code build.gradle})
 * from {@link ModTemplates} and exposes the created {@link ModProject}.
 */
public final class NewModWizard extends JDialog {

    private final CardLayout cards = new CardLayout();
    private final JPanel deck = new JPanel(cards);
    private int step = 0;

    // Step 1 — identity.
    private final JTextField nameField = new JTextField(24);
    private final JTextField idField = new JTextField(24);
    private final JTextField versionField = new JTextField("1.0.0", 24);
    private final JTextField authorField = new JTextField(24);
    private final JTextField descriptionField = new JTextField(24);
    private boolean idEditedByUser;

    // Step 2 — location.
    private final JTextField outputField = new JTextField(28);

    // Step 3 — template.
    private final ButtonGroup templateGroup = new ButtonGroup();
    private ModTemplates.Template template = ModTemplates.Template.BLANK;

    private final JButton backButton = new JButton("Back");
    private final JButton nextButton = new JButton("Next");
    private final JButton finishButton = new JButton("Finish");

    private ModProject created;

    public NewModWizard(Frame owner) {
        super(owner, "New Mod", true);
        setSize(560, 420);
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        deck.setBackground(Theme.BACKGROUND);
        deck.add(stepIdentity(), "0");
        deck.add(stepLocation(), "1");
        deck.add(stepTemplate(), "2");
        add(deck, BorderLayout.CENTER);
        add(buttons(), BorderLayout.SOUTH);

        wireIdAutofill();
        showStep(0);
    }

    /** The project created on Finish, or null if cancelled. */
    public ModProject created() {
        return created;
    }

    // ---- steps ---------------------------------------------------------------

    private JPanel stepIdentity() {
        JPanel p = form("Step 1 — Mod info");
        addRow(p, 1, "Mod name:", nameField);
        addRow(p, 2, "Mod ID:", idField);
        addRow(p, 3, "Version:", versionField);
        addRow(p, 4, "Author:", authorField);
        addRow(p, 5, "Description:", descriptionField);
        return p;
    }

    private JPanel stepLocation() {
        JPanel p = form("Step 2 — Location");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.setOpaque(false);
        row.add(outputField);
        JButton browse = new JButton("Browse…");
        browse.addActionListener(e -> chooseFolder());
        row.add(browse);
        addRow(p, 1, "Output folder:", row);
        JLabel hint = new JLabel("A folder <output>/<modId>/ will be created here.");
        hint.setForeground(Theme.TEXT);
        GridBagConstraints c = gbc(0, 2);
        c.gridwidth = 2;
        p.add(hint, c);
        return p;
    }

    private JPanel stepTemplate() {
        JPanel p = form("Step 3 — Template");
        int row = 1;
        for (ModTemplates.Template t : ModTemplates.Template.values()) {
            JRadioButton rb = new JRadioButton(t.label, t == ModTemplates.Template.BLANK);
            rb.setOpaque(false);
            rb.setForeground(Theme.TEXT);
            rb.addActionListener(e -> template = t);
            templateGroup.add(rb);
            GridBagConstraints c = gbc(0, row++);
            c.gridwidth = 2;
            p.add(rb, c);
        }
        return p;
    }

    // ---- buttons / navigation ------------------------------------------------

    private JPanel buttons() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        bar.setBackground(Theme.SURFACE);
        backButton.addActionListener(e -> showStep(step - 1));
        nextButton.addActionListener(e -> showStep(step + 1));
        finishButton.addActionListener(e -> finish());
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        bar.add(cancel);
        bar.add(backButton);
        bar.add(nextButton);
        bar.add(finishButton);
        return bar;
    }

    private void showStep(int s) {
        if (s < 0 || s > 2) {
            return;
        }
        if (s == 1 && outputField.getText().isBlank()) {
            outputField.setText(System.getProperty("user.home"));
        }
        step = s;
        cards.show(deck, Integer.toString(s));
        backButton.setEnabled(s > 0);
        nextButton.setEnabled(s < 2);
        finishButton.setEnabled(s == 2);
    }

    private void chooseFolder() {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (!outputField.getText().isBlank()) {
            fc.setCurrentDirectory(Path.of(outputField.getText()).toFile());
        }
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            outputField.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private void wireIdAutofill() {
        idField.getDocument().addDocumentListener(new SimpleDoc(() -> {
            if (idField.isFocusOwner()) {
                idEditedByUser = true;
            }
        }));
        nameField.getDocument().addDocumentListener(new SimpleDoc(() -> {
            if (!idEditedByUser) {
                idField.setText(toModId(nameField.getText()));
            }
        }));
    }

    static String toModId(String name) {
        String s = name == null ? "" : name.toLowerCase().trim();
        s = s.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "my_mod" : s;
    }

    // ---- finish: scaffold the project ---------------------------------------

    private void finish() {
        String name = nameField.getText().isBlank() ? "My Mod" : nameField.getText().trim();
        String id = idField.getText().isBlank() ? toModId(name) : idField.getText().trim();
        String version = versionField.getText().isBlank() ? "1.0.0" : versionField.getText().trim();
        String author = authorField.getText().trim();
        String description = descriptionField.getText().trim();
        if (outputField.getText().isBlank()) {
            javax.swing.JOptionPane.showMessageDialog(this, "Choose an output folder.",
                    "New Mod", javax.swing.JOptionPane.WARNING_MESSAGE);
            showStep(1);
            return;
        }
        try {
            Path root = scaffold(Path.of(outputField.getText()), name, id, version,
                    author, description, template);
            created = ModProject.open(root);
            dispose();
        } catch (IOException e) {
            javax.swing.JOptionPane.showMessageDialog(this, "Could not create project: "
                    + e.getMessage(), "New Mod", javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Writes the standard project layout under {@code <output>/<modId>/} and
     * returns the project root.
     */
    public static Path scaffold(Path output, String name, String id, String version,
                                String author, String description,
                                ModTemplates.Template template) throws IOException {
        ModTemplates.Generated g = ModTemplates.generate(name, id, version, author,
                description, template);
        Path root = output.resolve(id);
        Files.createDirectories(root);

        Path java = root.resolve(g.javaRelPath());
        Files.createDirectories(java.getParent());
        Files.writeString(java, g.javaSource());

        Path modJson = root.resolve("resources/META-INF/mod.json");
        Files.createDirectories(modJson.getParent());
        Files.writeString(modJson, g.modJson());

        Files.writeString(root.resolve("build.gradle"), buildGradle(id, version));
        Files.createDirectories(root.resolve("build"));
        return root;
    }

    private static String buildGradle(String id, String version) {
        return """
                // Standalone build for the '%ID%' mod. The IDE compiles the mod
                // in-memory; this file lets you also build it from the command line.
                plugins { id 'java' }

                group = 'mod'
                version = '%VERSION%'

                java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }

                repositories { mavenCentral() }

                dependencies {
                    // Point this at your game jar so the mod API resolves.
                    compileOnly files('libs/minecraft-classic.jar')
                }

                sourceSets.main.java.srcDirs = ['src/main/java']
                sourceSets.main.resources.srcDirs = ['resources']
                """
                .replace("%ID%", id)
                .replace("%VERSION%", version);
    }

    // ---- small form helpers --------------------------------------------------

    private JPanel form(String heading) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BACKGROUND);
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel h = new JLabel(heading);
        h.setForeground(Theme.ACCENT);
        h.setFont(h.getFont().deriveFont(java.awt.Font.BOLD, 15f));
        GridBagConstraints c = gbc(0, 0);
        c.gridwidth = 2;
        c.insets = new Insets(0, 4, 12, 4);
        p.add(h, c);
        return p;
    }

    private void addRow(JPanel p, int row, String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setForeground(Theme.TEXT);
        p.add(l, gbc(0, row));
        p.add(field, gbc(1, row));
    }

    private GridBagConstraints gbc(int x, int y) { // NOPMD - shared form layout helper
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 4);
        return c;
    }

    private record SimpleDoc(Runnable onChange) implements DocumentListener {
        @Override
        public void insertUpdate(DocumentEvent e) {
            onChange.run();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            onChange.run();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            onChange.run();
        }
    }
}
