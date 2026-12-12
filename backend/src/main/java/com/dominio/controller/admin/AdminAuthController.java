package com.dominio.controller.admin;

import com.dominio.config.ClientIpResolver;
import com.dominio.dto.request.LoginPostRequest;
import com.dominio.dto.response.LoginPostResponse;
import com.dominio.service.admin.AdminAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/login")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService authService;

    @PostMapping
    public ResponseEntity<LoginPostResponse> login(@Valid @RequestBody LoginPostRequest request,
                                                   HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.login(request, ClientIpResolver.resolve(httpRequest)));
    }
}
