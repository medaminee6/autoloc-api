package tn.esprit.autoloc.support;

import jakarta.persistence.EntityManager;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.autoloc.AutolocApiApplication;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;

import java.time.LocalDate;
import java.time.ZoneId;

/** Demonstration facultative : base H2 en memoire uniquement, port 8082. */
public class Atelier9DemoApplication {
    public static void main(String[] args) {
        var context = new SpringApplicationBuilder(AutolocApiApplication.class)
                .run("--server.port=8082",
                        "--spring.profiles.active=atelier9-demo",
                        "--spring.datasource.url=jdbc:h2:mem:atelier9demo;MODE=MySQL;DB_CLOSE_DELAY=-1",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.datasource.username=sa", "--spring.datasource.password=",
                        "--spring.jpa.hibernate.ddl-auto=create-drop",
                        "--spring.jpa.show-sql=false", "--logging.level.org.hibernate.SQL=WARN");
        var transactions = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        transactions.executeWithoutResult(status -> {
            var data = new Atelier9Data(context.getBean(EntityManager.class));
            LocalDate today = LocalDate.now(ZoneId.of("Africa/Tunis"));
            var tunis = data.agence("Agence med Tunis", "Tunis");
            var sousse = data.agence("Agence Sousse", "Sousse");
            data.agence("Agence sans contrat", "Bizerte");
            var vehicule = data.vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            vehicule.setImmatriculation("1658098");
            data.vehicule(tunis, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var vehiculeSousse = data.vehicule(sousse, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            data.vehicule(tunis, CategorieVehicule.SUV, StatutVehicule.DISPONIBLE);
            var med = data.client("med", "med");
            var autre = data.client("Client", "Sousse");
            data.contrat(data.reservation(med, vehicule, today.minusDays(1), today,
                    StatutReservation.CONFIRMEE), "120.00", true);
            data.contrat(data.reservation(med, vehicule, today, today.plusDays(1),
                    StatutReservation.CONFIRMEE), "240.00", true);
            data.contrat(data.reservation(med, vehicule, today.plusDays(10), today.plusDays(12),
                    StatutReservation.CONFIRMEE), "360.00", true);
            data.contrat(data.reservation(autre, vehiculeSousse, today.plusDays(10), today.plusDays(12),
                    StatutReservation.CONFIRMEE), "450.00", true);
            data.reservation(autre, vehiculeSousse, today.plusDays(20), today.plusDays(21),
                    StatutReservation.EN_ATTENTE);
            for (int i = 3; i <= 6; i++) {
                var client = data.client("Client" + i, "Atelier9");
                if (i < 6) {
                    data.reservation(client, vehiculeSousse, today.plusDays(30 + i), today.plusDays(31 + i),
                            StatutReservation.CONFIRMEE);
                }
            }
        });
        System.out.println("ATELIER9_DEMO_READY : http://localhost:8082/api/swagger-ui.html");
    }
}
