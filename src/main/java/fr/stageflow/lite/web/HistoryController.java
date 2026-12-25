package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/historique")
public class HistoryController {
    private final StageFlowService service;

    public HistoryController(StageFlowService service) { this.service = service; }

    @GetMapping("/{type}/{id}")
    public String history(@PathVariable String type, @PathVariable Long id,
                          java.security.Principal principal, Model model) {
        model.addAttribute("evenements", service.history(principal.getName(), type.toUpperCase(), id));
        model.addAttribute("type", type.toUpperCase());
        return "history";
    }
}
