package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/etudiant")
@Validated
public class StudentController {
    private final StageFlowService service;

    public StudentController(StageFlowService service) { this.service = service; }

    @GetMapping("/offres")
    public String offers(@RequestParam(required = false) String q, @RequestParam(required = false) String lieu,
                         java.security.Principal principal, Model model) {
        model.addAttribute("offres", service.studentOffers(principal.getName(), q, lieu));
        model.addAttribute("q", q);
        model.addAttribute("lieu", lieu);
        var candidatures = service.studentApplications(principal.getName());
        model.addAttribute("candidatures", candidatures);
        model.addAttribute("postulees", candidatures.stream().map(a -> a.getOffer().getId()).collect(Collectors.toSet()));
        return "student-offers";
    }

    @GetMapping("/candidatures")
    public String applications(java.security.Principal principal, Model model) {
        model.addAttribute("candidatures", service.studentApplications(principal.getName()));
        return "student-applications";
    }

    @PostMapping("/offres/{id}/candidater")
    public String apply(@PathVariable Long id, @RequestParam @NotBlank @Size(max = 4000) String lettre,
                        java.security.Principal principal, RedirectAttributes flash) {
        service.apply(principal.getName(), id, lettre);
        flash.addFlashAttribute("success", "Votre candidature a été envoyée.");
        return "redirect:/etudiant/candidatures";
    }

    @PostMapping("/candidatures/{id}/retirer")
    public String withdraw(@PathVariable Long id, java.security.Principal principal, RedirectAttributes flash) {
        service.withdrawApplication(principal.getName(), id);
        flash.addFlashAttribute("success", "Votre candidature a été retirée.");
        return "redirect:/etudiant/candidatures";
    }

    @PostMapping("/candidatures/{id}/accepter")
    public String accept(@PathVariable Long id, java.security.Principal principal, RedirectAttributes flash) {
        service.acceptApplication(principal.getName(), id);
        flash.addFlashAttribute("success", "Le stage est accepté. Vos autres candidatures actives ont été retirées.");
        return "redirect:/etudiant/candidatures";
    }
}
