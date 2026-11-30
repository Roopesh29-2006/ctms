package com.example.college.cmts.security;

import com.example.college.cmts.entity.User;
import com.example.college.cmts.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")
            && SecurityContextHolder.getContext().getAuthentication() == null) {

            String token = authHeader.substring(7).trim();
            try {
                Claims claims = jwtService.parseClaims(token);
                String email = claims.getSubject();

                userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
                    if (jwtService.isTokenValidForUser(claims, user)) {
                        var authorities = List.of(new SimpleGrantedAuthority(user.getRole().getCode()));
                        var authToken = new UsernamePasswordAuthenticationToken(
                            user,
                            null,
                            authorities
                        );
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    }
                });
            } catch (JwtException ex) {
                // Invalid or expired token: leave SecurityContext unauthenticated so protected routes return 401
            }
        }

        filterChain.doFilter(request, response);
    }
}