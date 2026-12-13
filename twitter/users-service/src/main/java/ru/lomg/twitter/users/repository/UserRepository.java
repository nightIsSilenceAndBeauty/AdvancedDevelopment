package ru.lomg.twitter.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.lomg.twitter.users.entity.UserEntity;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmailIgnoreCase(String email);

    List<UserEntity> findAllByOrderByIdAsc(org.springframework.data.domain.Pageable pageable);
}
