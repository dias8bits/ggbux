package com.dominio.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.mock.env.MockEnvironment;

class ProfileGuardTest {

    private final ProfileGuard guard = new ProfileGuard();

    @Test
    void rejectsStartWithoutProfile() {
        assertThatThrownBy(() -> guard.onApplicationEvent(event()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsDevAndProdTogether() {
        assertThatThrownBy(() -> guard.onApplicationEvent(event("dev", "prod")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void acceptsSingleRunnableProfile() {
        assertThatCode(() -> guard.onApplicationEvent(event("prod"))).doesNotThrowAnyException();
        assertThatCode(() -> guard.onApplicationEvent(event("dev"))).doesNotThrowAnyException();
    }

    private static ApplicationEnvironmentPreparedEvent event(String... profiles) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        return new ApplicationEnvironmentPreparedEvent(
                new DefaultBootstrapContext(), new SpringApplication(), new String[0], environment);
    }
}
