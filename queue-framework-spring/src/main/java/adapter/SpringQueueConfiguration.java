package adapter;

import core.QueueFrameworkInitializer;
import core.QueueMaker;
import core.QueueRegistry;
import core.QueueRepository;
import org.jdbi.v3.core.Jdbi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class SpringQueueConfiguration {

    @Bean
    public QueueRegistry queueRegistry(QueueRepository queueRepository) {
        return new QueueRegistry(queueRepository);
    }

    @Bean
    public QueueFrameworkInitializer queueFrameworkInitializer(
            SpringFrameworkAdapter frameworkAdapter, QueueRegistry queueRegistry, QueueRepository queueRepository) {
        return new QueueFrameworkInitializer(frameworkAdapter, queueRegistry, queueRepository);
    }

    @Bean
    public Jdbi jdbi(DataSource dataSource) {
        return Jdbi.create(dataSource);
    }

    @Bean
    public QueueRepository queueRepository(Jdbi jdbi) {
        return QueueRepository.create(jdbi);
    }

    @Bean
    public QueueMaker queueMaker(QueueRepository queueRepository) {
        return new QueueMaker(queueRepository);
    }
}
