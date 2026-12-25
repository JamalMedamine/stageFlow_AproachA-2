package fr.stageflow.lite.config;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class DemoData {
    @Bean
    ApplicationRunner seedDemoData(AppUserRepository users, InternshipOfferRepository offers,
                                   InternshipApplicationRepository applications,
                                   @Value("${stageflow.demo-password-hash}") String demoPasswordHash) {
        return args -> {
            if (users.count() > 0) return;
            users.saveAll(List.of(
                    new AppUser("alice", demoPasswordHash, Role.STUDENT, "Informatique", null),
                    new AppUser("karim", demoPasswordHash, Role.STUDENT, "Informatique", null),
                    new AppUser("lea", demoPasswordHash, Role.STUDENT, "Marketing", null),
                    new AppUser("nora", demoPasswordHash, Role.STUDENT, "Marketing", null),
                    new AppUser("tuteur.nova", demoPasswordHash, Role.TUTOR, null, "NovaTech"),
                    new AppUser("tuteur.orbit", demoPasswordHash, Role.TUTOR, null, "Orbit Conseil"),
                    new AppUser("resp.info", demoPasswordHash, Role.MANAGER, "Informatique", null),
                    new AppUser("resp.marketing", demoPasswordHash, Role.MANAGER, "Marketing", null)
            ));

            InternshipOffer infoOffer = offers.save(new InternshipOffer(
                    "Développeur Java junior", "Conception d'API et tests automatisés au sein d'une équipe agile.",
                    "Informatique", 16, "Paris", 2, "NovaTech", "tuteur.nova"));
            infoOffer.setStatus(OfferStatus.PUBLISHED);
            offers.save(infoOffer);
            InternshipOffer marketingOffer = offers.save(new InternshipOffer(
                    "Assistant marketing digital", "Analyse de campagnes et création de contenus numériques.",
                    "Marketing", 12, "Lyon", 1, "Orbit Conseil", "tuteur.orbit"));
            marketingOffer.setStatus(OfferStatus.PUBLISHED);
            offers.save(marketingOffer);
            InternshipOffer submittedOffer = offers.save(new InternshipOffer(
                    "Stage data", "Exploration de données et création de tableaux de bord.",
                    "Informatique", 10, "Lille", 1, "NovaTech", "tuteur.nova"));
            submittedOffer.setStatus(OfferStatus.SUBMITTED);
            offers.save(submittedOffer);
            applications.save(new InternshipApplication("karim", infoOffer,
                    "Je souhaite approfondir le développement Java et les pratiques de qualité logicielle."));
        };
    }
}
