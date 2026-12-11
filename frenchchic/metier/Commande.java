package frenchchic.metier;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "commande")
public class Commande {

    public static final String PAIEMENT_A_LA_LIVRAISON = "à la livraison";

    @Id
    @Column(name = "numero_transaction", nullable = false)
    private String numeroTransaction;

    @Column(name = "numero_ordre", nullable = false)
    private int numeroOrdre;

    @OneToMany(cascade = CascadeType.PERSIST, mappedBy = "numeroTransaction",
            fetch = FetchType.EAGER)
    @OrderBy("numeroLigne ASC")
    private List<LignePanier> lignes = new ArrayList<>();
    
    @Embedded
    private InfosLivraison infosLivraison;

    @Column(name = "mode_paiement", nullable = false)
    private String modePaiement;

    @Column(nullable = false)
    private double total;

    @Column(name = "date_commande", nullable = false)
    private LocalDateTime dateCommande;

   
    /** Constructeur vide obligatoire pour JPA. */
    protected Commande() {}

    /** Constructeur privé unique. */
        private Commande(List<LignePanier> lignes, InfosLivraison infosLivraison,
                    String numeroTransaction, int numeroOrdre) {
        this.lignes = new ArrayList<>(lignes);
        this.infosLivraison = infosLivraison;
        this.modePaiement = PAIEMENT_A_LA_LIVRAISON;
        this.numeroTransaction = numeroTransaction;
        this.numeroOrdre = numeroOrdre;
        this.dateCommande = LocalDateTime.now();

        // Numéroter les lignes et leur affecter le numéro de transaction
        int numeroLigne = 1;
        for (LignePanier ligne : this.lignes) {
            ligne.setNumeroTransaction(numeroTransaction);
            ligne.setNumeroLigne(numeroLigne++);
        }

        double somme = 0;
        for (LignePanier ligne : this.lignes) {
            somme += ligne.getSousTotal();
        }
        this.total = somme;
    }

    /** Factory unique. */
    public static Commande creer(List<LignePanier> lignes,
                                 InfosLivraison infosLivraison,
                                 String numeroTransaction,
                                 int numeroOrdre) {
        return new Commande(lignes, infosLivraison, numeroTransaction, numeroOrdre);
    }
    /**
 * Surcharge pour la compatibilité avec les tests du lot 1 et lot 2.
 * Extrait automatiquement le numéro d'ordre depuis le numéro de transaction.
 */
    public static Commande creer(List<LignePanier> lignes,
                                InfosLivraison infosLivraison,
                                String numeroTransaction) {
        int numeroOrdre = 0;
        try {
            String[] parts = numeroTransaction.split("-");
            if (parts.length >= 3) {
                numeroOrdre = Integer.parseInt(parts[2]);
            }
        } catch (NumberFormatException e) {
            numeroOrdre = 0;
        }
        return new Commande(lignes, infosLivraison, numeroTransaction, numeroOrdre);
    }

    public List<LignePanier> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    public InfosLivraison getInfosLivraison()  { return infosLivraison; }
    public String getModePaiement()            { return modePaiement; }
    public double getTotal()                   { return total; }
    public String getNumeroTransaction()       { return numeroTransaction; }
    public int getNumeroOrdre()                { return numeroOrdre; }
    public LocalDateTime getDateCommande()     { return dateCommande; }
}