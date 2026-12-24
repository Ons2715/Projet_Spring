package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizDto;
import tn.fst.autoecole1.dto.quiz.QuizDtos.QuizRequest;
import tn.fst.autoecole1.service.crud.CrudOperations;

public interface QuizService extends CrudOperations<QuizRequest, QuizDto> {
}
