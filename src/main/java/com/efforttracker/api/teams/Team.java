package com.efforttracker.api.teams;

import com.efforttracker.api.common.BaseEntity;
import com.efforttracker.api.people.Person;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "teams")
public class Team extends BaseEntity {

    @Column(nullable = false, unique = true, length = 200)
    private String name;

    // Whoever this points at is the team's manager - being a manager is
    // entirely derived from this reference, not a role stored on Person.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "manager_person_id", nullable = false)
    private Person manager;
}
