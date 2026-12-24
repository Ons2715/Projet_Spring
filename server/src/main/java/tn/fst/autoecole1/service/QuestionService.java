package tn.fst.autoecole1.service;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Question;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionRequest;
import tn.fst.autoecole1.mapper.QuizMapper;
import tn.fst.autoecole1.repository.QuestionRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class QuestionService extends CrudService<Question, QuestionRequest, QuestionDto> {

    private final LiensEntites liens;
    private final QuizMapper mapper;

    public QuestionService(QuestionRepository repository, CurrentUserService currentUser,
            LiensEntites liens, QuizMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    @Override
    protected Question nouvelleEntite() {
        return new Question();
    }

    @Override
    protected void appliquer(Question e, QuestionRequest r) {
        mapper.appliquer(r, liens.quiz(r.quizId()), e);
    }

    @Override
    protected QuestionDto versDto(Question e) {
        return mapper.toDto(e);
    }
}
