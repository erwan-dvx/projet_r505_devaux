package com.example.demo.service;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.demo.dto.JwtDTO;
import com.example.demo.exception.UserAlreadyExistsException;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.TokenGenerator;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenGenerator tokenGenerator;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AuthenticationManager authenticationManager,
            TokenGenerator tokenGenerator,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.tokenGenerator = tokenGenerator;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public JwtDTO login(String username, String password) {
        // Lève une AuthenticationException (donc une 401) si les identifiants sont incorrects
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .toList();
        return new JwtDTO(tokenGenerator.generateJwtToken(authentication), authentication.getName(), roles);
    }

    // Le rôle n'est pas choisi par le client, sinon n'importe qui pourrait se créer un compte ADMIN
    public void register(String username, String password) {
        if (userRepository.existsByUsername(username)) {
            throw new UserAlreadyExistsException(username);
        }
        userRepository.save(new User(username, passwordEncoder.encode(password), Role.USER));
    }
}
