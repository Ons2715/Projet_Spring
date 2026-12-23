package tn.fst.autoecole1.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;
import tn.fst.autoecole1.service.CurrentUserService;
import tn.fst.autoecole1.service.NotificationService;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {

    private final CurrentUserService currentUser;
    private final NotificationService notificationService;

    public NotificationController(CurrentUserService currentUser, NotificationService notificationService) {
        this.currentUser = currentUser;
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    public List<NotificationDto> mesNotifications() {
        Utilisateur utilisateur = currentUser.requireUser();
        return notificationService.mesNotifications(utilisateur.getId());
    }

    @PatchMapping("/{id}/lue")
    public ResponseEntity<Void> marquerLue(@PathVariable Integer id) {
        Utilisateur utilisateur = currentUser.requireUser();
        notificationService.marquerLue(utilisateur.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
