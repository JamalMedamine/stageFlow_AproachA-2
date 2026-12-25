package fr.stageflow.lite.web;

import fr.stageflow.lite.domain.ApplicationStatus;
import fr.stageflow.lite.domain.OfferStatus;
import org.springframework.stereotype.Component;

@Component("statusText")
public class StatusText {
    public String offer(OfferStatus status) {
        return switch (status) {
            case DRAFT -> "Brouillon";
            case SUBMITTED -> "Soumise";
            case PUBLISHED -> "Publiée";
            case FILLED -> "Pourvue";
        };
    }

    public String application(ApplicationStatus status) {
        return switch (status) {
            case SUBMITTED -> "Soumise";
            case IN_REVIEW -> "En étude";
            case SELECTED -> "Retenue";
            case REJECTED -> "Refusée";
            case WITHDRAWN -> "Retirée";
            case ACCEPTED -> "Acceptée";
        };
    }
}
