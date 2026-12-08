package com.ms_user.ms_user;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class MsUserController {

    private final UserRepository repo;
    private final BCryptPasswordEncoder passwordEncoder;

    public MsUserController(UserRepository repo, BCryptPasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/{id}")
    public User getUser(@PathVariable Integer id, Authentication authentication) {
        requireAdminOrOwner(authentication, id);

        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + id));
    }

    @GetMapping("/all")
    public List<User> getAllUsers() {
        return repo.findAll();
    }

    @PostMapping("/add")
    @ResponseStatus(HttpStatus.CREATED)
    public User addUser(@RequestBody CreateUserRequest req) {
        if (req.firstName() == null || req.lastName() == null || req.email() == null || req.password() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "firstName, lastName, email and password are required");
        }

        User u = new User();
        u.setFirstName(req.firstName());
        u.setLastName(req.lastName());
        u.setEmail(req.email());
        u.setPassword(passwordEncoder.encode(req.password()));

        try {
            u.setRole(Role.fromNullable(req.role()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }

        return repo.save(u);
    }

    private void requireAdminOrOwner(Authentication authentication, Integer targetUserId) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing authentication");
        }

        if (hasRole(authentication, "ROLE_ADMIN")) {
            return;
        }

        if (hasRole(authentication, "ROLE_USER") && String.valueOf(targetUserId).equals(authentication.getName())) {
            return;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }

    private boolean hasRole(Authentication authentication, String expectedRole) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (expectedRole.equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
