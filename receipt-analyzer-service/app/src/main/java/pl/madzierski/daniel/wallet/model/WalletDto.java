package pl.madzierski.daniel.wallet.model;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class WalletDto {
    private UUID id;
    private long version;
    private String name;
    private LocalDateTime createdDate;
    private BigDecimal balance;
}
