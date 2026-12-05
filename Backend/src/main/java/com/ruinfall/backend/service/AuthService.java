package com.ruinfall.backend.service;

import com.ruinfall.backend.dto.AuthRequest;
import com.ruinfall.backend.dto.AuthResponse;
import com.ruinfall.backend.model.Player;
import com.ruinfall.backend.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public AuthService(PlayerRepository playerRepository, PasswordEncoder passwordEncoder) {
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthResponse register(AuthRequest request) {
        if (request == null || request.getUsername() == null || request.getUsername().isBlank()) {
            throw new BadRequestException("Username cannot be empty");
        }
        String username = request.getUsername().trim();
        if (username.length() > 24 || username.contains(" ")) {
            throw new BadRequestException("Username must be 1-24 characters with no spaces");
        }
        String password = request.getPassword();
        if (password == null || password.length() < 4) {
            throw new BadRequestException("Password must be at least 4 characters");
        }
        if (password.length() > 72) {
            throw new BadRequestException("Password must be at most 72 characters");
        }

        if (playerRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateUsernameException("Username is already taken");
        }

        String hash = passwordEncoder.encode(password);
        Player saved = playerRepository.save(new Player(username, hash));
        return new AuthResponse(saved.getId(), saved.getUsername());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        if (request == null || request.getUsername() == null || request.getUsername().isBlank()) {
            throw new BadRequestException("Username cannot be empty");
        }
        if (request.getPassword() == null || request.getPassword().isEmpty()) {
            throw new BadRequestException("Password cannot be empty");
        }

        String username = request.getUsername().trim();
        Player player = playerRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username or password"));

        if (!passwordEncoder.matches(request.getPassword(), player.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid username or password");
        }

        return new AuthResponse(player.getId(), player.getUsername());
    }
}
