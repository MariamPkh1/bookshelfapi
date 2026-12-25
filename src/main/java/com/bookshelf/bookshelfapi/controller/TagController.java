package com.bookshelf.bookshelfapi.controller;

import com.bookshelf.bookshelfapi.i18n.Messages;
import com.bookshelf.bookshelfapi.model.Tag;
import com.bookshelf.bookshelfapi.service.TagService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;
    private final Messages messages;

    public TagController(TagService tagService, Messages messages) {
        this.tagService = tagService;
        this.messages = messages;
    }

    // GET /api/tags
    @GetMapping
    public List<Tag> getAllTags() {
        return tagService.getAllTags();
    }

    // GET /api/tags/{id}
    @GetMapping("/{id}")
    public Tag getTagById(@PathVariable Long id) {
        return tagService.getTagById(id);
    }

    // POST /api/tags
    @PostMapping
    public ResponseEntity<Tag> createTag(@Valid @RequestBody Tag tag) {
        return ResponseEntity.status(201)
                .header(Messages.STATUS_HEADER, messages.headerValue("status.tag.created"))
                .body(tagService.createTag(tag));
    }

    // PUT /api/tags/{id}
    @PutMapping("/{id}")
    public ResponseEntity<Tag> updateTag(@PathVariable Long id, @Valid @RequestBody Tag tag) {
        return ResponseEntity.ok()
                .header(Messages.STATUS_HEADER, messages.headerValue("status.tag.updated"))
                .body(tagService.updateTag(id, tag));
    }

    // DELETE /api/tags/{id} -> { "status": 200, "message": "..." }
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteTag(@PathVariable Long id) {
        tagService.deleteTag(id);
        return messages.statusBody(200, "status.tag.deleted", id);
    }
}
