package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Person;
import com.group3.ems.models.enums.Role;
import com.group3.ems.repositories.PersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PersonServiceImplTest {

    private PersonService service;

    @BeforeEach
    void setup() {
        // Unit test: use a stub repository (no DB/network).
        service = new PersonService(new PersonRepository() {
            @Override
            public List<Person> findAll() {
                return List.of(new Person(
                        1L,
                        "Test User",
                        LocalDate.of(2000, 1, 1),
                        "test@example.com",
                        "000",
                        "testuser",
                        "hash",
                        Role.ATTENDEE
                ));
            }
        });
    }

    @Test
    void logAllUsers() {
        List<Person> people = service.getAll();
        assertFalse(people.isEmpty(), "Users list should not be empty");
    }

    @Test
    void getAll_returnsExpectedUser() {
        List<Person> people = service.getAll();
        assertEquals(1, people.size());
        assertEquals("Test User", people.get(0).getFullName());
    }
}

