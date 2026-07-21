// LibraryApp.java
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Model Classes

abstract class Book {
    private String bookId, title, author, isbn;
    private boolean isAvailable;

    public Book(String bookId, String title, String author, String isbn) {
        this.bookId = bookId;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.isAvailable = true;
    }

    public String getBookId() { return bookId; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }

    public abstract double calculateLateFee(int daysLate);
}

class PhysicalBook extends Book {
    private String shelfLocation;
    private int pageCount;

    public PhysicalBook(String id, String title, String author, String isbn,
                        String shelf, int pages) {
        super(id, title, author, isbn);
        this.shelfLocation = shelf;
        this.pageCount = pages;
    }

    @Override
    public double calculateLateFee(int daysLate) {
        return daysLate * 1.0;
    }
}

class EBook extends Book {
    private double fileSizeMB;
    private String format;

    public EBook(String id, String title, String author, String isbn,
                 double size, String format) {
        super(id, title, author, isbn);
        this.fileSizeMB = size;
        this.format = format;
    }

    @Override
    public double calculateLateFee(int daysLate) {
        return daysLate * 0.5;
    }
}

class Member {
    private String memberId, name, email, phone;

    public Member(String id, String name, String email, String phone) {
        this.memberId = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public String getMemberId() { return memberId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
}

class Loan {
    private String loanId;
    private Book book;
    private Member member;
    private LocalDate borrowDate, dueDate, returnDate;
    private double lateFee;

    public Loan(String loanId, Book book, Member member,
                LocalDate borrowDate, LocalDate dueDate) {
        this.loanId = loanId;
        this.book = book;
        this.member = member;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.lateFee = 0.0;
    }

    public Book getBook() { return book; }
    public Member getMember() { return member; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate date) { this.returnDate = date; }
    public double getLateFee() { return lateFee; }

    public void calculateAndSetLateFee() {
        if (returnDate != null && returnDate.isAfter(dueDate)) {
            int daysLate = (int) java.time.temporal.ChronoUnit.DAYS.between(dueDate, returnDate);
            lateFee = book.calculateLateFee(daysLate);
        } else {
            lateFee = 0.0;
        }
    }

    @Override
    public String toString() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String ret = returnDate == null ? "Not returned" : returnDate.format(f);
        return String.format("Loan %s | Book: %s | Member: %s | Borrow: %s | Due: %s | Return: %s | Fee: $%.2f",
                loanId, book.getBookId(), member.getMemberId(),
                borrowDate.format(f), dueDate.format(f), ret, lateFee);
    }
}

// Controller

class Library {
    private Map<String, Book> books = new HashMap<>();
    private Map<String, Member> members = new HashMap<>();
    private Map<String, Loan> loans = new HashMap<>();
    private int loanCounter = 1;

    public void addBook(Book b) { books.put(b.getBookId(), b); }
    public void registerMember(Member m) { members.put(m.getMemberId(), m); }

    public String checkoutBook(String bookId, String memberId) throws Exception {
        Book book = books.get(bookId);
        if (book == null) throw new Exception("Book not found.");
        if (!book.isAvailable()) throw new Exception("Book already checked out.");
        Member member = members.get(memberId);
        if (member == null) throw new Exception("Member not found.");

        book.setAvailable(false);
        String loanId = "L" + loanCounter++;
        Loan loan = new Loan(loanId, book, member, LocalDate.now(), LocalDate.now().plusDays(14));
        loans.put(loanId, loan);
        return loanId;
    }

    public double returnBook(String bookId) throws Exception {
        Book book = books.get(bookId);
        if (book == null) throw new Exception("Book not found.");
        if (book.isAvailable()) throw new Exception("Book is not borrowed.");

        Loan active = null;
        for (Loan l : loans.values()) {
            if (l.getBook().getBookId().equals(bookId) && l.getReturnDate() == null) {
                active = l; break;
            }
        }
        if (active == null) throw new Exception("No active loan found.");

        active.setReturnDate(LocalDate.now());
        active.calculateAndSetLateFee();
        book.setAvailable(true);
        return active.getLateFee();
    }

    public Collection<Book> getAllBooks() { return books.values(); }
    public Collection<Member> getAllMembers() { return members.values(); }
    public Collection<Loan> getAllLoans() { return loans.values(); }
}

// Simple Swing GUI

public class LibraryApp extends JFrame {
    private Library library = new Library();

    public LibraryApp() {
        setTitle("📚 Simple Library Manager");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(3, 2, 10, 10));

        JButton addBookBtn = new JButton("Add Book");
        JButton addMemberBtn = new JButton("Register Member");
        JButton checkoutBtn = new JButton("Checkout");
        JButton returnBtn = new JButton("Return");
        JButton showBooksBtn = new JButton("Show Books");
        JButton showLoansBtn = new JButton("Show Loans");

