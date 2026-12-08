package frenchchic;

import frenchchic.controleur.SessionPasserCommande;
import frenchchic.metier.persistance.DepotCommandes;
import frenchchic.metier.persistance.DepotProduits;
import frenchchic.vue.FenetreFrenchChic;
import jakarta.persistence.*;
import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        EntityManagerFactory emf =
                Persistence.createEntityManagerFactory("frenchchic");

        DepotProduits depotProduits   = new DepotProduits(emf);
        DepotCommandes depotCommandes = new DepotCommandes(emf);

        SessionPasserCommande session =
                new SessionPasserCommande(depotProduits, depotCommandes);

        SwingUtilities.invokeLater(() -> {
            FenetreFrenchChic fenetre = new FenetreFrenchChic(session);
            fenetre.setVisible(true);
        });
    }
}