package com.dominio.controller.admin;

import com.dominio.config.ClientIpResolver;
import com.dominio.dto.request.PasswordPutRequest;
import com.dominio.dto.response.LoginPostResponse;
import com.dominio.service.admin.AdminAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/password")
@RequiredArgsConstructor
public class AdminPasswordController {

    private final AdminAccountService accountService;

    @PutMapping
    public ResponseEntity<LoginPostResponse> change(@Valid @RequestBody PasswordPutRequest request,
                                                    HttpServletRequest httpRequest) {
        return ResponseEntity.ok(accountService.changePassword(request, ClientIpResolver.resolve(httpRequest)));
    }
}
