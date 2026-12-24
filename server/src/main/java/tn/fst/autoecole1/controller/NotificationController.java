package tn.fst.autoecole1.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.NotificationDto;
import tn.fst.autoecole1.service.NotificationService;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    public List<NotificationDto> mesNotifications() {
        return notificationService.mesNotifications();
    }

    @PatchMapping("/{id}/lue")
    public ResponseEntity<Void> marquerLue(@PathVariable Integer id) {
        notificationService.marquerLue(id);
        return ResponseEntity.noContent().build();
    }
}
