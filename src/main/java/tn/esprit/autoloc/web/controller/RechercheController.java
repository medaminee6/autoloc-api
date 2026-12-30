package tn.esprit.autoloc.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.service.IRechercheService;
import tn.esprit.autoloc.web.dto.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/recherches")
@RequiredArgsConstructor
@Tag(name = "Atelier 9 - Keyword et JPQL", description = "Les 3 requetes keyword et les 4 requetes JPQL")
@ApiResponse(responseCode = "200", description = "Resultats retournes sous forme de DTO")
@ApiResponse(responseCode = "400", description = "Parametres invalides",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorDto.class)))
public class RechercheController {

    private final IRechercheService rechercheService;

    @GetMapping("/keyword/contrats-client")
    @Operation(summary = "K1 - Contrats d'un client par nom et prenom")
    public List<ContratDTO> contratsClient(@RequestParam String nom, @RequestParam String prenom) {
        return rechercheService.contratsClient(nom, prenom);
    }

    @GetMapping("/keyword/reservations-client-vehicule")
    @Operation(summary = "K2 - Reservations par client, vehicule et date de fin decroissante")
    public List<ReservationResponseDTO> reservationsClientVehicule(
            @RequestParam Long idClient, @RequestParam Long idVehicule,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return rechercheService.reservationsClientVehicule(idClient, idVehicule, dateDebut, dateFin);
    }

    @GetMapping("/keyword/agences-montant")
    @Operation(summary = "K3 - Agences avec un contrat strictement superieur au montant")
    public List<AgenceResponseDto> agencesMontant(@RequestParam BigDecimal montant) {
        return rechercheService.agencesAvecContratSuperieurA(montant);
    }

    @GetMapping("/jpql/vehicules-disponibles")
    @Operation(summary = "J1 - Vehicules disponibles sans reservation chevauchante",
            description = "Dates inclusives. Les reservations CONFIRMEE et EN_ATTENTE bloquent le vehicule.")
    public List<VehiculeResponseDto> vehiculesDisponibles(
            @RequestParam String ville, @RequestParam CategorieVehicule categorie,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return rechercheService.vehiculesDisponibles(ville, categorie, dateDebut, dateFin);
    }

    @GetMapping("/jpql/chiffre-affaires-agences")
    @Operation(summary = "J2 - Somme des montants des contrats par agence")
    public List<ChiffreAffairesAgenceDTO> chiffreAffairesAgences() {
        return rechercheService.chiffreAffairesParAgence();
    }

    @GetMapping("/jpql/contrats-echeance")
    @Operation(summary = "J3 - Contrats arrivant a echeance sous N heures",
            description = "Contrats valides et reservations CONFIRMEE. La location expire a minuit apres dateFin, heure de Tunis.")
    public List<ContratDTO> contratsEcheance(@RequestParam int heures) {
        return rechercheService.contratsEcheanceSousNHeures(heures);
    }

    @GetMapping("/jpql/top-clients")
    @Operation(summary = "J4 - Top 5 des clients par nombre de reservations",
            description = "Nombre decroissant, puis identifiant croissant en cas d'egalite.")
    public List<TopClientDTO> topClients() {
        return rechercheService.top5Clients();
    }
}
