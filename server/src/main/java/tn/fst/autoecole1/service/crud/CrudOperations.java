package tn.fst.autoecole1.service.crud;

import java.util.List;

/** Opérations CRUD communes : DTO de requête Q en entrée, DTO de réponse R en sortie. */
public interface CrudOperations<Q, R> {

    /** Renvoie tous les éléments. */
    List<R> lister();

    /** Renvoie l'élément qui a cet id, ou une erreur s'il n'existe pas. */
    R detail(Integer id);

    /** Crée un élément à partir de la requête et le renvoie. */
    R creer(Q request);

    /** Modifie l'élément qui a cet id et le renvoie. */
    R modifier(Integer id, Q request);

    /** Supprime l'élément qui a cet id. */
    void supprimer(Integer id);
}
