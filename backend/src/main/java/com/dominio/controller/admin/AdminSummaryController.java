package com.dominio.controller.admin;

import com.dominio.dto.response.SummaryGetResponse;
import com.dominio.service.admin.SummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/summary")
@RequiredArgsConstructor
public class AdminSummaryController {

    private final SummaryService summaryService;

    @GetMapping
    public ResponseEntity<SummaryGetResponse> summary() {
        return ResponseEntity.ok(summaryService.summary());
    }
}
