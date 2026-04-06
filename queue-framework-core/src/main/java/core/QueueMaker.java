package core;

public class QueueMaker {

    private final QueueRepository queueRepository;

    public QueueMaker(QueueRepository queueRepository) {
        this.queueRepository = queueRepository;
    }

    public <T extends BaseQueue> T make(Class<T> queueInterface) {
        return BaseQueueProxy.wrap(queueInterface, queueRepository);
    }
}
