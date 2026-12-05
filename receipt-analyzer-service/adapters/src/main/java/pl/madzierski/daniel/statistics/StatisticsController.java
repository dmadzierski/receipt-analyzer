package pl.madzierski.daniel.statistics;

import lombok.AllArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.madzierski.daniel.statistics.model.GetCategoryStatisticsResponse;
import pl.madzierski.daniel.statistics.model.GetProductStatisticsResponse;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping(path = "/statistics", produces = MediaType.APPLICATION_JSON_VALUE)
class StatisticsController {

    private final StatisticsFacade statisticsFacade;

    @GetMapping(path = "/products")
    ResponseEntity<GetProductStatisticsResponse> getProductStatistics(AuthenticatedUser user, @RequestParam List<UUID> walletIds,
                                                                      @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return ResponseEntity.ok(statisticsFacade.getProductStatistics(user, walletIds, from, to));
    }

    @GetMapping(path = "/categories")
    ResponseEntity<GetCategoryStatisticsResponse> getCategoryStatistics(AuthenticatedUser user, @RequestParam List<UUID> walletIds,
                                                                        @RequestParam LocalDate from, @RequestParam LocalDate to,
                                                                        @RequestParam(defaultValue = "false") boolean includeTransfers) {
        return ResponseEntity.ok(statisticsFacade.getCategoryStatistics(user, walletIds, from, to, includeTransfers));
    }
}
