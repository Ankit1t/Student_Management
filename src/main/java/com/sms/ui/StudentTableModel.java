package com.sms.ui;

import com.sms.model.Student;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only {@link javax.swing.table.TableModel} backed by an in-memory list of
 * {@link Student} records. Editing happens through the dedicated dialog, so no
 * cell is directly editable here.
 */
public class StudentTableModel extends AbstractTableModel {

    private static final String[] COLUMNS =
            {"ID", "Roll No", "Name", "Email", "Phone", "Gender", "Enrolled", "GPA"};

    private final transient List<Student> students = new ArrayList<>();

    public void setStudents(List<Student> data) {
        students.clear();
        if (data != null) {
            students.addAll(data);
        }
        fireTableDataChanged();
    }

    public Student getStudentAt(int rowIndex) {
        return students.get(rowIndex);
    }

    public boolean isEmpty() {
        return students.isEmpty();
    }

    @Override
    public int getRowCount() {
        return students.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 0 -> Integer.class;
            case 7 -> BigDecimal.class;
            default -> String.class;
        };
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Student s = students.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> s.studentId();
            case 1 -> s.rollNo();
            case 2 -> s.fullName();
            case 3 -> s.email();
            case 4 -> s.phone();
            case 5 -> s.gender().label();
            case 6 -> s.enrollmentDate().toString();
            case 7 -> s.gpa();
            default -> "";
        };
    }
}
