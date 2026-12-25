package fr.stageflow.lite.service;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StageFlowServiceTest {
    @Mock AppUserRepository users;
    @Mock InternshipOfferRepository offers;
    @Mock InternshipApplicationRepository applications;
    @Mock StatusHistoryRepository history;
    StageFlowService service;

    @BeforeEach
    void setUp() {
        service = new StageFlowService(users, offers, applications, history);
    }

    @Test
    void managerPublicationChangesStatusAndRecordsActor() {
        AppUser manager = user("resp.info", Role.MANAGER, "Informatique", null);
        InternshipOffer offer = offer(1L, OfferStatus.SUBMITTED, "Informatique", "tuteur.nova", 1);
        when(users.findByUsername("resp.info")).thenReturn(Optional.of(manager));
        when(offers.findLockedById(1L)).thenReturn(Optional.of(offer));

        service.decideOffer("resp.info", 1L, true, null);

        assertEquals(OfferStatus.PUBLISHED, offer.getStatus());
        ArgumentCaptor<StatusHistory> event = ArgumentCaptor.forClass(StatusHistory.class);
        verify(history).save(event.capture());
        assertEquals("SUBMITTED", event.getValue().getOldStatus());
        assertEquals("PUBLISHED", event.getValue().getNewStatus());
        assertEquals("resp.info", event.getValue().getChangedBy());
    }

    @Test
    void offerCannotBeDecidedByManagerFromAnotherDepartment() {
        when(users.findByUsername("resp.marketing"))
                .thenReturn(Optional.of(user("resp.marketing", Role.MANAGER, "Marketing", null)));
        when(offers.findLockedById(1L))
                .thenReturn(Optional.of(offer(1L, OfferStatus.SUBMITTED, "Informatique", "tuteur.nova", 1)));

        assertThrows(DomainException.class, () -> service.decideOffer("resp.marketing", 1L, true, null));
        verify(history, never()).save(any());
    }

    @Test
    void refusalReturnsOfferToDraftAndRequiresReason() {
        when(users.findByUsername("resp.info"))
                .thenReturn(Optional.of(user("resp.info", Role.MANAGER, "Informatique", null)));
        InternshipOffer offer = offer(1L, OfferStatus.SUBMITTED, "Informatique", "tuteur.nova", 1);
        when(offers.findLockedById(1L)).thenReturn(Optional.of(offer));

        assertThrows(DomainException.class, () -> service.decideOffer("resp.info", 1L, false, " "));
        service.decideOffer("resp.info", 1L, false, "Préciser les missions");

        assertEquals(OfferStatus.DRAFT, offer.getStatus());
        assertEquals("Préciser les missions", offer.getRefusalReason());
        verify(history, times(1)).save(any());
    }

    @Test
    void studentCanApplyToPublishedOfferInOwnDepartment() {
        AppUser student = user("alice", Role.STUDENT, "Informatique", null);
        InternshipOffer offer = offer(9L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 1);
        when(users.findLockedByUsername("alice")).thenReturn(Optional.of(student));
        when(offers.findLockedById(9L)).thenReturn(Optional.of(offer));
        when(applications.findByStudentUsernameOrderByIdDesc("alice")).thenReturn(List.of());
        when(applications.countActiveForStudent("alice", List.of(
                ApplicationStatus.SUBMITTED, ApplicationStatus.IN_REVIEW, ApplicationStatus.SELECTED))).thenReturn(0L);
        when(applications.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        InternshipApplication result = service.apply("alice", 9L, "Motivée par cette mission.");

        assertEquals(ApplicationStatus.SUBMITTED, result.getStatus());
        assertEquals("Motivée par cette mission.", result.getCoverLetter());
    }

    @Test
    void studentCannotApplyToAnotherDepartmentOrExceedActiveLimit() {
        AppUser student = user("alice", Role.STUDENT, "Informatique", null);
        InternshipOffer marketingOffer = offer(9L, OfferStatus.PUBLISHED, "Marketing", "tuteur.orbit", 1);
        when(users.findLockedByUsername("alice")).thenReturn(Optional.of(student));
        when(offers.findLockedById(9L)).thenReturn(Optional.of(marketingOffer));
        assertThrows(DomainException.class, () -> service.apply("alice", 9L, "Lettre"));

        InternshipOffer infoOffer = offer(10L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 1);
        when(offers.findLockedById(10L)).thenReturn(Optional.of(infoOffer));
        when(applications.findByStudentUsernameOrderByIdDesc("alice")).thenReturn(List.of());
        when(applications.countActiveForStudent(eq("alice"), anyList())).thenReturn(5L);
        assertThrows(DomainException.class, () -> service.apply("alice", 10L, "Lettre"));
        verify(applications, never()).save(any());
    }

    @Test
    void tutorMustFollowApplicationReviewSequence() {
        InternshipOffer offer = offer(4L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 2);
        InternshipApplication application = application(2L, "alice", offer, ApplicationStatus.SUBMITTED);
        when(users.findByUsername("tuteur.nova"))
                .thenReturn(Optional.of(user("tuteur.nova", Role.TUTOR, null, "NovaTech")));
        when(applications.findLockedById(2L)).thenReturn(Optional.of(application));
        when(offers.findByIdAndTutorUsername(4L, "tuteur.nova")).thenReturn(Optional.of(offer));

        assertThrows(DomainException.class,
                () -> service.updateApplicationStatus("tuteur.nova", 2L, ApplicationStatus.SELECTED));
        service.updateApplicationStatus("tuteur.nova", 2L, ApplicationStatus.IN_REVIEW);
        service.updateApplicationStatus("tuteur.nova", 2L, ApplicationStatus.SELECTED);

        assertEquals(ApplicationStatus.SELECTED, application.getStatus());
        verify(history, times(2)).save(any());
    }

    @Test
    void acceptingSelectionWithdrawsOtherActiveApplicationsAndFillsLastPosition() throws Exception {
        InternshipOffer acceptedOffer = offer(3L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 1);
        InternshipOffer otherOffer = offer(7L, OfferStatus.PUBLISHED, "Informatique", "tuteur.orbit", 1);
        InternshipApplication selected = application(11L, "alice", acceptedOffer, ApplicationStatus.SELECTED);
        InternshipApplication other = application(12L, "alice", otherOffer, ApplicationStatus.IN_REVIEW);
        when(users.findLockedByUsername("alice"))
                .thenReturn(Optional.of(user("alice", Role.STUDENT, "Informatique", null)));
        when(applications.findLockedByIdAndStudentUsername(11L, "alice")).thenReturn(Optional.of(selected));
        when(offers.findLockedById(3L)).thenReturn(Optional.of(acceptedOffer));
        when(applications.findByStudentUsernameOrderByIdDesc("alice")).thenReturn(List.of(selected, other));

        service.acceptApplication("alice", 11L);

        assertEquals(ApplicationStatus.ACCEPTED, selected.getStatus());
        assertEquals(ApplicationStatus.WITHDRAWN, other.getStatus());
        assertEquals(1, acceptedOffer.getAssignedPositions());
        assertEquals(OfferStatus.FILLED, acceptedOffer.getStatus());
        verify(history, times(3)).save(any());
    }

    @Test
    void studentCannotWithdrawSelectedApplication() {
        InternshipApplication selected = application(8L, "alice",
                offer(3L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 1), ApplicationStatus.SELECTED);
        when(applications.findLockedByIdAndStudentUsername(8L, "alice")).thenReturn(Optional.of(selected));
        assertThrows(DomainException.class, () -> service.withdrawApplication("alice", 8L));
    }

    @Test
    void offerSearchIsScopedToStudentDepartment() {
        when(users.findByUsername("alice"))
                .thenReturn(Optional.of(user("alice", Role.STUDENT, "Informatique", null)));
        when(offers.findByDepartmentAndStatusOrderByIdDesc("Informatique", OfferStatus.PUBLISHED))
                .thenReturn(List.of(offer(1L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 1),
                        offer(2L, OfferStatus.PUBLISHED, "Informatique", "tuteur.nova", 1)));
        assertEquals(1, service.studentOffers("alice", "offre 1", null).size());
        verify(offers).findByDepartmentAndStatusOrderByIdDesc("Informatique", OfferStatus.PUBLISHED);
    }

    private static AppUser user(String name, Role role, String department, String company) {
        return new AppUser(name, "hashed", role, department, company);
    }

    private static InternshipOffer offer(Long id, OfferStatus status, String department, String tutor, int positions) {
        InternshipOffer offer = new InternshipOffer("Offre " + id, "Description", department,
                12, "Paris", positions, "NovaTech", tutor);
        offer.setStatus(status);
        setId(offer, id);
        return offer;
    }

    private static InternshipApplication application(Long id, String student, InternshipOffer offer,
                                                      ApplicationStatus status) {
        InternshipApplication application = new InternshipApplication(student, offer, "Lettre");
        application.setStatus(status);
        setId(application, id);
        return application;
    }

    private static void setId(Object entity, Long id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
