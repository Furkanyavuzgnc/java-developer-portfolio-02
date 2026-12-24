// 139-Author.java
// Author: Furkan Yavuz Genç
// Description: An author of books.

package library;

import orm.Column;
import orm.Entity;
import orm.Id;

@Entity
public class Author {

    @Id
    private Long id;

    @Column(required = true, unique = true)
    private String name;

    protected Author() {
    }

    public Author(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
