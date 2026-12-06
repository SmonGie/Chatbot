package chatbot.backend;

import chatbot.backend.host.Application;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = Application.class)
class ApplicationTests {

    @Test
    @Disabled("Requires MongoDB, Qdrant and Ollama test environment")
    void contextLoads() {
    }

}
