package com.drivewise.repository;

import com.drivewise.domain.Role;
import com.drivewise.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Users sign in with their username or their email address. */
    Optional<User> findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRoleOrderByFullName(Role role);

    List<User> findByRoleAndEnabledTrueOrderByFullName(Role role);

    List<User> findAllByOrderByRoleAscFullNameAsc();

    long countByRole(Role role);
}
