package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Quiz;
import tn.fst.autoecole1.repository.QuizRepository;

import java.util.List;

@Service
@Transactional
public class QuizServiceImpl implements QuizService {

    private final QuizRepository quizRepository;

    public QuizServiceImpl(QuizRepository quizRepository) {
        this.quizRepository = quizRepository;
    }

    @Override
    public List<Quiz> getAllQuiz() {
        return quizRepository.findAll();
    }

    @Override
    public Quiz getQuizById(Integer id) {
        return quizRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Quiz introuvable"));
    }

    @Override
    public Quiz saveQuiz(Quiz quiz) {
        return quizRepository.save(quiz);
    }

    @Override
    public Quiz updateQuiz(Integer id, Quiz quiz) {
        getQuizById(id);
        return quizRepository.save(quiz);
    }

    @Override
    public void deleteQuiz(Integer id) {
        quizRepository.delete(getQuizById(id));
    }
}