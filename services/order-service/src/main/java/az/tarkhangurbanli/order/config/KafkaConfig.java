package az.tarkhangurbanli.order.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableKafka
@EnableScheduling
public class KafkaConfig {
    // Kafka configuration is handled through application.yml
}
