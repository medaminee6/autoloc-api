package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.repository.IAgenceRepository;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.web.dto.*;
import tn.esprit.autoloc.web.mapper.AgenceMapper;
import tn.esprit.autoloc.web.mapper.ContratMapper;
import tn.esprit.autoloc.web.mapper.ReservationMapper;
import tn.esprit.autoloc.web.mapper.VehiculeMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RechercheServiceImpl implements IRechercheService {

    private final IContratRepository contratRepository;
    private final IReservationRepository reservationRepository;
    private final IAgenceRepository agenceRepository;
    private final IVehiculeRepository vehiculeRepository;
    private final IClientRepository clientRepository;
    private final ContratMapper contratMapper;
    private final ReservationMapper reservationMapper;
    private final AgenceMapper agenceMapper;
    private final VehiculeMapper vehiculeMapper;
    private final Clock schedulerClock;

    @Override
    public List<ContratDTO> contratsClient(String nom, String prenom) {
        return contratRepository
                .findByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCaseOrderByIdContratAsc(
                        requireText(nom, "Le nom"), requireText(prenom, "Le prenom"))
                .stream().map(contratMapper::toDTO).toList();
    }

    @Override
    public List<ReservationResponseDTO> reservationsClientVehicule(
            Long idClient, Long idVehicule, LocalDate debut, LocalDate fin) {
        requireId(idClient, "client");
        requireId(idVehicule, "vehicule");
        validateDates(debut, fin);
        return reservationRepository
                .findByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDescIdReservationAsc(
                        idClient, idVehicule, debut, fin)
                .stream().map(reservationMapper::toResponseDTO).toList();
    }

    @Override
    public List<AgenceResponseDto> agencesAvecContratSuperieurA(BigDecimal montant) {
        if (montant == null || montant.signum() < 0) {
            throw new IllegalArgumentException("Le montant doit etre positif ou nul");
        }
        return agenceRepository
                .findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThanOrderByIdAgenceAsc(montant)
                .stream().map(agenceMapper::toResponseDto).toList();
    }

    @Override
    public List<VehiculeResponseDto> vehiculesDisponibles(
            String ville, CategorieVehicule categorie, LocalDate debut, LocalDate fin) {
        validateDates(debut, fin);
        if (categorie == null) {
            throw new IllegalArgumentException("La categorie est obligatoire");
        }
        return vehiculeRepository.findVehiculesDisponibles(
                        requireText(ville, "La ville"), categorie, debut, fin,
                        StatutVehicule.DISPONIBLE,
                        List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE))
                .stream().map(vehiculeMapper::toResponseDto).toList();
    }

    @Override
    public List<ChiffreAffairesAgenceDTO> chiffreAffairesParAgence() {
        return agenceRepository.calculerChiffreAffairesParAgence();
    }

    @Override
    public List<ContratDTO> contratsEcheanceSousNHeures(int heures) {
        if (heures < 1 || heures > 87600) {
            throw new IllegalArgumentException("Le nombre d'heures doit etre compris entre 1 et 87600");
        }
        LocalDateTime maintenant = LocalDateTime.now(schedulerClock);
        // Comme pour le scheduler, dateFin couvre toute la journee de location.
        LocalDate derniereDateFin = maintenant.plusHours(heures).toLocalDate().minusDays(1);
        if (derniereDateFin.isBefore(maintenant.toLocalDate())) {
            return List.of();
        }
        return contratRepository.findContratsEcheanceSousNHeures(
                        maintenant.toLocalDate(), derniereDateFin, StatutReservation.CONFIRMEE)
                .stream().map(contratMapper::toDTO).toList();
    }

    @Override
    public List<TopClientDTO> top5Clients() {
        return clientRepository.findTopClientsParNombreReservations(PageRequest.of(0, 5));
    }

    private void validateDates(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new IllegalArgumentException("La date de fin doit etre superieure ou egale a la date de debut");
        }
    }

    private void requireId(Long id, String ressource) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("L'identifiant du " + ressource + " doit etre positif");
        }
    }

    private String requireText(String value, String champ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(champ + " est obligatoire");
        }
        return value.trim();
    }
}
