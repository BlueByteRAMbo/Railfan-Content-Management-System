package com.railfan.archive.repository;

import com.railfan.archive.entity.RailCollection;
import com.railfan.archive.entity.User;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Every query is scoped to one user: collections are private. */
@Repository
public interface RailCollectionRepository extends JpaRepository<RailCollection, Long> {
    List<RailCollection> findAllByUser(User user, Sort sort);
    Optional<RailCollection> findByIdAndUser(Long id, User user);
    Optional<RailCollection> findByNameIgnoreCaseAndUser(String name, User user);
    boolean existsByNameIgnoreCaseAndUser(String name, User user);
}
