package core;

import core.BaseQueue.QueueExecutor;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Retention(RUNTIME)
@Target(TYPE)
public @interface QueueIdentifier {
    String queueName();

    String queueIdentifier();

    Class<? extends QueueExecutor<?>> executor();

    int workers() default 1;
}