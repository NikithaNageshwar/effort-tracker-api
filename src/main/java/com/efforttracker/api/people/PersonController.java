package com.efforttracker.api.people;

import com.efforttracker.api.people.dto.PersonCreateRequest;
import com.efforttracker.api.people.dto.PersonResponse;
import com.efforttracker.api.people.dto.PersonUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Minimal admin CRUD for now - just enough to create members/managers and
// assign them to teams so the weekly cycle can be tested. Full people
// management (self-service profile, richer admin screens) is stage 4.
@RestController
@RequestMapping("/api/people")
@PreAuthorize("hasRole('ADMIN')")
public class PersonController {

    private final PersonService personService;

    public PersonController(PersonService personService) {
        this.personService = personService;
    }

    @GetMapping
    public List<PersonResponse> list() {
        return personService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PersonResponse create(@Valid @RequestBody PersonCreateRequest request) {
        return personService.create(request);
    }

    @PatchMapping("/{id}")
    public PersonResponse update(@PathVariable Long id, @Valid @RequestBody PersonUpdateRequest request) {
        return personService.update(id, request);
    }
}
