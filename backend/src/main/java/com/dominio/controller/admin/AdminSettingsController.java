package com.dominio.controller.admin;

import com.dominio.dto.request.SettingsPutRequest;
import com.dominio.dto.response.SettingsGetResponse;
import com.dominio.mapper.StoreMapper;
import com.dominio.service.store.StoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings")
@RequiredArgsConstructor
public class AdminSettingsController {

    private final StoreService storeService;
    private final StoreMapper mapper;

    @GetMapping
    public ResponseEntity<SettingsGetResponse> get() {
        return ResponseEntity.ok(mapper.toSettingsGetResponse(storeService.getSettings()));
    }

    @PutMapping
    public ResponseEntity<SettingsGetResponse> update(@Valid @RequestBody SettingsPutRequest request) {
        return ResponseEntity.ok(mapper.toSettingsGetResponse(storeService.updateSettings(request)));
    }
}
