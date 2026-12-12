package frenchchic.vue;

import frenchchic.controleur.SessionPasserCommande;
import frenchchic.controleur.SessionPasserCommande.InfosProduit;
import frenchchic.metier.StockInsuffisantException;
import java.awt.*;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Écran 1 — Liste des produits du catalogue.
 * Affiche pour chaque produit : libellé, prix, stock, sélecteur de quantité.
 * Permet d'ajouter au panier ou d'ouvrir le panier.
 *
 * <p>★ Sprint 3 : une liste déroulante de catégories et une barre de recherche
 * par nom filtrent les produits affichés (les deux critères se combinent).
 * Changer de filtre ne touche ni au panier ni aux stocks.
 */
public class EcranAccueil extends JPanel {

    private final SessionPasserCommande session;
    private final FenetreFrenchChic fenetre;

    private final JButton ouvrirPanierBouton = new JButton("Ouvrir le panier");

    /** Zone des cartes produits, reconstruite à chaque retour sur l'écran. */
    private final JPanel catalogue = new JPanel();

    /** ★ Sprint 3 — filtre par catégorie (liste déroulante). */
    private final JComboBox<String> categorieBox = new JComboBox<>();

    /** ★ Sprint 3 — recherche par nom, avec un exemple grisé quand elle est vide. */
    private final JTextField rechercheField = new ChampRecherche("Rechercher un produit...");

    /** Vrai pendant le rechargement de la liste des catégories (évite de filtrer à vide). */
    private boolean chargementCategories = false;

    public EcranAccueil(SessionPasserCommande session, FenetreFrenchChic fenetre) {
        this.session = session;
        this.fenetre = fenetre;
        construireInterface();
    }

