package io.github.janettrich.librarymanagement.user;

public record UserResponse(Long id,
                           String membershipNumber,
                           String name,
                           String email,
                           UserRole role,
                           UserStatus status) {
    public static UserResponse fromUser(User user) {
        return new UserResponse(user.getId(), user.getMembershipNumber(), user.getName(), user.getEmail(), user.getRole(), user.getStatus());
    }
}
