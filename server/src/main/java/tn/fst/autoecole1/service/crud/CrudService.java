package tn.fst.autoecole1.service.crud;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.service.CurrentUserService;

import java.util.List;

/**
 * Lecture et écriture simples d'une entité E, à partir d'un DTO de requête Q et vers un DTO de réponse R.
 * Par défaut tout est réservé à l'administrateur : un service redéfinit {@link #autoriserLecture()} pour ouvrir la lecture.
 */
@Transactional
public abstract class CrudService<E, Q, R> implements CrudOperations<Q, R> {

    private final JpaRepository<E, Integer> repository;
    private final CurrentUserService currentUser;

    protected CrudService(JpaRepository<E, Integer> repository, CurrentUserService currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    protected abstract E nouvelleEntite();

    /** Vérifie la requête et la recopie dans l'entité. */
    protected abstract void appliquer(E entite, Q request);

    protected abstract R versDto(E entite);

    protected void autoriserLecture() {
        currentUser.requireRole(Role.admin);
    }

    @Transactional(readOnly = true)
    @Override
    public List<R> lister() {
        autoriserLecture();
        return repository.findAll().stream().map(this::versDto).toList();
    }

    @Transactional(readOnly = true)
    @Override
    public R detail(Integer id) {
        autoriserLecture();
        return versDto(trouver(id));
    }

    @Override
    public R creer(Q request) {
        currentUser.requireRole(Role.admin);
        E entite = nouvelleEntite();
        appliquer(entite, request);
        return versDto(repository.saveAndFlush(entite));
    }

    @Override
    public R modifier(Integer id, Q request) {
        currentUser.requireRole(Role.admin);
        E entite = trouver(id);
        appliquer(entite, request);
        return versDto(repository.saveAndFlush(entite));
    }

    @Override
    public void supprimer(Integer id) {
        currentUser.requireRole(Role.admin);
        repository.delete(trouver(id));
        try {
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Suppression impossible : cet élément est lié à d'autres données.",
                    HttpStatus.CONFLICT);
        }
    }

    private E trouver(Integer id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Élément introuvable."));
    }
}
