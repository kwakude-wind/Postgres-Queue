package adapter;

import core.BaseQueue;
import org.springframework.context.annotation.Import;
import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(QueueBeanRegistrar.class)
public @interface EnableQueueFramework {
    Class<? extends BaseQueue>[] queues() default {};
}