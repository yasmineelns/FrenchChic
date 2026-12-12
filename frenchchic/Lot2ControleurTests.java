import frenchchic.controleur.ChampLivraisonInvalideException;
import frenchchic.controleur.SessionPasserCommande;
import frenchchic.controleur.SessionPasserCommande.InfosProduit;
import frenchchic.controleur.SessionPasserCommande.RecapPanier;
import frenchchic.controleur.SessionPasserCommande.ResultatConfirmation;
import frenchchic.metier.Commande;
import frenchchic.metier.Produit;
import frenchchic.metier.StockInsuffisantException;
import frenchchic.metier.persistance.DepotCommandes;
import frenchchic.metier.persistance.DepotProduits;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests du lot 2 — contrôleur {@link SessionPasserCommande}.
 *
 * <p>Sans base de données : les dépôts sont remplacés par des faux dépôts en
 * mémoire. Comme le vrai dépôt JDBC, le faux dépôt des produits renvoie un
 * NOUVEL objet Produit à chaque lecture.
 *
 * <p>Lancement : {@code java -cp out Lot2ControleurTests}
 */
public class Lot2ControleurTests {

    private static int passed = 0;
    private static int failed = 0;

    // ==========================================
    // Faux dépôts (en mémoire)
    // ==========================================

    /** Catalogue en mémoire ; chaque lecture renvoie une copie, comme JDBC. */
    static class FauxDepotProduits extends DepotProduits {

        final Map<String, Produit> stockes = new LinkedHashMap<>();
        int nbEnregistrements = 0;

        FauxDepotProduits(Produit... produits) {
            for (Produit p : produits) {
                stockes.put(p.getReference(), p);
            }
        }

        private static Produit copie(Produit p) {
            return new Produit(p.getReference(), p.getLibelle(), p.getPrix(),
                    p.getQuantiteStock(), p.getCategorie());
        }

        @Override
        public List<Produit> chargerTous() {
            List<Produit> liste = new ArrayList<>();
            for (Produit p : stockes.values()) {
                liste.add(copie(p));
            }
            return liste;
        }

        /** Même règle que le SQL : nom contient motCle (sans casse) ET catégorie égale. */
        @Override
        public List<Produit> rechercher(String motCle, String categorie) {
            List<Produit> liste = new ArrayList<>();
            for (Produit p : stockes.values()) {
                boolean nomOk = motCle == null || motCle.isBlank()
                        || p.getLibelle().toLowerCase().contains(motCle.trim().toLowerCase());
                boolean categorieOk = categorie == null || categorie.isBlank()
                        || categorie.equals(p.getCategorie());
                if (nomOk && categorieOk) {
                    liste.add(copie(p));
                }
            }
            return liste;
        }

        @Override
        public List<String> getCategories() {
            java.util.TreeSet<String> categories = new java.util.TreeSet<>();
            for (Produit p : stockes.values()) {
                if (p.getCategorie() != null) {
                    categories.add(p.getCategorie());
                }
            }
            return new ArrayList<>(categories);
        }

        @Override
        public Produit getProduit(String reference) {
            Produit p = stockes.get(reference);
            return p == null ? null : copie(p);
        }

        @Override
        public void enregistrer(Produit produit) {
            stockes.put(produit.getReference(), copie(produit));
            nbEnregistrements++;
        }

        int stock(String reference) {
            return stockes.get(reference).getQuantiteStock();
        }
    }

    static class FauxDepotCommandes extends DepotCommandes {

        final Map<String, Commande> commandes = new LinkedHashMap<>();
        int dernier = 0;

        @Override
        public int dernierNumeroOrdre() {
            return dernier;
        }

        @Override
        public void enregistrer(Commande commande) {
            String n = commande.getNumeroTransaction();
            dernier = Integer.parseInt(n.substring(n.lastIndexOf('-') + 1));
            commandes.put(n, commande);
        }

        @Override
        public Commande getCommande(String numeroTransaction) {
            return commandes.get(numeroTransaction);
        }
    }

    // ==========================================
    // Outils
    // ==========================================

    interface Test {
        void run() throws Exception;
    }

    private static void tester(String nom, Test test) {
        try {
            test.run();
            System.out.println("[PASS] " + nom);
            passed++;
        } catch (Throwable e) {
            System.out.println("[FAIL] " + nom);
            System.out.println("       Erreur : " + e);
            failed++;
        }
    }

