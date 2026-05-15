package dev.insoweb.els.springboot;

import dev.insoweb.els.ElsClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.autoconfigure.health.HealthContributorAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ElsAutoConfigurationTest {

    private final ApplicationContextRunner basicRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ElsAutoConfiguration.class));

    private final WebApplicationContextRunner webRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ElsAutoConfiguration.class));

    @Test
    void doesNotLoadWhenRequiredPropertiesMissing() {
        basicRunner.run(ctx -> assertThat(ctx).doesNotHaveBean(ElsClient.class));
    }

    @Test
    void loadsElsClientWhenRequiredPropertiesProvided() {
        basicRunner
                .withPropertyValues(
                        "els.endpoint=https://els.example",
                        "els.api-key=k",
                        "els.app-slug=demo",
                        "els.auto-flush-on-exit=false")
                .run(ctx -> assertThat(ctx).hasSingleBean(ElsClient.class));
    }

    @Test
    void registersExceptionResolverInWebContext() {
        webRunner
                .withPropertyValues(
                        "els.endpoint=https://els.example",
                        "els.api-key=k",
                        "els.auto-flush-on-exit=false")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(ElsClient.class);
                    assertThat(ctx).hasSingleBean(ElsExceptionResolver.class);
                });
    }

    @Test
    void disablesExceptionResolverWhenSwitchOff() {
        webRunner
                .withPropertyValues(
                        "els.endpoint=https://els.example",
                        "els.api-key=k",
                        "els.auto-flush-on-exit=false",
                        "els.middleware.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(ElsExceptionResolver.class));
    }

    @Test
    void registersHealthIndicatorByDefault() {
        basicRunner
                .withConfiguration(AutoConfigurations.of(HealthContributorAutoConfiguration.class))
                .withPropertyValues(
                        "els.endpoint=https://els.example",
                        "els.api-key=k",
                        "els.auto-flush-on-exit=false")
                .run(ctx -> assertThat(ctx).hasBean("elsHealthIndicator"));
    }
}
