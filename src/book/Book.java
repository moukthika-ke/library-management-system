package book;

import java.io.BufferedWriter;
import java.io.IOException;

import exceptions.InvalidPriceException;
import exceptions.InvalidQuantityException;
import exceptions.InvalidDiscountException;

public class Book {
	
    // Private instance variables
    private int bookId;
    private String title;
    private String author;
    private double price;
    private int copiesAvailable;

    // Static variables
    public static String libraryName = "City Central Library";
    public static double lateFeePerDay = 5.0;
    public static int loanPeriodDays = 7;
    public static int bookCount = 0;

    // No-argument constructor
    // Only this constructor increments bookCount
    public Book() {
        bookCount++;
        bookId = 0;
        title = "";
        author = "";
        price = 0.0;
        copiesAvailable = 0;
    }

    // Constructor with bookId and title
    public Book(int bookId, String title) {
        this();
        this.bookId = bookId;
        this.title = title;
    }

    // Full constructor
    public Book(int bookId, String title, String author,
                double price, int copies)
                throws InvalidPriceException {

        this();
        this.bookId = bookId;
        this.title = title;
        this.author = author;

        try {
            setPrice(price);
            setCopiesAvailable(copies);
        } catch (InvalidPriceException | InvalidQuantityException e) {
            bookCount--;      // this object was never really created
            throw e;
        }
    }

    // Getters
    public int getBookId() {
        return bookId;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public double getPrice() {
        return price;
    }

    public int getCopiesAvailable() {
        return copiesAvailable;
    }

    // Setters
    public void setBookId(int bookId) {
        this.bookId = bookId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public void setPrice(double price)
            throws InvalidPriceException {

        if (price < 0) {
            throw new InvalidPriceException(
                "Price cannot be negative: " + price, price);
        }

        this.price = price;
    }

    public void setCopiesAvailable(int copiesAvailable) {

        if (copiesAvailable < 0) {
            throw new InvalidQuantityException(
                "Copies available cannot be negative.");
        }

        this.copiesAvailable = copiesAvailable;
    }

    // Issue one copy if available
    public boolean issueBook() {

        if (copiesAvailable > 0) {
            copiesAvailable--;
            return true;
        }

        return false;
    }

    // Calculate late fine
    public double calculateLateFine(int daysLate) {

        if (daysLate < 0) {
            throw new InvalidQuantityException(
                "Days late cannot be negative.");
        }

        return daysLate * lateFeePerDay;
    }

    // Calculate total cost without discount
    public double totalCost(int quantity) {

        if (quantity <= 0) {
            throw new InvalidQuantityException(
                "Quantity must be greater than zero.");
        }

        return price * quantity;
    }

    // Overloaded method: calculate cost with discount
    public double totalCost(int quantity, double discountPercent) {

        if (quantity <= 0) {
            throw new InvalidQuantityException(
                "Quantity must be greater than zero.");
        }

        if (discountPercent < 0 || discountPercent > 100) {
            throw new InvalidDiscountException(
                "Discount must be between 0 and 100.");
        }

        return price * quantity
               * (1 - discountPercent / 100.0);
    }

    // Compare prices of two books
    // Returns the ID of the costlier book
    // If prices are equal, returns this book's ID
    public int comparePrice(Book other) {

        if (other == null) {
            throw new IllegalArgumentException(
                "Book cannot be null.");
        }

        if (this.price >= other.price) {
            return this.bookId;
        }

        return other.bookId;
    }

    // Display book details in an output file
    public void display(BufferedWriter bw)
            throws IOException {

        bw.write("Book ID: " + bookId);
        bw.newLine();

        bw.write("Title: " + title);
        bw.newLine();

        bw.write("Author: " + author);
        bw.newLine();

        bw.write("Price: " + String.format("%.2f", price));
        bw.newLine();

        bw.write("Copies Available: " + copiesAvailable);
        bw.newLine();
    }

    // Find the highest-priced book in the array
    public static int findPremiumTitle(Book[] books) {

        if (books == null) {
            return -1;
        }

        Book highest = null;

        for (Book book : books) {

            if (book != null) {

                if (highest == null ||
                    book.getPrice() > highest.getPrice()) {

                    highest = book;
                }
            }
        }

        if (highest == null) {
            return -1;
        }

        return highest.getBookId();
    }
    
}