package exceptions;

public class DepositNotPaidException extends Exception {
    public DepositNotPaidException(String message) { super(message); }
    public DepositNotPaidException(String message, Throwable cause) {
        super(message, cause);
    }
}
