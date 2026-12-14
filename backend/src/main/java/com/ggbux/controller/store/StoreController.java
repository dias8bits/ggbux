package com.ggbux.controller.store;

import com.ggbux.dto.response.StoreGetResponse;
import com.ggbux.mapper.StoreMapper;
import com.ggbux.service.store.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/store")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;
    private final StoreMapper mapper;

    @GetMapping
    public ResponseEntity<StoreGetResponse> get() {
        return ResponseEntity.ok(mapper.toStoreGetResponse(storeService.getSettings()));
    }
}
