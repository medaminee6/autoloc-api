package tn.esprit.autoloc;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.service.ContratSchedulerService;
import tn.esprit.autoloc.service.VehiculeSchedulerService;
import tn.esprit.autoloc.web.dto.ContratDTO;
import tn.esprit.autoloc.web.mapper.ContratMapper;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SchedulerServiceTests {

    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);

    @Test
    void detectionInclutSeulementLesEcheancesDes48ProchainesHeures() {
        List<Contrat> contrats = List.of(
                contrat(1L, TODAY.minusDays(1)),
                contrat(2L, TODAY),
                contrat(3L, TODAY.plusDays(1)),
                contrat(4L, TODAY.plusDays(2)));
        IContratRepository repository = repository(IContratRepository.class,
                (proxy, method, args) -> {
                    assertThat(method.getName()).isEqualTo("findContratsArrivantAEcheance");
                    assertThat(args).containsExactly(TODAY, TODAY.plusDays(2),
                            StatutReservation.CONFIRMEE);
                    return contrats;
                });
        ContratSchedulerService service = new ContratSchedulerService(
                repository, new ContratMapper(), clockAt(7));

        assertThat(service.identifierContratsEcheanceSous48Heures())
                .extracting(ContratDTO::idContrat)
                .containsExactly(2L, 3L);
    }

    @Test
    void detectionInclutLaLimiteExacteDe48Heures() {
        IContratRepository repository = repository(IContratRepository.class,
                (proxy, method, args) -> List.of(contrat(1L, TODAY.plusDays(1))));
        ContratSchedulerService service = new ContratSchedulerService(
                repository, new ContratMapper(), clockAt(0));

        assertThat(service.identifierContratsEcheanceSous48Heures())
                .extracting(ContratDTO::idContrat).containsExactly(1L);
    }

    @Test
    void clotureLesLocationsPasseesEtLibereUnVehiculeUneSeuleFois() {
        Fixture fixture = new Fixture();
        Vehicule vehicule = fixture.vehicule(1L, StatutVehicule.LOUE);
        Reservation premiere = fixture.reservation(1L, vehicule,
                TODAY.minusDays(4), TODAY.minusDays(2), StatutReservation.CONFIRMEE);
        Reservation deuxieme = fixture.reservation(2L, vehicule,
                TODAY.minusDays(2), TODAY.minusDays(1), StatutReservation.CONFIRMEE);

        fixture.service().terminerLocationsEtLibererVehicules();
        fixture.service().terminerLocationsEtLibererVehicules();

        assertThat(premiere.getStatut()).isEqualTo(StatutReservation.TERMINEE);
        assertThat(deuxieme.getStatut()).isEqualTo(StatutReservation.TERMINEE);
        assertThat(vehicule.getStatut()).isEqualTo(StatutVehicule.DISPONIBLE);
        assertThat(fixture.vehiculesSauvegardes).containsExactly(vehicule);
    }

    @Test
    void neCloturePasLesLocationsDuJourFuturesAnnuleesOuEnAttente() {
        Fixture fixture = new Fixture();
        Vehicule vehicule = fixture.vehicule(1L, StatutVehicule.LOUE);
        Reservation duJour = fixture.reservation(1L, vehicule,
                TODAY.minusDays(1), TODAY, StatutReservation.CONFIRMEE);
        Reservation future = fixture.reservation(2L, vehicule,
                TODAY.plusDays(1), TODAY.plusDays(2), StatutReservation.CONFIRMEE);
        Reservation annulee = fixture.reservation(3L, vehicule,
                TODAY.minusDays(4), TODAY.minusDays(3), StatutReservation.ANNULEE);
        Reservation attente = fixture.reservation(4L, vehicule,
                TODAY.minusDays(4), TODAY.minusDays(3), StatutReservation.EN_ATTENTE);

        fixture.service().terminerLocationsEtLibererVehicules();

        assertThat(duJour.getStatut()).isEqualTo(StatutReservation.CONFIRMEE);
        assertThat(future.getStatut()).isEqualTo(StatutReservation.CONFIRMEE);
        assertThat(annulee.getStatut()).isEqualTo(StatutReservation.ANNULEE);
        assertThat(attente.getStatut()).isEqualTo(StatutReservation.EN_ATTENTE);
        assertThat(fixture.vehiculesSauvegardes).isEmpty();
    }

    @Test
    void neLiberePasUnVehiculeAvecUneAutreLocationEnCours() {
        Fixture fixture = new Fixture();
        Vehicule vehicule = fixture.vehicule(1L, StatutVehicule.LOUE);
        Reservation ancienne = fixture.reservation(1L, vehicule,
                TODAY.minusDays(3), TODAY.minusDays(1), StatutReservation.CONFIRMEE);
        fixture.reservation(2L, vehicule, TODAY, TODAY.plusDays(2),
                StatutReservation.CONFIRMEE);

        fixture.service().terminerLocationsEtLibererVehicules();

        assertThat(ancienne.getStatut()).isEqualTo(StatutReservation.TERMINEE);
        assertThat(vehicule.getStatut()).isEqualTo(StatutVehicule.LOUE);
        assertThat(fixture.vehiculesSauvegardes).isEmpty();
    }

    @Test
    void preserveLeStatutMaintenanceEtClotureQuandMemeLaReservation() {
        Fixture fixture = new Fixture();
        Vehicule vehicule = fixture.vehicule(1L, StatutVehicule.MAINTENANCE);
        Reservation ancienne = fixture.reservation(1L, vehicule,
                TODAY.minusDays(3), TODAY.minusDays(1), StatutReservation.CONFIRMEE);

        fixture.service().terminerLocationsEtLibererVehicules();

        assertThat(ancienne.getStatut()).isEqualTo(StatutReservation.TERMINEE);
        assertThat(vehicule.getStatut()).isEqualTo(StatutVehicule.MAINTENANCE);
        assertThat(fixture.vehiculesSauvegardes).isEmpty();
    }

    @Test
    void lesDeuxHorairesSontQuotidiensEnHeureDeTunis() throws Exception {
        Scheduled contrats = ContratSchedulerService.class
                .getMethod("signalerContratsArrivantAEcheance")
                .getAnnotation(Scheduled.class);
        Scheduled vehicules = VehiculeSchedulerService.class
                .getMethod("terminerLocationsEtLibererVehicules")
                .getAnnotation(Scheduled.class);

        assertThat(contrats.zone()).isEqualTo("Africa/Tunis");
        assertThat(vehicules.zone()).isEqualTo("Africa/Tunis");
        // Le vendredi apres chaque execution, la suivante doit etre le samedi.
        assertThat(CronExpression.parse(contrats.cron()).next(TODAY.atTime(7, 0)))
                .isEqualTo(TODAY.plusDays(1).atTime(7, 0));
        assertThat(CronExpression.parse(vehicules.cron()).next(TODAY.atTime(1, 0)))
                .isEqualTo(TODAY.plusDays(1).atTime(1, 0));
    }

    private static Clock clockAt(int hour) {
        return Clock.fixed(TODAY.atTime(hour, 0).atZone(TUNIS).toInstant(), TUNIS);
    }

    private static Contrat contrat(Long id, LocalDate fin) {
        Reservation reservation = new Reservation();
        reservation.setIdReservation(id);
        reservation.setDateFin(fin);
        Contrat contrat = new Contrat();
        contrat.setIdContrat(id);
        contrat.setReservation(reservation);
        return contrat;
    }

    private static <T> T repository(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(),
                new Class<?>[]{type}, handler));
    }

    private static class Fixture {

        private final List<Reservation> reservations = new ArrayList<>();
        private final List<Vehicule> vehiculesSauvegardes = new ArrayList<>();

        private Vehicule vehicule(Long id, StatutVehicule statut) {
            Vehicule vehicule = new Vehicule();
            vehicule.setIdVehicule(id);
            vehicule.setStatut(statut);
            return vehicule;
        }

        private Reservation reservation(Long id, Vehicule vehicule,
                LocalDate debut, LocalDate fin, StatutReservation statut) {
            Reservation reservation = new Reservation();
            reservation.setIdReservation(id);
            reservation.setVehicule(vehicule);
            reservation.setDateDebut(debut);
            reservation.setDateFin(fin);
            reservation.setStatut(statut);
            reservations.add(reservation);
            return reservation;
        }

        private VehiculeSchedulerService service() {
            IReservationRepository reservationRepository = repository(IReservationRepository.class,
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findLocationsTerminees" -> reservations.stream()
                                .filter(r -> r.getStatut() == args[1])
                                .filter(r -> r.getDateFin().isBefore((LocalDate) args[0]))
                                .toList();
                        case "saveAll" -> args[0];
                        case "existsByVehicule_IdVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual" ->
                                reservations.stream()
                                        .anyMatch(r -> r.getVehicule().getIdVehicule().equals(args[0])
                                                && r.getStatut() == args[1]
                                                && !r.getDateDebut().isAfter((LocalDate) args[2])
                                                && !r.getDateFin().isBefore((LocalDate) args[3]));
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            IVehiculeRepository vehiculeRepository = repository(IVehiculeRepository.class,
                    (proxy, method, args) -> {
                        if (!method.getName().equals("save")) {
                            throw new UnsupportedOperationException(method.getName());
                        }
                        Vehicule vehicule = (Vehicule) args[0];
                        vehiculesSauvegardes.add(vehicule);
                        return vehicule;
                    });
            return new VehiculeSchedulerService(reservationRepository,
                    vehiculeRepository, clockAt(1));
        }
    }
}
