package com.quizarena.repository;

import com.quizarena.model.User;
import com.quizarena.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);
    boolean existsByEmailIgnoreCase(String email);
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);
    long countByRole(com.quizarena.model.Role role);
    List<User> findTop5ByOrderByCreatedAtDesc();
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("select u from User u where u.role = :role and "
            + "(:term = '' or lower(u.username) like lower(concat('%', :term, '%')) "
            + "or lower(u.email) like lower(concat('%', :term, '%')) "
            + "or lower(u.displayName) like lower(concat('%', :term, '%'))) "
            + "order by u.createdAt desc")
    List<User> searchParticipants(@Param("role") Role role, @Param("term") String term);
}
