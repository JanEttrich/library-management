package io.github.janettrich.librarymanagement.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "USERS")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private String membershipNumber;

    private String name;

    private String email;

    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Setter
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Setter
    private UserStatus status;

    public User(String membershipNumber, String name, String email, String passwordHash) {
        this.membershipNumber = membershipNumber;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }
}
