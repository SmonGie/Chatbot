package chatbot.backend.infrastructure.hashing;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Component
public class FaqContentHasher {
    private final ObjectMapper mapper = new ObjectMapper();

    public FaqContentHasher (){}

    public String calculateHash(Map<String, String> faq) throws NoSuchAlgorithmException, JsonProcessingException {
        List<String> content = List.of(
                faq.get("pytanie"),
                faq.get("odpowiedz"),
                faq.get("typ"),
                faq.get("level")
        );
        byte[] contentBytes = mapper.writeValueAsBytes(content);
        byte[] hashBytes = MessageDigest.getInstance("SHA-256").digest(contentBytes);
        return HexFormat.of().formatHex(hashBytes);
    }
}
