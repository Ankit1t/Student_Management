package com.sms.service;

import com.sms.exception.ValidationException;
import com.sms.model.Gender;
import com.sms.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidationServiceTest {

    private ValidationService validator;

    @BeforeEach
    void setUp() {
        validator = new ValidationService();
    }

    @Test
    @DisplayName("A fully valid student passes validation")
    void validStudentPasses() {
        Student s = validStudent();
        assertDoesNotThrow(() -> validator.validateStudent(s));
    }

    @Test
    @DisplayName("GPA above 4.00 is rejected")
    void gpaTooHighRejected() {
        Student s = validStudentWithGpa(new BigDecimal("4.50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> validator.validateStudent(s));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("GPA")));
    }

    @Test
    @DisplayName("Null GPA is allowed (optional field)")
    void nullGpaAllowed() {
        Student s = validStudentWithGpa(null);
        assertDoesNotThrow(() -> validator.validateStudent(s));
    }

    @Test
    @DisplayName("Invalid email format is rejected")
    void invalidEmailRejected() {
        Student s = new Student(null, "STU-100", "Jane", "Doe",
                "not-an-email", "1234567890", null, Gender.FEMALE,
                LocalDate.now(), new BigDecimal("3.50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> validator.validateStudent(s));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.toLowerCase().contains("email")));
    }

    @Test
    @DisplayName("Phone with letters is rejected")
    void invalidPhoneRejected() {
        Student s = new Student(null, "STU-100", "Jane", "Doe",
                "jane@uni.edu", "12ab", null, Gender.FEMALE,
                LocalDate.now(), new BigDecimal("3.50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> validator.validateStudent(s));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.toLowerCase().contains("phone")));
    }

    @Test
    @DisplayName("Future enrollment date is rejected")
    void futureEnrollmentRejected() {
        Student s = new Student(null, "STU-100", "Jane", "Doe",
                "jane@uni.edu", "1234567890", null, Gender.FEMALE,
                LocalDate.now().plusDays(1), new BigDecimal("3.50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> validator.validateStudent(s));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.toLowerCase().contains("enrollment")));
    }

    @Test
    @DisplayName("Student younger than 10 years is rejected")
    void tooYoungRejected() {
        Student s = new Student(null, "STU-100", "Jane", "Doe",
                "jane@uni.edu", "1234567890", LocalDate.now().minusYears(5),
                Gender.FEMALE, LocalDate.now(), new BigDecimal("3.50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> validator.validateStudent(s));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("10 years")));
    }

    @Test
    @DisplayName("A too-short roll number is rejected")
    void shortRollNoRejected() {
        Student s = new Student(null, "AB", "Jane", "Doe",
                "jane@uni.edu", "1234567890", null, Gender.FEMALE,
                LocalDate.now(), new BigDecimal("3.50"));
        ValidationException ex = assertThrows(ValidationException.class,
                () -> validator.validateStudent(s));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.toLowerCase().contains("roll")));
    }

    // --- helpers ---

    private Student validStudent() {
        return validStudentWithGpa(new BigDecimal("3.75"));
    }

    private Student validStudentWithGpa(BigDecimal gpa) {
        return new Student(
                null, "STU-1001", "Jane", "Doe",
                "jane.doe@university.edu", "+11234567890",
                LocalDate.of(2000, 5, 15), Gender.FEMALE,
                LocalDate.of(2022, 9, 1), gpa);
    }
}
