package pl.madzierski.daniel.transaction;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.transaction.model.*;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.io.IOException;
import java.time.YearMonth;
import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
class TransactionController {

    private final TransactionFacade transactionFacade;

    @PostMapping(path = "/wallets/{walletId}/transactions/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ImportTransactionsResponse> importTransactions(AuthenticatedUser user, @PathVariable UUID walletId,
                                                                  @RequestParam BankStatementFormat format,
                                                                  @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(transactionFacade.importTransactions(user, walletId, bytes(file), format));
    }

    @GetMapping("/transactions/formats")
    ResponseEntity<GetBankStatementFormatsResponse> getFormats() {
        return ResponseEntity.ok(transactionFacade.getFormats());
    }

    @GetMapping("/transactions")
    ResponseEntity<GetWalletTransactionsResponse> getWalletTransactions(AuthenticatedUser user, @RequestParam UUID walletId,
                                                                        @RequestParam YearMonth month) {
        return ResponseEntity.ok(transactionFacade.getWalletTransactions(user, walletId, month));
    }

    @PutMapping("/transactions/{transactionId}/receipt")
    ResponseEntity<UpdateTransactionResponse> attachReceipt(AuthenticatedUser user, @PathVariable UUID transactionId,
                                                            @RequestBody @Valid AttachReceiptRequest request) {
        return ResponseEntity.ok(transactionFacade.attachReceipt(user, transactionId, request));
    }

    @PutMapping("/transactions/{transactionId}/category")
    ResponseEntity<UpdateTransactionResponse> updateCategory(AuthenticatedUser user, @PathVariable UUID transactionId,
                                                             @RequestBody @Valid UpdateTransactionCategoryRequest request) {
        return ResponseEntity.ok(transactionFacade.updateCategory(user, transactionId, request));
    }

    @DeleteMapping("/transactions/{transactionId}/receipt")
    ResponseEntity<UpdateTransactionResponse> detachReceipt(AuthenticatedUser user, @PathVariable UUID transactionId,
                                                            @RequestParam Long version) {
        return ResponseEntity.ok(transactionFacade.detachReceipt(user, transactionId, version));
    }

    @PutMapping("/transactions/{transactionId}/transfer")
    ResponseEntity<UpdateTransactionResponse> markTransfer(AuthenticatedUser user, @PathVariable UUID transactionId,
                                                           @RequestBody @Valid MarkTransferRequest request) {
        return ResponseEntity.ok(transactionFacade.markTransfer(user, transactionId, request));
    }

    @DeleteMapping("/transactions/{transactionId}/transfer")
    ResponseEntity<UpdateTransactionResponse> unmarkTransfer(AuthenticatedUser user, @PathVariable UUID transactionId,
                                                             @RequestParam Long version) {
        return ResponseEntity.ok(transactionFacade.unmarkTransfer(user, transactionId, version));
    }

    @DeleteMapping("/transactions/{transactionId}")
    ResponseEntity<Void> deleteTransaction(AuthenticatedUser user, @PathVariable UUID transactionId) {
        transactionFacade.deleteTransaction(user, transactionId);
        return ResponseEntity.noContent().build();
    }

    private static byte[] bytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_FILE_INVALID, e);
        }
    }
}
