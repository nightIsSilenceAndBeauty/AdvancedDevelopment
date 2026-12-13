package ru.lomg.twitter.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import ru.lomg.twitter.users.entity.UserEntity;
import ru.lomg.twitter.users.entity.UserRoleEntity;
import ru.lomg.twitter.users.entity.UserRoleId;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UserRoleId> {
    @Modifying
    @Query(value = """
            INSERT INTO user_role(user_id, role_id)
            VALUES (:userId, :roleId)
            ON CONFLICT (user_id, role_id) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(long userId, short roleId);

    @Query(
            "SELECT ur.role.name FROM UserRoleEntity ur WHERE ur.userId = :userId ORDER BY"
                    + " ur.role.name")
    List<String> findRoleNamesByUserId(@Param("userId") long userId);

    @Query(
            """
            SELECT CASE WHEN COUNT(ur) > 0 THEN true ELSE false END
            FROM UserRoleEntity ur
            WHERE ur.userId = :userId AND ur.role.name = :role
            """)
    boolean hasRole(@Param("userId") long userId, @Param("role") String role);

    @Query(
            """
            SELECT DISTINCT ur.user
            FROM UserRoleEntity ur
            WHERE ur.role.name = :role
            ORDER BY ur.user.id
            """)
    List<UserEntity> findUsersByRoleName(@Param("role") String role, org.springframework.data.domain.Pageable pageable);
}
