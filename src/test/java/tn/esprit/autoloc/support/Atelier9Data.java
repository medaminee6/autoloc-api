package tn.esprit.autoloc.support;

import jakarta.persistence.EntityManager;
import tn.esprit.autoloc.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Atelier9Data {
    private final EntityManager em;
    private int sequence;

    public Atelier9Data(EntityManager em) {
        this.em = em;
    }

    public Agence agence(String nom, String ville) {
        Agence a = new Agence();
        a.setNom(nom);
        a.setVille(ville);
        a.setAdresse("Donnees de test Atelier 9");
        a.setTelephone("71000000");
        em.persist(a);
        return a;
    }

    public Client client(String nom, String prenom) {
        Client c = new Client();
        c.setNom(nom);
        c.setPrenom(prenom);
        c.setEmail("at9-" + (++sequence) + "@example.test");
        c.setTelephone("72000000");
        c.setNumPermis("AT9-" + sequence);
        c.setDateInscription(LocalDate.of(2026, 1, 1));
        em.persist(c);
        return c;
    }

    public Vehicule vehicule(Agence agence, CategorieVehicule categorie, StatutVehicule statut) {
        Vehicule v = new Vehicule();
        v.setImmatriculation("AT9-" + (++sequence));
        v.setMarque("Peugeot");
        v.setModele("208");
        v.setCategorie(categorie);
        v.setStatut(statut);
        v.setTarifJournalier(new BigDecimal("120.00"));
        v.setAgence(agence);
        em.persist(v);
        return v;
    }

    public Reservation reservation(Client client, Vehicule vehicule,
            LocalDate debut, LocalDate fin, StatutReservation statut) {
        Reservation r = new Reservation();
        r.setClient(client);
        r.setVehicule(vehicule);
        r.setDateDebut(debut);
        r.setDateFin(fin);
        r.setStatut(statut);
        em.persist(r);
        return r;
    }

    public Contrat contrat(Reservation reservation, String montant, boolean valide) {
        Contrat c = new Contrat();
        c.setDateSignature(LocalDate.of(2026, 12, 1));
        c.setMontantTotal(new BigDecimal(montant));
        c.setValide(valide);
        c.setReservation(reservation);
        em.persist(c);
        reservation.setContrat(c);
        return c;
    }
}
