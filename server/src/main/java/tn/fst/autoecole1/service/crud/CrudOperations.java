package tn.fst.autoecole1.service.crud;

import java.util.List;

/** Opérations CRUD communes : DTO de requête Q en entrée, DTO de réponse R en sortie. */
public interface CrudOperations<Q, R> {

    List<R> lister();

    R detail(Integer id);

    R creer(Q request);

    R modifier(Integer id, Q request);

    void supprimer(Integer id);
}
