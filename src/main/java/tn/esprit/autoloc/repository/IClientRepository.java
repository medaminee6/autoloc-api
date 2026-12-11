package tn.esprit.autoloc.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.web.dto.TopClientDTO;

import java.util.Optional;
import java.util.List;

public interface IClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findFirstByNomIgnoreCaseAndPrenomIgnoreCase(String nom, String prenom);

    @Query("""
            select new tn.esprit.autoloc.web.dto.TopClientDTO(
                c.idClient, c.nom, c.prenom, count(r.idReservation))
            from Client c left join c.reservations r
            group by c.idClient, c.nom, c.prenom
            order by count(r.idReservation) desc, c.idClient asc
            """)
    List<TopClientDTO> findTopClientsParNombreReservations(Pageable pageable);
}
