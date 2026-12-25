package fr.stageflow.lite.web;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StageFlowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired InternshipOfferRepository offers;
    @Autowired InternshipApplicationRepository applications;
    @Autowired StatusHistoryRepository history;

    @Test
    void protectedStudentPageRedirectsAnonymousAndRejectsWrongRole() throws Exception {
        mvc.perform(get("/etudiant/offres")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/etudiant/offres").with(SecurityMockMvcRequestPostProcessors.user("alice").roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Développeur Java junior")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Assistant marketing digital"))));
        mvc.perform(get("/tuteur/offres").with(SecurityMockMvcRequestPostProcessors.user("alice").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentApplicationIsPersistedAndVisibleInOwnList() throws Exception {
        InternshipOffer offer = offers.findByDepartmentAndStatusOrderByIdDesc("Informatique", OfferStatus.PUBLISHED)
                .stream().filter(o -> o.getTitle().equals("Développeur Java junior")).findFirst().orElseThrow();
        mvc.perform(post("/etudiant/offres/{id}/candidater", offer.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user("alice").roles("STUDENT"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("lettre", "Je candidate pour apprendre."))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/etudiant/candidatures"));
        assertTrue(applications.findByStudentUsernameOrderByIdDesc("alice").stream()
                .anyMatch(a -> a.getOffer().getId().equals(offer.getId())));
    }

    @Test
    void managerCanRefuseOnlySubmittedOfferInOwnDepartmentAndHistoryIsStored() throws Exception {
        InternshipOffer offer = offers.findByDepartmentAndStatusOrderByIdDesc("Informatique", OfferStatus.SUBMITTED)
                .stream().findFirst().orElseThrow();
        mvc.perform(post("/responsable/offres/{id}/decision", offer.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user("resp.info").roles("MANAGER"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("publier", "false").param("motif", "Compléter les missions"))
                .andExpect(status().is3xxRedirection());
        assertEquals(OfferStatus.DRAFT, offers.findById(offer.getId()).orElseThrow().getStatus());
        assertTrue(history.findByEntityTypeAndEntityIdOrderByChangedAtDesc("OFFER", offer.getId()).stream()
                .anyMatch(e -> e.getOldStatus().equals("SUBMITTED") && e.getNewStatus().equals("DRAFT")
                        && e.getChangedBy().equals("resp.info")));
        mvc.perform(get("/historique/OFFER/{id}", offer.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user("resp.info").roles("MANAGER")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Soumise")))
                .andExpect(content().string(containsString("Brouillon")));
    }

    @Test
    void studentCannotApplyToOfferFromAnotherDepartment() throws Exception {
        InternshipOffer offer = offers.findByDepartmentAndStatusOrderByIdDesc("Marketing", OfferStatus.PUBLISHED)
                .stream().findFirst().orElseThrow();
        mvc.perform(post("/etudiant/offres/{id}/candidater", offer.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user("alice").roles("STUDENT"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .param("lettre", "Lettre"))
                .andExpect(status().isBadRequest()).andExpect(content().string(containsString("pas accessible")));
    }

    @Test
    void tutorAndManagerPagesRenderTheirScopedData() throws Exception {
        InternshipOffer offer = offers.findByDepartmentAndStatusOrderByIdDesc("Informatique", OfferStatus.PUBLISHED)
                .stream().filter(o -> o.getTitle().equals("Développeur Java junior")).findFirst().orElseThrow();
        mvc.perform(get("/tuteur/offres")
                        .with(SecurityMockMvcRequestPostProcessors.user("tuteur.nova").roles("TUTOR")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Développeur Java junior")));
        mvc.perform(get("/tuteur/offres/{id}/candidatures", offer.getId())
                        .with(SecurityMockMvcRequestPostProcessors.user("tuteur.nova").roles("TUTOR")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("karim")));
        mvc.perform(get("/responsable/tableau-de-bord")
                        .with(SecurityMockMvcRequestPostProcessors.user("resp.info").roles("MANAGER")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Taux de placement")));
    }
}
