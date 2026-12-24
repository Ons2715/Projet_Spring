package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Quiz;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizRequest;
import tn.fst.autoecole1.mapper.QuizMapper;
import tn.fst.autoecole1.repository.QuizRepository;
import tn.fst.autoecole1.service.crud.CrudService;

@Service
public class QuizService extends CrudService<Quiz, QuizRequest, QuizDto> {

    private final QuizMapper mapper;

    public QuizService(QuizRepository repository, CurrentUserService currentUser, QuizMapper mapper) {
        super(repository, currentUser);
        this.mapper = mapper;
    }

    @Override
    protected Quiz nouvelleEntite() {
        return new Quiz();
    }

    @Override
    protected void appliquer(Quiz e, QuizRequest r) {
        mapper.appliquer(r, e);
    }

    @Override
    protected QuizDto versDto(Quiz e) {
        return mapper.toDto(e);
    }
}
=======
import tn.fst.autoecole1.Entity.Quiz;
import java.util.List;

public interface QuizService {

    List<Quiz> getAllQuiz();

    Quiz getQuizById(Integer id);

    Quiz saveQuiz(Quiz quiz);

    Quiz updateQuiz(Integer id, Quiz quiz);

    void deleteQuiz(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
