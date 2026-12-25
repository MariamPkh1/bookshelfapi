package com.bookshelf.bookshelfapi.controller;

import com.bookshelf.bookshelfapi.dto.CategoryResponse;
import com.bookshelf.bookshelfapi.i18n.Messages;
import com.bookshelf.bookshelfapi.model.Category;
import com.bookshelf.bookshelfapi.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Errors (404, 409 duplicate name / category in use, 400 validation) are turned into JSON by GlobalExceptionHandler
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final Messages messages;

    public CategoryController(CategoryService categoryService, Messages messages) {
        this.categoryService = categoryService;
        this.messages = messages;
    }

    // GET /api/categories
    @GetMapping
    public List<CategoryResponse> getAllCategories() {
        return categoryService.getAllCategories();
    }

    // GET /api/categories/{id}
    @GetMapping("/{id}")
    public Category getCategoryById(@PathVariable Long id) {
        return categoryService.getCategoryById(id);
    }

    // GET /api/categories/{id}/count -> {"bookCount": 3}
    @GetMapping("/{id}/count")
    public Map<String, Long> countBooksInCategory(@PathVariable Long id) {
        return Map.of("bookCount", categoryService.countBooksInCategory(id));
    }

    // POST /api/categories
    @PostMapping
    public ResponseEntity<Category> createCategory(@Valid @RequestBody Category category) {
        return ResponseEntity.status(201)
                .header(Messages.STATUS_HEADER, messages.headerValue("status.category.created"))
                .body(categoryService.createCategory(category));
    }

    // PUT /api/categories/{id}
    @PutMapping("/{id}")
    public ResponseEntity<Category> updateCategory(@PathVariable Long id, @Valid @RequestBody Category category) {
        return ResponseEntity.ok()
                .header(Messages.STATUS_HEADER, messages.headerValue("status.category.updated"))
                .body(categoryService.updateCategory(id, category));
    }

    // DELETE /api/categories/{id} -> { "status": 200, "message": "..." }
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return messages.statusBody(200, "status.category.deleted", id);
    }
}
