package fr.stageflow.lite.web;

import fr.stageflow.lite.domain.ApplicationStatus;
import fr.stageflow.lite.domain.InternshipOffer;
import fr.stageflow.lite.service.StageFlowService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tuteur")
public class TutorController {
    private final StageFlowService service;

    public TutorController(StageFlowService service) { this.service = service; }

    @GetMapping("/offres")
    public String offers(java.security.Principal principal, Model model) {
        model.addAttribute("offres", service.tutorOffers(principal.getName()));
        return "tutor-offers";
    }

    @GetMapping("/offres/nouvelle")
    public String newOffer(Model model) {
        model.addAttribute("form", new OfferForm());
        model.addAttribute("action", "/tuteur/offres");
        return "offer-form";
    }

    @PostMapping("/offres")
    public String create(@Valid @ModelAttribute("form") OfferForm form, BindingResult errors,
                         java.security.Principal principal, Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            model.addAttribute("action", "/tuteur/offres");
            return "offer-form";
        }
        service.createOffer(principal.getName(), form.getTitle(), form.getDescription(), form.getDepartment(),
                form.getDurationWeeks(), form.getLocation(), form.getPositions());
        flash.addFlashAttribute("success", "Offre créée en brouillon.");
        return "redirect:/tuteur/offres";
    }

    @GetMapping("/offres/{id}/modifier")
    public String editForm(@PathVariable Long id, java.security.Principal principal, Model model) {
        InternshipOffer offer = service.tutorOffers(principal.getName()).stream()
                .filter(o -> o.getId().equals(id)).findFirst()
                .orElseThrow(() -> new fr.stageflow.lite.service.DomainException("Offre introuvable."));
        OfferForm form = new OfferForm();
        form.setTitle(offer.getTitle());
        form.setDescription(offer.getDescription());
        form.setDepartment(offer.getDepartment());
        form.setDurationWeeks(offer.getDurationWeeks());
        form.setLocation(offer.getLocation());
        form.setPositions(offer.getPositions());
        model.addAttribute("form", form);
        model.addAttribute("action", "/tuteur/offres/" + id + "/modifier");
        model.addAttribute("offerId", id);
        return "offer-form";
    }

    @PostMapping("/offres/{id}/modifier")
    public String edit(@PathVariable Long id, @Valid @ModelAttribute("form") OfferForm form,
                       BindingResult errors, java.security.Principal principal, Model model,
                       RedirectAttributes flash) {
        if (errors.hasErrors()) {
            model.addAttribute("action", "/tuteur/offres/" + id + "/modifier");
            model.addAttribute("offerId", id);
            return "offer-form";
        }
        service.editOffer(principal.getName(), id, form.getTitle(), form.getDescription(), form.getDepartment(),
                form.getDurationWeeks(), form.getLocation(), form.getPositions());
        flash.addFlashAttribute("success", "Modifications enregistrées.");
        return "redirect:/tuteur/offres";
    }

    @PostMapping("/offres/{id}/soumettre")
    public String submit(@PathVariable Long id, java.security.Principal principal, RedirectAttributes flash) {
        service.submitOffer(principal.getName(), id);
        flash.addFlashAttribute("success", "Offre soumise pour validation.");
        return "redirect:/tuteur/offres";
    }

    @GetMapping("/offres/{id}/candidatures")
    public String applications(@PathVariable Long id, java.security.Principal principal, Model model) {
        model.addAttribute("offreId", id);
        model.addAttribute("candidatures", service.tutorApplications(principal.getName(), id));
        return "tutor-applications";
    }

    @PostMapping("/candidatures/{id}/statut")
    public String changeApplicationStatus(@PathVariable Long id, @RequestParam ApplicationStatus statut,
                                          java.security.Principal principal, RedirectAttributes flash) {
        service.updateApplicationStatus(principal.getName(), id, statut);
        flash.addFlashAttribute("success", "Statut de la candidature mis à jour.");
        return "redirect:/tuteur/offres";
    }
}
