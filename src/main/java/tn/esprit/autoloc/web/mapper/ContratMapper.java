package tn.esprit.autoloc.web.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.web.dto.ContratDTO;

@Component
public class ContratMapper {

    public ContratDTO toDTO(Contrat contrat) {
        Reservation reservation = contrat.getReservation();
        return new ContratDTO(
                contrat.getIdContrat(),
                contrat.getDateSignature(),
                contrat.getMontantTotal(),
                contrat.isValide(),
                reservation == null ? null : reservation.getIdReservation(),
                reservation == null ? null : reservation.getDateDebut(),
                reservation == null ? null : reservation.getDateFin());
    }
}
