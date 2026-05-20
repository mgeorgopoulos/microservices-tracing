package eu.thesoftwarelab.posts.frontend.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

@Service
public class PostClient {

    private static final Logger log = LoggerFactory.getLogger(PostClient.class);

    private final WebClient webClient;

    public PostClient(WebClient webClient) {
        this.webClient = webClient;
    }

    /**
     * Fetch all posts reactively.
     */
    public Flux<Map> getAllPosts() {
        log.info("Fetching all posts from remote API");
        return webClient.get()
                .uri("/posts")
                .retrieve()
                .bodyToFlux(Map.class)
                .doOnNext(post -> log.debug("Received post: {}", post.get("id")))
                .doOnError(e -> log.error("Error fetching posts", e));
    }

    /**
     * Fetch a single post by id reactively.
     */
    public Mono<Map> getPostById(int id) {
        log.info("Fetching post {} from remote API", id);
        return webClient.get()
                .uri("/posts/{id}", id)
                .retrieve()
                .bodyToMono(Map.class)
                .doOnSuccess(post -> log.debug("Received post: {}", post))
                .doOnError(e -> log.error("Error fetching post {}", id, e));
    }
}

