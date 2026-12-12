package com.dominio.repository.admin;

import com.dominio.domain.admin.AdminAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AdminAccountRepository extends JpaRepository<AdminAccount, Short> {

    @Query("select a.tokenVersion from AdminAccount a where a.id = 1")
    Optional<Long> findTokenVersion();

    default AdminAccount get() {
        return findById(AdminAccount.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("admin_account row is missing"));
    }
}
