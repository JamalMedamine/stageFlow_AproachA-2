package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/responsable")
public class ManagerController {
    private final StageFlowService service;

    public ManagerController(StageFlowService service) { this.service = service; }

    @GetMapping("/tableau-de-bord")
    public String dashboard(java.security.Principal principal, Model model) {
        model.addAttribute("dashboard", service.dashboard(principal.getName()));
        return "manager-dashboard";
    }

    @PostMapping("/offres/{id}/decision")
    public String decide(@PathVariable Long id, @RequestParam boolean publier,
                         @RequestParam(required = false) String motif, java.security.Principal principal,
                         RedirectAttributes flash) {
        service.decideOffer(principal.getName(), id, publier, motif);
        flash.addFlashAttribute("success", publier ? "Offre publiée." : "Offre refusée et renvoyée en brouillon.");
        return "redirect:/responsable/tableau-de-bord";
    }
}
