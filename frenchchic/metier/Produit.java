package frenchchic.metier;

import jakarta.persistence.*;

/**
 * Représente un produit du catalogue et ses informations métier :
 * libellé, prix et quantité en stock.
 */
@Entity
@Table(name = "produit")
public class Produit {

    @Id
    @Column(name = "reference", nullable = false)
    private String reference;

    @Column(nullable = false)
    private String libelle;

    @Column(nullable = false)
    private double prix;

    @Column(name = "quantite_stock", nullable = false)
    private int quantiteStock;

    /** ★ Sprint 3 — catégorie du produit (ex. « Robes »), utilisée par le filtre. */
    @Column
    private String categorie;

    /** Constructeur vide obligatoire pour JPA. */
    protected Produit() {}

    public Produit(String reference, String libelle, double prix, int quantiteStock) {
        this.reference = reference;
        this.libelle = libelle;
        this.prix = prix;
        this.quantiteStock = quantiteStock;
    }

    /** ★ Sprint 3 — produit classé dans une catégorie. */
    public Produit(String reference, String libelle, double prix,
                   int quantiteStock, String categorie) {
        this(reference, libelle, prix, quantiteStock);
        this.categorie = categorie;
    }

    public Produit(String libelle, double prix, int quantiteStock) {
        this(libelle, libelle, prix, quantiteStock);
    }

    public String getReference()      { return reference; }
    public String getLibelle()        { return libelle; }
    public double getPrix()           { return prix; }
    public int getQuantiteStock()     { return quantiteStock; }
    public String getCategorie()      { return categorie; }
    public void setCategorie(String c){ this.categorie = c; }

    public void verifierStock(int quantite) throws StockInsuffisantException {
        if (quantite > quantiteStock) {
            throw new StockInsuffisantException(this, quantiteStock);
        }
    }

    public int decrementerStock(int quantite) throws StockInsuffisantException {
        verifierStock(quantite);
        quantiteStock -= quantite;
        return quantiteStock;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Produit autre)) return false;
        return reference != null && reference.equals(autre.reference);
    }

    @Override
    public int hashCode() {
        return reference == null ? 0 : reference.hashCode();
    }
}