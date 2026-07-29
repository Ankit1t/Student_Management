package com.sms.dal;

import com.sms.model.Gender;
import com.sms.model.Student;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC data access for {@link Student}. Every method:
 * <ul>
 *   <li>uses {@link PreparedStatement} with bound parameters (no string
 *       concatenation, so no SQL injection),</li>
 *   <li>accepts the {@link Connection} from the caller so the service layer
 *       owns the transaction boundary,</li>
 *   <li>returns domain objects, never a raw {@link ResultSet}.</li>
 * </ul>
 */
public class StudentDAO {

    private static final String COLUMNS =
            "student_id, roll_no, first_name, last_name, email, phone, dob, gender, enrollment_date, gpa";

    public Student insert(Connection conn, Student student) throws SQLException {
        final String sql = """
                INSERT INTO students
                    (roll_no, first_name, last_name, email, phone, dob, gender, enrollment_date, gpa)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindStudent(stmt, student);
            int affected = stmt.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Insert of student affected 0 rows");
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return student.withId(keys.getInt(1));
                }
            }
        }
        throw new SQLException("Creating student failed, no generated id returned");
    }

    public boolean update(Connection conn, Student student) throws SQLException {
        if (student.studentId() == null) {
            throw new IllegalArgumentException("Cannot update a student without an id");
        }
        final String sql = """
                UPDATE students SET
                    roll_no = ?, first_name = ?, last_name = ?, email = ?, phone = ?,
                    dob = ?, gender = ?, enrollment_date = ?, gpa = ?
                WHERE student_id = ?
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            bindStudent(stmt, student);
            stmt.setInt(10, student.studentId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deleteById(Connection conn, int studentId) throws SQLException {
        final String sql = "DELETE FROM students WHERE student_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            return stmt.executeUpdate() > 0;
        }
    }

    public Optional<Student> findById(Connection conn, int studentId) throws SQLException {
        final String sql = "SELECT " + COLUMNS + " FROM students WHERE student_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Student> findByRollNo(Connection conn, String rollNo) throws SQLException {
        final String sql = "SELECT " + COLUMNS + " FROM students WHERE roll_no = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, rollNo);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<Student> findAll(Connection conn) throws SQLException {
        final String sql = "SELECT " + COLUMNS + " FROM students ORDER BY student_id DESC";
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return mapAll(rs);
        }
    }

    /**
     * Case-insensitive search across roll number, name and email.
     * The term is bound as a parameter, so wildcard characters supplied by a
     * user are treated as literal search text (still injection-safe).
     */
    public List<Student> search(Connection conn, String term) throws SQLException {
        final String sql = "SELECT " + COLUMNS + """
                 FROM students
                 WHERE roll_no LIKE ?
                    OR first_name LIKE ?
                    OR last_name LIKE ?
                    OR email LIKE ?
                 ORDER BY student_id DESC
                """;
        String like = "%" + term + "%";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) {
                stmt.setString(i, like);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    /** True if another row already uses {@code rollNo}, ignoring {@code excludeId} (may be null). */
    public boolean existsByRollNo(Connection conn, String rollNo, Integer excludeId) throws SQLException {
        return existsByField(conn, "roll_no", rollNo, excludeId);
    }

    /** True if another row already uses {@code email}, ignoring {@code excludeId} (may be null). */
    public boolean existsByEmail(Connection conn, String email, Integer excludeId) throws SQLException {
        return existsByField(conn, "email", email, excludeId);
    }

    private boolean existsByField(Connection conn, String column, String value, Integer excludeId)
            throws SQLException {
        // 'column' is a fixed literal chosen internally, never user input.
        final String sql = "SELECT 1 FROM students WHERE " + column + " = ? AND (? IS NULL OR student_id <> ?) LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, value);
            if (excludeId == null) {
                stmt.setNull(2, java.sql.Types.INTEGER);
                stmt.setNull(3, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(2, excludeId);
                stmt.setInt(3, excludeId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long count(Connection conn) throws SQLException {
        final String sql = "SELECT COUNT(*) FROM students";
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    // ---------------------------------------------------------------------
    // Mapping helpers
    // ---------------------------------------------------------------------

    private void bindStudent(PreparedStatement stmt, Student s) throws SQLException {
        stmt.setString(1, s.rollNo());
        stmt.setString(2, s.firstName());
        stmt.setString(3, s.lastName());
        stmt.setString(4, s.email());
        stmt.setString(5, s.phone());
        if (s.dob() != null) {
            stmt.setDate(6, Date.valueOf(s.dob()));
        } else {
            stmt.setNull(6, java.sql.Types.DATE);
        }
        stmt.setString(7, s.gender().code());
        stmt.setDate(8, Date.valueOf(s.enrollmentDate()));
        if (s.gpa() != null) {
            stmt.setBigDecimal(9, s.gpa());
        } else {
            stmt.setNull(9, java.sql.Types.DECIMAL);
        }
    }

    private List<Student> mapAll(ResultSet rs) throws SQLException {
        List<Student> list = new ArrayList<>();
        while (rs.next()) {
            list.add(map(rs));
        }
        return list;
    }

    private Student map(ResultSet rs) throws SQLException {
        Date dob = rs.getDate("dob");
        return new Student(
                rs.getInt("student_id"),
                rs.getString("roll_no"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getString("phone"),
                dob != null ? dob.toLocalDate() : null,
                Gender.fromCode(rs.getString("gender")),
                rs.getDate("enrollment_date").toLocalDate(),
                rs.getBigDecimal("gpa")
        );
    }
}
