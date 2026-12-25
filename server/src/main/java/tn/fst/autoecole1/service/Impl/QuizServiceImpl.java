package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Quiz;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizRequest;
import tn.fst.autoecole1.mapper.QuizMapper;
import tn.fst.autoecole1.repository.QuizRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class QuizServiceImpl extends CrudService<Quiz, QuizRequest, QuizDto> implements QuizService {

    private final QuizMapper mapper;

    public QuizServiceImpl(QuizRepository repository, CurrentUserService currentUser, QuizMapper mapper) {
        super(repository, currentUser);
        this.mapper = mapper;
    }

    /** Quiz vide, à remplir par appliquer(). */
    @Override
    protected Quiz nouvelleEntite() {
        return new Quiz();
    }

    /** Recopie la requête dans le quiz. */
    @Override
    protected void appliquer(Quiz e, QuizRequest r) {
        mapper.appliquer(r, e);
    }

    /** Convertit le quiz en DTO. */
    @Override
    protected QuizDto versDto(Quiz e) {
        return mapper.toDto(e);
    }
}
