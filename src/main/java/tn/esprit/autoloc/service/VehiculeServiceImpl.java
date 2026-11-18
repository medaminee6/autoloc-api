package tn.esprit.autoloc.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Agence;
import tn.esprit.autoloc.domain.Equipement;
import tn.esprit.autoloc.domain.Maintenance;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.repository.IAgenceRepository;
import tn.esprit.autoloc.repository.IEquipementRepository;
import tn.esprit.autoloc.repository.IMaintenanceRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.web.dto.VehiculeDTO;
import tn.esprit.autoloc.web.dto.VehiculeRequestDto;
import tn.esprit.autoloc.web.dto.VehiculeResponseDto;
import tn.esprit.autoloc.web.mapper.VehiculeMapper;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VehiculeServiceImpl implements IVehiculeService {

    private final IVehiculeRepository vehiculeRepository;
    private final IAgenceRepository agenceRepository;
    private final IEquipementRepository equipementRepository;
    private final IMaintenanceRepository maintenanceRepository;
    private final VehiculeMapper vehiculeMapper;

    @Override
    public VehiculeResponseDto create(VehiculeRequestDto vehiculeDto) {
        Agence agence = resolveAgence(vehiculeDto.agenceId());
        Vehicule vehicule = vehiculeMapper.toEntity(vehiculeDto, agence);
        return vehiculeMapper.toResponseDto(vehiculeRepository.save(vehicule));
    }

    @Override
    public VehiculeResponseDto findById(Long id) {
        return vehiculeMapper.toResponseDto(findEntityById(id));
    }

    @Override
    public List<VehiculeResponseDto> findAll() {
        return vehiculeRepository.findAll().stream()
                .map(vehiculeMapper::toResponseDto)
                .toList();
    }

    @Override
    public VehiculeResponseDto update(Long id, VehiculeRequestDto vehiculeDto) {
        Vehicule vehicule = findEntityById(id);
        Agence agence = resolveAgence(vehiculeDto.agenceId());
        vehiculeMapper.updateEntity(vehicule, vehiculeDto, agence);
        return vehiculeMapper.toResponseDto(vehiculeRepository.save(vehicule));
    }

    @Override
    public void deleteById(Long id) {
        Vehicule vehicule = findEntityById(id);
        vehiculeRepository.delete(vehicule);
    }

    @Override
    @Transactional
    public VehiculeDTO affecterVehiculeAEquipement(Long idVehicule, Long idEquipement) {
        Vehicule vehicule = findEntityById(idVehicule);
        Equipement equipement = equipementRepository.findById(idEquipement)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Equipement",
                        idEquipement));

        if (!vehicule.getEquipements().contains(equipement)) {
            vehicule.getEquipements().add(equipement);
        }
        if (!equipement.getVehicules().contains(vehicule)) {
            equipement.getVehicules().add(vehicule);
        }

        return vehiculeMapper.toDTO(vehiculeRepository.save(vehicule));
    }

    @Override
    @Transactional
    public VehiculeDTO affecterMaintenanceAvehicule(
            String description,
            String immatriculation) {
        String descriptionRecherche = requireText(
                description,
                "La description de la maintenance est obligatoire");
        String immatriculationRecherche = requireText(
                immatriculation,
                "L'immatriculation du vehicule est obligatoire");

        Maintenance maintenance = maintenanceRepository
                .findFirstByDescriptionIgnoreCase(descriptionRecherche)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Maintenance",
                        "la description " + descriptionRecherche));
        Vehicule vehicule = vehiculeRepository
                .findByImmatriculationIgnoreCase(immatriculationRecherche)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicule",
                        "l'immatriculation " + immatriculationRecherche));

        Vehicule ancienVehicule = maintenance.getVehicule();
        if (ancienVehicule != null && ancienVehicule != vehicule) {
            ancienVehicule.getMaintenances().remove(maintenance);
        }
        maintenance.setVehicule(vehicule);
        if (!vehicule.getMaintenances().contains(maintenance)) {
            vehicule.getMaintenances().add(maintenance);
        }
        maintenanceRepository.save(maintenance);

        return vehiculeMapper.toDTO(vehicule);
    }

    private Vehicule findEntityById(Long id) {
        return vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicule", id));
    }

    private Agence resolveAgence(Long agenceId) {
        return agenceRepository.findById(agenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Agence", agenceId));
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
