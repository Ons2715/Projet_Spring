package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.OptionReponse;
import tn.fst.autoecole1.Entity.Question;
import tn.fst.autoecole1.Entity.Quiz;
import tn.fst.autoecole1.Entity.ResultatQuiz;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.OptionReponseRequest;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuestionRequest;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizRequest;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.ResultatQuizRequest;

/** Conversion des quiz, questions, options de réponse et résultats en DTO, et des requêtes en entités. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface QuizMapper {

    QuizDto toDto(Quiz quiz);

    @Mapping(target = "quizId", source = "quiz.id")
    QuestionDto toDto(Question question);

    @Mapping(target = "questionId", source = "question.id")
    OptionReponseDto toDto(OptionReponse option);

    @Mapping(target = "eleveId", source = "eleve.id")
    @Mapping(target = "quizId", source = "quiz.id")
    ResultatQuizDto toDto(ResultatQuiz resultat);

    // Recopie d'une requête dans l'entité.

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "questions", ignore = true)
    void appliquer(QuizRequest request, @MappingTarget Quiz quiz);

    @Mapping(target = "quiz", source = "quiz")
    @Mapping(target = "question", source = "request.question")
    @Mapping(target = "reponseCorrecte", source = "request.reponseCorrecte")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "options", ignore = true)
    void appliquer(QuestionRequest request, Quiz quiz, @MappingTarget Question cible);

    @Mapping(target = "question", source = "question")
    @Mapping(target = "texte", source = "request.texte")
    @Mapping(target = "estCorrecte", source = "request.estCorrecte")
    @Mapping(target = "id", ignore = true)
    void appliquer(OptionReponseRequest request, Question question, @MappingTarget OptionReponse option);

    @Mapping(target = "eleve", source = "eleve")
    @Mapping(target = "quiz", source = "quiz")
    @Mapping(target = "score", source = "request.score")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "datePassage", ignore = true)
    void appliquer(ResultatQuizRequest request, Eleve eleve, Quiz quiz, @MappingTarget ResultatQuiz resultat);
}
