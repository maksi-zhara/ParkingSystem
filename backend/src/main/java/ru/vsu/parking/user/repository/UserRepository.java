package ru.vsu.parking.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import ru.vsu.parking.user.domain.User;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByEmailIgnoreCaseAndActiveTrue(String email);

    @EntityGraph(attributePaths = "roles")
    List<User> findByActiveTrueOrderByFullNameAsc();

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByIdAndActiveTrue(UUID id);

    boolean existsByEmailIgnoreCase(String email);
}
