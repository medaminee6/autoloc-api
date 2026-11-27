package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.config.SchedulingConfiguration;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class VehiculeSchedulerService {

    private final IReservationRepository reservationRepository;
    private final IVehiculeRepository vehiculeRepository;
    private final Clock schedulerClock;

    @Scheduled(cron = "0 0 1 * * *", zone = SchedulingConfiguration.ZONE)
    @Transactional
    public void terminerLocationsEtLibererVehicules() {
        LocalDate aujourdhui = LocalDate.now(schedulerClock);
        List<Reservation> reservations = reservationRepository.findLocationsTerminees(
                aujourdhui, StatutReservation.CONFIRMEE);
        Map<Long, Vehicule> vehicules = new LinkedHashMap<>();

        for (Reservation reservation : reservations) {
            reservation.setStatut(StatutReservation.TERMINEE);
            Vehicule vehicule = reservation.getVehicule();
            vehicules.put(vehicule.getIdVehicule(), vehicule);
        }
        reservationRepository.saveAll(reservations);

        int nombreLibere = 0;
        for (Vehicule vehicule : vehicules.values()) {
            if (vehicule.getStatut() != StatutVehicule.LOUE) {
                continue;
            }
            boolean locationEnCours = reservationRepository
                    .existsByVehicule_IdVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                            vehicule.getIdVehicule(), StatutReservation.CONFIRMEE,
                            aujourdhui, aujourdhui);
            if (!locationEnCours) {
                vehicule.setStatut(StatutVehicule.DISPONIBLE);
                vehiculeRepository.save(vehicule);
                nombreLibere++;
                log.info("Vehicule {} ({}) remis a DISPONIBLE",
                        vehicule.getIdVehicule(), vehicule.getImmatriculation());
            }
        }
        log.info("Cloture quotidienne : {} reservation(s) TERMINEE, {} vehicule(s) libere(s)",
                reservations.size(), nombreLibere);
    }
}
