package exceptions;

public class EmptyInputFileException extends Exception {
    public EmptyInputFileException(String message) { super(message); }
    public EmptyInputFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
