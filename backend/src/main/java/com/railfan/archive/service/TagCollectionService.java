package com.railfan.archive.service;

import com.railfan.archive.entity.RailCollection;
import com.railfan.archive.entity.Tag;
import com.railfan.archive.entity.User;
import com.railfan.archive.entity.Video;
import com.railfan.archive.exception.DuplicateVideoException;
import com.railfan.archive.repository.RailCollectionRepository;
import com.railfan.archive.repository.TagRepository;
import com.railfan.archive.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tags and collections. Every method only sees the logged-in user's own rows,
 * so another user's ID behaves exactly like an ID that does not exist.
 */
@Service
@RequiredArgsConstructor
public class TagCollectionService {

    private static final List<String> DEFAULT_COLLECTIONS = List.of(
        "Rajdhani Collection", "Duronto Collection", "Vande Bharat Collection",
        "Freight Collection", "KAVACH Collection", "Rare Locomotives Collection");

    private final TagRepository tagRepository;
    private final RailCollectionRepository collectionRepository;
    private final CurrentUser currentUser;

    // ── Tags ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Tag> listTags(String prefix) {
        User user = currentUser.get();
        if (prefix == null || prefix.isBlank()) return tagRepository.findAllOrderedByVideoCount(user);
        return tagRepository.findByUserAndNameStartingWithIgnoreCaseOrderByNameAsc(user, prefix.trim());
    }

    /** Find existing tag or create it (case-insensitive) */
    @Transactional
    public Tag findOrCreateTag(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tag name is required");
        User user = currentUser.get();
        String clean = name.trim().toLowerCase();
        return tagRepository.findByNameIgnoreCaseAndUser(clean, user)
            .orElseGet(() -> {
                Tag tag = new Tag();
                tag.setName(clean);
                tag.setUser(user);
                return tagRepository.save(tag);
            });
    }

    /** Resolve a set of tag names to Tag entities (creating missing ones) */
    @Transactional
    public Set<Tag> resolveTagNames(Set<String> names) {
        if (names == null) return Set.of();
        return names.stream()
            .filter(n -> n != null && !n.isBlank())
            .map(this::findOrCreateTag)
            .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public Set<Tag> resolveTagIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Set.of();
        User user = currentUser.get();
        return ids.stream()
            .map(id -> tagRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Tag not found: " + id)))
            .collect(Collectors.toSet());
    }

    @Transactional
    public Tag updateTag(Long id, String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tag name is required");
        User user = currentUser.get();
        Tag tag = tagRepository.findByIdAndUser(id, user)
            .orElseThrow(() -> new IllegalArgumentException("Tag not found: " + id));
        String clean = name.trim().toLowerCase();
        tagRepository.findByNameIgnoreCaseAndUser(clean, user)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> { throw new DuplicateVideoException("Tag '" + clean + "' already exists"); });
        tag.setName(clean);
        return tagRepository.save(tag);
    }

    @Transactional
    public void deleteTag(Long id) {
        Tag tag = tagRepository.findByIdAndUser(id, currentUser.get())
            .orElseThrow(() -> new IllegalArgumentException("Tag not found: " + id));
        for (Video video : tag.getVideos()) {
            video.getTags().remove(tag);
        }
        tagRepository.delete(tag);
    }

    // ── Collections ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<RailCollection> listCollections() {
        return collectionRepository.findAllByUser(currentUser.get(), Sort.by("name"));
    }

    @Transactional(readOnly = true)
    public RailCollection getCollection(Long id) {
        return collectionRepository.findByIdAndUser(id, currentUser.get())
            .orElseThrow(() -> new IllegalArgumentException("Collection not found: " + id));
    }

    @Transactional(readOnly = true)
    public Set<RailCollection> resolveCollectionIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Set.of();
        return ids.stream().map(this::getCollection).collect(Collectors.toSet());
    }

    @Transactional
    public RailCollection createCollection(String name, String description) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Collection name is required");
        User user = currentUser.get();
        if (collectionRepository.existsByNameIgnoreCaseAndUser(name.trim(), user)) {
            throw new DuplicateVideoException("Collection '" + name.trim() + "' already exists");
        }
        RailCollection col = new RailCollection();
        col.setName(name.trim());
        col.setDescription(description);
        col.setUser(user);
        return collectionRepository.save(col);
    }

    @Transactional
    public RailCollection updateCollection(Long id, String name, String description, String cover) {
        RailCollection col = getCollection(id);
        if (name != null && !name.isBlank() && !name.trim().equalsIgnoreCase(col.getName())) {
            if (collectionRepository.existsByNameIgnoreCaseAndUser(name.trim(), col.getUser())) {
                throw new DuplicateVideoException("Collection '" + name.trim() + "' already exists");
            }
            col.setName(name.trim());
        } else if (name != null && !name.isBlank()) {
            col.setName(name.trim());   // same name, different case
        }
        if (description != null) col.setDescription(description);
        if (cover != null) col.setCoverThumbnail(cover);
        return collectionRepository.save(col);
    }

    @Transactional
    public void deleteCollection(Long id) {
        RailCollection col = getCollection(id);
        for (Video video : col.getVideos()) {
            video.getCollections().remove(col);
        }
        collectionRepository.delete(col);
    }

    /** Called when an account is created; receives the user directly because nobody is logged in yet. */
    @Transactional
    public void createDefaultCollections(User user) {
        for (String n : DEFAULT_COLLECTIONS) {
            RailCollection c = new RailCollection();
            c.setName(n);
            c.setUser(user);
            collectionRepository.save(c);
        }
    }
}
