package io.github.janettrich.librarymanagement.authentication;

public record TokenResponse(String token, long expiresIn) {
}
