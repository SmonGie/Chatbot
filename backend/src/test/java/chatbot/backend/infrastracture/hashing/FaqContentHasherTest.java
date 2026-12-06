package chatbot.backend.infrastracture.hashing;

import chatbot.backend.infrastructure.hashing.FaqContentHasher;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FaqContentHasherTest {
    private final FaqContentHasher hasher = new FaqContentHasher();

    @Test
    void shouldGenerateHashWith64Characters() throws Exception {
        // Given
        var faq = Map.of(
                "pytanie", "What is the capital of France?",
                "odpowiedz", "The capital of France is Paris.",
                "typ", "geography",
                "level", "easy"
        );

        // When
        String hash = hasher.calculateHash(faq);

        // Then
        assertEquals(64, hash.length(), "Hash length should be 64 characters");
    }
}
