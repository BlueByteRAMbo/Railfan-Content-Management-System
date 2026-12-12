package com.railfan.archive.repository;

import com.railfan.archive.entity.Tag;
import com.railfan.archive.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Every query is scoped to one user: tags are private. */
@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {
    Optional<Tag> findByNameIgnoreCaseAndUser(String name, User user);
    Optional<Tag> findByIdAndUser(Long id, User user);

    /** The user's tags ordered by number of associated videos (for autocomplete ranking) */
    @Query("""
        SELECT t FROM Tag t
        LEFT JOIN t.videos v
        WHERE t.user = :user AND (v.isDeleted = false OR v IS NULL)
        GROUP BY t
        ORDER BY COUNT(v) DESC
        """)
    List<Tag> findAllOrderedByVideoCount(@Param("user") User user);

    /** Autocomplete: the user's tags whose name starts with the given prefix */
    List<Tag> findByUserAndNameStartingWithIgnoreCaseOrderByNameAsc(User user, String prefix);
}
