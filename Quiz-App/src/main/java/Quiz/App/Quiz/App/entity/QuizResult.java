package Quiz.App.Quiz.App.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "quiz_results")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuizResult {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;
    
    @Column(nullable = false)
    private Integer score;
    
    @Column(name = "total_questions")
    private Integer totalQuestions;
    
    @Column(name = "correct_answers")
    private Integer correctAnswers;
    
    @Column(name = "wrong_answers")
    private Integer wrongAnswers;
    
    @Column(name = "time_taken_seconds")
    private Integer timeTakenSeconds;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt = LocalDateTime.now();
    
    @OneToMany(mappedBy = "quizResult", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<UserAnswer> userAnswers;
    
    // Helper methods for leaderboard
    public Integer getTotalMarks() {
        return this.quiz != null ? this.quiz.getTotalMarks() : 0;
    }
    
    public Integer getTimeTaken() {
        return this.timeTakenSeconds != null ? this.timeTakenSeconds : 0;
    }
    
    public java.util.Date getCompletedAt() {
        return this.completedAt != null ? 
            java.util.Date.from(this.completedAt.atZone(java.time.ZoneId.systemDefault()).toInstant()) : 
            new java.util.Date();
    }
}
