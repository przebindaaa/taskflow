
package com.taskflow.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(
        name = "project_members",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"project_id", "user_id"}
                )
        }
)
public class ProjectMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Projekt, do którego należy użytkownik
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    // Użytkownik przypisany do projektu
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    // Rola w projekcie
    @Column(nullable = false, length = 30)
    private String role = "MEMBER";

    public ProjectMember() {
    }

    public ProjectMember(
            Project project,
            AppUser user,
            String role) {

        this.project = project;
        this.user = user;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    // ID projektu zwracane w JSON
    @Transient
    public Long getProjectId() {
        return project != null ? project.getId() : null;
    }

    // ID użytkownika zwracane w JSON
    @Transient
    public Long getUserId() {
        return user != null ? user.getId() : null;
    }
}
