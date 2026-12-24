package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionRequest;
import tn.fst.autoecole1.service.QuestionService;

@RestController
@RequestMapping("/api/questions")
@CrossOrigin(origins = "*")
public class QuestionController extends BaseCrudController<QuestionRequest, QuestionDto> {

    public QuestionController(QuestionService service) {
        super(service);
    }
}
