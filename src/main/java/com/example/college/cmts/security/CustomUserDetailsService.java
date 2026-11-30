package com.example.college.cmts.security;

import com.example.college.cmts.entity.User;
import com.example.college.cmts.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        boolean locked = Boolean.TRUE.equals(user.getAccountLocked())
            || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(java.time.LocalDateTime.now()));

        return org.springframework.security.core.userdetails.User.builder()
            .username(user.getEmail())
            .password(user.getPasswordHash())
            .authorities(List.of(new SimpleGrantedAuthority(user.getRole().getCode())))
            .disabled(!Boolean.TRUE.equals(user.getEnabled()))
            .accountLocked(locked)
            .build();
    }
}