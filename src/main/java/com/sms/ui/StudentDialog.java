package com.sms.ui;

import com.sms.model.Gender;
import com.sms.model.Student;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Modal add/edit form for a {@link Student}. The dialog only collects and parses
 * input; persistence and business validation are delegated to a
 * {@link SaveHandler} supplied by the caller (the frame), which runs
 * asynchronously. On success the handler calls {@link #close()}; on failure it
 * calls {@link #showError(String)} and {@link #setBusy(boolean)}.
 */
public class StudentDialog extends JDialog {

    /** Callback invoked when the user submits a well-formed student. */
    @FunctionalInterface
    public interface SaveHandler {
        void onSave(Student student, StudentDialog dialog);
    }

    private final JTextField rollNoField = new JTextField(20);
    private final JTextField firstNameField = new JTextField(20);
    private final JTextField lastNameField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField dobField = new JTextField(20);
    private final JComboBox<Gender> genderCombo = new JComboBox<>(Gender.values());
    private final JTextField enrollmentField = new JTextField(20);
    private final JTextField gpaField = new JTextField(20);
    private final JLabel errorLabel = new JLabel(" ");

    private final JButton saveButton = new JButton("Save");
    private final JButton cancelButton = new JButton("Cancel");

    private final Integer existingId;
    private final SaveHandler saveHandler;

    public StudentDialog(Frame owner, Student existing, SaveHandler saveHandler) {
        super(owner, existing == null ? "Add Student" : "Edit Student", true);
        this.existingId = existing != null ? existing.studentId() : null;
        this.saveHandler = saveHandler;

        buildUi();
        if (existing != null) {
            populate(existing);
        } else {
            enrollmentField.setText(LocalDate.now().toString());
            genderCombo.setSelectedItem(Gender.MALE);
        }

        pack();
        setMinimumSize(new Dimension(420, getHeight()));
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addRow(form, gc, row++, "Roll No *", rollNoField);
        addRow(form, gc, row++, "First Name *", firstNameField);
        addRow(form, gc, row++, "Last Name *", lastNameField);
        addRow(form, gc, row++, "Email *", emailField);
        addRow(form, gc, row++, "Phone *", phoneField);
        addRow(form, gc, row++, "Date of Birth", dobField);
        addRow(form, gc, row++, "Gender *", genderCombo);
        addRow(form, gc, row++, "Enrollment Date *", enrollmentField);
        addRow(form, gc, row++, "GPA (0.00-4.00)", gpaField);

        dobField.setToolTipText("Optional. Format: yyyy-MM-dd");
        enrollmentField.setToolTipText("Required. Format: yyyy-MM-dd");
        gpaField.setToolTipText("Optional. A number between 0.00 and 4.00");

        errorLabel.setForeground(new Color(0xC0392B));
        JPanel errorPanel = new JPanel(new BorderLayout());
        errorPanel.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 16));
        errorPanel.add(errorLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.LINE_AXIS));
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancelButton);
        buttons.add(Box.createRigidArea(new Dimension(8, 0)));
        buttons.add(saveButton);

        saveButton.addActionListener(e -> onSave());
        cancelButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(saveButton);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(errorPanel, BorderLayout.PAGE_START);
        add(buttons, BorderLayout.PAGE_END);
    }

    private void addRow(JPanel panel, GridBagConstraints gc, int row, String label, JComponent field) {
        gc.gridx = 0;
        gc.gridy = row;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(label), gc);

        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, gc);
    }

    private void populate(Student s) {
        rollNoField.setText(s.rollNo());
        firstNameField.setText(s.firstName());
        lastNameField.setText(s.lastName());
        emailField.setText(s.email());
        phoneField.setText(s.phone());
        dobField.setText(s.dob() != null ? s.dob().toString() : "");
        genderCombo.setSelectedItem(s.gender());
        enrollmentField.setText(s.enrollmentDate().toString());
        gpaField.setText(s.gpa() != null ? s.gpa().toPlainString() : "");
    }

    private void onSave() {
        clearError();
        Student student;
        try {
            student = buildStudent();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }
        setBusy(true);
        saveHandler.onSave(student, this);
    }

    private Student buildStudent() {
        String rollNo = rollNoField.getText().trim();
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        Gender gender = (Gender) genderCombo.getSelectedItem();
        LocalDate dob = parseOptionalDate(dobField.getText(), "Date of birth");
        LocalDate enrollment = parseRequiredDate(enrollmentField.getText(), "Enrollment date");
        BigDecimal gpa = parseOptionalGpa(gpaField.getText());

        // The Student record enforces required-field/null invariants and will
        // throw IllegalArgumentException with a readable message if violated.
        return new Student(existingId, rollNo, firstName, lastName, email, phone,
                dob, gender, enrollment, gpa);
    }

    private LocalDate parseRequiredDate(String text, String field) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(field + " is required (yyyy-MM-dd).");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(field + " must be in yyyy-MM-dd format.");
        }
    }

    private LocalDate parseOptionalDate(String text, String field) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(field + " must be in yyyy-MM-dd format.");
        }
    }

    private BigDecimal parseOptionalGpa(String text) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("GPA must be a number between 0.00 and 4.00.");
        }
    }

    // --- callbacks used by the async save handler ---

    public void showError(String message) {
        errorLabel.setText("<html>" + message.replace("\n", "<br>") + "</html>");
        setBusy(false);
        pack();
    }

    private void clearError() {
        errorLabel.setText(" ");
    }

    public void setBusy(boolean busy) {
        saveButton.setEnabled(!busy);
        cancelButton.setEnabled(!busy);
        setCursor(busy
                ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR)
                : java.awt.Cursor.getDefaultCursor());
    }

    /** Called by the save handler after a successful persist. */
    public void close() {
        dispose();
    }
}
