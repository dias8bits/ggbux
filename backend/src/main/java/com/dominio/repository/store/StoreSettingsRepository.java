package com.dominio.repository.store;

import com.dominio.domain.store.StoreSettings;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface StoreSettingsRepository extends JpaRepository<StoreSettings, Short> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StoreSettings s where s.id = 1")
    Optional<StoreSettings> findForUpdate();

    default StoreSettings lock() {
        return findForUpdate().orElseThrow(() -> new IllegalStateException("store_settings row is missing"));
    }

    default StoreSettings get() {
        return findById(StoreSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("store_settings row is missing"));
    }
}
