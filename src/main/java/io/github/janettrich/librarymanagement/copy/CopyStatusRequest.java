package io.github.janettrich.librarymanagement.copy;

import jakarta.validation.constraints.NotNull;

public record CopyStatusRequest(@NotNull CopyStatus status) {
}
