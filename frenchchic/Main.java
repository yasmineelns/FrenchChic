package frenchchic;

import frenchchic.controleur.SessionPasserCommande;
import frenchchic.metier.persistance.ConnexionBD;
import frenchchic.metier.persistance.DepotCommandes;
import frenchchic.metier.persistance.DepotProduits;
import frenchchic.vue.FenetreFrenchChic;
import jakarta.persistence.EntityManagerFactory;
import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        // Connexion à PostgreSQL d'après db.properties (mot de passe hors de Git)
        EntityManagerFactory emf = ConnexionBD.creerFabrique();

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