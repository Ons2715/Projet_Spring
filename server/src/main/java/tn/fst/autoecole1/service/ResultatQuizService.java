package tn.fst.autoecole1.service;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.ResultatQuiz;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizRequest;
import tn.fst.autoecole1.mapper.QuizMapper;
import tn.fst.autoecole1.repository.ResultatQuizRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class ResultatQuizService extends CrudService<ResultatQuiz, ResultatQuizRequest, ResultatQuizDto> {

    private final LiensEntites liens;
    private final QuizMapper mapper;

    public ResultatQuizService(ResultatQuizRepository repository, CurrentUserService currentUser,
            LiensEntites liens, QuizMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    @Override
    protected ResultatQuiz nouvelleEntite() {
        return new ResultatQuiz();
    }

    @Override
    protected void appliquer(ResultatQuiz e, ResultatQuizRequest r) {
        mapper.appliquer(r, liens.eleve(r.eleveId()), liens.quiz(r.quizId()), e);
    }

    @Override
    protected ResultatQuizDto versDto(ResultatQuiz e) {
        return mapper.toDto(e);
    }
}
