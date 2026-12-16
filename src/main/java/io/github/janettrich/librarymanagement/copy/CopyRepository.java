package io.github.janettrich.librarymanagement.copy;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CopyRepository extends JpaRepository<Copy, Long> {

    List<Copy> findCopiesByBookId(Long bookId);

    List<Copy> findCopiesByBookIdAndStatus(Long bookId, CopyStatus status);

    boolean existsByBookIdAndStatus(Long bookId, CopyStatus status);

    void deleteCopiesByBookId(Long bookId);

    @Query("SELECT c.book.id as bookId, count(c) as count from Copy c where c.status = :status and c.book.id in :bookIds group by c.book.id")
    List<CopyCount> countByBookIds(List<Long> bookIds, CopyStatus status);
}
