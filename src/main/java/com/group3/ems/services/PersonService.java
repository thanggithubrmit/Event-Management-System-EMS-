package com.group3.ems.services;

import com.group3.ems.models.Person;
import com.group3.ems.repositories.PersonRepository;
import com.group3.ems.utils.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author group3
**/
public class PersonService {

    private final PersonRepository personRepository;
    private static final LocalDate MIN_DOB = LocalDate.of(1900, 1, 1);

    public PersonService(PersonRepository personRepository) {
        this.personRepository = Objects.requireNonNull(personRepository);
    }

    public Optional<Person> getById(long id) {
        return personRepository.findById(id);
    }

    public Optional<Person> getByUsername(String username) {
        return personRepository.findByUsername(username);
    }

    public List<Person> getAll() {
        return personRepository.findAll();
    }

    public Person create(Person person) {
        validatePerson(person);
        person.setId(0); // ensure insert path
        return personRepository.save(person);
    }

    public Person update(Person person) {
        if (person.getId() == 0) {
            throw new IllegalArgumentException("Cannot update person without id");
        }
        validatePerson(person);
        return personRepository.save(person);
    }

    public void delete(long id) {
        personRepository.delete(id);
    }

    private void validatePerson(Person p) {
        if (p == null) {
            throw validationFailed("person", "is required");
        }
        ValidationUtil.requireLengthBetween("fullName", p.getFullName(), 1, 200);

        LocalDate dob = p.getDob();
        if (dob != null) {
            if (dob.isAfter(LocalDate.now())) {
                throw validationFailed("dateOfBirth", "must not be in the future");
            }
            if (dob.isBefore(MIN_DOB)) {
                throw validationFailed("dateOfBirth", "must be on or after " + MIN_DOB);
            }
        }

        String email = ValidationUtil.requireNonBlank("email", p.getEmail());
        if (!ValidationUtil.isValidEmail(email)) {
            throw validationFailed("email", "is not valid");
        }

        String username = ValidationUtil.requireNonBlank("username", p.getUsername());
        if (!ValidationUtil.isValidUsername(username)) {
            throw validationFailed("username", "must be 3-50 characters and contain only letters, numbers, or underscore");
        }

        String phone = p.getPhone() != null ? p.getPhone().trim() : "";
        if (!phone.isBlank() && !ValidationUtil.isValidPhone(phone)) {
            throw validationFailed("phone", "is not valid");
        }
    }

    private IllegalArgumentException validationFailed(String field, String message) {
        return new IllegalArgumentException("Validation failed: " + field + " - " + message);
    }
}

