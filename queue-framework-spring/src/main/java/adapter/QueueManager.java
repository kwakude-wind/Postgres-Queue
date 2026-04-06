package adapter;

import core.QueueFrameworkInitializer;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Inject;
import org.springframework.stereotype.Component;

@Component
public class QueueManager {

    private final QueueFrameworkInitializer initializer;

    @Inject
    public QueueManager(QueueFrameworkInitializer initializer) {
        this.initializer = initializer;
    }

    public void start() {
        initializer.start();
    }

    @PreDestroy
    public void stop() {
        initializer.shutdown();
    }
}
