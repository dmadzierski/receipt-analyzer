package pl.madzierski.daniel.debt;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.madzierski.daniel.debt.model.*;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
class DebtController {

    private final DebtFacade debtFacade;

    @GetMapping("/persons")
    ResponseEntity<GetPersonListResponse> getPersons(AuthenticatedUser user) {
        return ResponseEntity.ok(debtFacade.getPersons(user));
    }

    @PostMapping(path = "/persons", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<CreatePersonResponse> createPerson(AuthenticatedUser user, @RequestBody @Valid CreatePersonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(debtFacade.createPerson(user, request));
    }

    @DeleteMapping("/persons/{personId}")
    ResponseEntity<Void> deletePerson(AuthenticatedUser user, @PathVariable UUID personId) {
        debtFacade.deletePerson(user, personId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/debts")
    ResponseEntity<GetDebtListResponse> getDebts(AuthenticatedUser user, @RequestParam List<UUID> walletIds) {
        return ResponseEntity.ok(debtFacade.getDebts(user, walletIds));
    }

    @PostMapping(path = "/debts", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<CreateDebtsResponse> createDebts(AuthenticatedUser user, @RequestBody @Valid CreateDebtsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(debtFacade.createDebts(user, request));
    }

    @PutMapping(path = "/debts/{debtId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<UpdateDebtResponse> updateDebt(AuthenticatedUser user, @PathVariable UUID debtId,
                                                  @RequestBody @Valid UpdateDebtRequest request) {
        return ResponseEntity.ok(debtFacade.updateDebt(user, debtId, request));
    }

    @DeleteMapping("/debts/{debtId}")
    ResponseEntity<Void> deleteDebt(AuthenticatedUser user, @PathVariable UUID debtId) {
        debtFacade.deleteDebt(user, debtId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/repayments", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<CreateRepaymentResponse> createRepayment(AuthenticatedUser user, @RequestBody @Valid CreateRepaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(debtFacade.createRepayment(user, request));
    }

    @DeleteMapping("/repayments/{repaymentId}")
    ResponseEntity<Void> deleteRepayment(AuthenticatedUser user, @PathVariable UUID repaymentId) {
        debtFacade.deleteRepayment(user, repaymentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/repayments/incoming-transactions")
    ResponseEntity<GetIncomingTransactionsResponse> getIncomingTransactions(AuthenticatedUser user, @RequestParam UUID walletId) {
        return ResponseEntity.ok(debtFacade.getIncomingTransactions(user, walletId));
    }
}
