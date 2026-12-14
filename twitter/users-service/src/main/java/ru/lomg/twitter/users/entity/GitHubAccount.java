package ru.lomg.twitter.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "github_accounts")
public class GitHubAccount {
    @Id
    @Column(name = "github_user_id")
    private Long githubUserId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    protected GitHubAccount() {}

    public Long getUserId() {
        return userId;
    }
}
