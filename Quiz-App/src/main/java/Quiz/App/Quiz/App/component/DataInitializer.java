package Quiz.App.Quiz.App.component;

import Quiz.App.Quiz.App.entity.Quiz;
import Quiz.App.Quiz.App.entity.User;
import Quiz.App.Quiz.App.repository.QuestionRepository;
import Quiz.App.Quiz.App.repository.QuizRepository;
import Quiz.App.Quiz.App.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Override
    public void run(String... args) throws Exception {
        // Create default admin user if none exists
        if (userRepository.findByRole(User.Role.ADMIN).isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@quizapp.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(User.Role.ADMIN);
            
            userRepository.save(admin);
            System.out.println("=================================================");
            System.out.println("DEFAULT ADMIN USER CREATED:");
            System.out.println("Username: admin");
            System.out.println("Password: admin123");
            System.out.println("Email: admin@quizapp.com");
            System.out.println("=================================================");
        }

        // Update existing quizzes with difficulty levels if they don't have one
        List<Quiz> quizzesWithoutDifficulty = quizRepository.findAll().stream()
                .filter(quiz -> quiz.getDifficulty() == null)
                .toList();

        if (!quizzesWithoutDifficulty.isEmpty()) {
            System.out.println("Updating " + quizzesWithoutDifficulty.size() + " quizzes with difficulty levels...");
            
            for (Quiz quiz : quizzesWithoutDifficulty) {
                int questionCount = questionRepository.findByQuizId(quiz.getId()).size();
                
                // Set difficulty based on question count
                if (questionCount <= 5) {
                    quiz.setDifficulty("EASY");
                } else if (questionCount <= 15) {
                    quiz.setDifficulty("MEDIUM");
                } else {
                    quiz.setDifficulty("HARD");
                }
                
                quizRepository.save(quiz);
            }
            
            System.out.println("Quiz difficulty levels updated successfully!");
        }
    }
}
