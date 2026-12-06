package chatbot.backend.infrastructure.adapters;

import chatbot.backend.application.common.interfaces.VectorLoaderGateway;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.ListenableFuture;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.WithPayloadSelectorFactory;
import io.qdrant.client.grpc.Points;
import io.qdrant.client.grpc.Points.ScrollPoints;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ExecutionException;

@Component
public class QdrantVectorLoader implements VectorLoaderGateway {
    private final VectorStore vectorStore;
    private final ObjectMapper mapper = new ObjectMapper();

    public QdrantVectorLoader(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    private String calculateHash(Map<String, String> faq) throws NoSuchAlgorithmException, JsonProcessingException {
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

    private Map<String, String> getExistingDocumentHashes() throws ExecutionException, InterruptedException {
        Map<String, String> documentHashes = new HashMap<>();
        QdrantClient nativeClient = vectorStore
                .<QdrantClient>getNativeClient()
                .orElseThrow(() -> new IllegalStateException(
                        "Qdrant client is not available"
                ));
        ScrollPoints request = ScrollPoints.newBuilder()
                .setCollectionName("chatbot_vectors")
                .setLimit(100)
                .setWithPayload(
                        WithPayloadSelectorFactory.include(
                                List.of("contentHash")
                        )
                )
                .build();
        Points.ScrollResponse response = nativeClient.scrollAsync(request).get();
        while (true) {
            response.getResultList().forEach(point -> {
                String id = point.getId().getUuid();

                String hash = point.containsPayload("contentHash")
                        ? point.getPayloadOrThrow("contentHash").getStringValue()
                        : null;

                documentHashes.put(id, hash);
            });

            if (!response.hasNextPageOffset()) {
                break;
            }

            request = request.toBuilder()
                    .setOffset(response.getNextPageOffset())
                    .build();

            response = nativeClient.scrollAsync(request).get();
        }

        return documentHashes;
    }

    private List<Map<String, String>> readFAQs() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/faq.json")) {
            return mapper.readValue(is, new TypeReference<>() {});
        }
    }
    @Override
    public void loadFAQs() {
        List<Map<String, String>> faqs;

        try {
            faqs = readFAQs();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if (faqs == null || faqs.isEmpty()) {
            throw new IllegalStateException(
                    "FAQ source is empty. Synchronization aborted."
            );
        }

        List <Document> documentsToAdd = new ArrayList<>();

        try {
            Map<String, String> existingDocumentHashes = getExistingDocumentHashes();
            for (Map<String, String> faq : faqs) {
                String faqId = UUID.nameUUIDFromBytes(
                        faq.get("id").getBytes(StandardCharsets.UTF_8)
                ).toString();

                String contentHash = calculateHash(faq);

                String existingHash = existingDocumentHashes.remove(faqId);

                if (!contentHash.equals(existingHash)) {
                    Document document = new Document(
                            faqId,
                            faq.get("pytanie") + "\n" + faq.get("odpowiedz"),
                            Map.of(
                                    "pytanie", faq.get("pytanie"),
                                    "typ", faq.get("typ"),
                                    "level", faq.get("level"),
                                    "contentHash", contentHash
                            )
                    );
                    documentsToAdd.add(document);
                }
            }
            List<String> documentsToDelete = new ArrayList<>(existingDocumentHashes.keySet());
            if(!documentsToDelete.isEmpty()) {
                vectorStore.delete(documentsToDelete);
            }
            if (!documentsToAdd.isEmpty()) {
                vectorStore.add(documentsToAdd);
            }
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to retrieve existing document IDs from Qdrant", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("FAQ loading interrupted", e);
        } catch (NoSuchAlgorithmException | JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
