package com.ms_user.ms_user;

import org.springframework.http.HttpStatus;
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
    public User getUser(@PathVariable Integer id,
                        @RequestHeader("X-User-Role") String roleHeader,
                        @RequestHeader("X-User-Id") String requesterId) {
        requireAdminOrOwner(roleHeader, requesterId, id);

        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + id));
    }

    @GetMapping("/all")
    public List<User> getAllUsers(@RequestHeader("X-User-Role") String roleHeader) {
        requireAdmin(roleHeader);
        return repo.findAll();
    }

    @PostMapping("/add")
    @ResponseStatus(HttpStatus.CREATED)
    public User addUser(@RequestBody CreateUserRequest req,
                        @RequestHeader("X-User-Role") String roleHeader) {
        requireAdmin(roleHeader);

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

    private void requireAdmin(String roleHeader) {
        Role role = parseRole(roleHeader);
        if (role != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ADMIN role required");
        }
    }

    private void requireAdminOrOwner(String roleHeader, String requesterId, Integer targetUserId) {
        Role role = parseRole(roleHeader);

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.USER && String.valueOf(targetUserId).equals(requesterId)) {
            return;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }

    private Role parseRole(String roleHeader) {
        try {
            return Role.valueOf(roleHeader.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid role header");
        }
    }
}
