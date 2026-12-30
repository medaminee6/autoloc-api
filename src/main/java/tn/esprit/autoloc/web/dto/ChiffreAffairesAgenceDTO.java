package tn.esprit.autoloc.web.dto;

import java.math.BigDecimal;

public record ChiffreAffairesAgenceDTO(
        Long agenceId,
        String agenceNom,
        BigDecimal chiffreAffaires
) {
}
