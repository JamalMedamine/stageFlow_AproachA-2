package fr.stageflow.lite.web;

import fr.stageflow.lite.service.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

@ControllerAdvice
public class UiExceptionHandler {
    @ExceptionHandler(DomainException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String domainError(DomainException exception, Model model) {
        model.addAttribute("message", exception.getMessage());
        return "error";
    }
}
