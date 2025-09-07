package Quiz.App.Quiz.App.repository;

import Quiz.App.Quiz.App.entity.UserAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserAnswerRepository extends JpaRepository<UserAnswer, Long> {
    List<UserAnswer> findByQuizResultId(Long quizResultId);
    void deleteByQuizResultId(Long quizResultId);
}
