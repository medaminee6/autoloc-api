package tn.esprit.autoloc.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

public interface IReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findFirstByDateDebutAndDateFin(LocalDate dateDebut, LocalDate dateFin);

    List<Reservation> findByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDescIdReservationAsc(
            Long idClient, Long idVehicule, LocalDate debut, LocalDate fin);

    @Query("""
            select r from Reservation r
            join fetch r.vehicule
            where r.statut = :statut and r.dateFin < :aujourdhui
            order by r.idReservation
            """)
    List<Reservation> findLocationsTerminees(
            @Param("aujourdhui") LocalDate aujourdhui,
            @Param("statut") StatutReservation statut);

    boolean existsByVehicule_IdVehiculeAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Long idVehicule,
            StatutReservation statut,
            LocalDate dateDebut,
            LocalDate dateFin);
}
