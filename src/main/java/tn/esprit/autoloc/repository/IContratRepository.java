package tn.esprit.autoloc.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.StatutReservation;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

public interface IContratRepository extends JpaRepository<Contrat, Long> {

    Optional<Contrat> findFirstByDateSignature(LocalDate dateSignature);

    List<Contrat> findByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCaseOrderByIdContratAsc(
            String nom, String prenom);

    @Query("""
            select c from Contrat c join fetch c.reservation r
            where c.valide = true and r.statut = :statut
              and r.dateFin between :debut and :fin
            order by r.dateFin, c.idContrat
            """)
    List<Contrat> findContratsEcheanceSousNHeures(
            @Param("debut") LocalDate debut,
            @Param("fin") LocalDate fin,
            @Param("statut") StatutReservation statut);

    @Query("""
            select c from Contrat c
            join fetch c.reservation r
            where c.valide = true
              and r.statut = :statut
              and r.dateFin between :debut and :fin
            order by r.dateFin, c.idContrat
            """)
    List<Contrat> findContratsArrivantAEcheance(
            @Param("debut") LocalDate debut,
            @Param("fin") LocalDate fin,
            @Param("statut") StatutReservation statut);
}
