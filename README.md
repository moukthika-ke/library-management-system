# Library Book Management System

A Core Java team project that manages a library's books and member requests using OOP, file handling and custom exception handling.

## Features
- Reads book records and request records from text files
- Supports regular books and premium books (with a security deposit)
- Calculates late fines, deposit refunds and purchase cost with discounts
- Validates every record and rejects bad ones without crashing
- Writes a full report and logs every error with its line number

## Concepts used
- Inheritance and polymorphism (Book, PremiumBook)
- Custom exceptions (invalid price, invalid quantity, book not found, deposit not paid and more)
- File handling with BufferedReader and BufferedWriter
- try-with-resources and multi-catch

## Input format
input/books.txt: first line is the number of records, then one book per line:
- Regular: B,id,title,author,price,copies
- Premium: P,id,title,author,price,copies,deposit,paid(true/false)

input/requests.txt: first line is the number of records, then:
- bookId,daysLate,purchaseQty,discountPercent

Blank lines and lines starting with # are ignored.

## Output
- output/library_report.txt: request results, inventory, price comparison and a summary (overwritten each run)
- output/errors.txt: rejected records and file errors (appended each run)

## How to run
Run these from the project's root folder:
javac main/*.java book/*.java exceptions/*.java
java main.LibraryManagement

## My contribution
I built the main class (LibraryManagement.java): reading and validating the input files, processing requests, and writing the report and error log.

## Team
- Member 1: K E MOUKTHIKA
- Member 2: OVIYA A
- Member 3: P PUIJITHA
- Member 4: HARSHINI REDDY
