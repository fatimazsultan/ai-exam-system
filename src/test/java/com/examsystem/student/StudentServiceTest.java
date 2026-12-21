package com.examsystem.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StudentServiceTest {

    private StudentService service;

    @BeforeEach
    void setUp() {
        service = new StudentService();
    }

    @Test
    void shouldRegisterAndFindStudent() {
        service.register(new Student("S1", "Ayesha", "ayesha@giki.edu.pk"));

        assertTrue(service.exists("S1"));
        assertEquals("Ayesha", service.find("S1").orElseThrow().name());
        assertEquals(1, service.count());
    }

    @Test
    void shouldRejectDuplicateRegistration() {
        service.register(new Student("S1", "Ayesha", "a@giki.edu.pk"));

        assertThrows(IllegalArgumentException.class,
                () -> service.register(new Student("S1", "Other", "o@giki.edu.pk")));
    }

    @Test
    void shouldReturnEmptyForUnknownStudent() {
        assertFalse(service.exists("missing"));
        assertTrue(service.find("missing").isEmpty());
    }

    @Test
    void shouldRejectBlankFields() {
        assertThrows(IllegalArgumentException.class, () -> new Student(" ", "Name", "e@x.com"));
        assertThrows(IllegalArgumentException.class, () -> new Student("S1", "", "e@x.com"));
    }
}
