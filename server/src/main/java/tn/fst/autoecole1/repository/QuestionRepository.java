package tn.fst.autoecole1.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.fst.autoecole1.Entity.Question;

public interface QuestionRepository extends JpaRepository<Question, Integer> { }
