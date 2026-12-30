package tn.esprit.autoloc;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.autoloc.domain.*;
import tn.esprit.autoloc.service.IRechercheService;
import tn.esprit.autoloc.support.Atelier9Data;
import tn.esprit.autoloc.web.dto.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.*;

class Atelier9QueryTests {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);
    private static ConfigurableApplicationContext context;
    private static IRechercheService service;
    private static EntityManager em;
    private static TransactionTemplate transactions;

    @TestConfiguration
    static class TestClockConfiguration {
        @Bean
        @Primary
        Clock atelier9Clock() {
            ZoneId zone = ZoneId.of("Africa/Tunis");
            return Clock.fixed(TODAY.atTime(7, 0).atZone(zone).toInstant(), zone);
        }
    }

    @BeforeAll
    static void startIsolatedDatabase() {
        context = new SpringApplicationBuilder(AutolocApiApplication.class, TestClockConfiguration.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:mem:atelier9tests;MODE=MySQL;DB_CLOSE_DELAY=-1",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.datasource.username=sa", "--spring.datasource.password=",
                        "--spring.jpa.hibernate.ddl-auto=create-drop",
                        "--spring.jpa.show-sql=false", "--logging.level.org.hibernate.SQL=WARN");
        service = context.getBean(IRechercheService.class);
        em = context.getBean(EntityManager.class);
        transactions = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
    }

    @AfterAll
    static void closeDatabase() {
        if (context != null) context.close();
    }

    @Test
    void keywordContratsClientTraverseLesRelationsEtIgnoreLaCasse() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var agence = data.agence("Tunis", "Tunis");
            var vehicule = data.vehicule(agence, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var med = data.client("med", "med");
            var autre = data.client("med", "autre");
            var contrat = data.contrat(data.reservation(med, vehicule, TODAY, TODAY.plusDays(1),
                    StatutReservation.CONFIRMEE), "100", true);
            data.contrat(data.reservation(autre, vehicule, TODAY, TODAY.plusDays(1),
                    StatutReservation.CONFIRMEE), "200", true);
            em.flush();

            assertThat(service.contratsClient(" MED ", "MED"))
                    .extracting(ContratDTO::idContrat).containsExactly(contrat.getIdContrat());
            assertThat(service.contratsClient("inconnu", "inconnu")).isEmpty();
        });
    }

    @Test
    void keywordReservationsFiltreLaDateDeFinEtTrieDecroissant() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var a = data.agence("Tunis", "Tunis");
            var v = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var autreVehicule = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var c = data.client("med", "med");
            var autreClient = data.client("autre", "client");
            var premiere = data.reservation(c, v, TODAY.minusDays(20), TODAY, StatutReservation.CONFIRMEE);
            var derniere = data.reservation(c, v, TODAY.minusDays(10), TODAY.plusDays(2), StatutReservation.CONFIRMEE);
            data.reservation(c, v, TODAY, TODAY.plusDays(3), StatutReservation.CONFIRMEE);
            data.reservation(c, autreVehicule, TODAY, TODAY, StatutReservation.CONFIRMEE);
            data.reservation(autreClient, v, TODAY, TODAY, StatutReservation.CONFIRMEE);
            em.flush();

            assertThat(service.reservationsClientVehicule(c.getIdClient(), v.getIdVehicule(), TODAY, TODAY.plusDays(2)))
                    .extracting(ReservationResponseDTO::idReservation)
                    .containsExactly(derniere.getIdReservation(), premiere.getIdReservation());
        });
    }

    @Test
    void keywordAgencesAppliqueSuperieurStrictEtDistinct() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var a = data.agence("Tunis", "Tunis");
            var b = data.agence("Sousse", "Sousse");
            var v = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var w = data.vehicule(b, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var c = data.client("med", "med");
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE), "101", true);
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE), "200", true);
            data.contrat(data.reservation(c, w, TODAY, TODAY, StatutReservation.CONFIRMEE), "100", true);
            em.flush();

            assertThat(service.agencesAvecContratSuperieurA(new java.math.BigDecimal("100")))
                    .extracting(AgenceResponseDto::idAgence).containsExactly(a.getIdAgence());
        });
    }

    @Test
    void jpqlDisponibiliteExclutChevauchementsEtRespecteLesBornesInclusives() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var a = data.agence("Tunis", "Tunis");
            var b = data.agence("Sousse", "Sousse");
            var c = data.client("med", "med");
            var libre = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var annule = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var termine = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var apres = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var bloqueDebut = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var bloqueFin = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var englobe = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var attente = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.MAINTENANCE);
            data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.LOUE);
            data.vehicule(a, CategorieVehicule.SUV, StatutVehicule.DISPONIBLE);
            data.vehicule(b, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            data.reservation(c, annule, TODAY, TODAY.plusDays(2), StatutReservation.ANNULEE);
            data.reservation(c, termine, TODAY, TODAY.plusDays(2), StatutReservation.TERMINEE);
            data.reservation(c, apres, TODAY.plusDays(3), TODAY.plusDays(4), StatutReservation.CONFIRMEE);
            data.reservation(c, bloqueDebut, TODAY.minusDays(2), TODAY, StatutReservation.CONFIRMEE);
            data.reservation(c, bloqueFin, TODAY.plusDays(2), TODAY.plusDays(4), StatutReservation.CONFIRMEE);
            data.reservation(c, englobe, TODAY.minusDays(2), TODAY.plusDays(4), StatutReservation.CONFIRMEE);
            data.reservation(c, attente, TODAY.plusDays(1), TODAY.plusDays(1), StatutReservation.EN_ATTENTE);
            em.flush();

            assertThat(service.vehiculesDisponibles("tUnIs", CategorieVehicule.CITADINE, TODAY, TODAY.plusDays(2)))
                    .extracting(VehiculeResponseDto::idVehicule)
                    .containsExactly(libre.getIdVehicule(), annule.getIdVehicule(), termine.getIdVehicule(), apres.getIdVehicule());
        });
    }

    @Test
    void jpqlChiffreAffairesAdditionneSansDoublonEtInclutAgenceSansContrat() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var a = data.agence("Tunis", "Tunis");
            var vide = data.agence("Vide", "Sousse");
            var v = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var c = data.client("med", "med");
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE), "100.25", true);
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE), "200.75", true);
            data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE);
            em.flush();

            var result = service.chiffreAffairesParAgence();
            assertThat(result).hasSize(2);
            assertThat(result.get(0).agenceId()).isEqualTo(a.getIdAgence());
            assertThat(result.get(0).chiffreAffaires()).isEqualByComparingTo("301.00");
            assertThat(result.get(1).agenceId()).isEqualTo(vide.getIdAgence());
            assertThat(result.get(1).chiffreAffaires()).isEqualByComparingTo("0");
        });
    }

    @Test
    void jpqlEcheancesRespecteNHeuresLesStatutsEtLesContratsValides() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var a = data.agence("Tunis", "Tunis");
            var v = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var c = data.client("med", "med");
            var ceSoir = data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE), "100", true);
            var demain = data.contrat(data.reservation(c, v, TODAY, TODAY.plusDays(1), StatutReservation.CONFIRMEE), "200", true);
            data.contrat(data.reservation(c, v, TODAY.minusDays(2), TODAY.minusDays(1), StatutReservation.CONFIRMEE), "100", true);
            data.contrat(data.reservation(c, v, TODAY, TODAY.plusDays(2), StatutReservation.CONFIRMEE), "100", true);
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.ANNULEE), "100", true);
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.TERMINEE), "100", true);
            data.contrat(data.reservation(c, v, TODAY, TODAY, StatutReservation.CONFIRMEE), "100", false);
            em.flush();

            assertThat(service.contratsEcheanceSousNHeures(48)).extracting(ContratDTO::idContrat)
                    .containsExactly(ceSoir.getIdContrat(), demain.getIdContrat());
            assertThat(service.contratsEcheanceSousNHeures(17)).extracting(ContratDTO::idContrat)
                    .containsExactly(ceSoir.getIdContrat());
            assertThat(service.contratsEcheanceSousNHeures(16)).isEmpty();
        });
    }

    @Test
    void jpqlTopClientsLimiteCinqEtTrieLesEgalitesParIdentifiant() {
        inTransaction(() -> {
            Atelier9Data data = new Atelier9Data(em);
            var a = data.agence("Tunis", "Tunis");
            var v = data.vehicule(a, CategorieVehicule.CITADINE, StatutVehicule.DISPONIBLE);
            var clients = new java.util.ArrayList<Client>();
            for (int i = 0; i < 7; i++) {
                Client client = data.client("Client" + i, "Test");
                clients.add(client);
                int nombre = i == 0 ? 0 : (i == 6 ? 4 : 1);
                for (int j = 0; j < nombre; j++) {
                    data.reservation(client, v, TODAY, TODAY, StatutReservation.CONFIRMEE);
                }
            }
            em.flush();

            var top = service.top5Clients();
            assertThat(top).hasSize(5);
            assertThat(top).extracting(TopClientDTO::clientId).containsExactly(
                    clients.get(6).getIdClient(), clients.get(1).getIdClient(), clients.get(2).getIdClient(),
                    clients.get(3).getIdClient(), clients.get(4).getIdClient());
            assertThat(top).extracting(TopClientDTO::nombreReservations).containsExactly(4L, 1L, 1L, 1L, 1L);
        });
    }

    @Test
    void rejetteLesParametresMetierInvalides() {
        inTransaction(() -> {
            assertThatThrownBy(() -> service.contratsClient("", "med")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.reservationsClientVehicule(0L, 1L, TODAY, TODAY)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.vehiculesDisponibles("Tunis", CategorieVehicule.CITADINE, TODAY.plusDays(1), TODAY)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.agencesAvecContratSuperieurA(new java.math.BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.contratsEcheanceSousNHeures(0)).isInstanceOf(IllegalArgumentException.class);
        });
    }

    private void inTransaction(Runnable assertions) {
        transactions.executeWithoutResult(status -> {
            try {
                assertions.run();
            } finally {
                status.setRollbackOnly();
            }
        });
    }
}
