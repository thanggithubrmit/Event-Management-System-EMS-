package com.group3.ems.services;

import com.group3.ems.models.Person;
import com.group3.ems.repositories.PersonRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author group3
**/
public class PersonService {

    private final PersonRepository personRepository;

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
        person.setId(0); // ensure insert path
        return personRepository.save(person);
    }

    public Person update(Person person) {
        if (person.getId() == 0) {
            throw new IllegalArgumentException("Cannot update person without id");
        }
        return personRepository.save(person);
    }

    public void delete(long id) {
        personRepository.delete(id);
    }
}

