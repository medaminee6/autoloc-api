package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.web.dto.ReservationResponseDTO;
import tn.esprit.autoloc.web.dto.ReservationWithContratRequestDTO;
import tn.esprit.autoloc.web.mapper.ReservationMapper;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements IReservationService {

    private final IReservationRepository reservationRepository;
    private final IClientRepository clientRepository;
    private final IVehiculeRepository vehiculeRepository;
    private final IContratRepository contratRepository;
    private final ReservationMapper reservationMapper;

    @Override
    public Reservation create(Reservation reservation) {
        if (reservation.getIdReservation() != null) {
            throw new IllegalArgumentException("Une nouvelle reservation ne doit pas avoir d'identifiant");
        }
        validate(reservation);
        return reservationRepository.save(reservation);
    }

    @Override
    public Reservation findById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
    }

    @Override
    public List<Reservation> findAll() {
        return reservationRepository.findAll();
    }

    @Override
    public Reservation update(Long id, Reservation reservation) {
        validate(reservation);
        Reservation existante = findById(id);
        existante.setDateDebut(reservation.getDateDebut());
        existante.setDateFin(reservation.getDateFin());
        existante.setStatut(reservation.getStatut());
        existante.setVehicule(reservation.getVehicule());
        existante.setClient(reservation.getClient());
        return reservationRepository.save(existante);
    }

    @Override
    public void deleteById(Long id) {
        if (!reservationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Reservation", id);
        }
        reservationRepository.deleteById(id);
    }

    @Override
    @Transactional
    public ReservationResponseDTO affecterReservationAClient(
            Long idReservation,
            String nom,
            String prenom) {
        Reservation reservation = findById(idReservation);
        String nomRecherche = requireText(nom, "Le nom du client est obligatoire");
        String prenomRecherche = requireText(prenom, "Le prenom du client est obligatoire");
        Client client = clientRepository
                .findFirstByNomIgnoreCaseAndPrenomIgnoreCase(nomRecherche, prenomRecherche)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Client",
                        "le nom " + nomRecherche + " et le prenom " + prenomRecherche));

        Client ancienClient = reservation.getClient();
        if (ancienClient != null && ancienClient != client) {
            ancienClient.getReservations().remove(reservation);
        }
        reservation.setClient(client);
        if (!client.getReservations().contains(reservation)) {
            client.getReservations().add(reservation);
        }

        return reservationMapper.toResponseDTO(reservationRepository.save(reservation));
    }

    @Override
    @Transactional
    public ReservationResponseDTO creerReservationEtContratAssocie(
            ReservationWithContratRequestDTO requestDTO) {
        validateReservationWithContratRequest(requestDTO);
        if (requestDTO.dateFin().isBefore(requestDTO.dateDebut())) {
            throw new IllegalArgumentException(
                    "La date de fin de reservation ne peut pas preceder la date de debut");
        }

        Vehicule vehicule = vehiculeRepository.findById(requestDTO.vehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicule",
                        requestDTO.vehiculeId()));
        Client client = clientRepository.findById(requestDTO.clientId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Client",
                        requestDTO.clientId()));

        Reservation reservation = new Reservation();
        reservation.setDateDebut(requestDTO.dateDebut());
        reservation.setDateFin(requestDTO.dateFin());
        reservation.setStatut(requestDTO.statut());
        reservation.setVehicule(vehicule);
        reservation.setClient(client);
        reservation = reservationRepository.save(reservation);

        Contrat contrat = new Contrat();
        contrat.setDateSignature(requestDTO.dateSignature());
        contrat.setMontantTotal(requestDTO.montantTotal());
        contrat.setValide(requestDTO.valide());
        contrat.setReservation(reservation);
        contrat = contratRepository.save(contrat);

        reservation.setContrat(contrat);
        client.getReservations().add(reservation);
        vehicule.getReservations().add(reservation);
        return reservationMapper.toResponseDTO(reservation);
    }

    private void validate(Reservation reservation) {
        if (reservation.getDateDebut() != null && reservation.getDateFin() != null
                && reservation.getDateFin().isBefore(reservation.getDateDebut())) {
            throw new IllegalArgumentException(
                    "La date de fin de reservation ne peut pas preceder la date de debut");
        }
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private void validateReservationWithContratRequest(
            ReservationWithContratRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new IllegalArgumentException("Les donnees de reservation sont obligatoires");
        }
        if (requestDTO.dateDebut() == null
                || requestDTO.dateFin() == null
                || requestDTO.dateSignature() == null) {
            throw new IllegalArgumentException(
                    "Les dates de debut, de fin et de signature sont obligatoires");
        }
        if (requestDTO.statut() == null
                || requestDTO.vehiculeId() == null
                || requestDTO.clientId() == null) {
            throw new IllegalArgumentException(
                    "Le statut, le vehicule et le client sont obligatoires");
        }
        if (requestDTO.montantTotal() == null
                || requestDTO.montantTotal().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Le montant total est obligatoire et ne peut pas etre negatif");
        }
    }
}
