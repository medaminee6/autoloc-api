package tn.esprit.autoloc.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.service.IContratService;
import tn.esprit.autoloc.web.dto.ContratDTO;

import java.time.LocalDate;

@RestController
@RequestMapping("/contrats")
@RequiredArgsConstructor
@Tag(name = "Affectations Contrat", description = "Services d'affectation des contrats")
public class ContratController {

    private final IContratService contratService;

    @Operation(summary = "Affecter un contrat a une reservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contrat affecte a la reservation"),
            @ApiResponse(responseCode = "400", description = "Dates invalides"),
            @ApiResponse(responseCode = "404", description = "Contrat ou reservation introuvable")
    })
    @PutMapping("/affectation-reservation")
    public ContratDTO affecterContratAReservation(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateSignature,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin) {
        return contratService.affecterContratAReservation(
                dateSignature,
                dateDebut,
                dateFin);
    }
}
