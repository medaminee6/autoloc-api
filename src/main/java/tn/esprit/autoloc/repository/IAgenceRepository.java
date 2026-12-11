package tn.esprit.autoloc.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.autoloc.domain.Agence;
import tn.esprit.autoloc.web.dto.ChiffreAffairesAgenceDTO;

import java.math.BigDecimal;
import java.util.List;

public interface IAgenceRepository extends JpaRepository<Agence, Long> {

    List<Agence> findDistinctByVehicules_Reservations_Contrat_MontantTotalGreaterThanOrderByIdAgenceAsc(
            BigDecimal montant);

    @Query("""
            select new tn.esprit.autoloc.web.dto.ChiffreAffairesAgenceDTO(
                a.idAgence, a.nom, coalesce(sum(c.montantTotal), 0))
            from Agence a
            left join a.vehicules v
            left join v.reservations r
            left join r.contrat c
            group by a.idAgence, a.nom
            order by a.idAgence
            """)
    List<ChiffreAffairesAgenceDTO> calculerChiffreAffairesParAgence();
}
