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
     * Retourne le dernier numéro d'ordre enregistré.
     * Utilisé par GenerateurNumeroTransaction.
     * Retourne 0 s'il n'y a aucune commande.
     */
    public int dernierNumeroOrdre() {
        EntityManager em = emf.createEntityManager();
        try {
            List<String> numeros = em.createQuery(
                    "SELECT c.numeroTransaction FROM Commande c " +
                    "ORDER BY c.dateCommande DESC",
                    String.class)
                    .setMaxResults(1)
                    .getResultList();

            if (numeros.isEmpty()) return 0;

            // Format : TR-AAAAMMJJ-NNNNNN → extrait NNNNNN
            String dernier = numeros.get(0);
            String[] parts = dernier.split("-");
            return Integer.parseInt(parts[2]);

        } finally {
            em.close();
        }
    }
    /** Constructeur sans argument pour les tests. */
    public DepotCommandes() {
        this(Persistence.createEntityManagerFactory("frenchchic"));
}
}