package com.sms.service;

import com.sms.dal.AuditDAO;
import com.sms.dal.StudentDAO;
import com.sms.dal.UserDAO;

/**
 * Minimal, hand-rolled dependency wiring. Constructs the DAO and service
 * graph once and exposes ready-to-use service instances. Avoids pulling in a
 * full DI framework, in keeping with the lightweight design goal.
 */
public final class ServiceRegistry {

    private final ValidationService validationService;
    private final AuditService auditService;
    private final StudentService studentService;
    private final AuthService authService;
    private final MarkdownReportService reportService;

    public ServiceRegistry() {
        StudentDAO studentDAO = new StudentDAO();
        UserDAO userDAO = new UserDAO();
        AuditDAO auditDAO = new AuditDAO();

        this.validationService = new ValidationService();
        this.auditService = new AuditService(auditDAO);
        this.studentService = new StudentService(studentDAO, validationService, auditService);
        this.authService = new AuthService(userDAO, auditService);
        this.reportService = new MarkdownReportService();
    }

    public ValidationService validation() {
        return validationService;
    }

    public AuditService audit() {
        return auditService;
    }

    public StudentService students() {
        return studentService;
    }

    public AuthService auth() {
        return authService;
    }

    public MarkdownReportService reports() {
        return reportService;
    }
}
