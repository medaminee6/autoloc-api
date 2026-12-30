package tn.esprit.autoloc.support;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import tn.esprit.autoloc.AutolocApiApplication;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.service.AopProbeService;
import tn.esprit.autoloc.service.IAgenceService;
import tn.esprit.autoloc.web.dto.AgenceRequestDto;

/** Lancer ce main dans IntelliJ pour afficher les trois scenarios dans Run. */
public class AopDemoApplication {
    @TestConfiguration
    public static class DemoConfiguration {
        @Bean
        public AopProbeService aopProbeService() {
            return new AopProbeService();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.setProperty("spring.devtools.restart.enabled", "false");
        try (var context = new SpringApplicationBuilder(AutolocApiApplication.class, DemoConfiguration.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:mem:aopdemo;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                        "--spring.autoconfigure.exclude=org.springframework.boot.devtools.autoconfigure.DevToolsDataSourceAutoConfiguration",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.datasource.username=sa", "--spring.datasource.password=",
                        "--spring.jpa.hibernate.ddl-auto=create-drop", "--spring.jpa.show-sql=false",
                        "--spring.main.banner-mode=off", "--logging.level.root=WARN",
                        "--logging.level.tn.esprit.autoloc.config=INFO",
                        "--logging.level.org.hibernate.SQL=WARN",
                        "--logging.pattern.console=%d{HH:mm:ss.SSS} %-5level %logger{0} - %msg%n")) {
            IAgenceService agenceService = context.getBean(IAgenceService.class);
            AopProbeService probe = context.getBean(AopProbeService.class);

            System.out.println("\n=== TEST 1 : CREATION AGENCE med med - SUCCES ===");
            var agence = agenceService.create(new AgenceRequestDto(
                    "Agence med med AOP", "Tunis", "Centre Urbain Nord", "98765432"));
            System.out.println("DTO retourne : id=" + agence.idAgence() + ", nom=" + agence.nom());

            System.out.println("\n=== TEST 2 : AGENCE INEXISTANTE - EXCEPTION ===");
            try {
                agenceService.findById(Long.MAX_VALUE);
            } catch (ResourceNotFoundException expected) {
                System.out.println("Exception recue par l'appelant : " + expected.getMessage());
            }

            System.out.println("\n=== TEST 3 : PERFORMANCE - SEUIL 1000 ms ===");
            System.out.println("Resultat : " + probe.slowOperation());
            System.out.println("\n=== DEMONSTRATION AOP TERMINEE - BASE H2 TEMPORAIRE ===");
        }
    }
}
