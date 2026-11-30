package exceptions;

public class InvalidPriceException extends Exception {
    private final double rejectedPrice;

    public InvalidPriceException(String message) {
        super(message);
        this.rejectedPrice = Double.NaN;
    }

    public InvalidPriceException(String message, Throwable cause) {
        super(message, cause);
        this.rejectedPrice = Double.NaN;
    }

    public InvalidPriceException(String message, double rejectedPrice) {
        super(message);
        this.rejectedPrice = rejectedPrice;
    }

    public double getRejectedPrice() {
        return rejectedPrice;
    }
}
