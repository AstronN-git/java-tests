package ru.hse.testservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(
        name = "app_users",
        uniqueConstraints = @UniqueConstraint(name = User.LOGIN_UNIQUE_CONSTRAINT, columnNames = "login")
)
public class User extends BaseEntity {
    public static final String LOGIN_UNIQUE_CONSTRAINT = "uk_app_users_login";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 64)
    private String login;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    protected User() {
    }

    public User(String login, String passwordHash) {
        this.login = login;
        this.passwordHash = passwordHash;
    }

    public UUID getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }
}
