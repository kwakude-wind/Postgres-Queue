package adapter.factory;

import core.BaseQueue;
import core.QueueMaker;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

public class QueueProxyFactoryBean<T extends BaseQueue>
        implements FactoryBean<T>, ApplicationContextAware {

    private final Class<T> queueClass;
    private ApplicationContext ctx;

    public QueueProxyFactoryBean(Class<T> queueClass) {
        this.queueClass = queueClass;
    }

    @Override
    public void setApplicationContext(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public T getObject() {
        return ctx.getBean(QueueMaker.class).make(queueClass);
    }

    @Override public Class<T> getObjectType() { return queueClass; }
    @Override public boolean isSingleton()     { return true; }
}

