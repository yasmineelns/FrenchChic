package frenchchic.metier.persistance;

import frenchchic.metier.Commande;
import jakarta.persistence.*;
import java.util.List;

public class DepotCommandes {

    private final EntityManagerFactory emf;

    public DepotCommandes(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /**
     * Enregistre durablement une commande confirmée.
     * Ne jamais modifier ni supprimer une commande (exigence 10 ans).
     */
    public void enregistrer(Commande commande) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(commande);
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    /** Retourne une commande par son numéro de transaction. */
    public Commande getCommande(String numeroTransaction) {
        EntityManager em = emf.createEntityManager();
        try {
            Commande commande = em.find(Commande.class, numeroTransaction);
            if (commande != null) {
                // Force le chargement des lignes dans la même session
                commande.getLignes().size();
            }
            return commande;
        } finally {
            em.close();
        }
    }

    /**
     * Retourne le plus grand numéro d'ordre enregistré (le NNNNNN de
     * TR-AAAAMMJJ-NNNNNN), ou 0 s'il n'y a aucune commande.
     * Utilisé par GenerateurNumeroTransaction : le numéro d'ordre continue
     * de croître d'un jour à l'autre, ce qui garantit l'unicité (TQ-14ter).
     */
    public int dernierNumeroOrdre() {
        EntityManager em = emf.createEntityManager();
        try {
            Integer max = em.createQuery(
                    "SELECT MAX(c.numeroOrdre) FROM Commande c", Integer.class)
                    .getSingleResult();
            return max == null ? 0 : max;
        } finally {
            em.close();
        }
    }

    /**
     * Constructeur sans accès à la base, réservé aux tests : les classes de
     * test le redéfinissent par des dépôts en mémoire.
     */
    protected DepotCommandes() {
        this.emf = null;
    }
}
