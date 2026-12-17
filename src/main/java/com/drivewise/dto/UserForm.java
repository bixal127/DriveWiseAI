package com.drivewise.dto;

import com.drivewise.domain.Role;
import jakarta.validation.constraints.NotNull;

/** An account created by the administrator (any role). */
public class UserForm extends SignupForm {

    @NotNull(message = "Please choose a role")
    private Role role = Role.INSTRUCTOR;

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
