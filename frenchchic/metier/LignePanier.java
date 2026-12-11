package frenchchic.metier;

import jakarta.persistence.*;

@Entity
@Table(name = "ligne_commande")
@IdClass(LignePanierId.class)
public class LignePanier {

    @Id
    @Column(name = "numero_transaction", nullable = false, insertable = true, updatable = false)
    private String numeroTransaction;

    @Id
    @Column(name = "numero_ligne", nullable = false)
    private int numeroLigne;

    @ManyToOne(optional = false)
    @JoinColumn(name = "reference_produit")
    private Produit produit;

    @Column(nullable = false)
    private String libelle;

    @Column(name = "prix_unitaire", nullable = false)
    private double prixUnitaire;

    @Column(nullable = false)
    private int quantite;

    /** Constructeur vide obligatoire pour JPA. */
    protected LignePanier() {}

    public LignePanier(Produit produit, int quantite) {
        this.produit      = produit;
        this.quantite     = quantite;
        this.prixUnitaire = produit.getPrix();
        this.libelle      = produit.getLibelle();
    }

    public void setNumeroTransaction(String numeroTransaction) {
        this.numeroTransaction = numeroTransaction;
    }

    public void setNumeroLigne(int numeroLigne) {
        this.numeroLigne = numeroLigne;
    }

    public Produit getProduit()           { return produit; }
    public int getQuantite()              { return quantite; }
    public void setQuantite(int q)        { this.quantite = q; }
    public double getSousTotal()          { return prixUnitaire * quantite; }
    public double calculerSousTotal()     { return getSousTotal(); }
    public double getPrixUnitaire()       { return prixUnitaire; }
}