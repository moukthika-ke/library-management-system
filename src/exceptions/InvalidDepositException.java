package exceptions;

public class InvalidDepositException extends Exception {
    public InvalidDepositException(String message) { super(message); }
    public InvalidDepositException(String message, Throwable cause) {
        super(message, cause);
    }
}
