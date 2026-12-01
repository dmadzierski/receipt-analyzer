package pl.madzierski.daniel.receipt;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pl.madzierski.daniel.file_group.MultipartFileMapper;
import pl.madzierski.daniel.receipt.model.*;
import pl.madzierski.daniel.user.model.AuthenticatedUser;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

@AllArgsConstructor
@RestController
@RequestMapping(path = "/receipts", produces = MediaType.APPLICATION_JSON_VALUE)
class ReceiptController {

    private final ReceiptFacade receiptFacade;

    @PostMapping(consumes = {MULTIPART_FORM_DATA_VALUE})
    ResponseEntity<CreateReceiptResponse> addReceipt(AuthenticatedUser user,
                                                     @RequestPart(value = "file", required = false) List<MultipartFile> files,
                                                     @RequestPart(value = "body") @NotNull @Valid CreateReceiptRequest body) {
        List<byte[]> binaryFiles = MultipartFileMapper.toBytes(files);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(this.receiptFacade.addReceipt(user, binaryFiles, body));
    }

    @GetMapping
    ResponseEntity<GetWalletReceiptsResponse> getWalletReceipts(AuthenticatedUser user, @RequestParam UUID walletId,
                                                                @RequestParam YearMonth month) {
        return ResponseEntity.ok(this.receiptFacade.getWalletReceipts(user, walletId, month));
    }

    @GetMapping(path = "/attachable")
    ResponseEntity<GetWalletReceiptsResponse> getAttachableReceipts(AuthenticatedUser user, @RequestParam UUID walletId) {
        return ResponseEntity.ok(this.receiptFacade.getAttachableReceipts(user, walletId));
    }

    @GetMapping(path = {"/{receiptId}"})
    ResponseEntity<GetReceiptDetailsResponse> getReceiptDetails(AuthenticatedUser user, @PathVariable UUID receiptId) {
        return ResponseEntity.ok(this.receiptFacade.getReceiptDetails(user, receiptId));
    }

    @GetMapping(path = {"/{receiptId}/revisions"}, produces = {"application/json"})
    ResponseEntity<List<GetReceiptRevisionsResponse>> getReceiptRevisions(AuthenticatedUser user, @PathVariable UUID receiptId) {
        return ResponseEntity.ok(this.receiptFacade.getReceiptRevisions(user, receiptId));
    }

    @PostMapping(path = "/{receiptId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces =
        MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<CreateRevisionResponse> createRevision(AuthenticatedUser user, @PathVariable UUID receiptId,
                                                          @RequestBody CreateRevisionRequest createRevisionRequest) {
        return ResponseEntity.ok(receiptFacade.createRevision(user, receiptId, createRevisionRequest));
    }

    @PutMapping(path = "/{receiptId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<UpdateReceiptResponse> updateReceipt(AuthenticatedUser user, @PathVariable UUID receiptId,
                                                        @RequestBody @Valid UpdateReceiptRequest request) {
        return ResponseEntity.ok(receiptFacade.updateReceipt(user, receiptId, request));
    }

    @DeleteMapping(path = "/{receiptId}")
    ResponseEntity<Void> deleteReceipt(AuthenticatedUser user, @PathVariable UUID receiptId) {
        receiptFacade.deleteReceipt(user, receiptId);
        return ResponseEntity.noContent().build();
    }

}
