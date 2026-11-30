package book;

import java.io.BufferedWriter;
import java.io.IOException;

import exceptions.InvalidDepositException;
import exceptions.InvalidPriceException;

public class PremiumBook extends Book {
    private double securityDeposit;
    private boolean depositPaid;

    public static int premiumFineMultiplier = 2;

    public PremiumBook() {
        super();
        this.securityDeposit = 0.0;
        this.depositPaid = false;
    }

    public PremiumBook(int bookId, String title, String author, double price,
            int copies, double securityDeposit)
            throws InvalidPriceException, InvalidDepositException {
        this(bookId, title, author, price, copies, securityDeposit, false);
    }

    public PremiumBook(int bookId, String title, String author, double price,
            int copies, double securityDeposit, boolean depositPaid)
            throws InvalidPriceException, InvalidDepositException {
        super(bookId, title, author, price, copies);
        setSecurityDeposit(securityDeposit);
        this.depositPaid = depositPaid;
    }

    public double getSecurityDeposit() {
        return securityDeposit;
    }

    public boolean isDepositPaid() {
        return depositPaid;
    }

    public void setSecurityDeposit(double securityDeposit)
            throws InvalidDepositException {
        if (securityDeposit < 0) {
            throw new InvalidDepositException(
                    "Security deposit cannot be negative: " + securityDeposit);
        }
        this.securityDeposit = securityDeposit;
    }

    public void setDepositPaid(boolean depositPaid) {
        this.depositPaid = depositPaid;
    }

    @Override
    public boolean issueBook() {
        if (depositPaid) {
            return super.issueBook();
        }
        return false;
    }

    @Override
    public double calculateLateFine(int daysLate) {
        return super.calculateLateFine(daysLate) * premiumFineMultiplier;
    }

    public double refundDeposit(int daysLate) {
        double refund = securityDeposit - calculateLateFine(daysLate);
        return Math.max(refund, 0.0);
    }

    @Override
    public void display(BufferedWriter bw) throws IOException {
        super.display(bw);
        bw.write("Security Deposit: " + String.format("%.2f", securityDeposit));
        bw.newLine();
        bw.write("Deposit Paid: " + depositPaid);
        bw.newLine();
    }
}
