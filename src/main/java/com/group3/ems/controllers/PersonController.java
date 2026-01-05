package com.group3.ems.controllers;

/**
 * @author group3
 */


import com.group3.ems.models.Person;
import com.group3.ems.services.PersonService;

import java.util.List;
import java.util.Optional;

public class PersonController {

    private final PersonService personService;

    public PersonController(PersonService personService) {
        this.personService = personService;
    }

    public Optional<Person> loadUserDetails(long id) {
        return personService.getById(id);
    }

    public List<Person> getListUsers() {
        return personService.getAll();
    }

    public Person createUser(Person person) {
        return personService.create(person);
    }

    public Person updateUser(Person person) {
        return personService.update(person);
    }

    public void deleteUser(long id) {
        personService.delete(id);
    }
}

