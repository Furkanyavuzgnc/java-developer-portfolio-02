// 130-UserRepository.java
// Author: Furkan Yavuz Genç
// Description: Access to the table of users.

package notes.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByName(String name);

    boolean existsByName(String name);
}
