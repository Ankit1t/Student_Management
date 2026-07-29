package com.sms.service;

import com.sms.dal.Db;
import com.sms.dal.StudentDAO;
import com.sms.exception.ValidationException;
import com.sms.model.AuditAction;
import com.sms.model.Student;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * Business operations for students. Coordinates validation, uniqueness
 * enforcement, persistence and audit logging. Each mutating operation runs in
 * a single transaction so the student change and its audit record commit or
 * roll back together.
 */
public class StudentService {

    private static final Logger log = LoggerFactory.getLogger(StudentService.class);
    private static final String ENTITY = "Student";

    private final StudentDAO studentDAO;
    private final ValidationService validationService;
    private final AuditService auditService;

    public StudentService(StudentDAO studentDAO,
                          ValidationService validationService,
                          AuditService auditService) {
        this.studentDAO = studentDAO;
        this.validationService = validationService;
        this.auditService = auditService;
    }

    public Student create(Student student, String actor) {
        validationService.validateStudent(student);

        return Db.inTransaction(conn -> {
            if (studentDAO.existsByRollNo(conn, student.rollNo(), null)) {
                throw new ValidationException("Roll number '" + student.rollNo() + "' is already in use.");
            }
            if (studentDAO.existsByEmail(conn, student.email(), null)) {
                throw new ValidationException("Email '" + student.email() + "' is already in use.");
            }
            Student saved = studentDAO.insert(conn, student);
            auditService.record(conn, actor, AuditAction.CREATE, ENTITY, saved.studentId(),
                    "Created student " + saved.rollNo() + " (" + saved.fullName() + ")");
            log.info("Student created: id={} roll={}", saved.studentId(), saved.rollNo());
            return saved;
        });
    }

    public Student update(Student student, String actor) {
        if (student.studentId() == null) {
            throw new ValidationException("Cannot update a student without an id.");
        }
        validationService.validateStudent(student);

        return Db.inTransaction(conn -> {
            if (studentDAO.existsByRollNo(conn, student.rollNo(), student.studentId())) {
                throw new ValidationException("Roll number '" + student.rollNo() + "' is already in use.");
            }
            if (studentDAO.existsByEmail(conn, student.email(), student.studentId())) {
                throw new ValidationException("Email '" + student.email() + "' is already in use.");
            }
            boolean updated = studentDAO.update(conn, student);
            if (!updated) {
                throw new ValidationException("Student with id " + student.studentId() + " no longer exists.");
            }
            auditService.record(conn, actor, AuditAction.UPDATE, ENTITY, student.studentId(),
                    "Updated student " + student.rollNo() + " (" + student.fullName() + ")");
            log.info("Student updated: id={} roll={}", student.studentId(), student.rollNo());
            return student;
        });
    }

    public void delete(int studentId, String actor) {
        Db.inTransaction(conn -> {
            Optional<Student> existing = studentDAO.findById(conn, studentId);
            if (existing.isEmpty()) {
                throw new ValidationException("Student with id " + studentId + " no longer exists.");
            }
            studentDAO.deleteById(conn, studentId);
            Student s = existing.get();
            auditService.record(conn, actor, AuditAction.DELETE, ENTITY, studentId,
                    "Deleted student " + s.rollNo() + " (" + s.fullName() + ")");
            log.info("Student deleted: id={} roll={}", studentId, s.rollNo());
            return null;
        });
    }

    public Optional<Student> findById(int studentId) {
        return Db.readOnly(conn -> studentDAO.findById(conn, studentId));
    }

    public Optional<Student> findByRollNo(String rollNo) {
        return Db.readOnly(conn -> studentDAO.findByRollNo(conn, rollNo));
    }

    public List<Student> findAll() {
        return Db.readOnly(studentDAO::findAll);
    }

    public List<Student> search(String term) {
        if (term == null || term.isBlank()) {
            return findAll();
        }
        return Db.readOnly(conn -> studentDAO.search(conn, term.trim()));
    }

    public long count() {
        return Db.readOnly(studentDAO::count);
    }
}
