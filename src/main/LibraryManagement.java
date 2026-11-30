package main;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import book.Book;
import book.PremiumBook;
import exceptions.BookNotAvailableException;
import exceptions.BookNotFoundException;
import exceptions.DepositNotPaidException;
import exceptions.EmptyInputFileException;
import exceptions.InvalidDepositException;
import exceptions.InvalidDiscountException;
import exceptions.InvalidPriceException;
import exceptions.InvalidQuantityException;
import exceptions.InvalidRecordException;

public class LibraryManagement {
    private static int recordsRead;
    private static int recordsAccepted;
    private static int recordsRejected;

    private static final String OUTPUT_DIRECTORY = "output";
    private static final String REPORT_FILE = OUTPUT_DIRECTORY + "/library_report.txt";
    private static final String ERROR_FILE = OUTPUT_DIRECTORY + "/errors.txt";

    public static void main(String[] args) {
        resetSummary();
        String status = "completed";
        File outputDirectory = new File(OUTPUT_DIRECTORY);

        try {
            if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
                throw new IOException("Could not create output directory.");
            }
            if (!outputDirectory.isDirectory()) {
                throw new IOException("Output path is not a directory: "
                        + outputDirectory.getPath());
            }

            startErrorLog();
            try (BufferedWriter report =
                    new BufferedWriter(new FileWriter(REPORT_FILE, false))) {
                writeLine(report, "LIBRARY BOOK MANAGEMENT REPORT");
                writeLine(report, "==============================");
                writeLine(report, "");

                try {
                    Book[] books = readBooks("input/books.txt");
                    processRequests(books, "input/requests.txt", report);
                    writeInventory(books, report);
                    writeLine(report, "Book Count: " + Book.bookCount);
                } catch (IOException | EmptyInputFileException e) {
                    status = "stopped: " + safeMessage(e);
                    logFileError(e);
                    writeLine(report, "Processing stopped: "
                            + e.getClass().getSimpleName() + ": " + safeMessage(e));
                }

                writeSummary(report);
            }
        } catch (IOException e) {
            status = "failed: " + safeMessage(e);
            logFileError(e);
        }

