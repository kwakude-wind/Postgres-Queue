package core;

import core.uid.Uid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import static core.QueueValidator.getQueueIdentifier;

class BaseQueueProxy implements InvocationHandler {

    private static final Logger LOG = LoggerFactory.getLogger(BaseQueueProxy.class);
    private final QueueRepository queueRepository;
    private final Class<? extends BaseQueue> queueClass;

    BaseQueueProxy(QueueRepository queueRepository, Class<? extends BaseQueue> queueClass) {
        this.queueRepository = queueRepository;
        this.queueClass = queueClass;
    }

    @SuppressWarnings("unchecked")
    static <T extends BaseQueue> T wrap(Class<T> queueInterface, QueueRepository repository) {
        if (!queueInterface.isInterface()) {
            throw QueueFrameworkException.BASE_QUEUE_MUST_BE_INTERFACE(queueInterface);
        }

        return (T) Proxy.newProxyInstance(
                queueInterface.getClassLoader(),
                new Class[] {queueInterface},
                new BaseQueueProxy(repository, queueInterface));
    }

    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        switch (method.getName()) {
            case "hashCode" -> {
                return System.identityHashCode(proxy);
            }
            case "equals" -> {
                return proxy == args[0];
            }
            case "toString" -> {
                return queueClass.getSimpleName() + "Proxy";
            }
        }

        if (method.getName().equals("enqueueItem") && args != null && args.length == 1) {

            if (!(args[0] instanceof Uid uid)) {
                throw QueueFrameworkException.INVALID_ENQUEUE_ITEM_ARGUMENT(args[0].getClass());
            }

            QueueIdentifier identifier = getQueueIdentifier(queueClass);

            LOG.info("Inserting item into {}", identifier.queueName());

            queueRepository.insertQueuedItem(identifier.queueName(), uid);
            return null;
        }

        return InvocationHandler.invokeDefault(proxy, method, args);
    }
}
