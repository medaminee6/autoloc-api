package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.config.SchedulingConfiguration;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.web.dto.ContratDTO;
import tn.esprit.autoloc.web.mapper.ContratMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContratSchedulerService {

    private final IContratRepository contratRepository;
    private final ContratMapper contratMapper;
    private final Clock schedulerClock;

    @Scheduled(cron = "0 0 7 * * *", zone = SchedulingConfiguration.ZONE)
    @Transactional(readOnly = true)
    public void signalerContratsArrivantAEcheance() {
        List<ContratDTO> contrats = identifierContratsEcheanceSous48Heures();
        log.info("Echeances sous 48 heures : {} contrat(s)", contrats.size());
        for (ContratDTO contrat : contrats) {
            log.info("Contrat {} / reservation {} : fin de location le {}",
                    contrat.idContrat(), contrat.reservationId(), contrat.dateFinReservation());
        }
    }

    @Transactional(readOnly = true)
    public List<ContratDTO> identifierContratsEcheanceSous48Heures() {
        LocalDateTime maintenant = LocalDateTime.now(schedulerClock);
        LocalDateTime limite = maintenant.plusHours(48);

        return contratRepository.findContratsArrivantAEcheance(
                        maintenant.toLocalDate(),
                        limite.toLocalDate(),
                        StatutReservation.CONFIRMEE).stream()
                .filter(contrat -> {
                    // LocalDate : la location reste valable pendant toute la date de fin.
                    LocalDateTime echeance = contrat.getReservation().getDateFin()
                            .plusDays(1).atStartOfDay();
                    return echeance.isAfter(maintenant) && !echeance.isAfter(limite);
                })
                .map(contratMapper::toDTO)
                .toList();
    }
}
