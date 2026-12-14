package com.akgondber.taskmgr.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.akgondber.taskmgr.dto.AuthRequest;
import com.akgondber.taskmgr.dto.RegisterRequest;
import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Board;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Workspace;
import com.akgondber.taskmgr.repository.BoardRepository;
import com.akgondber.taskmgr.repository.OrganizationRepository;
import com.akgondber.taskmgr.repository.UserRepository;
import com.akgondber.taskmgr.repository.WorkspaceRepository;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final OrganizationRepository organizationRepository;
    private final BoardRepository boardRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthController(UserRepository userRepository,
                          WorkspaceRepository workspaceRepository,
                          OrganizationRepository organizationRepository,
                          BoardRepository boardRepository,
                          PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
        this.organizationRepository = organizationRepository;
        this.boardRepository = boardRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username is already taken"));
        }

        Organization org;
        AppUser user = new AppUser();
        user.setUsername(request.username().trim());
        user.setPassword(passwordEncoder.encode(request.password()));

        if (request.inviteCode() != null && !request.inviteCode().isBlank()) {
            org = organizationRepository.findByInviteCode(request.inviteCode().toUpperCase())
                    .orElse(null);
            if (org == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid organization invite code"));
            }
            user.setOrganization(org);
            user.setRole(Role.EMPLOYEE);
            userRepository.save(user);
        } else if (request.organizationName() != null && !request.organizationName().isBlank()) {
            org = organizationRepository.save(new Organization(request.organizationName().trim()));
            user.setOrganization(org);
            user.setRole(Role.ADMIN);
            userRepository.save(user);

            Workspace workspace = new Workspace("Home workspace", "Default workspace for organization", org);
            workspaceRepository.save(workspace);
            userRepository.save(user);
            boardRepository.save(new Board("General", "Main organization board", workspace, user));
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Please provide an organization name or an invite code"));
        }
        
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "User registered successfully"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request,
                                    HttpServletRequest httpRequest,
                                    HttpServletResponse httpResponse) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        AppUser user = userRepository.findByUsername(request.username()).orElseThrow();
        return ResponseEntity.ok(user);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        AppUser user = userRepository.findByUsername(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate(); // Удаляем сессию на сервере
        }
        SecurityContextHolder.clearContext();

        Cookie cookie = new Cookie("JSESSIONID", null);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }
}
