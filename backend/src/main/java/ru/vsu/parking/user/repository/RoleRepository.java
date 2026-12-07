package ru.vsu.parking.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vsu.parking.user.domain.Role;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByCodeAndActiveTrue(String code);

    List<Role> findByCodeInAndActiveTrue(Collection<String> codes);
}
