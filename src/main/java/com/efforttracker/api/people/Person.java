package com.efforttracker.api.people;

import com.efforttracker.api.common.BaseEntity;
import com.efforttracker.api.teams.Team;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "people")
public class Person extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PersonRole role;

    // Deactivating leaves every TimeEntry this person ever recorded in
    // place - a hard delete would silently erase history that weeks and
    // reports depend on.
    @Column(nullable = false)
    private boolean active = true;

    // Nullable: a person can exist without a team yet (e.g. a brand new
    // hire, or an admin who doesn't record time). At most one team, per
    // the brief - not a many-to-many.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;
}
