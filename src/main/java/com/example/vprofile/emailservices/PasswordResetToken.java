package com.example.vprofile.emailservices;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Single-use password reset token. Kept separate from VerificationToken so a reset request
 * never overwrites a signup verification token. Only the SHA-256 hash of the token is stored,
 * so a database leak does not expose usable reset links.
 */
@Entity
@Table(name = "password_reset_token")
public class PasswordResetToken {

    public enum AccountType { USER, PLACEMENT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType accountType;

    @Column(nullable = false)
    private Long accountId;

    @Column(nullable = false)
    private Date expiryDate;

    public PasswordResetToken() {}

    public PasswordResetToken(String tokenHash, AccountType accountType, Long accountId, Date expiryDate) {
        this.tokenHash = tokenHash;
        this.accountType = accountType;
        this.accountId = accountId;
        this.expiryDate = expiryDate;
    }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public AccountType getAccountType() { return accountType; }
    public Long getAccountId() { return accountId; }
    public Date getExpiryDate() { return expiryDate; }
}
