package io.github.janettrich.librarymanagement.authentication;

import io.github.janettrich.librarymanagement.user.User;
import io.github.janettrich.librarymanagement.user.UserRepository;
import io.github.janettrich.librarymanagement.user.UserStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class LibraryUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    public LibraryUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Loads the user entity by email and turns it into a Spring Security user.
     * <p>
     * The returned "username" is the user's id, not the email.
     *
     * @param username the email the user entered at login
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // UsernameNotFoundException is caught by the authenticationProvider and turned into a BadCredentialsException

        String normalizedMail = username.toLowerCase(Locale.ROOT).trim();
        User user = userRepository.findUserByEmail(normalizedMail)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));

        return org.springframework.security.core.userdetails.User
                .withUsername(String.valueOf(user.getId()))
                .password(user.getPasswordHash())
                .disabled(UserStatus.SUSPENDED.equals(user.getStatus()))
                .roles(user.getRole().name()) // Appends "ROLE_" to user roles
                .build();
    }
}
