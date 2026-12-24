package tn.fst.autoecole1.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.fst.autoecole1.Entity.Question;
import tn.fst.autoecole1.Entity.Quiz;

import java.time.LocalDateTime;
import java.util.List;

/** Quiz, questions, options de réponse et résultats. */
public final class QuizDtos {

    private QuizDtos() { }

    public record QuizDto(Integer id, String titre, String description, List<QuestionDto> questions) { }

    public record QuizRequest(@NotBlank(message = "Titre obligatoire.") String titre, String description) { }

    public record QuestionDto(
            Integer id,
            Integer quizId,
            String question,
            String reponseCorrecte,
            List<OptionReponseDto> options) { }

    public record QuestionRequest(
            @NotNull(message = "Quiz obligatoire.") Integer quizId,
            @NotBlank(message = "Question obligatoire.") String question,
            @NotBlank(message = "Bonne réponse obligatoire.") String reponseCorrecte) { }

    public record OptionReponseDto(Integer id, Integer questionId, String texte, boolean estCorrecte) { }

    public record OptionReponseRequest(
            @NotNull(message = "Question obligatoire.") Integer questionId,
            @NotBlank(message = "Texte obligatoire.") String texte,
            boolean estCorrecte) { }

    public record ResultatQuizDto(
            Integer id,
            Integer eleveId,
            Integer quizId,
            int score,
            LocalDateTime datePassage) { }

    public record ResultatQuizRequest(
            @NotNull(message = "Élève obligatoire.") Integer eleveId,
            @NotNull(message = "Quiz obligatoire.") Integer quizId,
            @NotNull(message = "Score obligatoire.") @Min(value = 0, message = "Score invalide.")
            @Max(value = 100, message = "Score invalide.") Integer score) { }
}
