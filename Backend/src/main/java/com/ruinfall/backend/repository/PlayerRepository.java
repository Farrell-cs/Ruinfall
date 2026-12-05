package com.ruinfall.backend.repository;

import com.ruinfall.backend.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerRepository extends JpaRepository<Player, UUID> {
    Optional<Player> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
}
