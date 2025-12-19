package com.groupX.ems.services;

import com.groupX.ems.models.Person;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.repositories.PersonRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author 13
 */
public class UserService {

    private final PersonRepository personRepository;

    public UserService(PersonRepository personRepository) {
        this.personRepository = Objects.requireNonNull(personRepository);
    }

    public Optional<Person> findById(long id) {
        return personRepository.findById(id);
    }

    public Optional<Person> findByUsername(String username) {
        return personRepository.findByUsername(username);
    }

    public List<Person> findAll() {
        return personRepository.findAll();
    }

    public List<Person> findAllByRole(Role role) {
        return personRepository.findAllByRole(role);
    }

    public Person save(Person person) {
        return personRepository.save(person);
    }

    public void delete(long id) {
        personRepository.delete(id);
    }
}

