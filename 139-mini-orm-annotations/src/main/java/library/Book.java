// 139-Book.java
// Author: Furkan Yavuz Genç
// Description: A book of the library.

package library;

import orm.Column;
import orm.Entity;
import orm.Id;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Book {

    public enum State {
        AVAILABLE, BORROWED
    }

    @Id
    private Long id;

    @Column(required = true)
    private String title;

    @Column(required = true)
    private Author author;

    private LocalDate publishedOn;
    private BigDecimal price;

    @Column(required = true)
    private State state = State.AVAILABLE;

    protected Book() {
    }

    public Book(String title, Author author, LocalDate publishedOn, BigDecimal price) {
        this.title = title;
        this.author = author;
        this.publishedOn = publishedOn;
        this.price = price;
    }

    public void borrow() {
        if (state == State.BORROWED) {
            throw new IllegalStateException("This book is already borrowed.");
        }
        state = State.BORROWED;
    }

    @Override
    public String toString() {
        return title + " by " + author.getName() + " (" + publishedOn.getYear() + "), " + price + ", " + state;
    }
}
