package pl.madzierski.daniel.transaction.model;

import java.util.List;

public record GetBankStatementFormatsResponse(List<BankStatementFormat> formats) {
}
