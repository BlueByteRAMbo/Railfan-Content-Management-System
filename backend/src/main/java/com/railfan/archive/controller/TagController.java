package com.railfan.archive.controller;

import com.railfan.archive.entity.Tag;
import com.railfan.archive.service.TagCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Tag management endpoints. Tags are private to the logged-in user.
 *
 * GET    /api/tags                 → the user's tags (ordered by usage)
 * GET    /api/tags/autocomplete?q= → prefix autocomplete
 * POST   /api/tags                 → create a tag (or return the existing one)
 * PUT    /api/tags/{id}            → rename
 * DELETE /api/tags/{id}            → delete
 */
@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagCollectionService service;

    @GetMapping
    public ResponseEntity<List<Tag>> getAll() {
        return ResponseEntity.ok(service.listTags(null));
    }

    @GetMapping("/autocomplete")
    public ResponseEntity<List<Tag>> autocomplete(@RequestParam(required = false, defaultValue = "") String q) {
        return ResponseEntity.ok(service.listTags(q));
    }

    @PostMapping
    public ResponseEntity<Tag> create(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.findOrCreateTag(body.get("name")));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tag> update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(service.updateTag(id, body.get("name")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deleteTag(id);
        return ResponseEntity.noContent().build();
    }
}
