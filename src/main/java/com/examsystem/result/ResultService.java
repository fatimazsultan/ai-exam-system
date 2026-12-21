package com.examsystem.result;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Result generation module: thread-safe storage plus reporting. */
public class ResultService {

    private final Map<String, Result> results = new ConcurrentHashMap<>();

    public void save(Result result) {
        results.put(keyOf(result.studentId(), result.examId()), result);
    }

    public Optional<Result> find(String studentId, String examId) {
        return Optional.ofNullable(results.get(keyOf(studentId, examId)));
    }

    /** Results of one exam, highest score first (ties broken by student id). */
    public List<Result> resultsForExam(String examId) {
        return results.values().stream()
                .filter(result -> result.examId().equals(examId))
                .sorted(Comparator.comparingInt(Result::score).reversed()
                        .thenComparing(Result::studentId))
                .toList();
    }

    public String generateReport(String examId) {
        List<Result> ranked = resultsForExam(examId);
        StringBuilder report = new StringBuilder("Results for exam ").append(examId).append('\n');
        int rank = 1;
        for (Result result : ranked) {
            report.append(String.format("%2d. %-8s %3d/%-3d %6.2f%%  %s%n",
                    rank++, result.studentId(), result.score(), result.totalMarks(),
                    result.percentage(), result.grade()));
        }
        double average = ranked.stream().mapToDouble(Result::percentage).average().orElse(0);
        report.append(String.format("Students: %d | Average: %.2f%%%n", ranked.size(), average));
        return report.toString();
    }

    private static String keyOf(String studentId, String examId) {
        return studentId + "::" + examId;
    }
}
