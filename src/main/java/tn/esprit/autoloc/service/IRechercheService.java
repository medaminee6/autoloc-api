package tn.esprit.autoloc.service;

import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.web.dto.AgenceResponseDto;
import tn.esprit.autoloc.web.dto.ChiffreAffairesAgenceDTO;
import tn.esprit.autoloc.web.dto.ContratDTO;
import tn.esprit.autoloc.web.dto.ReservationResponseDTO;
import tn.esprit.autoloc.web.dto.TopClientDTO;
import tn.esprit.autoloc.web.dto.VehiculeResponseDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface IRechercheService {
    List<ContratDTO> contratsClient(String nom, String prenom);

    List<ReservationResponseDTO> reservationsClientVehicule(
            Long idClient, Long idVehicule, LocalDate debut, LocalDate fin);

    List<AgenceResponseDto> agencesAvecContratSuperieurA(BigDecimal montant);

    List<VehiculeResponseDto> vehiculesDisponibles(
            String ville, CategorieVehicule categorie, LocalDate debut, LocalDate fin);

    List<ChiffreAffairesAgenceDTO> chiffreAffairesParAgence();

    List<ContratDTO> contratsEcheanceSousNHeures(int heures);

    List<TopClientDTO> top5Clients();
}
