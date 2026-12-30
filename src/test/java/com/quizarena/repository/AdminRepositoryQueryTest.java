package com.quizarena.repository;

import com.quizarena.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:quizarena_audit;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdminRepositoryQueryTest {
    @Autowired
    private UserRepository users;
    @Autowired
    private QuizRepository quizzes;
    @Autowired
    private QuizAttemptRepository attempts;

    @Test
    void participantAndAdminReportFiltersReturnOnlyMatchingRecords() {
        User admin = users.saveAndFlush(new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        User participant = users.saveAndFlush(
                new User("alice", "alice@example.com", "Alice Example", "hash", Role.USER));
        Quiz quiz = quizzes.saveAndFlush(new Quiz("Science Quiz", "Description", "Science", Difficulty.EASY, 10,
                Instant.now().minusSeconds(10), Instant.now().plusSeconds(600), admin));
        QuizAttempt attempt = attempts.saveAndFlush(
                new QuizAttempt(participant, quiz, Instant.now().minusSeconds(60), Instant.now(), 10));
        attempt.finish(AttemptStatus.SUBMITTED, Instant.now(), 8, 1, 0, 0, 45);
        attempts.saveAndFlush(attempt);

        assertEquals(List.of(participant), users.searchParticipants(Role.USER, "alice"));
        assertTrue(users.searchParticipants(Role.USER, "").stream().noneMatch(user -> user.getRole() == Role.ADMIN));
        assertEquals(List.of(attempt), attempts.searchAdminResults(null, quiz.getId(), "science"));
        assertEquals(8.0, attempts.averageScore(List.of(AttemptStatus.SUBMITTED, AttemptStatus.EXPIRED),
                quiz.getId(), "alice"));
    }

    @Test
    void loginIdentityLookupMatchesUsernameOrEmailIgnoringCase() {
        users.saveAndFlush(new User("alice", "alice@example.com", "Alice", "hash", Role.USER));

        assertEquals("alice", users.findByUsernameIgnoreCaseOrEmailIgnoreCase("ALICE", "ALICE")
                .orElseThrow().getUsername());
        assertEquals("alice", users.findByUsernameIgnoreCaseOrEmailIgnoreCase(
                "ALICE@EXAMPLE.COM", "ALICE@EXAMPLE.COM").orElseThrow().getUsername());
    }
}
