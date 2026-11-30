package com.helpdesk.HelpDesk.repository;

import com.helpdesk.HelpDesk.entity.User;
import com.helpdesk.HelpDesk.enums.Roles;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);

    // All administrative updates acquire the same rows in the same order before reading user state.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u.id from User u where u.role = :role order by u.id")
    List<Long> lockIdsByRole(@Param("role") Roles role);

    @Query("SELECT COUNT(u) FROM User u WHERE u.role = :role AND u.isEnabled = true")
    long countActiveAdmins(@Param("role") Roles role);

    Optional<User> findByEmail(String email);
    @NonNull Optional<User> findById(@NonNull Long id);
}
