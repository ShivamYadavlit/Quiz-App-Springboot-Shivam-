package Quiz.App.Quiz.App.repository;

import Quiz.App.Quiz.App.entity.QuizResult;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface QuizResultRepository extends JpaRepository<QuizResult, Long> {
    List<QuizResult> findByUserIdOrderByCompletedAtDesc(Long userId);
    List<QuizResult> findByQuizIdOrderByScoreDesc(Long quizId);
    List<QuizResult> findByUserId(Long userId);
    void deleteByUserId(Long userId);
    
    // Count queries
    Long countByUserId(Long userId);
    
    // Leaderboard specific methods with Pageable
    List<QuizResult> findByCompletedAtAfterOrderByScoreDesc(LocalDateTime fromDate, Pageable pageable);
    List<QuizResult> findAllByOrderByScoreDesc(Pageable pageable);
    
    @Query("SELECT qr FROM QuizResult qr ORDER BY qr.score DESC")
    List<QuizResult> findTopScorers(Pageable pageable);
    
    @Query("SELECT qr FROM QuizResult qr WHERE qr.quiz.id = :quizId ORDER BY qr.score DESC")
    List<QuizResult> findTopByQuizId(@Param("quizId") Long quizId, Pageable pageable);
    
    // Weekly leaderboard
    @Query("SELECT qr FROM QuizResult qr WHERE qr.completedAt >= :weekStart ORDER BY qr.score DESC")
    List<QuizResult> findWeeklyTopScores(@Param("weekStart") LocalDateTime weekStart, Pageable pageable);
    
    // Monthly leaderboard  
    @Query("SELECT qr FROM QuizResult qr WHERE qr.completedAt >= :monthStart ORDER BY qr.score DESC")
    List<QuizResult> findMonthlyTopScores(@Param("monthStart") LocalDateTime monthStart, Pageable pageable);
    
    // Get quiz statistics for user history
    @Query("SELECT qr.quiz.id, qr.quiz.title, qr.quiz.description, qr.quiz.totalMarks, " +
           "COUNT(qr.id) as attemptCount, " +
           "MAX(qr.score) as bestScore, " +
           "AVG(CAST(qr.score AS DOUBLE)) as averageScore, " +
           "MIN(qr.completedAt) as firstAttempt, " +
           "MAX(qr.completedAt) as lastAttempt " +
           "FROM QuizResult qr WHERE qr.user.id = :userId " +
           "GROUP BY qr.quiz.id, qr.quiz.title, qr.quiz.description, qr.quiz.totalMarks " +
           "ORDER BY MAX(qr.completedAt) DESC")
    List<Object[]> findQuizStatisticsByUserId(Long userId);
    
    // Get latest score for each quiz by user
    @Query("SELECT qr FROM QuizResult qr WHERE qr.user.id = :userId AND qr.quiz.id = :quizId " +
           "ORDER BY qr.completedAt DESC")
    List<QuizResult> findLatestAttemptByUserAndQuiz(@Param("userId") Long userId, @Param("quizId") Long quizId, Pageable pageable);
    
    // User ranking queries
    @Query("SELECT qr FROM QuizResult qr WHERE qr.user.id = :userId ORDER BY qr.score DESC")
    List<QuizResult> findUserResults(@Param("userId") Long userId, Pageable pageable);
    
    // Leaderboard statistics
    @Query("SELECT COUNT(DISTINCT qr.user.id) FROM QuizResult qr")
    Long countDistinctUsers();
    
    @Query("SELECT COUNT(qr.id) FROM QuizResult qr")
    Long countTotalAttempts();
    
    @Query("SELECT AVG(CAST(qr.score AS DOUBLE)) FROM QuizResult qr")
    Double getAverageScore();
    
    @Query("SELECT MAX(qr.score) FROM QuizResult qr")
    Integer getHighestScore();
    
    @Query("SELECT qr.user.username, COUNT(qr.id) FROM QuizResult qr " +
           "GROUP BY qr.user.id, qr.user.username " +
           "ORDER BY COUNT(qr.id) DESC")
    List<Object[]> findMostActiveUser(Pageable pageable);
    
    @Query("SELECT qr.user.id, qr.user.username, AVG(CAST(qr.score AS DOUBLE)), COUNT(qr.id), " +
           "AVG(CASE WHEN qr.totalQuestions > 0 THEN CAST(qr.score AS DOUBLE) / qr.totalQuestions * 100 ELSE 0 END) " +
           "FROM QuizResult qr " +
           "GROUP BY qr.user.id, qr.user.username " +
           "HAVING COUNT(qr.id) >= 1 " +
           "ORDER BY AVG(CAST(qr.score AS DOUBLE)) DESC")
    List<Object[]> findTopPerformersByAverageScore(Pageable pageable);
    
    // Additional queries for enhanced admin functionality
    @Query("SELECT AVG(CAST(qr.score AS DOUBLE)) FROM QuizResult qr WHERE qr.user.id = :userId")
    Double getAverageScoreByUserId(@Param("userId") Long userId);
    
    @Query("SELECT MAX(qr.score) FROM QuizResult qr WHERE qr.user.id = :userId")
    Integer getBestScoreByUserId(@Param("userId") Long userId);
    
    @Query("SELECT qr.user.username, COUNT(qr.id), SUM(qr.score), AVG(CAST(qr.score AS DOUBLE)), MAX(qr.completedAt) " +
           "FROM QuizResult qr " +
           "GROUP BY qr.user.id, qr.user.username " +
           "ORDER BY COUNT(qr.id) DESC")
    List<Object[]> findUserActivityReport();
    
    @Query("SELECT qr.quiz.title, COUNT(qr.id), AVG(CAST(qr.score AS DOUBLE)), MAX(qr.score), MIN(qr.score), " +
           "AVG(CASE WHEN qr.totalQuestions > 0 AND CAST(qr.score AS DOUBLE) / qr.totalQuestions >= 0.6 THEN 1.0 ELSE 0.0 END) * 100 " +
           "FROM QuizResult qr " +
           "GROUP BY qr.quiz.id, qr.quiz.title " +
           "ORDER BY COUNT(qr.id) DESC")
    List<Object[]> findQuizPerformanceReport();
    
    List<QuizResult> findByCompletedAtAfterOrderByCompletedAtDesc(LocalDateTime fromDate);
}