        addBookBtn.addActionListener(e -> addBook());
        addMemberBtn.addActionListener(e -> registerMember());
        checkoutBtn.addActionListener(e -> checkout());
        returnBtn.addActionListener(e -> returnBook());
        showBooksBtn.addActionListener(e -> showBooks());
        showLoansBtn.addActionListener(e -> showLoans());

        add(addBookBtn);
        add(addMemberBtn);
        add(checkoutBtn);
        add(returnBtn);
        add(showBooksBtn);
        add(showLoansBtn);

        loadSampleData();
    }

    private void addBook() {
        try {
            String id = JOptionPane.showInputDialog(this, "Book ID:");
            if (id == null) return;
            String title = JOptionPane.showInputDialog(this, "Title:");
            if (title == null) return;
            String author = JOptionPane.showInputDialog(this, "Author:");
            if (author == null) return;
            String isbn = JOptionPane.showInputDialog(this, "ISBN:");
            if (isbn == null) return;

            String[] types = {"Physical", "EBook"};
            int choice = JOptionPane.showOptionDialog(this, "Book type?", "Type",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, types, types[0]);

            Book book;
            if (choice == 0) {
                String shelf = JOptionPane.showInputDialog(this, "Shelf Location:");
                if (shelf == null) return;
                int pages = Integer.parseInt(JOptionPane.showInputDialog(this, "Page Count:"));
                book = new PhysicalBook(id, title, author, isbn, shelf, pages);
            } else {
                double size = Double.parseDouble(JOptionPane.showInputDialog(this, "File Size (MB):"));
                String format = JOptionPane.showInputDialog(this, "Format (e.g., PDF, EPUB):");
                if (format == null) return;
                book = new EBook(id, title, author, isbn, size, format);
            }
            library.addBook(book);
            JOptionPane.showMessageDialog(this, "Book added successfully!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registerMember() {
        try {
            String id = JOptionPane.showInputDialog(this, "Member ID:");
            if (id == null) return;
            String name = JOptionPane.showInputDialog(this, "Full Name:");
            if (name == null) return;
            String email = JOptionPane.showInputDialog(this, "Email:");
            if (email == null) return;
            String phone = JOptionPane.showInputDialog(this, "Phone:");
            if (phone == null) return;
            library.registerMember(new Member(id, name, email, phone));
            JOptionPane.showMessageDialog(this, "Member registered!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void checkout() {
        try {
            String bookId = JOptionPane.showInputDialog(this, "Enter Book ID:");
            if (bookId == null) return;
            String memberId = JOptionPane.showInputDialog(this, "Enter Member ID:");
            if (memberId == null) return;
            String loanId = library.checkoutBook(bookId, memberId);
            JOptionPane.showMessageDialog(this, "Checked out! Loan ID: " + loanId);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Checkout Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void returnBook() {
        try {
            String bookId = JOptionPane.showInputDialog(this, "Enter Book ID to return:");
            if (bookId == null) return;
            double fee = library.returnBook(bookId);
            String msg = fee > 0 ? "Late fee: $" + String.format("%.2f", fee) : "Returned on time – no fee.";
            JOptionPane.showMessageDialog(this, msg);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Return Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showBooks() {
        StringBuilder sb = new StringBuilder("📖 All Books:\n\n");
        for (Book b : library.getAllBooks()) {
            sb.append(b.getBookId()).append(": ").append(b.getTitle())
              .append(" by ").append(b.getAuthor())
              .append(" [").append(b.isAvailable() ? "Available" : "Checked out").append("]\n");
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Book List", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showLoans() {
        StringBuilder sb = new StringBuilder("📋 All Loans:\n\n");
        for (Loan l : library.getAllLoans()) {
            sb.append(l.toString()).append("\n");
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Loan History", JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadSampleData() {
        library.addBook(new PhysicalBook("B001", "The Great Gatsby", "F. Scott Fitzgerald", "978-0-7432-7356-5", "A3-12", 180));
        library.addBook(new PhysicalBook("B002", "To Kill a Mockingbird", "Harper Lee", "978-0-06-112008-4", "B2-08", 281));
        library.addBook(new EBook("B003", "Digital Fortress", "Dan Brown", "978-0-385-50427-2", 2.5, "EPUB"));
        library.addBook(new EBook("B004", "The Alchemist", "Paulo Coelho", "978-0-06-250217-9", 1.8, "PDF"));
        library.registerMember(new Member("M001", "Alice Johnson", "alice@email.com", "555-0101"));
        library.registerMember(new Member("M002", "Bob Smith", "bob@email.com", "555-0102"));
        try { library.checkoutBook("B001", "M001"); } catch (Exception e) {}
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LibraryApp().setVisible(true));
    }
}