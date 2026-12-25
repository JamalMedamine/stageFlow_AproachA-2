package fr.stageflow.lite.service;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class StageFlowService {
    private static final Set<String> ACTIVE_APPLICATION_STATUSES =
            Set.of("SUBMITTED", "IN_REVIEW", "SELECTED");
    private static final List<ApplicationStatus> ACTIVE_STATUSES =
            List.of(ApplicationStatus.SUBMITTED, ApplicationStatus.IN_REVIEW, ApplicationStatus.SELECTED);
    private static final Set<String> DEPARTMENTS = Set.of("Informatique", "Marketing");

    private final AppUserRepository users;
    private final InternshipOfferRepository offers;
    private final InternshipApplicationRepository applications;
    private final StatusHistoryRepository history;

    public StageFlowService(AppUserRepository users, InternshipOfferRepository offers,
                            InternshipApplicationRepository applications, StatusHistoryRepository history) {
        this.users = users;
        this.offers = offers;
        this.applications = applications;
        this.history = history;
    }

    @Transactional(readOnly = true)
    public AppUser account(String username, Role requiredRole) {
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new DomainException("Compte introuvable."));
        requireRole(user, requiredRole);
        return user;
    }

    @Transactional(readOnly = true)
    public List<InternshipOffer> studentOffers(String username, String keyword, String location) {
        AppUser student = account(username, Role.STUDENT);
        return offers.findByDepartmentAndStatusOrderByIdDesc(student.getDepartment(), OfferStatus.PUBLISHED)
                .stream()
                .filter(o -> keyword == null || keyword.isBlank()
                        || o.getTitle().toLowerCase().contains(keyword.trim().toLowerCase())
                        || o.getDescription().toLowerCase().contains(keyword.trim().toLowerCase())
                        || o.getCompany().toLowerCase().contains(keyword.trim().toLowerCase()))
                .filter(o -> location == null || location.isBlank()
                        || o.getLocation().toLowerCase().contains(location.trim().toLowerCase()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InternshipApplication> studentApplications(String username) {
        account(username, Role.STUDENT);
        return applications.findByStudentUsernameOrderByIdDesc(username);
    }

    @Transactional(readOnly = true)
    public List<InternshipOffer> tutorOffers(String username) {
        account(username, Role.TUTOR);
        return offers.findByTutorUsernameOrderByIdDesc(username);
    }

    @Transactional(readOnly = true)
    public List<InternshipApplication> tutorApplications(String username, Long offerId) {
        InternshipOffer offer = ownedOffer(username, offerId);
        return applications.findByOffer_IdOrderByIdDesc(offer.getId());
    }

    @Transactional(readOnly = true)
    public List<InternshipOffer> managerOffers(String username) {
        AppUser manager = account(username, Role.MANAGER);
        return offers.findByDepartmentOrderByIdDesc(manager.getDepartment());
    }

    public InternshipOffer createOffer(String username, String title, String description, String department,
                                       int durationWeeks, String location, int positions) {
        AppUser tutor = account(username, Role.TUTOR);
        validateOffer(title, description, department, durationWeeks, location, positions);
        return offers.save(new InternshipOffer(title.trim(), description.trim(), department,
                durationWeeks, location.trim(), positions, tutor.getCompany(), username));
    }

    public InternshipOffer editOffer(String username, Long offerId, String title, String description,
                                     String department, int durationWeeks, String location, int positions) {
        InternshipOffer offer = ownedOfferLocked(username, offerId);
        requireOfferStatus(offer, OfferStatus.DRAFT);
        validateOffer(title, description, department, durationWeeks, location, positions);
        if (positions < offer.getAssignedPositions()) throw new DomainException("Le nombre de postes est inférieur aux postes déjà attribués.");
        offer.edit(title.trim(), description.trim(), department, durationWeeks, location.trim(), positions);
        return offer;
    }

    public void submitOffer(String username, Long offerId) {
        InternshipOffer offer = ownedOfferLocked(username, offerId);
        changeOfferStatus(offer, OfferStatus.DRAFT, OfferStatus.SUBMITTED, username);
        offer.setRefusalReason(null);
    }

    public void decideOffer(String username, Long offerId, boolean publish, String reason) {
        AppUser manager = account(username, Role.MANAGER);
        InternshipOffer offer = offers.findLockedById(offerId)
                .orElseThrow(() -> new DomainException("Offre introuvable."));
        if (!offer.getDepartment().equals(manager.getDepartment()))
            throw new DomainException("Cette offre ne relève pas de votre filière.");
        requireOfferStatus(offer, OfferStatus.SUBMITTED);
        if (publish) {
            offer.setRefusalReason(null);
            changeOfferStatus(offer, OfferStatus.SUBMITTED, OfferStatus.PUBLISHED, username);
        } else {
            if (reason == null || reason.isBlank()) throw new DomainException("Un motif est obligatoire pour refuser une offre.");
            offer.setRefusalReason(reason.trim());
            changeOfferStatus(offer, OfferStatus.SUBMITTED, OfferStatus.DRAFT, username);
        }
    }

    public InternshipApplication apply(String username, Long offerId, String coverLetter) {
        AppUser student = users.findLockedByUsername(username)
                .orElseThrow(() -> new DomainException("Compte introuvable."));
        requireRole(student, Role.STUDENT);
        InternshipOffer offer = offers.findLockedById(offerId)
                .orElseThrow(() -> new DomainException("Offre introuvable."));
        if (offer.getStatus() != OfferStatus.PUBLISHED || !offer.getDepartment().equals(student.getDepartment()))
            throw new DomainException("Cette offre n'est pas accessible dans votre filière.");
        if (coverLetter == null || coverLetter.isBlank() || coverLetter.length() > 4000)
            throw new DomainException("La lettre de motivation doit contenir entre 1 et 4000 caractères.");
        if (applications.findByStudentUsernameOrderByIdDesc(username).stream()
                .anyMatch(a -> a.getOffer().getId().equals(offerId)))
            throw new DomainException("Vous avez déjà candidaté à cette offre.");
        if (applications.countActiveForStudent(username, ACTIVE_STATUSES) >= 5)
            throw new DomainException("Vous ne pouvez pas avoir plus de 5 candidatures actives.");
        return applications.save(new InternshipApplication(username, offer, coverLetter.trim()));
    }

    public void updateApplicationStatus(String username, Long applicationId, ApplicationStatus next) {
        account(username, Role.TUTOR);
        InternshipApplication application = applications.findLockedById(applicationId)
                .orElseThrow(() -> new DomainException("Candidature introuvable."));
        ownedOffer(username, application.getOffer().getId());
        ApplicationStatus current = application.getStatus();
        boolean valid = (current == ApplicationStatus.SUBMITTED && next == ApplicationStatus.IN_REVIEW)
                || (current == ApplicationStatus.IN_REVIEW
                && (next == ApplicationStatus.SELECTED || next == ApplicationStatus.REJECTED));
        if (!valid) throw new DomainException("Transition de candidature non autorisée.");
        changeApplicationStatus(application, next, username);
    }

    public void withdrawApplication(String username, Long applicationId) {
        InternshipApplication application = applications.findLockedByIdAndStudentUsername(applicationId, username)
                .orElseThrow(() -> new DomainException("Candidature introuvable."));
        if (application.getStatus() == ApplicationStatus.SELECTED
                || application.getStatus() == ApplicationStatus.ACCEPTED)
            throw new DomainException("Une candidature retenue ne peut pas être retirée.");
        if (application.getStatus() == ApplicationStatus.WITHDRAWN)
            throw new DomainException("Cette candidature est déjà retirée.");
        changeApplicationStatus(application, ApplicationStatus.WITHDRAWN, username);
    }

    public void acceptApplication(String username, Long applicationId) {
        AppUser student = users.findLockedByUsername(username)
                .orElseThrow(() -> new DomainException("Compte introuvable."));
        requireRole(student, Role.STUDENT);
        InternshipApplication application = applications.findLockedByIdAndStudentUsername(applicationId, username)
                .orElseThrow(() -> new DomainException("Candidature introuvable."));
        if (application.getStatus() != ApplicationStatus.SELECTED)
            throw new DomainException("Seule une candidature retenue peut être acceptée.");
        InternshipOffer offer = offers.findLockedById(application.getOffer().getId())
                .orElseThrow(() -> new DomainException("Offre introuvable."));
        if (offer.getStatus() != OfferStatus.PUBLISHED || offer.getAssignedPositions() >= offer.getPositions())
            throw new DomainException("Aucun poste n'est disponible sur cette offre.");
        changeApplicationStatus(application, ApplicationStatus.ACCEPTED, username);
        for (InternshipApplication other : applications.findByStudentUsernameOrderByIdDesc(username)) {
            if (!other.getId().equals(application.getId()) && ACTIVE_APPLICATION_STATUSES.contains(other.getStatus().name())) {
                changeApplicationStatus(other, ApplicationStatus.WITHDRAWN, username);
            }
        }
        offer.setAssignedPositions(offer.getAssignedPositions() + 1);
        if (offer.getAssignedPositions() == offer.getPositions())
            changeOfferStatus(offer, OfferStatus.PUBLISHED, OfferStatus.FILLED, username);
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(String username) {
        AppUser manager = account(username, Role.MANAGER);
        List<InternshipOffer> ownOffers = offers.findByDepartmentOrderByIdDesc(manager.getDepartment());
        long students = users.countByDepartmentAndRole(manager.getDepartment(), Role.STUDENT);
        long placed = applications.countByOffer_DepartmentAndStatus(manager.getDepartment(), ApplicationStatus.ACCEPTED);
        double placementRate = students == 0 ? 0 : (100.0 * placed / students);
        return new Dashboard(ownOffers, ownOffers.stream().filter(o -> o.getStatus() == OfferStatus.DRAFT).count(),
                ownOffers.stream().filter(o -> o.getStatus() == OfferStatus.SUBMITTED).count(),
                ownOffers.stream().filter(o -> o.getStatus() == OfferStatus.PUBLISHED).count(),
                ownOffers.stream().filter(o -> o.getStatus() == OfferStatus.FILLED).count(),
                applications.countByOffer_Department(manager.getDepartment()), students, placed, placementRate);
    }

    @Transactional(readOnly = true)
    public List<StatusHistory> history(String username, String entityType, Long entityId) {
        if ("OFFER".equals(entityType)) {
            InternshipOffer offer = offers.findById(entityId)
                    .orElseThrow(() -> new DomainException("Offre introuvable."));
            AppUser user = users.findByUsername(username)
                    .orElseThrow(() -> new DomainException("Compte introuvable."));
            boolean allowed = switch (user.getRole()) {
                case TUTOR -> offer.getTutorUsername().equals(username);
                case MANAGER -> offer.getDepartment().equals(user.getDepartment());
                case STUDENT -> applications.findByStudentUsernameOrderByIdDesc(username).stream()
                        .anyMatch(a -> a.getOffer().getId().equals(entityId));
            };
            if (!allowed) throw new DomainException("Historique non accessible.");
        } else if ("APPLICATION".equals(entityType)) {
            InternshipApplication application = applications.findById(entityId)
                    .orElseThrow(() -> new DomainException("Candidature introuvable."));
            AppUser user = users.findByUsername(username)
                    .orElseThrow(() -> new DomainException("Compte introuvable."));
            boolean allowed = user.getRole() == Role.STUDENT && application.getStudentUsername().equals(username)
                    || user.getRole() == Role.TUTOR
                    && application.getOffer().getTutorUsername().equals(username);
            if (!allowed) throw new DomainException("Historique non accessible.");
        } else {
            throw new DomainException("Type d'historique inconnu.");
        }
        return history.findByEntityTypeAndEntityIdOrderByChangedAtDesc(entityType, entityId);
    }

    private InternshipOffer ownedOffer(String username, Long offerId) {
        account(username, Role.TUTOR);
        return offers.findByIdAndTutorUsername(offerId, username)
                .orElseThrow(() -> new DomainException("Offre introuvable."));
    }

    private InternshipOffer ownedOfferLocked(String username, Long offerId) {
        account(username, Role.TUTOR);
        InternshipOffer offer = offers.findLockedById(offerId)
                .orElseThrow(() -> new DomainException("Offre introuvable."));
        if (!offer.getTutorUsername().equals(username)) throw new DomainException("Offre introuvable.");
        return offer;
    }

    private void validateOffer(String title, String description, String department, int durationWeeks,
                               String location, int positions) {
        if (title == null || title.isBlank() || title.length() > 160
                || description == null || description.isBlank() || description.length() > 4000
                || !DEPARTMENTS.contains(department) || durationWeeks < 1 || durationWeeks > 52
                || location == null || location.isBlank() || location.length() > 120 || positions < 1 || positions > 100)
            throw new DomainException("Vérifiez les champs de l'offre (durée 1 à 52 semaines, postes 1 à 100).");
    }

    private void changeOfferStatus(InternshipOffer offer, OfferStatus expected, OfferStatus next, String actor) {
        requireOfferStatus(offer, expected);
        String old = offer.getStatus().name();
        offer.setStatus(next);
        history.save(new StatusHistory("OFFER", offer.getId(), old, next.name(), actor, Instant.now()));
    }

    private void changeApplicationStatus(InternshipApplication application, ApplicationStatus next, String actor) {
        String old = application.getStatus().name();
        application.setStatus(next);
        history.save(new StatusHistory("APPLICATION", application.getId(), old, next.name(), actor, Instant.now()));
    }

    private void requireOfferStatus(InternshipOffer offer, OfferStatus expected) {
        if (offer.getStatus() != expected)
            throw new DomainException("Transition d'offre non autorisée depuis " + offer.getStatus() + ".");
    }

    private void requireRole(AppUser user, Role required) {
        if (user.getRole() != required) throw new DomainException("Accès interdit pour votre rôle.");
    }

    public record Dashboard(List<InternshipOffer> offers, long draftCount, long submittedCount,
                           long publishedCount, long filledCount, long applicationCount,
                           long studentCount, long placedCount, double placementRate) {}
}