    private static void verifier(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void verifierDouble(double attendu, double obtenu, String message) {
        if (Math.abs(attendu - obtenu) > 0.000001) {
            throw new AssertionError(message + " | attendu : " + attendu + ", obtenu : " + obtenu);
        }
    }

    private static FauxDepotProduits catalogue() {
        return new FauxDepotProduits(
                new Produit("ROBE-001", "Robe d'été fleurie", 49.90, 12, "Robes"),
                new Produit("SAC-001", "Sac en cuir camel", 89.00, 5, "Sacs"),
                new Produit("FOUL-001", "Foulard en soie", 29.90, 15, "Accessoires"));
    }

    private static List<String> libelles(List<InfosProduit> infos) {
        List<String> libelles = new ArrayList<>();
        for (InfosProduit i : infos) {
            libelles.add(i.libelle());
        }
        return libelles;
    }

    /** Valide la livraison avec un seul champ remplacé ; renvoie les erreurs (vide si valide). */
    private static List<String> erreursAvec(String champ, String valeur) {
        Map<String, String> champs = livraisonValide();
        champs.put(champ, valeur);
        try {
            new frenchchic.controleur.ValidateurLivraison().valider(champs);
            return new ArrayList<>();
        } catch (ChampLivraisonInvalideException e) {
            return e.getErreurs();
        }
    }

    private static Map<String, String> livraisonValide() {
        Map<String, String> champs = new HashMap<>();
        champs.put("nom", "Martin");
        champs.put("prenom", "Léa");
        champs.put("telephone", "0612345678");
        champs.put("email", "lea.martin@example.com");
        champs.put("adresse", "12 rue de la Paix, 06000 Nice");
        return champs;
    }

    private static String numeroAttendu(int ordre) {
        return "TR-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + String.format("-%06d", ordre);
    }

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println("     TESTS LOT 2 - CONTROLEUR");
        System.out.println("======================================");

        testerConsultation();
        testerFiltrage();
        testerValidationLivraison();
        testerPanier();
        testerConfirmation();

        afficherBilan();
        System.exit(failed == 0 ? 0 : 1);
    }

    // ==========================================
    // 1. CONSULTER LES PRODUITS
    // ==========================================

