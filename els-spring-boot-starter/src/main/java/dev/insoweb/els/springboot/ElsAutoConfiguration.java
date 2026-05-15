package dev.insoweb.els.springboot;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsOptions;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Boot 3 auto-configuration for Inso ELS.
 *
 * <p>Triggered automatically when the starter is on the classpath. Beans are
 * created only when {@code els.endpoint} and {@code els.api-key} are
 * configured (or when the user provides their own {@code ElsClient} bean).</p>
 */
@AutoConfiguration
@EnableConfigurationProperties(ElsProperties.class)
@ConditionalOnProperty(prefix = "els", name = {"endpoint", "api-key"})
public class ElsAutoConfiguration {

    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean
    public ElsClient elsClient(ElsProperties properties) {
        ElsOptions options = properties.toElsOptions();
        return ElsClient.create(options);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.web.servlet.HandlerExceptionResolver")
    @ConditionalOnProperty(prefix = "els.middleware", name = "enabled", havingValue = "true", matchIfMissing = true)
    static class MvcConfig {
        @Bean
        @ConditionalOnMissingBean
        public ElsExceptionResolver elsExceptionResolver(ElsClient client, ElsProperties properties) {
            return new ElsExceptionResolver(client, properties.getMiddleware());
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(HealthIndicator.class)
    @ConditionalOnProperty(prefix = "els.health", name = "enabled", havingValue = "true", matchIfMissing = true)
    static class HealthConfig {
        @Bean(name = "elsHealthIndicator")
        @ConditionalOnMissingBean(name = "elsHealthIndicator")
        public HealthIndicator elsHealthIndicator(ElsClient client, ElsProperties properties) {
            return new ElsHealthIndicator(client, properties.getHealth().getTimeout());
        }
    }
}
