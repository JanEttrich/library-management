package io.github.janettrich.librarymanagement.user;

import io.github.janettrich.librarymanagement.exception.ConflictException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserService {
    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse registerUser(UserRegisterRequest registerRequest) {
        String normalizedMail = registerRequest.email().toLowerCase(Locale.ROOT).trim();
        if (userRepository.existsByEmail(normalizedMail)) {
            throw new ConflictException("A user for the given mail " + registerRequest.email() + " already exists.");
        }

        String passwordHash = passwordEncoder.encode(registerRequest.password());

        long runningNumber = userRepository.getMembershipSequenceNumber();
        String membershipNumber = String.format("MEM-%06d", runningNumber);

        User user = new User(membershipNumber, registerRequest.name(), normalizedMail, passwordHash);
        user.setRole(UserRole.MEMBER);
        user.setStatus(UserStatus.ACTIVE);

        User newUser = userRepository.save(user);
        return UserResponse.fromUser(newUser);
    }
}
