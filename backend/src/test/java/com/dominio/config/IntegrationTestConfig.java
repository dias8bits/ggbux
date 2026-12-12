package com.dominio.config;

import com.dominio.domain.order.Order;
import com.dominio.domain.order.OrderStatus;
import com.dominio.gateway.PixGateway;
import com.dominio.repository.order.OrderRepository;
import com.dominio.repository.payment.ProcessedWebhookEventRepository;
import com.dominio.repository.store.StoreSettingsRepository;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
public abstract class IntegrationTestConfig {

    @LocalServerPort
    private int port;

    @MockitoBean
    protected PixGateway pixGateway;

    @Autowired
    protected OrderRepository orderRepository;

    @Autowired
    protected StoreSettingsRepository settingsRepository;

    @Autowired
    protected ProcessedWebhookEventRepository processedEventRepository;

    @BeforeEach
    void setUpIntegration() {
        RestAssured.port = port;
        orderRepository.deleteAll();
        processedEventRepository.deleteAll();
        openStore(100);
    }

    protected void openStore(long stock) {
        var settings = settingsRepository.get();
        settings.setOpen(true);
        settings.setStock(stock);
        settings.setPriceCentsPerUnit(50);
        settings.setMinQuantity(1);
        settings.setMaxQuantity(1000);
        settingsRepository.save(settings);
    }

    protected long stock() {
        return settingsRepository.get().getStock();
    }

    protected OrderStatus statusOf(UUID orderId) {
        return orderRepository.findById(orderId).orElseThrow().getStatus();
    }

    protected Order saveOrder(Order order) {
        return orderRepository.save(order);
    }
}