        // The program emits exactly one console status line.
        System.out.println("Library Management System " + status + ".");
    }

    private static void resetSummary() {
        recordsRead = 0;
        recordsAccepted = 0;
        recordsRejected = 0;
        Book.bookCount = 0;
    }

    public static String formatMoney(double amount) {
        return String.format("%.2f", amount);
    }

    private static void startErrorLog() throws IOException {
        try (BufferedWriter log =
                new BufferedWriter(new FileWriter(ERROR_FILE, true))) {
            log.newLine();
            log.write("===== Run started at "
                    + OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                    + " =====");
            log.newLine();
        }
    }

    private static void logRejected(String fileName, InputRow row,
            Exception exception) {
        try (BufferedWriter log =
                new BufferedWriter(new FileWriter(ERROR_FILE, true))) {
            log.write(fileName + " | line " + row.lineNumber
                    + " | original text: " + row.text
                    + " | " + exception.getClass().getSimpleName()
                    + ": " + safeMessage(exception));
            log.newLine();
        } catch (IOException ignored) {
            // Keep the single-line console status requirement.
        }
    }

    private static void logFileError(Exception exception) {
        try (BufferedWriter log =
                new BufferedWriter(new FileWriter(ERROR_FILE, true))) {
            log.write("FILE ERROR | " + exception.getClass().getSimpleName()
                    + ": " + safeMessage(exception));
            log.newLine();
        } catch (IOException ignored) {
            // There is no further recovery if the error log itself is unavailable.
        }
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null ? "(no message)"
                : message.replace('\r', ' ').replace('\n', ' ');
    }

    public static Book[] readBooks(String fileName)
            throws IOException, EmptyInputFileException {
        ParsedFile file = readInputFile(fileName);
        List<Book> acceptedBooks = new ArrayList<>();

        for (InputRow row : file.rows) {
            recordsRead++;
            if (recordsRead > file.declaredCount) {
                reject(fileName, row, new InvalidRecordException(
                        "More book records were found than the header declares."));
                continue;
            }

            try {
                String[] fields = splitFields(row.text);
                Book book;

                if (fields.length == 6 && fields[0].equals("B")) {
                    requireText(fields[2], "title");
                    requireText(fields[3], "author");
                    double price = parseDouble(fields[4], "price");
                    int copies = parseInt(fields[5], "copies");
                    book = new Book(parseInt(fields[1], "book ID"),
                            fields[2], fields[3], price, copies);
                } else if (fields.length == 8 && fields[0].equals("P")) {
                    requireText(fields[2], "title");
                    requireText(fields[3], "author");
                    double price = parseDouble(fields[4], "price");
                    int copies = parseInt(fields[5], "copies");
                    double deposit = parseDouble(fields[6], "security deposit");
                    boolean depositPaid = parseBoolean(fields[7], "deposit-paid value");
                    book = new PremiumBook(parseInt(fields[1], "book ID"),
                            fields[2], fields[3], price, copies, deposit, depositPaid);
                } else {
                    throw new InvalidRecordException(
                            "Expected B with 6 fields or P with 8 fields.");
                }

                acceptedBooks.add(book);
                recordsAccepted++;
            } catch (InvalidPriceException | InvalidDepositException
                    | InvalidQuantityException | InvalidRecordException e) {
                // PremiumBook calls Book's constructor before checking its deposit.
                // Undo that constructor's counter increment for a rejected deposit.
                if (e instanceof InvalidDepositException) {
                    Book.bookCount--;
                }
                reject(fileName, row, e);
            }
        }

        if (file.rows.size() < file.declaredCount) {
            logFileError(new InvalidRecordException(fileName + " declares "
                    + file.declaredCount + " records but contains "
                    + file.rows.size() + " nonblank, noncomment records."));
        }

        return acceptedBooks.toArray(new Book[0]);
    }

    private static ParsedFile readInputFile(String fileName)
            throws IOException, EmptyInputFileException {
        File input = new File(fileName);
        if (!input.exists()) {
            throw new IOException("Input file does not exist: " + fileName);
        }
        if (!input.isFile()) {
            throw new IOException("Input path is not a file: " + fileName);
        }
        if (!input.canRead()) {
            throw new IOException("Input file is not readable: " + fileName);
        }

        try (BufferedReader reader =
                new BufferedReader(new FileReader(input))) {
            String header = null;
            int headerLine = 0;
            List<InputRow> rows = new ArrayList<>();
            String line;
            int physicalLine = 0;

            while ((line = reader.readLine()) != null) {
                physicalLine++;
                if (isIgnored(line)) {
                    continue;
                }
                if (header == null) {
                    header = line.trim();
                    headerLine = physicalLine;
                } else {
                    rows.add(new InputRow(physicalLine, line));
                }
            }

            if (header == null) {
                throw new EmptyInputFileException(
                        "Input file is empty or has no record-count header: " + fileName);
            }

            int declaredCount;
            try {
                declaredCount = Integer.parseInt(header);
                if (declaredCount < 0) {
                    throw new NumberFormatException("negative record count");
                }
            } catch (NumberFormatException e) {
                throw new EmptyInputFileException(
                        "Invalid record-count header at line " + headerLine
                                + " in " + fileName + ": " + header, e);
            }
            return new ParsedFile(declaredCount, rows);
        }
    }

    private static void processRequests(Book[] books, String fileName,
            BufferedWriter report)
            throws IOException, EmptyInputFileException {
        ParsedFile file = readInputFile(fileName);
        writeLine(report, "REQUEST RESULTS");
        writeLine(report, "---------------");

        int requestNumber = 0;
        for (InputRow row : file.rows) {
            recordsRead++;
            requestNumber++;
            if (requestNumber > file.declaredCount) {
                reject(fileName, row, new InvalidRecordException(
                        "More request records were found than the header declares."));
                writeLine(report, "Request line " + row.lineNumber
                        + " failed: record count exceeded.");
                writeLine(report, "");
                continue;
            }

            try {
                String[] fields = splitFields(row.text);
                if (fields.length != 4) {
                    throw new InvalidRecordException(
                            "Expected request format: bookId,daysLate,quantity,discount.");
                }

                int bookId = parseInt(fields[0], "book ID");
                int daysLate = parseInt(fields[1], "days late");
                int quantity = parseInt(fields[2], "quantity");
                double discount = parseDouble(fields[3], "discount");
                if (daysLate < 0 || quantity <= 0) {
                    throw new InvalidQuantityException(
                            "Days late must be nonnegative and quantity must be positive.");
                }
                if (discount < 0 || discount > 100) {
                    throw new InvalidDiscountException(
                            "Discount must be between 0 and 100.");
                }

                Book found = findBook(books, bookId);
                if (found instanceof PremiumBook
                        && !((PremiumBook) found).isDepositPaid()) {
                    throw new DepositNotPaidException(
                            "Security deposit has not been paid for book ID " + bookId + ".");
                }
                if (quantity > found.getCopiesAvailable()) {
                    throw new BookNotAvailableException(
                            "Not enough copies are available for book ID " + bookId + ".");
                }

                for (int i = 0; i < quantity; i++) {
                    if (!found.issueBook()) {
                        throw new BookNotAvailableException(
                                "Could not issue a requested copy of book ID " + bookId + ".");
                    }
                }

                // All calls use the parent reference. Overrides dispatch for PremiumBook.
                double fine = found.calculateLateFine(daysLate);
                double fullCost = found.totalCost(quantity);
                double discountedCost = found.totalCost(quantity, discount);

                writeLine(report, "Request line: " + row.lineNumber);
                writeLine(report, "Book ID: " + found.getBookId());
                writeLine(report, "Title: " + found.getTitle());
                writeLine(report, "Issue Status: Successful (" + quantity + " cop"
                        + (quantity == 1 ? "y" : "ies") + ")");
                writeLine(report, "Late Fine: " + formatMoney(fine));
                writeLine(report, "Cost Before Discount: " + formatMoney(fullCost));
                writeLine(report, "Total Cost: " + formatMoney(discountedCost));
                if (found instanceof PremiumBook) {
                    PremiumBook premium = (PremiumBook) found;
                    writeLine(report, "Deposit Refund: "
                            + formatMoney(premium.refundDeposit(daysLate)));
                }
                writeLine(report, "");
                recordsAccepted++;
            } catch (BookNotFoundException | BookNotAvailableException
                    | DepositNotPaidException | InvalidQuantityException
                    | InvalidDiscountException | InvalidRecordException e) {
                reject(fileName, row, e);
                writeLine(report, "Request line " + row.lineNumber
                        + " failed: " + e.getClass().getSimpleName()
                        + " — " + safeMessage(e));
                writeLine(report, "");
            }
        }

        if (file.rows.size() < file.declaredCount) {
            logFileError(new InvalidRecordException(fileName + " declares "
                    + file.declaredCount + " requests but contains "
                    + file.rows.size() + " nonblank, noncomment records."));
        }
    }

    private static Book findBook(Book[] books, int bookId)
            throws BookNotFoundException {
        for (Book book : books) {
            if (book != null && book.getBookId() == bookId) {
                return book;
            }
        }
        throw new BookNotFoundException("Book ID not found: " + bookId + ".");
    }

    private static void writeInventory(Book[] books, BufferedWriter report)
            throws IOException {
        writeLine(report, "LIBRARY INVENTORY");
        writeLine(report, "=================");
        for (Book book : books) {
            // display is overridden by PremiumBook and dispatched through Book.
            book.display(report);
            writeLine(report, "Cost for one copy: " + formatMoney(book.totalCost(1)));
            writeLine(report, "Cost for one copy with 10% discount: "
                    + formatMoney(book.totalCost(1, 10.0)));
            writeLine(report, "");
        }

        writeLine(report, "PRICE COMPARISON");
        if (books.length >= 2) {
            writeLine(report, "Costlier of first two book IDs: "
                    + books[0].comparePrice(books[1]));
        } else {
            writeLine(report, "Costlier of first two book IDs: unavailable");
        }
        writeLine(report, "findPremiumTitle result (highest-priced book ID): "
                + Book.findPremiumTitle(books));
    }

    private static void writeSummary(BufferedWriter report) throws IOException {
        writeLine(report, "");
        writeLine(report, "Record Summary: records read=" + recordsRead
                + ", accepted=" + recordsAccepted
                + ", rejected=" + recordsRejected);
    }

    private static void reject(String fileName, InputRow row, Exception exception) {
        recordsRejected++;
        logRejected(fileName, row, exception);
    }

    private static String[] splitFields(String line) {
        String[] fields = line.split(",", -1);
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].trim();
        }
        return fields;
    }

    private static boolean isIgnored(String line) {
        String trimmed = line.trim();
        return trimmed.isEmpty() || trimmed.startsWith("#");
    }

    private static void requireText(String value, String fieldName)
            throws InvalidRecordException {
        if (value.isEmpty()) {
            throw new InvalidRecordException(fieldName + " cannot be empty.");
        }
    }

    private static int parseInt(String value, String fieldName)
            throws InvalidRecordException {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidRecordException(
                    "Invalid integer for " + fieldName + ": " + value, e);
        }
    }

    private static double parseDouble(String value, String fieldName)
            throws InvalidRecordException {
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed)) {
                throw new NumberFormatException("value must be finite");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new InvalidRecordException(
                    "Invalid number for " + fieldName + ": " + value, e);
        }
    }

    private static boolean parseBoolean(String value, String fieldName)
            throws InvalidRecordException {
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new InvalidRecordException(
                "Invalid boolean for " + fieldName + ": " + value);
    }

    private static void writeLine(BufferedWriter writer, String line)
            throws IOException {
        writer.write(line);
        writer.newLine();
    }

    private static final class InputRow {
        private final int lineNumber;
        private final String text;

        private InputRow(int lineNumber, String text) {
            this.lineNumber = lineNumber;
            this.text = text;
        }
    }

    private static final class ParsedFile {
        private final int declaredCount;
        private final List<InputRow> rows;

        private ParsedFile(int declaredCount, List<InputRow> rows) {
            this.declaredCount = declaredCount;
            this.rows = rows;
        }
    }
}