    private static void testerConsultation() {

        System.out.println("\n--- CONSULTER LES PRODUITS ---");

        tester("CTL-01 : Liste des produits avec référence, libellé, prix et stock", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            List<InfosProduit> infos = s.consulterProduits();
            verifier(infos.size() == 3, "3 produits attendus, obtenu " + infos.size());
            InfosProduit robe = infos.get(0);
            verifier(robe.reference().equals("ROBE-001"), "Référence incorrecte");
            verifier(robe.libelle().equals("Robe d'été fleurie"), "Libellé incorrect");
            verifierDouble(49.90, robe.prix(), "Prix incorrect");
            verifier(robe.stock() == 12, "Stock incorrect");
            verifier("Robes".equals(robe.categorie()), "Catégorie incorrecte");
        });
    }

    // ==========================================
    // 1 bis. RECHERCHE ET CATÉGORIES (sprint 3)
    // ==========================================

    private static void testerFiltrage() {

        System.out.println("\n--- RECHERCHE ET CATÉGORIES (sprint 3) ---");

        tester("CTL-13 : TQ-10 Recherche par nom", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            List<InfosProduit> r = s.filtrerProduits("Foulard", SessionPasserCommande.TOUTES_LES_CATEGORIES);
            verifier(libelles(r).equals(List.of("Foulard en soie")), "Attendu Foulard en soie : " + libelles(r));
            verifier(r.get(0).stock() == 15 && r.get(0).prix() > 29, "Prix et stock doivent rester affichés");
        });

        tester("CTL-14 : TQ-10bis Recherche partielle, sans tenir compte des majuscules", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            verifier(libelles(s.filtrerProduits("foul", null)).equals(List.of("Foulard en soie")), "« foul » → Foulard");
            verifier(libelles(s.filtrerProduits("FOUL", null)).equals(List.of("Foulard en soie")), "« FOUL » → Foulard");
        });

        tester("CTL-15 : TQ-10ter Recherche sans résultat : liste vide, aucun stock modifié", () -> {
            FauxDepotProduits produits = catalogue();
            SessionPasserCommande s = new SessionPasserCommande(produits, new FauxDepotCommandes());
            verifier(s.filtrerProduits("manteau", null).isEmpty(), "Aucun produit attendu");
            verifier(produits.nbEnregistrements == 0, "Aucun stock ne doit être modifié");
        });

        tester("CTL-16 : TQ-10quater Recherche vide ou « Toutes » : liste complète", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            verifier(s.filtrerProduits("", SessionPasserCommande.TOUTES_LES_CATEGORIES).size() == 3, "Vide → 3 produits");
            verifier(s.filtrerProduits("   ", null).size() == 3, "Espaces → 3 produits");
        });

        tester("CTL-17 : TQ-11 / 11bis Filtre par catégorie puis retour à « Toutes »", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            verifier(libelles(s.filtrerProduits("", "Sacs")).equals(List.of("Sac en cuir camel")), "Sacs → 1 produit");
            verifier(s.filtrerProduits("", SessionPasserCommande.TOUTES_LES_CATEGORIES).size() == 3, "Toutes → 3 produits");
        });

        tester("CTL-18 : TQ-11ter Catégorie et recherche combinées (ET)", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            verifier(libelles(s.filtrerProduits("sac", "Sacs")).size() == 1, "sac + Sacs → 1 produit");
            verifier(s.filtrerProduits("sac", "Robes").isEmpty(), "sac + Robes → aucun produit");
        });

        tester("CTL-19 : TQ-12 Achat depuis une liste filtrée : le panier survit au changement de filtre", () -> {
            FauxDepotProduits produits = catalogue();
            FauxDepotCommandes commandes = new FauxDepotCommandes();
            SessionPasserCommande s = new SessionPasserCommande(produits, commandes);
            s.ajouterAuPanier(s.filtrerProduits("foulard", null).get(0).reference(), 1);
            s.ajouterAuPanier(s.filtrerProduits("", "Sacs").get(0).reference(), 2);
            verifier(s.consulterPanier().lignes().size() == 2, "Le panier doit garder les 2 produits");
            try {
                s.confirmerCommande(livraisonValide());
            } catch (Exception e) {
                throw new AssertionError("Confirmation impossible : " + e);
            }
            verifier(produits.stock("FOUL-001") == 14 && produits.stock("SAC-001") == 3, "Les 2 stocks sont décrémentés");
        });

        tester("CTL-20 : Liste des catégories pour la liste déroulante", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            verifier(s.listerCategories().equals(List.of("Accessoires", "Robes", "Sacs")), "Catégories : " + s.listerCategories());
        });
    }

    // ==========================================
    // 1 ter. VALIDATION DE LA LIVRAISON (sprint 3)
    // ==========================================

    private static void testerValidationLivraison() {

        System.out.println("\n--- VALIDATION DE LA LIVRAISON (sprint 3) ---");

        tester("CTL-21 : Livraison valide : aucune erreur", () -> {
            verifier(erreursAvec("nom", "Martin").isEmpty(), "Aucune erreur attendue");
            verifier(erreursAvec("nom", "Éloïse-Marie d'Aubigné").isEmpty(), "Accents, tiret et apostrophe admis");
        });

        tester("CTL-22 : TQ-04 Champs vides : une erreur par champ", () -> {
            for (String champ : List.of("nom", "prenom", "telephone", "email", "adresse")) {
                verifier(erreursAvec(champ, "").size() == 1, "Champ « " + champ + " » vide : 1 erreur attendue");
            }
        });

        tester("CTL-23 : TQ-04bis Email invalide", () -> {
            verifier(erreursAvec("email", "client@").size() == 1, "client@ refusé");
            verifier(erreursAvec("email", "client.com").size() == 1, "client.com refusé");
        });

        tester("CTL-24 : TQ-04ter Nom, prénom ou adresse invalides", () -> {
            List<String> nom = erreursAvec("nom", "1234");
            verifier(nom.size() == 1 && nom.get(0).contains("Nom"), "Nom « 1234 » refusé : " + nom);
            verifier(erreursAvec("nom", "@#!").size() == 1, "Nom fait de symboles refusé");
            List<String> prenom = erreursAvec("prenom", "42");
            verifier(prenom.size() == 1 && prenom.get(0).contains("Prénom"), "Prénom « 42 » refusé : " + prenom);
            List<String> adresse = erreursAvec("adresse", "a");
            verifier(adresse.size() == 1 && adresse.get(0).contains("Adresse"), "Adresse « a » refusée : " + adresse);
        });

        tester("CTL-25 : TQ-04quinquies Téléphone invalide", () -> {
            for (String tel : List.of("12345", "06abc45678", "1612345678", "061234567", "06123456789")) {
                verifier(erreursAvec("telephone", tel).size() == 1, "Téléphone « " + tel + " » refusé");
            }
            verifier(erreursAvec("telephone", "0712345678").isEmpty(), "0712345678 accepté");
        });
    }

    // ==========================================
    // 2. PANIER
    // ==========================================

    private static void testerPanier() {

        System.out.println("\n--- PANIER ---");

        tester("CTL-02 : Ajout au panier et nombre d'articles", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            verifier(s.ajouterAuPanier("ROBE-001", 2) == 2, "2 articles attendus");
            verifier(s.ajouterAuPanier("SAC-001", 1) == 3, "3 articles attendus");
            RecapPanier r = s.consulterPanier();
            verifier(r.lignes().size() == 2, "2 lignes attendues");
            verifierDouble(2 * 49.90 + 89.00, r.total(), "Total du panier incorrect");
        });

        tester("CTL-03 : Deux ajouts du même produit = une seule ligne", () -> {
            // Le dépôt renvoie un nouvel objet à chaque fois : le panier doit
            // reconnaître le même produit grâce à sa référence.
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            s.ajouterAuPanier("ROBE-001", 1);
            s.ajouterAuPanier("ROBE-001", 2);
            RecapPanier r = s.consulterPanier();
            verifier(r.lignes().size() == 1, "1 ligne attendue, obtenu " + r.lignes().size());
            verifier(r.lignes().get(0).getQuantite() == 3, "Quantité 3 attendue");
        });

        tester("CTL-04 : Stock insuffisant à l'ajout (alternatif A)", () -> {
            FauxDepotProduits depot = catalogue();
            SessionPasserCommande s = new SessionPasserCommande(depot, new FauxDepotCommandes());
            try {
                s.ajouterAuPanier("SAC-001", 6);
                throw new AssertionError("StockInsuffisantException attendue");
            } catch (StockInsuffisantException e) {
                verifier(s.consulterPanier().lignes().isEmpty(), "Le panier doit rester vide");
                verifier(depot.stock("SAC-001") == 5, "Le stock ne doit pas changer");
            }
        });

        tester("CTL-05 : Produit inconnu", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            try {
                s.ajouterAuPanier("INCONNU", 1);
                throw new AssertionError("IllegalArgumentException attendue");
            } catch (IllegalArgumentException e) {
                verifier(e.getMessage().contains("INCONNU"), "Le message doit citer la référence");
            }
        });

        tester("CTL-06 : Modifier la quantité d'une ligne", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            s.ajouterAuPanier("ROBE-001", 1);
            s.modifierQuantitePanier("ROBE-001", 4);
            RecapPanier r = s.consulterPanier();
            verifier(r.lignes().get(0).getQuantite() == 4, "Quantité 4 attendue");
            verifier(r.nombreArticles() == 4, "4 articles attendus");
        });

        tester("CTL-07 : Retirer un produit du panier", () -> {
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), new FauxDepotCommandes());
            s.ajouterAuPanier("ROBE-001", 1);
            s.ajouterAuPanier("SAC-001", 1);
            s.retirerDuPanier("ROBE-001");
            RecapPanier r = s.consulterPanier();
            verifier(r.lignes().size() == 1, "1 ligne attendue, obtenu " + r.lignes().size());
            verifier(r.lignes().get(0).getProduit().getReference().equals("SAC-001"), "Il doit rester le sac");
        });

        tester("CTL-08 : Vider le panier ne touche pas au stock", () -> {
            FauxDepotProduits depot = catalogue();
            SessionPasserCommande s = new SessionPasserCommande(depot, new FauxDepotCommandes());
            s.ajouterAuPanier("ROBE-001", 3);
            s.viderPanier();
            verifier(s.consulterPanier().lignes().isEmpty(), "Le panier doit être vide");
            verifier(depot.stock("ROBE-001") == 12, "Le stock ne doit pas changer");
            verifier(depot.nbEnregistrements == 0, "Aucun produit ne doit être enregistré");
        });
    }

    // ==========================================
    // 3. CONFIRMER LA COMMANDE
    // ==========================================

    private static void testerConfirmation() {

        System.out.println("\n--- CONFIRMER LA COMMANDE ---");

        tester("CTL-09 : Confirmation : commande enregistrée, stocks mis à jour, panier vidé", () -> {
            FauxDepotProduits produits = catalogue();
            FauxDepotCommandes commandes = new FauxDepotCommandes();
            SessionPasserCommande s = new SessionPasserCommande(produits, commandes);
            s.ajouterAuPanier("ROBE-001", 2);
            s.ajouterAuPanier("FOUL-001", 1);

            ResultatConfirmation r = s.confirmerCommande(livraisonValide());

            Commande c = r.commande();
            verifier(c != null, "La commande doit être renvoyée");
            verifier(c.getNumeroTransaction().equals(numeroAttendu(1)),
                    "Numéro attendu " + numeroAttendu(1) + ", obtenu " + c.getNumeroTransaction());
            verifier(commandes.commandes.containsKey(c.getNumeroTransaction()), "Commande non enregistrée");
            verifierDouble(2 * 49.90 + 29.90, c.getTotal(), "Total incorrect");
            verifier(c.getModePaiement().equals(Commande.PAIEMENT_A_LA_LIVRAISON), "Paiement incorrect");
            verifier(c.getInfosLivraison().getEmail().equals("lea.martin@example.com"), "Email incorrect");
            verifier(r.stocksRestants().equals(List.of(10, 14)), "Stocks restants : " + r.stocksRestants());
            verifier(produits.stock("ROBE-001") == 10, "Stock de la robe non enregistré");
            verifier(produits.stock("FOUL-001") == 14, "Stock du foulard non enregistré");
            verifier(s.consulterPanier().lignes().isEmpty(), "Le panier doit être vidé");
        });

        tester("CTL-10 : Les numéros de transaction se suivent", () -> {
            FauxDepotCommandes commandes = new FauxDepotCommandes();
            SessionPasserCommande s = new SessionPasserCommande(catalogue(), commandes);
            s.ajouterAuPanier("ROBE-001", 1);
            String n1 = s.confirmerCommande(livraisonValide()).commande().getNumeroTransaction();
            s.ajouterAuPanier("SAC-001", 1);
            String n2 = s.confirmerCommande(livraisonValide()).commande().getNumeroTransaction();
            verifier(n1.equals(numeroAttendu(1)) && n2.equals(numeroAttendu(2)),
                    "Numéros obtenus : " + n1 + ", " + n2);
        });

        tester("CTL-11 : Livraison invalide (alternatif D) : rien n'est enregistré", () -> {
            FauxDepotProduits produits = catalogue();
            FauxDepotCommandes commandes = new FauxDepotCommandes();
            SessionPasserCommande s = new SessionPasserCommande(produits, commandes);
            s.ajouterAuPanier("ROBE-001", 1);
            Map<String, String> champs = livraisonValide();
            champs.put("email", "pas-un-email");
            champs.put("telephone", "06 12");
            champs.remove("nom");
            try {
                s.confirmerCommande(champs);
                throw new AssertionError("ChampLivraisonInvalideException attendue");
            } catch (ChampLivraisonInvalideException e) {
                verifier(e.getErreurs().size() == 3, "3 erreurs attendues : " + e.getErreurs());
                verifier(commandes.commandes.isEmpty(), "Aucune commande ne doit être enregistrée");
                verifier(produits.stock("ROBE-001") == 12, "Le stock ne doit pas changer");
                verifier(s.consulterPanier().lignes().size() == 1, "Le panier doit être conservé");
            }
        });

        tester("CTL-12 : Stock devenu insuffisant avant la confirmation (alternatif B)", () -> {
            FauxDepotProduits produits = catalogue();
            FauxDepotCommandes commandes = new FauxDepotCommandes();
            SessionPasserCommande s = new SessionPasserCommande(produits, commandes);
            s.ajouterAuPanier("SAC-001", 4);

            // Un autre client achète 3 sacs entre l'ajout au panier et la confirmation.
            produits.enregistrer(new Produit("SAC-001", "Sac en cuir camel", 89.00, 2));

            try {
                s.confirmerCommande(livraisonValide());
                throw new AssertionError("StockInsuffisantException attendue : il ne reste que 2 sacs "
                        + "(stock enregistré après la commande : " + produits.stock("SAC-001") + ")");
            } catch (StockInsuffisantException e) {
                verifier(commandes.commandes.isEmpty(), "Aucune commande ne doit être enregistrée");
                verifier(produits.stock("SAC-001") == 2, "Le stock ne doit pas changer");
            }
        });
    }

    // ==========================================
    // BILAN
    // ==========================================

    private static void afficherBilan() {
        System.out.println("\n======================================");
        System.out.println("             BILAN DES TESTS");
        System.out.println("======================================");
        System.out.println("Tests réussis : " + passed);
        System.out.println("Tests échoués : " + failed);
        System.out.println("--------------------------------------");
        System.out.println(failed == 0
                ? "RESULTAT : TOUS LES TESTS SONT VALIDES"
                : "RESULTAT : CERTAINS TESTS ONT ECHOUE");
        System.out.println("======================================");
    }
}
