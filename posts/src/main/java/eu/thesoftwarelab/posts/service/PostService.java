package eu.thesoftwarelab.posts.service;

import eu.thesoftwarelab.posts.model.Post;
import eu.thesoftwarelab.posts.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PostService {

    private static final Logger log = LoggerFactory.getLogger(PostService.class);

    private final PostRepository repository;

    public PostService(PostRepository repository) {
        this.repository = repository;
    }

    public List<Post> findAll() {
        log.debug("Fetching all posts");
        return repository.findAll();
    }

    public List<Post> findByUserId(Long userId) {
        log.debug("Fetching posts for userId={}", userId);
        return repository.findByUserId(userId);
    }

    public Post findById(Long id) {
        log.debug("Fetching post id={}", id);
        return repository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Post not found id={}", id);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found: " + id);
                });
    }

    public Post create(Post post) {
        Post saved = repository.save(post);
        log.info("Created post id={}", saved.getId());
        return saved;
    }

    public Post update(Long id, Post incoming) {
        Post existing = findById(id);
        existing.setTitle(incoming.getTitle());
        existing.setBody(incoming.getBody());
        existing.setUserId(incoming.getUserId());
        Post saved = repository.save(existing);
        log.info("Updated post id={}", saved.getId());
        return saved;
    }

    public void delete(Long id) {
        findById(id); // ensure it exists
        repository.deleteById(id);
        log.info("Deleted post id={}", id);
    }
}

