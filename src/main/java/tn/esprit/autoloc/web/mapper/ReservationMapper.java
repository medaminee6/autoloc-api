package tn.esprit.autoloc.web.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.web.dto.ReservationResponseDTO;

@Component
public class ReservationMapper {

    public ReservationResponseDTO toResponseDTO(Reservation reservation) {
        Vehicule vehicule = reservation.getVehicule();
        Client client = reservation.getClient();
        Contrat contrat = reservation.getContrat();

        return new ReservationResponseDTO(
                reservation.getIdReservation(),
                reservation.getDateDebut(),
                reservation.getDateFin(),
                reservation.getStatut(),
                vehicule == null ? null : vehicule.getIdVehicule(),
                vehicule == null ? null : vehicule.getImmatriculation(),
                client == null ? null : client.getIdClient(),
                client == null ? null : client.getNom(),
                client == null ? null : client.getPrenom(),
                contrat == null ? null : contrat.getIdContrat());
    }
}
