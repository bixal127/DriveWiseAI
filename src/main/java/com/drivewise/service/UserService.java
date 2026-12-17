package com.drivewise.service;

import com.drivewise.domain.Role;
import com.drivewise.domain.User;
import com.drivewise.dto.SignupForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Public sign-up always creates a student account. */
    @Transactional
    public User registerStudent(SignupForm form) {
        return create(form, Role.STUDENT);
    }

    @Transactional
    public User create(SignupForm form, Role role) {
        String username = form.getUsername().trim();
        String email = form.getEmail().trim().toLowerCase();
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("That username is already taken.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("An account with that email already exists.");
        }
        User user = new User(username, email, form.getFullName().trim(), passwordEncoder.encode(form.getPassword()), role);
        user.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null);
        return users.save(user);
    }

    @Transactional
    public void setEnabled(Long id, boolean enabled, Long actingUserId) {
        if (Objects.equals(id, actingUserId)) {
            throw new BusinessException("You cannot disable your own account.");
        }
        get(id).setEnabled(enabled);
    }

    public User get(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    public List<User> listAll() {
        return users.findAllByOrderByRoleAscFullNameAsc();
    }

    public List<User> instructors() {
        return users.findByRoleAndEnabledTrueOrderByFullName(Role.INSTRUCTOR);
    }

    public List<User> students() {
        return users.findByRoleAndEnabledTrueOrderByFullName(Role.STUDENT);
    }
}
