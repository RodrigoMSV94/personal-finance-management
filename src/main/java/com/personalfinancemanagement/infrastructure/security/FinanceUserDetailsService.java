package com.personalfinancemanagement.infrastructure.security;

import com.personalfinancemanagement.infrastructure.persistence.UserJpaRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class FinanceUserDetailsService implements UserDetailsService {
    private final UserJpaRepository users;

    public FinanceUserDetailsService(UserJpaRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return users.findByEmailIgnoreCase(username)
                .map(user -> new AuthenticatedUser(user.getId(), user.getEmail(), user.getPasswordHash(), user.getDisplayName()))
                .orElseThrow(() -> new UsernameNotFoundException("No se encontró la cuenta."));
    }
}
