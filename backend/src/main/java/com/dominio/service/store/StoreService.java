package com.dominio.service.store;

import com.dominio.domain.store.StoreSettings;
import com.dominio.dto.request.SettingsPutRequest;
import com.dominio.mapper.StoreMapper;
import com.dominio.repository.store.StoreSettingsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreSettingsRepository settingsRepository;
    private final StoreMapper mapper;

    @Transactional(readOnly = true)
    public StoreSettings getSettings() {
        return settingsRepository.get();
    }

    @Transactional
    public StoreSettings updateSettings(SettingsPutRequest request) {
        var settings = settingsRepository.lock();
        mapper.update(request, settings);
        log.info("store settings updated: open={}, stock={}, pricePerThousand={}", settings.isOpen(), settings.getStock(),
                settings.getPriceCentsPerThousand());
        return settings;
    }
}
