package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizRequest;
import tn.fst.autoecole1.service.ResultatQuizService;

@RestController
@RequestMapping("/api/quiz-results")
@CrossOrigin(origins = "*")
public class ResultatQuizController extends BaseCrudController<ResultatQuizRequest, ResultatQuizDto> {

    public ResultatQuizController(ResultatQuizService service) {
        super(service);
    }
}
