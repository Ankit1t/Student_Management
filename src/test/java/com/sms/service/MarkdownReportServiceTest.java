package com.sms.service;

import com.sms.model.Gender;
import com.sms.model.Student;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkdownReportServiceTest {

    private final MarkdownReportService service = new MarkdownReportService();

    @Test
    @DisplayName("Average GPA divides only by students that have a GPA")
    void averageGpaIgnoresNulls() {
        List<Student> students = List.of(
                student("STU-1", "Amy", "A", "amy@u.edu", Gender.FEMALE, new BigDecimal("4.00")),
                student("STU-2", "Ben", "B", "ben@u.edu", Gender.MALE, new BigDecimal("2.00")),
                student("STU-3", "Cid", "C", "cid@u.edu", Gender.MALE, null));

        String md = service.generateSummary(students);

        // Average of 4.00 and 2.00 is 3.00 (the null GPA must be excluded).
        assertTrue(md.contains("**Average GPA:** 3.00"), () -> "Report was:\n" + md);
        assertTrue(md.contains("**Total Registered Students:** 3"));
        assertTrue(md.contains("**Students With Recorded GPA:** 2"));
    }

    @Test
    @DisplayName("Empty list produces a report with an N/A average and no records")
    void emptyListHandled() {
        String md = service.generateSummary(List.of());
        assertTrue(md.contains("**Total Registered Students:** 0"));
        assertTrue(md.contains("**Average GPA:** N/A"));
        assertTrue(md.contains("_No student records available._"));
    }

    @Test
    @DisplayName("Pipe characters in data are escaped so the table is not broken")
    void pipeCharactersEscaped() {
        Student tricky = student("STU-9", "Ev|il", "Name", "ev@u.edu",
                Gender.OTHER, new BigDecimal("3.10"));
        String md = service.generateSummary(List.of(tricky));
        assertTrue(md.contains("Ev\\|il Name"), () -> "Report was:\n" + md);
    }

    @Test
    @DisplayName("Report renders one table row per student")
    void tableRowPerStudent() {
        List<Student> students = List.of(
                student("STU-1", "Amy", "A", "amy@u.edu", Gender.FEMALE, new BigDecimal("4.00")),
                student("STU-2", "Ben", "B", "ben@u.edu", Gender.MALE, new BigDecimal("2.00")));

        String md = service.generateSummary(students);
        long dataRows = md.lines()
                .filter(l -> l.startsWith("|") && (l.contains("STU-1") || l.contains("STU-2")))
                .count();
        assertEquals(2, dataRows);
    }

    @Test
    @DisplayName("exportToFile writes the generated content to disk")
    void exportWritesFile(@TempDir Path tempDir) throws IOException {
        Path target = tempDir.resolve("nested").resolve("report.md");
        List<Student> students = List.of(
                student("STU-1", "Amy", "A", "amy@u.edu", Gender.FEMALE, new BigDecimal("3.50")));

        Path written = service.exportToFile(students, target);

        assertTrue(Files.exists(written));
        String content = Files.readString(written);
        assertFalse(content.isBlank());
        assertTrue(content.contains("Student Management System - Summary Report"));
        assertTrue(content.contains("STU-1"));
    }

    private Student student(String rollNo, String first, String last, String email,
                            Gender gender, BigDecimal gpa) {
        return new Student(1, rollNo, first, last, email, "1234567890",
                LocalDate.of(2000, 1, 1), gender, LocalDate.of(2022, 9, 1), gpa);
    }
}