    private void construireInterface() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 242, 236));

        // --- En-tête ---
        JPanel entete = new JPanel(new BorderLayout());
        entete.setBackground(new Color(31, 42, 68));

        JLabel titre = new JLabel("FRENCH CHIC", SwingConstants.CENTER);
        titre.setFont(new Font("SansSerif", Font.BOLD, 26));
        titre.setForeground(Color.WHITE);
        titre.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        entete.add(titre, BorderLayout.CENTER);

        styleBoutonAction(ouvrirPanierBouton,
                new Color(225, 222, 216), new Color(31, 42, 68));
        ouvrirPanierBouton.setPreferredSize(new Dimension(160, 40));
        ouvrirPanierBouton.setMaximumSize(new Dimension(160, 40));

        JPanel panierWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        panierWrapper.setBackground(new Color(31, 42, 68));
        panierWrapper.add(ouvrirPanierBouton);
        entete.add(panierWrapper, BorderLayout.EAST);

        ouvrirPanierBouton.addActionListener(e -> fenetre.afficherEcranPanier());

        // --- ★ Sprint 3 : barre de filtres (catégorie + recherche par nom) ---
        JPanel filtres = new JPanel(new BorderLayout(15, 0));
        filtres.setBackground(new Color(238, 235, 229));
        filtres.setBorder(BorderFactory.createEmptyBorder(10, 30, 10, 30));

        JLabel categorieLabel = new JLabel("Catégorie : ");
        categorieLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        categorieLabel.setForeground(new Color(120, 115, 105));
        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        gauche.setOpaque(false);
        gauche.add(categorieLabel);
        gauche.add(categorieBox);
        filtres.add(gauche, BorderLayout.WEST);

        rechercheField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        filtres.add(rechercheField, BorderLayout.CENTER);

        JPanel haut = new JPanel(new BorderLayout());
        haut.add(entete, BorderLayout.NORTH);
        haut.add(filtres, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);

        chargerCategories();
        categorieBox.addActionListener(e -> {
            if (!chargementCategories) {
                rafraichirCatalogue();
            }
        });
        rechercheField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { rafraichirCatalogue(); }
            @Override public void removeUpdate(DocumentEvent e)  { rafraichirCatalogue(); }
            @Override public void changedUpdate(DocumentEvent e) { rafraichirCatalogue(); }
        });

        // --- Corps : une carte par produit ---
        catalogue.setLayout(new BoxLayout(catalogue, BoxLayout.Y_AXIS));
        catalogue.setBackground(new Color(245, 242, 236));
        catalogue.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));
        remplirCatalogue();

        JScrollPane scroll = new JScrollPane(catalogue);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(new Color(245, 242, 236));
        add(scroll, BorderLayout.CENTER);
    }

    /**
     * Recharge les catégories et le catalogue depuis la session (prix et
     * stocks à jour), par exemple au retour sur l'écran après une commande
     * confirmée. Le filtre en cours est conservé.
     */
    public void rafraichir() {
        chargerCategories();
        rafraichirCatalogue();
    }

    /** Reconstruit uniquement les cartes produits, selon le filtre courant. */
    private void rafraichirCatalogue() {
        catalogue.removeAll();
        remplirCatalogue();
        catalogue.revalidate();
        catalogue.repaint();
    }

    /**
     * ★ Sprint 3 — remplit la liste déroulante : « Toutes les catégories »
     * puis les catégories du catalogue. La sélection courante est conservée.
     */
    private void chargerCategories() {
        chargementCategories = true;
        try {
            Object selection = categorieBox.getSelectedItem();
            categorieBox.removeAllItems();
            categorieBox.addItem(SessionPasserCommande.TOUTES_LES_CATEGORIES);
            for (String categorie : session.listerCategories()) {
                categorieBox.addItem(categorie);
            }
            if (selection != null) {
                categorieBox.setSelectedItem(selection);   // sans effet si elle a disparu
            }
        } finally {
            chargementCategories = false;
        }
    }

    private void remplirCatalogue() {
        JLabel sousTitre = new JLabel("PRODUITS DU CATALOGUE");
        sousTitre.setFont(new Font("SansSerif", Font.BOLD, 12));
        sousTitre.setForeground(new Color(120, 115, 105));
        sousTitre.setAlignmentX(Component.LEFT_ALIGNMENT);
        catalogue.add(sousTitre);
        catalogue.add(Box.createVerticalStrut(16));

        // ★ Sprint 3 : liste filtrée (recherche vide + « Toutes » = liste complète)
        List<InfosProduit> produits = session.filtrerProduits(
                rechercheField.getText(), (String) categorieBox.getSelectedItem());

        if (produits.isEmpty()) {
            catalogue.add(creerMessageAucunProduit());   // déroulement alternatif E
            return;
        }
        for (InfosProduit p : produits) {
            catalogue.add(creerCarteProduit(p));
            catalogue.add(Box.createVerticalStrut(16));
        }
    }

    /**
     * ★ Sprint 3 — message affiché quand aucun produit ne correspond, avec la
     * possibilité de revenir à la liste complète (déroulement alternatif E).
     */
    private JPanel creerMessageAucunProduit() {
        JLabel message = new JLabel("Aucun produit ne correspond à votre recherche");
        message.setFont(new Font("SansSerif", Font.BOLD, 15));
        message.setForeground(new Color(180, 40, 40));
        message.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton tousLesProduits = new JButton("Afficher tous les produits");
        styleBoutonAction(tousLesProduits, new Color(31, 42, 68), Color.WHITE);
        tousLesProduits.addActionListener(e -> reinitialiserFiltres());

        JPanel carte = new JPanel();
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 222, 216)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        carte.setAlignmentX(Component.LEFT_ALIGNMENT);
        carte.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        carte.add(message);
        carte.add(Box.createVerticalStrut(12));
        carte.add(tousLesProduits);
        return carte;
    }

    /** ★ Sprint 3 — efface la recherche et revient à « Toutes les catégories ». */
    private void reinitialiserFiltres() {
        chargementCategories = true;          // la liste déroulante ne recharge pas seule
        try {
            categorieBox.setSelectedIndex(0);
            rechercheField.setText("");
        } finally {
            chargementCategories = false;
        }
        rafraichirCatalogue();
    }

    private JPanel creerCarteProduit(InfosProduit p) {

        JLabel libelleLabel = new JLabel(p.libelle());
        libelleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        libelleLabel.setForeground(new Color(31, 42, 68));

        JLabel prixLabel = new JLabel(formaterPrix(p.prix()));
        prixLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        prixLabel.setForeground(new Color(39, 105, 75));

        JLabel stockLabel = new JLabel("Stock disponible : " + p.stock());
        stockLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        stockLabel.setForeground(new Color(90, 95, 100));

        JLabel confirmationLabel = new JLabel(" ");
        confirmationLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        // Sélecteur de quantité local à cette carte
        int[] quantite = {1};

        JLabel quantiteLabel = new JLabel("1");
        quantiteLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        quantiteLabel.setForeground(new Color(31, 42, 68));
        quantiteLabel.setHorizontalAlignment(SwingConstants.CENTER);
        quantiteLabel.setPreferredSize(new Dimension(35, 42));

        JButton moinsBouton = new JButton("-");
        JButton plusBouton  = new JButton("+");
        styleBoutonQuantite(moinsBouton);
        styleBoutonQuantite(plusBouton);

        moinsBouton.addActionListener(e -> {
            quantite[0] = Math.max(1, quantite[0] - 1);
            quantiteLabel.setText(String.valueOf(quantite[0]));
        });
        plusBouton.addActionListener(e -> {
            quantite[0]++;
            quantiteLabel.setText(String.valueOf(quantite[0]));
        });

        JPanel selecteur = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        selecteur.setBackground(Color.WHITE);
        JLabel texteQuantite = new JLabel("Quantité :");
        texteQuantite.setFont(new Font("SansSerif", Font.PLAIN, 14));
        selecteur.add(texteQuantite);
        selecteur.add(moinsBouton);
        selecteur.add(quantiteLabel);
        selecteur.add(plusBouton);

        JButton ajoutPanierBouton = new JButton("Ajouter au panier");
        styleBoutonAction(ajoutPanierBouton, new Color(31, 42, 68), Color.WHITE);

        ajoutPanierBouton.addActionListener(e -> {
            try {
                int nombreArticles = session.ajouterAuPanier(
                        p.reference(), quantite[0]);
                confirmationLabel.setForeground(new Color(39, 105, 75));
                confirmationLabel.setText(quantite[0]
                        + " article(s) ajouté(s) — "
                        + nombreArticles + " article(s) au panier");
                quantite[0] = 1;
                quantiteLabel.setText("1");
            } catch (StockInsuffisantException ex) {
                confirmationLabel.setForeground(new Color(180, 40, 40));
                confirmationLabel.setText(ex.getMessage());
            }
        });

        // Assemblage de la carte
        JPanel carte = new JPanel();
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 222, 216)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));
        carte.setAlignmentX(Component.LEFT_ALIGNMENT);
        carte.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        for (JComponent c : new JComponent[]{
                libelleLabel, prixLabel, stockLabel,
                selecteur, ajoutPanierBouton, confirmationLabel}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            carte.add(c);
            carte.add(Box.createVerticalStrut(10));
        }

        return carte;
    }

    private void styleBoutonQuantite(JButton b) {
        b.setFont(new Font("SansSerif", Font.BOLD, 22));
        b.setForeground(Color.WHITE);
        b.setBackground(new Color(31, 42, 68));
        b.setPreferredSize(new Dimension(42, 42));
        // Sans marge : la marge par défaut (14 px de chaque côté) ne laisse
        // pas assez de place au « + », que Swing remplace alors par « ... ».
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleBoutonAction(JButton b, Color bg, Color fg) {
        b.setFont(new Font("SansSerif", Font.BOLD, 15));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
    }

    private static String formaterPrix(double prix) {
        return NumberFormat.getCurrencyInstance(Locale.FRANCE).format(prix);
    }

    /**
     * Champ de recherche avec un exemple grisé dessiné tant qu'il est vide.
     * L'exemple n'est jamais une valeur saisie : getText() reste vide.
     */
    private static class ChampRecherche extends JTextField {

        private final String exemple;

        ChampRecherche(String exemple) {
            this.exemple = exemple;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(160, 160, 160));
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(exemple, getInsets().left + 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }
}
