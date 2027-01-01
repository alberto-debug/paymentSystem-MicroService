package com.alberto.paymentsystem.auth.model;


import com.alberto.paymentsystem.core.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Audited
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "wallets",
        uniqueConstraints = @UniqueConstraint(
       name = "uc_wallets_user_currency",
        columnNames = {"user_id", "currency"}

)
)
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false, length = 3)
    private String currency;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Wallet(User user, String currency) {
        if (user == null) {
            throw new IllegalArgumentException("Usuário é obrigatório para criar a carteira.");
        }
        this.user = user;
        this.currency = normalizeCurrency(currency);
        this.balance = BigDecimal.ZERO;
    }

    private BigDecimal requirePositiveAmount(BigDecimal amount){
        if (amount == null || amount.signum()<=0 ){
            throw new BusinessException("O valor da operação deve ser maior que zero.");
        }
        return amount;
    }

    private String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("A moeda não pode ser nula ou vazia.");
        }

        String normalized = currency.trim().toUpperCase(Locale.ROOT);

        if (!normalized.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("A moeda deve conter exatamente 3 letras (A-Z).");
        }
        return normalized;
    }

    public void credit(BigDecimal amount){
        BigDecimal validAmount =  requirePositiveAmount(amount);
        this.balance = this.balance.add(validAmount);
    }

    public void debit(BigDecimal amount){
        BigDecimal validAmount = requirePositiveAmount(amount);
        if (this.balance.compareTo(validAmount)< 0){
            throw  new BusinessException("Saldo insuficiente.");
        }
        this.balance = this.balance.subtract(validAmount);

    }

}
