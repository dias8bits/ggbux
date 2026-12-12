package com.dominio.domain.store;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "store_settings")
public class StoreSettings {

    public static final short SINGLETON_ID = 1;

    @Id
    private Short id;

    @Column(nullable = false)
    private boolean open;

    @Column(nullable = false)
    private long stock;

    @Column(name = "price_cents_per_thousand", nullable = false)
    private long priceCentsPerThousand;

    @Column(name = "min_quantity", nullable = false)
    private int minQuantity;

    @Column(name = "closed_message", nullable = false)
    private String closedMessage;

    public long priceFor(int quantity) {
        return Math.ceilDiv(Math.multiplyExact((long) quantity, priceCentsPerThousand), 1000L);
    }

    public void reserve(int quantity) {
        stock -= quantity;
    }

    public void release(int quantity) {
        stock += quantity;
    }
}
