package com.dominio.config;

import java.util.Set;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;

public class ProfileGuard implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private static final Set<String> RUNNABLE = Set.of("dev", "prod");

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        var active = Set.of(event.getEnvironment().getActiveProfiles());
        var runnable = active.stream().filter(RUNNABLE::contains).count();
        if (runnable != 1) {
            throw new IllegalStateException(
                    "Defina SPRING_PROFILES_ACTIVE como dev ou prod (ativos: " + active + ")");
        }
    }
}
