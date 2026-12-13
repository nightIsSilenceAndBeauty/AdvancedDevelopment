package ru.lomg.twitter.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.lomg.twitter.users.entity.RoleEntity;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Short> {
    Optional<RoleEntity> findByName(String name);
}
