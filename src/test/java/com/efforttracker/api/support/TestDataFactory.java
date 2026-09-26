package com.efforttracker.api.support;

import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRepository;
import com.efforttracker.api.people.PersonRole;
import com.efforttracker.api.projects.Project;
import com.efforttracker.api.projects.ProjectRepository;
import com.efforttracker.api.projects.Task;
import com.efforttracker.api.projects.TaskRepository;
import com.efforttracker.api.teams.Team;
import com.efforttracker.api.teams.TeamRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

// Real accounts through the real repositories, not mocks - matches how the
// app itself creates data, so a passing test means the real save/load path
// works, not just that a stub was told to return the right thing.
@Component
public class TestDataFactory {

    public static final String DEFAULT_PASSWORD = "Password123!";

    private final PersonRepository personRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TeamRepository teamRepository;
    private final PasswordEncoder passwordEncoder;
    private final AtomicInteger sequence = new AtomicInteger();

    public TestDataFactory(
            PersonRepository personRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            TeamRepository teamRepository,
            PasswordEncoder passwordEncoder) {
        this.personRepository = personRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.teamRepository = teamRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Person createPerson(PersonRole role) {
        int n = sequence.incrementAndGet();
        Person person = new Person();
        person.setFullName("Test Person " + n);
        person.setEmail("test-person-" + n + "@example.com");
        person.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        person.setRole(role);
        person.setActive(true);
        return personRepository.save(person);
    }

    public Project createProject() {
        return createProjectNamed("Test Project " + sequence.incrementAndGet());
    }

    public Project createProjectNamed(String name) {
        Project project = new Project();
        project.setName(name);
        project.setActive(true);
        return projectRepository.save(project);
    }

    public Task createTask(Project project) {
        int n = sequence.incrementAndGet();
        Task task = new Task();
        task.setProject(project);
        task.setName("Test Task " + n);
        task.setActive(true);
        return taskRepository.save(task);
    }

    public Team createTeam(Person manager) {
        int n = sequence.incrementAndGet();
        Team team = new Team();
        team.setName("Test Team " + n);
        team.setManager(manager);
        return teamRepository.save(team);
    }

    public void addToTeam(Person person, Team team) {
        person.setTeam(team);
        personRepository.save(person);
    }
}
