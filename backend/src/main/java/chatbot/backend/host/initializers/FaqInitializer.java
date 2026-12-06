package chatbot.backend.host.initializers;

import chatbot.backend.application.common.interfaces.VectorLoaderGateway;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;


@Component
@ConditionalOnProperty(
        name = "app.faq.auto-load",
        havingValue = "true"
)
public class FaqInitializer implements ApplicationRunner {
    private final VectorLoaderGateway vectorLoaderGateway;

    public FaqInitializer(VectorLoaderGateway vectorLoaderGateway) {
        this.vectorLoaderGateway = vectorLoaderGateway;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        vectorLoaderGateway.loadFAQs();
    }
}
