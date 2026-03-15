package core;

class QueueManager {
    private final QueueFrameworkInitializer initializer;

    QueueManager(QueueFrameworkInitializer initializer) {
        this.initializer = initializer;
    }

    public void start() {
        initializer.start();
    }

    public void stop() {
        initializer.shutdown();
    }
}