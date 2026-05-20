package eu.thesoftwarelab.posts.frontend.web;

import eu.thesoftwarelab.posts.frontend.client.PostClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
public class LoggingController {

  private final PostClient postClient;

  public LoggingController(PostClient postClient) {
    this.postClient = postClient;
  }

  @GetMapping("/logs")
  public String getLogs() {
    return "OK";
  }

  @GetMapping("/posts")
  public Flux<Map> getPosts() {
    return postClient.getAllPosts();
  }

  @GetMapping("/posts/{id}")
  public Mono<Map> getPost(@PathVariable int id) {
    return postClient.getPostById(id);
  }

}
