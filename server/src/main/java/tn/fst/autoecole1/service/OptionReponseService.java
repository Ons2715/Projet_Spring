package tn.fst.autoecole1.service;

import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.OptionReponse;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseRequest;
import tn.fst.autoecole1.mapper.QuizMapper;
import tn.fst.autoecole1.repository.OptionReponseRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class OptionReponseService extends CrudService<OptionReponse, OptionReponseRequest, OptionReponseDto> {

    private final LiensEntites liens;
    private final QuizMapper mapper;

    public OptionReponseService(OptionReponseRepository repository, CurrentUserService currentUser,
            LiensEntites liens, QuizMapper mapper) {
        super(repository, currentUser);
        this.liens = liens;
        this.mapper = mapper;
    }

    @Override
    protected OptionReponse nouvelleEntite() {
        return new OptionReponse();
    }

    @Override
    protected void appliquer(OptionReponse e, OptionReponseRequest r) {
        mapper.appliquer(r, liens.question(r.questionId()), e);
    }

    @Override
    protected OptionReponseDto versDto(OptionReponse e) {
        return mapper.toDto(e);
    }
}
