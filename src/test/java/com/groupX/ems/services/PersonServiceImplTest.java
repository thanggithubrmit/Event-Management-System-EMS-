package com.groupX.ems.services;

import com.groupX.ems.models.Person;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.repositories.PersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PersonServiceImplTest {

    private PersonService service;

    @BeforeEach
    void setup() {
        // Uses real DB through PersonRepository. Ensure DatabaseConnection is configured.
        service = new PersonService(new PersonRepository());
    }

    @Test
    void logAllUsers() {
        List<Person> people = service.getAll();
        System.out.printf("getAll returned %d users%n", people.size());
        people.forEach(p -> System.out.printf(
                "getAll -> Person[id=%d, name=%s, role=%s, email=%s, phone=%s]%n",
                p.getId(), p.getFullName(), p.getRole(), p.getEmail(), p.getPhone()));
        assertFalse(people.isEmpty(), "Users list should not be empty");
    }

   
}

