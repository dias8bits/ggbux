package com.dominio.repository.payment;

import com.dominio.domain.payment.ProcessedWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEvent, String> {

    @Modifying
    @Query(value = """
            insert into processed_webhook_events (event_id, type, received_at)
            values (:eventId, :type, :receivedAt)
            on conflict (event_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(String eventId, String type, Instant receivedAt);
}
