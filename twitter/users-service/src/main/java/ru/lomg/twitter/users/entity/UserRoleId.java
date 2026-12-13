package ru.lomg.twitter.users.entity;

import java.io.Serializable;
import java.util.Objects;

public class UserRoleId implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long userId;
    private Short roleId;

    public UserRoleId() {}

    public UserRoleId(Long userId, Short roleId) {
        this.userId = userId;
        this.roleId = roleId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof UserRoleId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(roleId, that.roleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, roleId);
    }
}
