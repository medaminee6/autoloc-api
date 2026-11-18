package tn.esprit.autoloc;

import org.junit.jupiter.api.Test;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Equipement;
import tn.esprit.autoloc.domain.Maintenance;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.repository.IAgenceRepository;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IEquipementRepository;
import tn.esprit.autoloc.repository.IMaintenanceRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.service.ContratServiceImpl;
import tn.esprit.autoloc.service.ReservationServiceImpl;
import tn.esprit.autoloc.service.VehiculeServiceImpl;
import tn.esprit.autoloc.web.dto.ContratDTO;
import tn.esprit.autoloc.web.dto.ReservationResponseDTO;
import tn.esprit.autoloc.web.dto.ReservationWithContratRequestDTO;
import tn.esprit.autoloc.web.dto.VehiculeDTO;
import tn.esprit.autoloc.web.mapper.ContratMapper;
import tn.esprit.autoloc.web.mapper.ReservationMapper;
import tn.esprit.autoloc.web.mapper.VehiculeMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AffectationServiceTests {

    @Test
    void affecterReservationAClientRetourneLeDtoMisAJour() {
        IReservationRepository reservationRepository = mock(IReservationRepository.class);
        IClientRepository clientRepository = mock(IClientRepository.class);
        IVehiculeRepository vehiculeRepository = mock(IVehiculeRepository.class);
        IContratRepository contratRepository = mock(IContratRepository.class);
        ReservationServiceImpl service = new ReservationServiceImpl(
                reservationRepository,
                clientRepository,
                vehiculeRepository,
                contratRepository,
                new ReservationMapper());

        Reservation reservation = new Reservation();
        reservation.setIdReservation(1L);
        Client client = new Client();
        client.setIdClient(2L);
        client.setNom("Med Amine");
        client.setPrenom("Test");

        when(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation));
        when(clientRepository.findFirstByNomIgnoreCaseAndPrenomIgnoreCase("Med Amine", "Test"))
                .thenReturn(Optional.of(client));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        ReservationResponseDTO resultat = service.affecterReservationAClient(
                1L,
                "Med Amine",
                "Test");

        assertThat(resultat.clientId()).isEqualTo(2L);
        assertThat(resultat.clientNom()).isEqualTo("Med Amine");
        verify(reservationRepository).save(reservation);
    }

    @Test
    void affecterVehiculeAEquipementRetourneLesIdentifiantsAffectes() {
        IVehiculeRepository vehiculeRepository = mock(IVehiculeRepository.class);
        IAgenceRepository agenceRepository = mock(IAgenceRepository.class);
        IEquipementRepository equipementRepository = mock(IEquipementRepository.class);
        IMaintenanceRepository maintenanceRepository = mock(IMaintenanceRepository.class);
        VehiculeServiceImpl service = new VehiculeServiceImpl(
                vehiculeRepository,
                agenceRepository,
                equipementRepository,
                maintenanceRepository,
                new VehiculeMapper());

        Vehicule vehicule = createVehicule(10L, "200-TUN-2026");
        Equipement equipement = new Equipement();
        equipement.setIdEquipement(20L);
        equipement.setLibelle("GPS");

        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        when(equipementRepository.findById(20L)).thenReturn(Optional.of(equipement));
        when(vehiculeRepository.save(vehicule)).thenReturn(vehicule);

        VehiculeDTO resultat = service.affecterVehiculeAEquipement(10L, 20L);

        assertThat(resultat.equipementIds()).containsExactly(20L);
        assertThat(resultat.equipementLibelles()).containsExactly("GPS");
        verify(vehiculeRepository).save(vehicule);
    }

    @Test
    void affecterMaintenanceAvehiculeRetourneLeVehiculeMisAJour() {
        IVehiculeRepository vehiculeRepository = mock(IVehiculeRepository.class);
        IAgenceRepository agenceRepository = mock(IAgenceRepository.class);
        IEquipementRepository equipementRepository = mock(IEquipementRepository.class);
        IMaintenanceRepository maintenanceRepository = mock(IMaintenanceRepository.class);
        VehiculeServiceImpl service = new VehiculeServiceImpl(
                vehiculeRepository,
                agenceRepository,
                equipementRepository,
                maintenanceRepository,
                new VehiculeMapper());

        Vehicule vehicule = createVehicule(10L, "200-TUN-2026");
        Maintenance maintenance = new Maintenance();
        maintenance.setIdMaintenance(30L);
        maintenance.setDescription("Vidange moteur");

        when(maintenanceRepository.findFirstByDescriptionIgnoreCase("Vidange moteur"))
                .thenReturn(Optional.of(maintenance));
        when(vehiculeRepository.findByImmatriculationIgnoreCase("200-TUN-2026"))
                .thenReturn(Optional.of(vehicule));
        when(maintenanceRepository.save(maintenance)).thenReturn(maintenance);

        VehiculeDTO resultat = service.affecterMaintenanceAvehicule(
                "Vidange moteur",
                "200-TUN-2026");

        assertThat(resultat.maintenanceIds()).containsExactly(30L);
        assertThat(resultat.maintenanceDescriptions()).containsExactly("Vidange moteur");
        verify(maintenanceRepository).save(maintenance);
    }

    @Test
    void affecterContratAReservationRetourneLeContratDto() {
        IContratRepository contratRepository = mock(IContratRepository.class);
        IReservationRepository reservationRepository = mock(IReservationRepository.class);
        ContratServiceImpl service = new ContratServiceImpl(
                contratRepository,
                reservationRepository,
                new ContratMapper());

        LocalDate signature = LocalDate.of(2026, 11, 18);
        LocalDate debut = LocalDate.of(2026, 11, 20);
        LocalDate fin = LocalDate.of(2026, 11, 22);
        Contrat contrat = new Contrat();
        contrat.setIdContrat(40L);
        contrat.setDateSignature(signature);
        Reservation reservation = new Reservation();
        reservation.setIdReservation(50L);
        reservation.setDateDebut(debut);
        reservation.setDateFin(fin);

        when(contratRepository.findFirstByDateSignature(signature))
                .thenReturn(Optional.of(contrat));
        when(reservationRepository.findFirstByDateDebutAndDateFin(debut, fin))
                .thenReturn(Optional.of(reservation));
        when(contratRepository.save(contrat)).thenReturn(contrat);

        ContratDTO resultat = service.affecterContratAReservation(signature, debut, fin);

        assertThat(resultat.idContrat()).isEqualTo(40L);
        assertThat(resultat.reservationId()).isEqualTo(50L);
        verify(contratRepository).save(contrat);
    }

    @Test
    void creerReservationEtContratAssociePersisteLesDeuxEntites() {
        IReservationRepository reservationRepository = mock(IReservationRepository.class);
        IClientRepository clientRepository = mock(IClientRepository.class);
        IVehiculeRepository vehiculeRepository = mock(IVehiculeRepository.class);
        IContratRepository contratRepository = mock(IContratRepository.class);
        ReservationServiceImpl service = new ReservationServiceImpl(
                reservationRepository,
                clientRepository,
                vehiculeRepository,
                contratRepository,
                new ReservationMapper());

        Client client = new Client();
        client.setIdClient(60L);
        client.setNom("Med Amine");
        client.setPrenom("Test");
        Vehicule vehicule = createVehicule(70L, "300-TUN-2026");
        ReservationWithContratRequestDTO request = new ReservationWithContratRequestDTO(
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 22),
                StatutReservation.CONFIRMEE,
                70L,
                60L,
                LocalDate.of(2026, 11, 18),
                new BigDecimal("300.00"),
                true);

        when(vehiculeRepository.findById(70L)).thenReturn(Optional.of(vehicule));
        when(clientRepository.findById(60L)).thenReturn(Optional.of(client));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setIdReservation(80L);
            return reservation;
        });
        when(contratRepository.save(any(Contrat.class))).thenAnswer(invocation -> {
            Contrat contrat = invocation.getArgument(0);
            contrat.setIdContrat(90L);
            return contrat;
        });

        ReservationResponseDTO resultat = service.creerReservationEtContratAssocie(request);

        assertThat(resultat.idReservation()).isEqualTo(80L);
        assertThat(resultat.contratId()).isEqualTo(90L);
        assertThat(resultat.clientId()).isEqualTo(60L);
        assertThat(resultat.vehiculeId()).isEqualTo(70L);
        verify(reservationRepository).save(any(Reservation.class));
        verify(contratRepository).save(any(Contrat.class));
    }

    private Vehicule createVehicule(Long id, String immatriculation) {
        Vehicule vehicule = new Vehicule();
        vehicule.setIdVehicule(id);
        vehicule.setImmatriculation(immatriculation);
        return vehicule;
    }
}
