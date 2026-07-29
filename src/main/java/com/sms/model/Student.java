package com.sms.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Immutable domain model for a student.
 *
 * <p>The compact constructor performs only cheap, always-true structural
 * invariants (null / blank guards). Richer business validation (formats,
 * ranges, uniqueness) lives in the service layer so that DAO reads never
 * fail on legacy data and validation rules can evolve independently.
 */
public record Student(
        Integer studentId,
        String rollNo,
        String firstName,
        String lastName,
        String email,
        String phone,
        LocalDate dob,
        Gender gender,
        LocalDate enrollmentDate,
        BigDecimal gpa
) {
    public Student {
        rollNo = requireText(rollNo, "Roll number");
        firstName = requireText(firstName, "First name");
        lastName = requireText(lastName, "Last name");
        email = requireText(email, "Email");
        phone = requireText(phone, "Phone");
        if (gender == null) {
            throw new IllegalArgumentException("Gender is required");
        }
        if (enrollmentDate == null) {
            throw new IllegalArgumentException("Enrollment date is required");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty");
        }
        return value.trim();
    }

    /** Convenience accessor combining first and last name. */
    public String fullName() {
        return firstName + " " + lastName;
    }

    /**
     * Returns a copy of this student with the given generated id applied.
     * Used by the DAO after an insert.
     */
    public Student withId(Integer id) {
        return new Student(id, rollNo, firstName, lastName, email, phone,
                dob, gender, enrollmentDate, gpa);
    }
}
