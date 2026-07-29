package com.sms.service;

import com.sms.exception.ValidationException;
import com.sms.model.Student;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Stateless business-rule validation for domain objects. Pure and free of any
 * I/O so it is trivially unit-testable. Uniqueness checks that require the
 * database live in {@link StudentService}, not here.
 */
public class ValidationService {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    // 7-15 digits, optional leading '+'. Spaces/dashes should be stripped before validation.
    private static final Pattern PHONE = Pattern.compile("^\\+?\\d{7,15}$");
    private static final Pattern ROLL_NO = Pattern.compile("^[A-Za-z0-9\\-]{3,20}$");

    private static final BigDecimal MIN_GPA = new BigDecimal("0.00");
    private static final BigDecimal MAX_GPA = new BigDecimal("4.00");

    /**
     * Validates a student's business rules.
     *
     * @throws ValidationException if one or more rules fail; the exception
     *                             carries every error message.
     */
    public void validateStudent(Student s) {
        List<String> errors = new ArrayList<>();

        if (isBlank(s.rollNo()) || !ROLL_NO.matcher(s.rollNo()).matches()) {
            errors.add("Roll number must be 3-20 characters (letters, digits, hyphen).");
        }
        if (isBlank(s.firstName())) {
            errors.add("First name is required.");
        }
        if (isBlank(s.lastName())) {
            errors.add("Last name is required.");
        }
        if (isBlank(s.email()) || !EMAIL.matcher(s.email()).matches()) {
            errors.add("A valid email address is required.");
        }
        if (isBlank(s.phone()) || !PHONE.matcher(s.phone()).matches()) {
            errors.add("Phone must be 7-15 digits, optionally starting with '+'.");
        }
        if (s.gender() == null) {
            errors.add("Gender is required.");
        }
        validateDates(s, errors);
        validateGpa(s.gpa(), errors);

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private void validateDates(Student s, List<String> errors) {
        LocalDate today = LocalDate.now();
        if (s.enrollmentDate() == null) {
            errors.add("Enrollment date is required.");
        } else if (s.enrollmentDate().isAfter(today)) {
            errors.add("Enrollment date cannot be in the future.");
        }
        if (s.dob() != null) {
            if (s.dob().isAfter(today)) {
                errors.add("Date of birth cannot be in the future.");
            } else if (s.dob().isAfter(today.minusYears(10))) {
                errors.add("Student must be at least 10 years old.");
            }
        }
    }

    private void validateGpa(BigDecimal gpa, List<String> errors) {
        if (gpa == null) {
            return; // GPA is optional (nullable column)
        }
        if (gpa.compareTo(MIN_GPA) < 0 || gpa.compareTo(MAX_GPA) > 0) {
            errors.add("GPA must be between 0.00 and 4.00.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
