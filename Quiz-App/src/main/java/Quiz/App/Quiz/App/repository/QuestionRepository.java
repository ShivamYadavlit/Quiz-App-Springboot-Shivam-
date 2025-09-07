package Quiz.App.Quiz.App.repository;

import Quiz.App.Quiz.App.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuizId(Long quizId);
    void deleteByQuizId(Long quizId);
}
