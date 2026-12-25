package fr.stageflow.lite.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    @GetMapping("/")
    public String home(Authentication authentication) {
        if (authentication == null) return "redirect:/login";
        if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT")))
            return "redirect:/etudiant/offres";
        if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_TUTOR")))
            return "redirect:/tuteur/offres";
        return "redirect:/responsable/tableau-de-bord";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
