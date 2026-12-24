package tn.fst.autoecole1.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseRequest;
import tn.fst.autoecole1.service.OptionReponseService;

@RestController
@RequestMapping("/api/options")
@CrossOrigin(origins = "*")
public class OptionReponseController extends BaseCrudController<OptionReponseRequest, OptionReponseDto> {

    public OptionReponseController(OptionReponseService service) {
        super(service);
    }
}
