package xyz.tukhbatullin.sb_web_telegrambot.repository;


import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Repository
public class InterviewRepository {
    // Создал MultiValueMap по сути
    private final Map<String, Deque<QuestionAnswerPair>> userQuestions = new ConcurrentHashMap<>();

    public void addQuestion(String userName, String question) {
        QuestionAnswerPair qap = new QuestionAnswerPair();
        qap.setQuestion(question);

        Deque<QuestionAnswerPair> questionAnswerPairs =
                userQuestions.computeIfAbsent(userName, k -> new ConcurrentLinkedDeque<>());
        // Если ключ userName есть в мапе, то возвращает существующий Deque<QuestionAnswerPair>
        // Если ключа userName нет в мапе, то создает Deque и возвращает его => не будет null никогда
        questionAnswerPairs.add(qap);
    }

    public void addAnswer(String userName, String answer) {
        if (userQuestions.containsKey(userName)) {
            QuestionAnswerPair questionAnswerPair = userQuestions.get(userName).peekLast();

            if (questionAnswerPair != null) {
                questionAnswerPair.setAnswer(answer);
            } else {
                throw new IllegalStateException("No question answered for User " + userName);
            }
        } else {
            throw new IllegalStateException("No interview for User " + userName);
        }
    }

    public Deque<QuestionAnswerPair> finishInterview(String userName) {
        return userQuestions.remove(userName);
    }

    public int getQuestionSizeForSpecificUser(String userName) {
        //return userQuestions.get(userName).size();

        return Optional.ofNullable(userQuestions.get(userName))
                .map(questionAnswerPairs -> questionAnswerPairs.size())
                .orElse(0);
    }
}
