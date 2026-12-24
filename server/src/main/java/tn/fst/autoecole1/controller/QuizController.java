package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizRequest;
import tn.fst.autoecole1.service.QuizService;

@RestController
@RequestMapping("/api/quizzes")
@CrossOrigin(origins = "*")
public class QuizController extends BaseCrudController<QuizRequest, QuizDto> {

    public QuizController(QuizService service) {
        super(service);
    }
}
