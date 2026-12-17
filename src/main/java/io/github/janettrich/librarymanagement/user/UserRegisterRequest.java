package io.github.janettrich.librarymanagement.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegisterRequest(@NotBlank(message = "Username is mandatory")
                                  String name,
                                  @NotBlank(message = "Email is mandatory")
                                  @Email
                                  String email,
                                  @NotBlank(message = "Password is mandatory")
                                  @Size(min = 8, max = 72)
                                  String password) {
}
