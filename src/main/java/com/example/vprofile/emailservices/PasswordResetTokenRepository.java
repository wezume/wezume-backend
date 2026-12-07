package com.example.vprofile.emailservices;

import java.util.Date;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    PasswordResetToken findByTokenHash(String tokenHash);
    void deleteByAccountTypeAndAccountId(PasswordResetToken.AccountType accountType, Long accountId);
    void deleteByExpiryDateBefore(Date date);
}
