package pl.madzierski.daniel.wallet;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pl.madzierski.daniel.exception.AppIllegalStateException;
import pl.madzierski.daniel.exception.AppIllegalStateExceptionMessages;
import pl.madzierski.daniel.user.model.UserQuery;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
class Wallet {

    private UUID id;
    private Long version;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;
    private String name;
    private UserQuery owner;
    private BigDecimal balance;

    static Wallet create(String name, UserQuery owner) {
        if (name == null || name.isBlank()) throw new AppIllegalStateException(AppIllegalStateExceptionMessages.BLANK_NAME);
        return builder()
            .name(name.trim())
            .owner(owner)
            .balance(BigDecimal.ZERO)
            .build();
    }

    static Wallet restore(UUID id, Long version, LocalDateTime createdDate, LocalDateTime modifiedDate, String name, UserQuery owner,
                          BigDecimal balance) {
        return builder()
            .id(id)
            .version(version)
            .createdDate(createdDate)
            .modifiedDate(modifiedDate)
            .name(name)
            .owner(owner)
            .balance(balance)
            .build();
    }

    void rename(String name) {
        if (name == null || name.isBlank()) throw new AppIllegalStateException(AppIllegalStateExceptionMessages.BLANK_NAME);
        this.name = name.trim();
    }

    void setBalance(BigDecimal balance) {
        if (balance == null) throw new AppIllegalStateException(AppIllegalStateExceptionMessages.BALANCE_REQUIRED);
        this.balance = balance;
    }

    void changeBalance(BigDecimal delta) {
        if (delta == null) throw new AppIllegalStateException(AppIllegalStateExceptionMessages.BALANCE_REQUIRED);
        this.balance = balance.add(delta);
    }
}
