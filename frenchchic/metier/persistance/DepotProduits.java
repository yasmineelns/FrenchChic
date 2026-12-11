package frenchchic.metier.persistance;

import frenchchic.metier.Produit;
import jakarta.persistence.*;
import java.util.List;

public class DepotProduits {

    private final EntityManagerFactory emf;

    public DepotProduits(EntityManagerFactory emf) {
        this.emf = emf;
    }

/** Retourne tous les produits du catalogue. */
    public List<Produit> getProduits() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM Produit p ORDER BY p.libelle", Produit.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /** Retourne un produit par sa référence, ou null si introuvable. */
    public Produit getProduit(String reference) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.find(Produit.class, reference);
        } finally {
            em.close();
        }
    }

    /** ★ Sprint 3 — filtre par mot-clé et/ou catégorie. */
    public List<Produit> rechercher(String motCle, String categorie) {
        EntityManager em = emf.createEntityManager();
        try {
            String jpql = "SELECT p FROM Produit p WHERE 1=1";
            if (motCle != null && !motCle.isBlank())
                jpql += " AND LOWER(p.libelle) LIKE :motCle";
            if (categorie != null && !categorie.isBlank())
                jpql += " AND p.categorie = :categorie";

            TypedQuery<Produit> query = em.createQuery(jpql, Produit.class);
            if (motCle != null && !motCle.isBlank())
                query.setParameter("motCle", "%" + motCle.toLowerCase() + "%");
            if (categorie != null && !categorie.isBlank())
                query.setParameter("categorie", categorie);

            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /** Met à jour le stock d'un produit en base. */
    public void enregistrer(Produit produit) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.merge(produit);
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    /** Constructeur sans argument pour les tests. */
    public DepotProduits() {
        this(Persistence.createEntityManagerFactory("frenchchic"));
}
}