package io.github.janettrich.librarymanagement.copy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CopyRepository extends JpaRepository<Copy, Long> {

    List<Copy> findCopiesByBookIdAndStatus(Long bookId, CopyStatus status);

    boolean existsByBookIdAndStatus(Long bookId, CopyStatus status);

    void deleteCopiesByBookId(Long bookId);
}
