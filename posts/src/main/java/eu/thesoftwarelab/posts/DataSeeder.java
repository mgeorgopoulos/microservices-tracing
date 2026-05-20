package eu.thesoftwarelab.posts;

import eu.thesoftwarelab.posts.model.Post;
import eu.thesoftwarelab.posts.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final PostRepository repository;

    public DataSeeder(PostRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() == 0) {
            repository.save(new Post("First Post", "This is the body of the first post.", 1L));
            repository.save(new Post("Second Post", "This is the body of the second post.", 1L));
            repository.save(new Post("Third Post", "This is the body of the third post.", 2L));
            log.info("Seeded 3 sample posts");
        }
    }
}

