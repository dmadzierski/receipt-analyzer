package pl.madzierski.daniel.transaction.impl;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;
import pl.madzierski.daniel.exception.AppRuntimeException;
import pl.madzierski.daniel.exception.AppRuntimeExceptionMessages;
import pl.madzierski.daniel.transaction.BankStatementParser;
import pl.madzierski.daniel.transaction.model.BankStatementFormat;
import pl.madzierski.daniel.transaction.model.BankTransactionData;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AliorCsvParser implements BankStatementParser {

    private static final String TRANSACTION_DATE = "data transakcji";
    private static final String BOOKING_DATE = "data ksiegowania";
    private static final String SENDER_NAME = "nazwa nadawcy";
    private static final String RECIPIENT_NAME = "nazwa odbiorcy";
    private static final String DESCRIPTION = "szczegoly transakcji";
    private static final String AMOUNT = "kwota operacji";
    private static final String ACCOUNT_AMOUNT = "kwota w walucie rachunku";
    private static final String SENDER_ACCOUNT = "numer rachunku nadawcy";
    private static final String RECIPIENT_ACCOUNT = "numer rachunku odbiorcy";
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("yyyy.MM.dd"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    private static final Charset WINDOWS_1250 = Charset.forName("windows-1250");

    @Override
    public BankStatementFormat format() {
        return BankStatementFormat.ALIOR_CSV;
    }

    @Override
    public List<BankTransactionData> parse(byte[] content) {
        String text = fromHeaderLine(decode(content));
        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
            .setDelimiter(delimiter(text))
            .setQuote(null)
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .setTrim(true)
            .setAllowMissingColumnNames(true)
            .setDuplicateHeaderMode(DuplicateHeaderMode.ALLOW_ALL)
            .get();
        try (CSVParser parser = csvFormat.parse(new StringReader(text))) {
            Map<String, Integer> columns = columns(parser.getHeaderNames());
            if (!columns.containsKey(TRANSACTION_DATE) || !columns.containsKey(AMOUNT)) throw invalidFile();
            return parser.getRecords().stream()
                .filter(record -> !value(record, columns, TRANSACTION_DATE).isEmpty() && !value(record, columns, AMOUNT).isEmpty())
                .map(record -> toData(record, columns))
                .toList();
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            throw new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_FILE_INVALID, e);
        }
    }

    private BankTransactionData toData(CSVRecord record, Map<String, Integer> columns) {
        String accountAmount = value(record, columns, ACCOUNT_AMOUNT);
        String bookingDate = value(record, columns, BOOKING_DATE);
        return new BankTransactionData(
            date(value(record, columns, TRANSACTION_DATE)),
            bookingDate.isEmpty() ? null : date(bookingDate),
            amount(accountAmount.isEmpty() ? value(record, columns, AMOUNT) : accountAmount),
            blankToNull(value(record, columns, SENDER_NAME)),
            account(value(record, columns, SENDER_ACCOUNT)),
            blankToNull(value(record, columns, RECIPIENT_NAME)),
            account(value(record, columns, RECIPIENT_ACCOUNT)),
            blankToNull(value(record, columns, DESCRIPTION)));
    }

    private static String decode(byte[] content) {
        if (content == null || content.length == 0) throw invalidFile();
        int offset = content.length >= 3 && content[0] == (byte) 0xEF && content[1] == (byte) 0xBB && content[2] == (byte) 0xBF ? 3 : 0;
        ByteBuffer bytes = ByteBuffer.wrap(content, offset, content.length - offset);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(bytes)
                .toString();
        } catch (CharacterCodingException e) {
            return new String(content, offset, content.length - offset, WINDOWS_1250);
        }
    }

    private static String fromHeaderLine(String text) {
        int lineStart = 0;
        while (lineStart < text.length()) {
            int lineEnd = text.indexOf('\n', lineStart);
            String line = lineEnd < 0 ? text.substring(lineStart) : text.substring(lineStart, lineEnd);
            if (normalize(line).contains(TRANSACTION_DATE) && normalize(line).contains(AMOUNT)) return text.substring(lineStart);
            if (lineEnd < 0) break;
            lineStart = lineEnd + 1;
        }
        throw invalidFile();
    }

    private static char delimiter(String text) {
        int lineEnd = text.indexOf('\n');
        String header = lineEnd < 0 ? text : text.substring(0, lineEnd);
        char best = ';';
        long bestCount = -1;
        for (char candidate : new char[]{';', ',', '\t'}) {
            long count = header.chars().filter(c -> c == candidate).count();
            if (count > bestCount) {
                best = candidate;
                bestCount = count;
            }
        }
        return best;
    }

    private static Map<String, Integer> columns(List<String> headerNames) {
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < headerNames.size(); i++) columns.putIfAbsent(normalize(headerNames.get(i)), i);
        return columns;
    }

    private static String value(CSVRecord record, Map<String, Integer> columns, String column) {
        Integer index = columns.get(column);
        if (index == null || index >= record.size()) return "";
        return record.get(index).trim();
    }

    private static LocalDate date(String value) {
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return LocalDate.parse(value, format);
            } catch (DateTimeParseException ignored) {
            }
        }
        throw invalidFile();
    }

    private static BigDecimal amount(String value) {
        String compact = value.replaceAll("[\\s\\u00A0]", "");
        int comma = compact.lastIndexOf(',');
        int dot = compact.lastIndexOf('.');
        String normalized = comma > dot
            ? compact.replace(".", "").replace(',', '.')
            : compact.replace(",", "");
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException e) {
            throw invalidFile();
        }
    }

    private static String account(String value) {
        String account = value.replaceAll("[\\s\\u00A0'=\"]", "");
        return account.isEmpty() ? null : account;
    }

    private static String blankToNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .replace('ł', 'l')
            .replace('Ł', 'L')
            .toLowerCase(Locale.ROOT)
            .trim();
    }

    private static AppRuntimeException invalidFile() {
        return new AppRuntimeException(AppRuntimeExceptionMessages.TRANSACTION_FILE_INVALID);
    }
}
