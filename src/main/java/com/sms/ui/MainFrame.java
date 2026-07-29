package com.sms.ui;

import com.sms.model.AuditAction;
import com.sms.model.Student;
import com.sms.model.User;
import com.sms.service.ServiceRegistry;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Primary application window: a searchable, sortable table of students with
 * add/edit/delete and Markdown export. Every database interaction is executed
 * off the Event Dispatch Thread via {@link SwingWorkers}, so the UI stays
 * responsive at all times.
 *
 * <p>This class contains no SQL and no JDBC imports - it talks only to the
 * service layer, honouring the presentation/service/data separation.
 */
public class MainFrame extends JFrame {

    private final transient ServiceRegistry services;
    private final transient User currentUser;

    private final StudentTableModel tableModel = new StudentTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField(24);
    private final JLabel statusLabel = new JLabel("Ready");

    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Delete");

    public MainFrame(ServiceRegistry services, User currentUser) {
        super("Student Management System");
        this.services = services;
        this.currentUser = currentUser;

        buildUi();
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 520));
        setLocationRelativeTo(null);

        reload();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.PAGE_START);
        add(buildTable(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.PAGE_END);
        updateSelectionButtons();
    }

    private JPanel buildHeader() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        JButton addButton = new JButton("Add");
        JButton refreshButton = new JButton("Refresh");
        JButton exportButton = new JButton("Export .md");

        addButton.addActionListener(e -> openAddDialog());
        editButton.addActionListener(e -> openEditDialog());
        deleteButton.addActionListener(e -> deleteSelected());
        refreshButton.addActionListener(e -> {
            searchField.setText("");
            reload();
        });
        exportButton.addActionListener(e -> exportReport());

        toolBar.add(addButton);
        toolBar.add(editButton);
        toolBar.add(deleteButton);
        toolBar.addSeparator();
        toolBar.add(refreshButton);
        toolBar.add(exportButton);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> doSearch());
        searchField.addActionListener(e -> doSearch());
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);

        JLabel userLabel = new JLabel(
                "Signed in as " + currentUser.username() + " (" + currentUser.role() + ")   ");
        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        userPanel.add(userLabel);
        userPanel.add(logoutButton);

        JPanel top = new JPanel(new BorderLayout());
        top.add(toolBar, BorderLayout.LINE_START);
        top.add(userPanel, BorderLayout.LINE_END);

        JPanel header = new JPanel(new BorderLayout());
        header.add(top, BorderLayout.PAGE_START);
        header.add(searchPanel, BorderLayout.PAGE_END);
        header.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        return header;
    }

    private JScrollPane buildTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setRowHeight(24);
        table.getSelectionModel().addListSelectionListener(e -> updateSelectionButtons());
        return new JScrollPane(table);
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusLabel.setHorizontalAlignment(SwingConstants.LEADING);
        bar.add(statusLabel, BorderLayout.CENTER);
        return bar;
    }

    // ---------------------------------------------------------------------
    // Data operations (all async)
    // ---------------------------------------------------------------------

    private void reload() {
        setStatus("Loading students...");
        SwingWorkers.run(
                services.students()::findAll,
                this::onStudentsLoaded,
                this::onError);
    }

    private void doSearch() {
        String term = searchField.getText().trim();
        setStatus(term.isEmpty() ? "Loading students..." : "Searching for '" + term + "'...");
        SwingWorkers.run(
                () -> services.students().search(term),
                this::onStudentsLoaded,
                this::onError);
    }

    private void onStudentsLoaded(List<Student> students) {
        tableModel.setStudents(students);
        updateSelectionButtons();
        setStatus(students.size() + " student(s) loaded");
    }

    private void openAddDialog() {
        StudentDialog dialog = new StudentDialog(this, null, this::persist);
        dialog.setVisible(true);
    }

    private void openEditDialog() {
        Student selected = selectedStudent();
        if (selected == null) {
            return;
        }
        StudentDialog dialog = new StudentDialog(this, selected, this::persist);
        dialog.setVisible(true);
    }

    /** Save handler shared by add and edit; runs the persist off the EDT. */
    private void persist(Student student, StudentDialog dialog) {
        boolean isNew = student.studentId() == null;
        String actor = currentUser.username();
        SwingWorkers.run(
                () -> isNew
                        ? services.students().create(student, actor)
                        : services.students().update(student, actor),
                saved -> {
                    dialog.close();
                    setStatus((isNew ? "Created " : "Updated ") + saved.rollNo());
                    reload();
                },
                err -> dialog.showError(Dialogs.friendlyMessage(err)));
    }

    private void deleteSelected() {
        Student selected = selectedStudent();
        if (selected == null) {
            return;
        }
        boolean ok = Dialogs.confirm(this, "Delete Student",
                "Delete " + selected.fullName() + " (" + selected.rollNo() + ")?\nThis cannot be undone.");
        if (!ok) {
            return;
        }
        setStatus("Deleting " + selected.rollNo() + "...");
        String actor = currentUser.username();
        SwingWorkers.run(
                () -> {
                    services.students().delete(selected.studentId(), actor);
                    return selected;
                },
                deleted -> {
                    setStatus("Deleted " + deleted.rollNo());
                    reload();
                },
                this::onError);
    }

    private void exportReport() {
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setDialogTitle("Export Markdown Report");
        chooser.setSelectedFile(new File("student_summary_report.md"));
        if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        setStatus("Exporting report...");
        String actor = currentUser.username();
        SwingWorkers.run(
                () -> {
                    List<Student> all = services.students().findAll();
                    Path written;
                    try {
                        written = services.reports().exportToFile(all, target);
                    } catch (IOException e) {
                        throw new UncheckedIOException("Failed to write report: " + e.getMessage(), e);
                    }
                    services.audit().recordStandalone(actor, AuditAction.EXPORT, "Report", null,
                            "Exported " + all.size() + " students to " + written);
                    return written;
                },
                written -> {
                    setStatus("Exported report to " + written);
                    Dialogs.info(this, "Export complete", "Report written to:\n" + written);
                },
                err -> {
                    setStatus("Export failed");
                    Dialogs.error(this, "Export failed", Dialogs.friendlyMessage(err));
                });
    }

    private void logout() {
        LoginFrame login = new LoginFrame(services);
        login.setVisible(true);
        dispose();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private Student selectedStudent() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return tableModel.getStudentAt(table.convertRowIndexToModel(viewRow));
    }

    private void updateSelectionButtons() {
        boolean hasSelection = table.getSelectedRow() >= 0;
        editButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
    }

    private void onError(Throwable t) {
        setStatus("Error");
        Dialogs.error(this, "Operation failed", Dialogs.friendlyMessage(t));
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }
}
