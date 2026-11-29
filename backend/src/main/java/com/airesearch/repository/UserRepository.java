package com.airesearch.repository;

import com.airesearch.entity.User;
import com.airesearch.entity.User.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

public interface UserRepository extends JpaRepository<User, UUID> {

    @NativeQuery("SELECT * FROM app_user WHERE email = CAST(:email AS citext)")
    Optional<User> findByEmail(String email);

    List<User> findByRole(UserRole role);
}
