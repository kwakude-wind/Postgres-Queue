package adapter;

import adapter.factory.QueueMetadataFactoryBean;
import adapter.factory.QueueProxyFactoryBean;
import core.QueueIdentifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.AbstractBeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.type.filter.AnnotationTypeFilter;

import java.util.Map;

public class QueueBeanRegistrar implements ImportBeanDefinitionRegistrar {
    private static final String metadataBeanSuffix = "Metadata";
    private static final String queueAttribute = "queues";

    @Override
    public void registerBeanDefinitions(AnnotationMetadata importingClassMetadata, BeanDefinitionRegistry registry) {
        Map<String, Object> attrs = importingClassMetadata
                .getAnnotationAttributes(EnableQueueFramework.class.getName());

        assert attrs != null;

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(QueueIdentifier.class));

        Class<?>[] queues = (Class<?>[]) attrs.get(queueAttribute);

        for (Class<?> queueClass : queues) {
            registerQueueBean(registry, queueClass);
            registerQueueMetadataBean(registry, queueClass);
        }
    }

    private static void registerQueueBean(BeanDefinitionRegistry registry, Class<?> queueClass) {
        AbstractBeanDefinition def = BeanDefinitionBuilder
                .genericBeanDefinition(QueueProxyFactoryBean.class)
                .addConstructorArgValue(queueClass)
                .setScope(BeanDefinition.SCOPE_SINGLETON)
                .getBeanDefinition();

        registry.registerBeanDefinition(queueClass.getSimpleName(), def);
    }

    private void registerQueueMetadataBean(BeanDefinitionRegistry registry, Class<?> queueClass) {
        AbstractBeanDefinition def = BeanDefinitionBuilder
                .genericBeanDefinition(QueueMetadataFactoryBean.class)
                .addConstructorArgValue(queueClass)
                .setScope(BeanDefinition.SCOPE_SINGLETON)
                .getBeanDefinition();

        String beanName = queueClass.getSimpleName() + metadataBeanSuffix;
        registry.registerBeanDefinition(beanName, def);
    }
}