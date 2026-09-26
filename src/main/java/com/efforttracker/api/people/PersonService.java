package com.efforttracker.api.people;

import com.efforttracker.api.common.exception.ConflictException;
import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.people.dto.PersonCreateRequest;
import com.efforttracker.api.people.dto.PersonResponse;
import com.efforttracker.api.people.dto.PersonUpdateRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PersonService {

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;

    public PersonService(PersonRepository personRepository, PasswordEncoder passwordEncoder) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<PersonResponse> list() {
        return personRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PersonResponse getById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public PersonResponse create(PersonCreateRequest request) {
        if (personRepository.findByEmailIgnoreCase(request.email()).isPresent()) {
            throw new ConflictException("A person with email '" + request.email() + "' already exists");
        }
        Person person = new Person();
        person.setFullName(request.fullName());
        person.setEmail(request.email());
        person.setPasswordHash(passwordEncoder.encode(request.password()));
        person.setRole(request.role());
        person.setActive(true);
        return toResponse(personRepository.save(person));
    }

    @Transactional
    public PersonResponse update(Long id, PersonUpdateRequest request) {
        Person person = getOrThrow(id);
        person.setFullName(request.fullName());
        person.setRole(request.role());
        person.setActive(request.active());
        return toResponse(person);
    }

    // Used by TeamService when adding/removing team members - public
    // because that service lives in a different domain package.
    @Transactional(readOnly = true)
    public Person getOrThrow(Long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Person " + id + " not found"));
    }

    private PersonResponse toResponse(Person person) {
        return new PersonResponse(
                person.getId(),
                person.getFullName(),
                person.getEmail(),
                person.getRole(),
                person.isActive(),
                person.getTeam() == null ? null : person.getTeam().getId());
    }
}
