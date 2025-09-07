package Quiz.App.Quiz.App.service;

import Quiz.App.Quiz.App.dto.LeaderboardEntryDto;
import Quiz.App.Quiz.App.dto.LeaderboardStatsDto;
import Quiz.App.Quiz.App.entity.QuizResult;
import Quiz.App.Quiz.App.repository.QuizResultRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LeaderboardService {

    @Autowired
    private QuizResultRepository quizResultRepository;

    public List<LeaderboardEntryDto> getGlobalLeaderboard(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<QuizResult> results = quizResultRepository.findAllByOrderByScoreDesc(pageable);
        
        return results.stream()
                .map(this::convertToLeaderboardEntry)
                .collect(Collectors.toList());
    }

    public List<LeaderboardEntryDto> getQuizLeaderboard(Long quizId, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<QuizResult> results = quizResultRepository.findTopByQuizId(quizId, pageable);
        
        return results.stream()
                .map(this::convertToLeaderboardEntry)
                .collect(Collectors.toList());
    }

    public List<LeaderboardEntryDto> getTopPerformers(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<Object[]> results = quizResultRepository.findTopPerformersByAverageScore(pageable);
        
        List<LeaderboardEntryDto> leaderboard = new ArrayList<>();
        for (Object[] result : results) {
            LeaderboardEntryDto entry = new LeaderboardEntryDto();
            entry.setUserId((Long) result[0]);
            entry.setUsername((String) result[1]);
            
            // Handle average score (could be null or NaN)
            Double avgScore = (Double) result[2];
            entry.setScore(avgScore != null && !avgScore.isNaN() ? avgScore.intValue() : 0);
            
            // Handle total attempts
            Long totalAttempts = (Long) result[3];
            entry.setTotalAttempts(totalAttempts != null ? totalAttempts.intValue() : 0);
            
            // Handle percentage (could be null or NaN)
            Double percentage = (Double) result[4];
            entry.setPercentage(percentage != null && !percentage.isNaN() ? percentage : 0.0);
            
            // Set other fields to null/default since this is aggregate data
            entry.setQuizId(null);
            entry.setQuizTitle("Average Performance");
            entry.setTotalQuestions(null);
            entry.setTimeTaken(null);
            entry.setCompletedAt(null);
            
            leaderboard.add(entry);
        }
        
        return leaderboard;
    }

    public List<LeaderboardEntryDto> getWeeklyLeaderboard(int limit) {
        LocalDateTime weekStart = LocalDateTime.now().minus(7, ChronoUnit.DAYS);
        Pageable pageable = PageRequest.of(0, limit);
        List<QuizResult> results = quizResultRepository.findWeeklyTopScores(weekStart, pageable);
        
        return results.stream()
                .map(this::convertToLeaderboardEntry)
                .collect(Collectors.toList());
    }

    public List<LeaderboardEntryDto> getMonthlyLeaderboard(int limit) {
        LocalDateTime monthStart = LocalDateTime.now().minus(30, ChronoUnit.DAYS);
        Pageable pageable = PageRequest.of(0, limit);
        List<QuizResult> results = quizResultRepository.findMonthlyTopScores(monthStart, pageable);
        
        return results.stream()
                .map(this::convertToLeaderboardEntry)
                .collect(Collectors.toList());
    }

    public List<LeaderboardEntryDto> getRecentTopScores(int days, int limit) {
        LocalDateTime fromDate = LocalDateTime.now().minus(days, ChronoUnit.DAYS);
        Pageable pageable = PageRequest.of(0, limit);
        List<QuizResult> results = quizResultRepository.findByCompletedAtAfterOrderByScoreDesc(fromDate, pageable);
        
        return results.stream()
                .map(this::convertToLeaderboardEntry)
                .collect(Collectors.toList());
    }

    public List<LeaderboardEntryDto> getRecentLeaderboard(int limit) {
        return getRecentTopScores(7, limit); // Default to 7 days
    }

    public List<LeaderboardEntryDto> getMyRanking(Long userId, int context) {
        // Get global leaderboard to determine rankings
        List<LeaderboardEntryDto> globalLeaderboard = getGlobalLeaderboard(1000);
        
        // Find user in global leaderboard and return only their entries
        List<LeaderboardEntryDto> userEntries = new ArrayList<>();
        
        for (int i = 0; i < globalLeaderboard.size(); i++) {
            LeaderboardEntryDto entry = globalLeaderboard.get(i);
            if (entry.getUserId().equals(userId)) {
                entry.setRank(i + 1); // Set proper rank
                userEntries.add(entry);
            }
        }
        
        return userEntries;
    }
    
    public LeaderboardEntryDto getMyPersonalRanking(String username) {
        // Get global leaderboard to determine user's highest ranking
        List<LeaderboardEntryDto> globalLeaderboard = getGlobalLeaderboard(1000);
        
        // Find user's best ranking and aggregate their stats
        LeaderboardEntryDto bestEntry = null;
        int bestRank = Integer.MAX_VALUE;
        int totalAttempts = 0;
        int totalScore = 0;
        
        for (int i = 0; i < globalLeaderboard.size(); i++) {
            LeaderboardEntryDto entry = globalLeaderboard.get(i);
            if (entry.getUsername().equals(username)) {
                totalAttempts++;
                totalScore += entry.getScore();
                
                if (i + 1 < bestRank) {
                    bestRank = i + 1;
                    bestEntry = entry;
                    bestEntry.setRank(bestRank);
                }
            }
        }
        
        if (bestEntry != null) {
            // Update with aggregated stats
            bestEntry.setTotalAttempts(totalAttempts);
            
            // Calculate average score
            if (totalAttempts > 0) {
                int avgScore = totalScore / totalAttempts;
                bestEntry.setScore(avgScore);
            }
            
            return bestEntry;
        }
        
        return null;
    }
    
    public List<LeaderboardEntryDto> getMyRankingByUsername(String username, int context) {
        // Return only the logged-in user's entries, not context
        List<LeaderboardEntryDto> globalLeaderboard = getGlobalLeaderboard(1000);
        List<LeaderboardEntryDto> userEntries = new ArrayList<>();
        
        for (int i = 0; i < globalLeaderboard.size(); i++) {
            LeaderboardEntryDto entry = globalLeaderboard.get(i);
            if (entry.getUsername().equals(username)) {
                entry.setRank(i + 1);
                userEntries.add(entry);
            }
        }
        
        return userEntries;
    }

    public LeaderboardStatsDto getLeaderboardStats() {
        LeaderboardStatsDto stats = new LeaderboardStatsDto();
        
        stats.setTotalParticipants(quizResultRepository.countDistinctUsers());
        stats.setTotalAttempts(quizResultRepository.countTotalAttempts());
        
        Double avgScore = quizResultRepository.getAverageScore();
        stats.setAverageScore(avgScore != null ? avgScore : 0.0);
        
        Integer highestScore = quizResultRepository.getHighestScore();
        stats.setHighestScore(highestScore != null ? highestScore : 0);
        
        // Get most active user
        Pageable pageable = PageRequest.of(0, 1);
        List<Object[]> mostActiveUser = quizResultRepository.findMostActiveUser(pageable);
        if (!mostActiveUser.isEmpty()) {
            Object[] result = mostActiveUser.get(0);
            stats.setMostActiveUser((String) result[0]);
            stats.setMostActiveUserAttempts(((Long) result[1]).intValue());
        }
        
        return stats;
    }

    private LeaderboardEntryDto convertToLeaderboardEntry(QuizResult result) {
        LeaderboardEntryDto entry = new LeaderboardEntryDto();
        entry.setUserId(result.getUser().getId());
        entry.setUsername(result.getUser().getUsername());
        entry.setQuizId(result.getQuiz().getId());
        entry.setQuizTitle(result.getQuiz().getTitle());
        entry.setScore(result.getScore());
        entry.setTotalQuestions(result.getTotalQuestions());
        entry.setTimeTaken(result.getTimeTakenSeconds());
        
        // Convert Date to LocalDateTime
        if (result.getCompletedAt() != null) {
            entry.setCompletedAt(result.getCompletedAt().toInstant()
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDateTime());
        }
        
        // Calculate percentage based on total questions and score
        if (result.getTotalQuestions() != null && result.getTotalQuestions() > 0) {
            // Get the actual marks per question - assume each question is worth 1 mark
            // If quiz has totalMarks defined, use that; otherwise use totalQuestions
            int totalPossibleMarks = result.getQuiz().getTotalMarks() != null ? 
                result.getQuiz().getTotalMarks() : result.getTotalQuestions();
            
            if (totalPossibleMarks > 0) {
                entry.setPercentage((double) result.getScore() / totalPossibleMarks * 100);
            } else {
                entry.setPercentage(0.0);
            }
        } else {
            entry.setPercentage(0.0);
        }
        
        // Get total attempts for this user (this is expensive but needed for accuracy)
        Long totalAttempts = quizResultRepository.countByUserId(result.getUser().getId());
        entry.setTotalAttempts(totalAttempts != null ? totalAttempts.intValue() : 0);
        
        return entry;
    }
}
