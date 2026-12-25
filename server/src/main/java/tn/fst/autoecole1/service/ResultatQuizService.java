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

    /** Résultat de quiz vide, à remplir par appliquer(). */
    @Override
    protected ResultatQuiz nouvelleEntite() {
        return new ResultatQuiz();
    }

    /** Recopie la requête dans le résultat et le rattache à l'élève et au quiz. */
    @Override
    protected void appliquer(ResultatQuiz e, ResultatQuizRequest r) {
        mapper.appliquer(r, liens.eleve(r.eleveId()), liens.quiz(r.quizId()), e);
    }

    /** Convertit le résultat de quiz en DTO. */
    @Override
    protected ResultatQuizDto versDto(ResultatQuiz e) {
        return mapper.toDto(e);
    }
}
