package ru.lomg.twitter.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import ru.lomg.twitter.users.entity.GitHubAccount;

public interface GitHubAccountRepository extends JpaRepository<GitHubAccount, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO github_accounts(github_user_id, user_id)
            VALUES (:githubId, :userId)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(long githubId, long userId);
}
