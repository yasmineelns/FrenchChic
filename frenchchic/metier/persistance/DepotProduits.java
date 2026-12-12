package frenchchic.metier.persistance;

import frenchchic.metier.Produit;
import jakarta.persistence.*;
import java.util.List;

/**
 * Accès durable aux produits et à leurs stocks (exigence de robustesse :
 * 10 ans). Les recherches par nom et par catégorie (sprint 3) sont réalisées
 * par des requêtes sur la base.
 */
public class DepotProduits {

    private final EntityManagerFactory emf;

    public DepotProduits(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /** ★ Sprint 3 — retourne tous les produits du catalogue, triés par libellé. */
    public List<Produit> chargerTous() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM Produit p ORDER BY p.libelle", Produit.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /** Équivalent de {@link #chargerTous()} (nom du sprint 2, conservé). */
    public List<Produit> getProduits() {
        return chargerTous();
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

    /**
     * ★ Sprint 3 — recherche par nom ET par catégorie.
     *
     * <p>Équivalent SQL : {@code libelle ILIKE '%motCle%' AND categorie = ?}.
     * La recherche par nom est partielle et ignore les majuscules. Un critère
     * {@code null} ou vide n'est pas appliqué.
     *
     * @param motCle    partie du nom saisie par le client (peut être vide)
     * @param categorie catégorie choisie (null ou vide = toutes)
     * @return les produits correspondants, triés par libellé
     */
    public List<Produit> rechercher(String motCle, String categorie) {
        boolean avecMotCle = motCle != null && !motCle.isBlank();
        boolean avecCategorie = categorie != null && !categorie.isBlank();

        EntityManager em = emf.createEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT p FROM Produit p WHERE 1=1");
            if (avecMotCle) {
                jpql.append(" AND LOWER(p.libelle) LIKE :motCle ESCAPE '\\'");
            }
            if (avecCategorie) {
                jpql.append(" AND p.categorie = :categorie");
            }
            jpql.append(" ORDER BY p.libelle");

            TypedQuery<Produit> requete = em.createQuery(jpql.toString(), Produit.class);
            if (avecMotCle) {
                // « % » et « _ » saisis par le client sont cherchés tels quels
                String motEchappe = motCle.trim().toLowerCase()
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                requete.setParameter("motCle", "%" + motEchappe + "%");
            }
            if (avecCategorie) {
                requete.setParameter("categorie", categorie);
            }
            return requete.getResultList();
        } finally {
            em.close();
        }
    }

    /** ★ Sprint 3 — catégories existantes, triées (liste déroulante de l'écran 1). */
    public List<String> getCategories() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT p.categorie FROM Produit p "
                    + "WHERE p.categorie IS NOT NULL ORDER BY p.categorie",
                    String.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /** Enregistre un produit (crée-le ou met à jour son stock) en base. */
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

    /**
     * Constructeur sans accès à la base, réservé aux tests : les classes de
     * test le redéfinissent par des dépôts en mémoire.
     */
    protected DepotProduits() {
        this.emf = null;
    }
}
