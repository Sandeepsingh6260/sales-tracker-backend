package com.dollop.app.security;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.dollop.app.entity.User;
import com.dollop.app.repository.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailWithCompanyAndRoles(email)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        Set<GrantedAuthority> authorities = new HashSet<>();

        // 1. ROLE_* from roles
        if (user.getRoles() != null) {
            authorities.addAll(user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getRoleName()))
                .collect(Collectors.toSet()));
        }

        // 2. Permission codes: use direct permissions if assigned, else fallback to role permissions
        if (user.getPermissions() != null && !user.getPermissions().isEmpty()) {
            authorities.addAll(user.getPermissions().stream()
                .map(perm -> new SimpleGrantedAuthority(perm.getPermissionCode()))
                .collect(Collectors.toSet()));
        } else if (user.getRoles() != null) {
            for (com.dollop.app.entity.Role role : user.getRoles()) {
                if (role.getPermissions() != null) {
                    authorities.addAll(role.getPermissions().stream()
                        .map(perm -> new SimpleGrantedAuthority(perm.getPermissionCode()))
                        .collect(Collectors.toSet()));
                }
            }
        }

        return new org.springframework.security.core.userdetails.User(
            user.getEmail(), user.getPassword(), authorities
        );
    }
}