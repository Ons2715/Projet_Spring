package tn.fst.autoecole1.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Question;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionRequest;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.QuizMapper;
import tn.fst.autoecole1.repository.QuestionRepository;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionRepository repository;
    private final CurrentUserService currentUser;
    private final LiensEntites liens;
    private final QuizMapper mapper;

    /** Toutes les questions (administrateur). */
    @Transactional(readOnly = true)
    public List<QuestionDto> lister() {
        currentUser.requireRole(Role.admin);
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    /** La question qui a cet id (administrateur). */
    @Transactional(readOnly = true)
    public QuestionDto detail(@NonNull Integer id) {
        currentUser.requireRole(Role.admin);
        return mapper.toDto(trouver(id));
    }

    /** Crée une question et la rattache à son quiz (administrateur). */
    public QuestionDto creer(@NonNull QuestionRequest request) {
        currentUser.requireRole(Role.admin);
        return mapper.toDto(repository.saveAndFlush(creerEntite(request)));
    }

    /** Modifie une question existante (administrateur). */
    public QuestionDto modifier(@NonNull Integer id, @NonNull QuestionRequest request) {
        currentUser.requireRole(Role.admin);
        return mapper.toDto(repository.saveAndFlush(modifierEntite(id, request)));
    }

    /** Supprime une question (administrateur) ; erreur 409 si d'autres données y sont liées. */
    public void supprimer(@NonNull Integer id) {
        currentUser.requireRole(Role.admin);
        repository.delete(trouver(id));
        try {
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("Suppression impossible : cet élément est lié à d'autres données.",
                    HttpStatus.CONFLICT);
        }
    }

    /** Construit une nouvelle question à partir de la requête, sans l'enregistrer. */
    @NonNull
    private Question creerEntite(@NonNull QuestionRequest request) {
        Question question = new Question();
        mapper.appliquer(request, liens.quiz(request.quizId()), question);
        return question;
    }

    /** Recopie la requête dans la question existante, sans l'enregistrer. */
    @NonNull
    private Question modifierEntite(@NonNull Integer id, @NonNull QuestionRequest request) {
        Question question = trouver(id);
        mapper.appliquer(request, liens.quiz(request.quizId()), question);
        return question;
    }

    /** Cherche la question par son id, ou lève une erreur « introuvable ». */
    @NonNull
    private Question trouver(@NonNull Integer id) {
        Question question = repository.findById(id).orElse(null);
        if (question == null) {
            throw new NotFoundException("Élément introuvable.");
        }
        return question;
    }
}
