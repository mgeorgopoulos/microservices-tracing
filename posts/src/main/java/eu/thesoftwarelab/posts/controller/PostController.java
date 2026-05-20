package eu.thesoftwarelab.posts.controller;

import eu.thesoftwarelab.posts.model.Post;
import eu.thesoftwarelab.posts.service.PostService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private static final Logger log = LoggerFactory.getLogger(PostController.class);

    private final PostService service;

    public PostController(PostService service) {
        this.service = service;
    }

    @GetMapping
    public List<Post> getAll(@RequestParam(required = false) Long userId) {
        log.info("GET /api/posts userId={}", userId);
        if (userId != null) {
            return service.findByUserId(userId);
        }
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Post getById(@PathVariable Long id) {
        log.info("GET /api/posts/{}", id);
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Post> create(@Valid @RequestBody Post post) {
        log.info("POST /api/posts");
        Post created = service.create(post);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public Post update(@PathVariable Long id, @Valid @RequestBody Post post) {
        log.info("PUT /api/posts/{}", id);
        return service.update(id, post);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.info("DELETE /api/posts/{}", id);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

