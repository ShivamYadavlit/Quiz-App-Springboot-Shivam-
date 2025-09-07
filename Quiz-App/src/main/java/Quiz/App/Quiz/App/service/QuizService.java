package Quiz.App.Quiz.App.service;

import Quiz.App.Quiz.App.dto.QuizHistoryDto;
import Quiz.App.Quiz.App.dto.QuizResultResponse;
import Quiz.App.Quiz.App.dto.QuizSubmissionRequest;
import Quiz.App.Quiz.App.entity.*;
import Quiz.App.Quiz.App.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QuizService {
    
    @Autowired
    private QuizRepository quizRepository;
    
    @Autowired
    private QuestionRepository questionRepository;
    
    @Autowired
    private QuizResultRepository quizResultRepository;
    
    @Autowired
    private UserAnswerRepository userAnswerRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    public List<Quiz> getActiveQuizzes() {
        return quizRepository.findByIsActiveTrue();
    }
    
    public List<Quiz> getAllQuizzes() {
        return quizRepository.findAll();
    }
    
    public Quiz getQuizById(Long id) {
        return quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz not found"));
    }
    
    public List<Question> getQuizQuestions(Long quizId) {
        // Verify quiz exists
        getQuizById(quizId);
        List<Question> questions = questionRepository.findByQuizId(quizId);
        
        // Remove correct answers from response for security
        questions.forEach(question -> question.setCorrectAnswer(null));
        
        return questions;
    }
    
    @Transactional
    public QuizResultResponse submitQuiz(Long quizId, QuizSubmissionRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        
        // Get user by username
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        return performQuizSubmission(quizId, request, user);
    }
    
    @Transactional
    public QuizResultResponse submitQuizPublic(Long quizId, QuizSubmissionRequest request) {
        // For public submission, get username from request
        String username = request.getUsername();
        if (username == null || username.trim().isEmpty()) {
            throw new RuntimeException("Username is required for quiz submission");
        }
        
        // Get user by username
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        
        return performQuizSubmission(quizId, request, user);
    }
    
    private QuizResultResponse performQuizSubmission(Long quizId, QuizSubmissionRequest request, User user) {
        // Validate quiz exists
        Quiz quiz = getQuizById(quizId);
        
        // Get all questions for this quiz
        List<Question> questions = questionRepository.findByQuizId(quizId);
        
        // Calculate score
        int score = 0;
        int correctAnswers = 0;
        int wrongAnswers = 0;
        
        // Create quiz result
        QuizResult quizResult = new QuizResult();
        quizResult.setUser(user);
        quizResult.setQuiz(quiz);
        quizResult.setScore(score);
        quizResult.setTotalQuestions(questions.size());
        quizResult.setTimeTakenSeconds(request.getTimeTakenSeconds());
        
        QuizResult savedResult = quizResultRepository.save(quizResult);
        
        // Create user answers and calculate final score
        List<UserAnswer> userAnswers = new ArrayList<>();
        Map<Long, String> submittedAnswers = request.getAnswers();
        
        for (Question question : questions) {
            UserAnswer userAnswer = new UserAnswer();
            userAnswer.setQuizResult(savedResult);
            userAnswer.setQuestion(question);
            
            String submittedAnswer = submittedAnswers.get(question.getId());
            userAnswer.setSelectedAnswer(submittedAnswer);
            
            if (submittedAnswer != null && submittedAnswer.equals(question.getCorrectAnswer())) {
                userAnswer.setIsCorrect(true);
                userAnswer.setMarksObtained(question.getMarks());
                score += question.getMarks();
                correctAnswers++;
            } else {
                userAnswer.setIsCorrect(false);
                userAnswer.setMarksObtained(0);
                wrongAnswers++;
            }
            
            userAnswers.add(userAnswer);
        }
        
        // Save all user answers
        userAnswerRepository.saveAll(userAnswers);
        
        // Update quiz result with final score
        savedResult.setScore(score);
        savedResult.setCorrectAnswers(correctAnswers);
        savedResult.setWrongAnswers(wrongAnswers);
        savedResult = quizResultRepository.save(savedResult);
        
        return buildQuizResultResponse(savedResult, questions, userAnswers);
    }
    
    public List<QuizResultResponse> getUserQuizResults(Long userId) {
        List<QuizResult> results = quizResultRepository.findByUserId(userId);
        List<QuizResultResponse> responses = new ArrayList<>();
        
        for (QuizResult result : results) {
            List<Question> questions = questionRepository.findByQuizId(result.getQuiz().getId());
            List<UserAnswer> userAnswers = userAnswerRepository.findByQuizResultId(result.getId());
            responses.add(buildQuizResultResponse(result, questions, userAnswers));
        }
        
        return responses;
    }
    
    public List<QuizResultResponse> getUserQuizHistory(Long userId) {
        return getUserQuizResults(userId);
    }
    
    public List<QuizResultResponse> getUserQuizHistoryByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return getUserQuizHistory(user.getId());
    }
    
    public List<QuizHistoryDto> getUserQuizHistorySummaryByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return getUserQuizHistoryWithAttempts(user.getId());
    }
    
    public List<QuizHistoryDto> getUserQuizHistoryWithAttempts(Long userId) {
        List<Object[]> statistics = quizResultRepository.findQuizStatisticsByUserId(userId);
        List<QuizHistoryDto> historyList = new ArrayList<>();
        
        for (Object[] stat : statistics) {
            QuizHistoryDto history = new QuizHistoryDto();
            history.setQuizId((Long) stat[0]);
            history.setQuizTitle((String) stat[1]);
            history.setQuizDescription((String) stat[2]);
            history.setTotalQuestions((Integer) stat[3]); // This is totalMarks, we'll get actual question count separately
            history.setAttemptCount(((Number) stat[4]).intValue());
            history.setBestScore(((Number) stat[5]).intValue());
            history.setAverageScore(((Number) stat[6]).doubleValue());
            history.setFirstAttemptDate((LocalDateTime) stat[7]);
            history.setLastAttemptDate((LocalDateTime) stat[8]);
            
            // Get the latest attempt to get the latest score
            List<QuizResult> latestAttempts = quizResultRepository.findLatestAttemptByUserAndQuiz(userId, history.getQuizId(), 
                    PageRequest.of(0, 1));
            if (!latestAttempts.isEmpty()) {
                QuizResult latestAttempt = latestAttempts.get(0);
                history.setLatestScore(latestAttempt.getScore());
                history.setTotalQuestions(latestAttempt.getTotalQuestions()); // Get actual question count
            }
            
            historyList.add(history);
        }
        
        return historyList;
    }
    
    public List<QuizResult> getLeaderboard(Long quizId) {
        if (quizId != null) {
            return quizResultRepository.findByQuizIdOrderByScoreDesc(quizId);
        } else {
            return quizResultRepository.findAllByOrderByScoreDesc(PageRequest.of(0, 50));
        }
    }
    
    public QuizResultResponse getQuizResult(Long resultId) {
        QuizResult result = quizResultRepository.findById(resultId)
                .orElseThrow(() -> new RuntimeException("Quiz result not found"));
        
        List<Question> questions = questionRepository.findByQuizId(result.getQuiz().getId());
        List<UserAnswer> userAnswers = userAnswerRepository.findByQuizResultId(result.getId());
        
        return buildQuizResultResponse(result, questions, userAnswers);
    }
    
    @Transactional
    public void deleteUserResults(Long userId) {
        List<QuizResult> results = quizResultRepository.findByUserId(userId);
        for (QuizResult result : results) {
            userAnswerRepository.deleteByQuizResultId(result.getId());
        }
        quizResultRepository.deleteByUserId(userId);
    }
    
    private QuizResultResponse buildQuizResultResponse(QuizResult result, 
                                                     List<Question> questions, 
                                                     List<UserAnswer> userAnswers) {
        QuizResultResponse response = new QuizResultResponse();
        response.setId(result.getId());
        response.setQuizTitle(result.getQuiz().getTitle());
        response.setScore(result.getScore());
        response.setTotalQuestions(result.getTotalQuestions());
        response.setCorrectAnswers(result.getCorrectAnswers());
        response.setWrongAnswers(result.getWrongAnswers());
        response.setTimeTakenSeconds(result.getTimeTakenSeconds());
        
        // Convert Date to LocalDateTime since the getter returns Date but field is LocalDateTime
        if (result.getCompletedAt() != null) {
            LocalDateTime completedAt = result.getCompletedAt()
                .toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
            response.setCompletedAt(completedAt);
        }
        
        // Create answer reviews
        Map<Long, UserAnswer> answerMap = new HashMap<>();
        userAnswers.forEach(ua -> answerMap.put(ua.getQuestion().getId(), ua));
        
        List<QuizResultResponse.AnswerReview> reviews = new ArrayList<>();
        for (Question question : questions) {
            UserAnswer userAnswer = answerMap.get(question.getId());
            
            QuizResultResponse.AnswerReview review = new QuizResultResponse.AnswerReview();
            review.setQuestionId(question.getId());
            review.setQuestionText(question.getQuestionText());
            review.setOptionA(question.getOptionA());
            review.setOptionB(question.getOptionB());
            review.setOptionC(question.getOptionC());
            review.setOptionD(question.getOptionD());
            review.setCorrectAnswer(question.getCorrectAnswer());
            review.setSelectedAnswer(userAnswer != null ? userAnswer.getSelectedAnswer() : null);
            
            // Handle nullable Boolean and Integer fields
            if (userAnswer != null) {
                review.setIsCorrect(userAnswer.getIsCorrect() != null ? userAnswer.getIsCorrect() : Boolean.FALSE);
                review.setMarksObtained(userAnswer.getMarksObtained() != null ? userAnswer.getMarksObtained() : 0);
            } else {
                review.setIsCorrect(Boolean.FALSE);
                review.setMarksObtained(0);
            }
            
            reviews.add(review);
        }
        
        response.setAnswerReviews(reviews);
        return response;
    }
}
