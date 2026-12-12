package frenchchic.controleur;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import frenchchic.metier.InfosLivraison;


public class ValidateurLivraison {

    /** Lettres (accents compris), espaces, tirets, apostrophes ; commence par une lettre. */
    private static final Pattern NOM_VALIDE =
            Pattern.compile("^\\p{L}[\\p{L} '’.-]*$");

    /** Longueur minimale d'une adresse de livraison. */
    private static final int LONGUEUR_MIN_ADRESSE = 5;

    /** Noms attendus des champs dans la map en entrée. */
    public static final String NOM       = "nom";
    public static final String PRENOM    = "prenom";
    public static final String TELEPHONE = "telephone";
    public static final String EMAIL     = "email";
    public static final String ADRESSE   = "adresse";

    /**
     * Valide les champs et construit {@link InfosLivraison}.
     *
     * @param champs map des valeurs saisies par le client
     * @return InfosLivraison si tous les champs sont valides
     * @throws ChampLivraisonInvalideException si un ou plusieurs champs sont
     *                                          invalides ou absents
     */
    public InfosLivraison valider(Map<String, String> champs)
            throws ChampLivraisonInvalideException {

        List<String> erreurs = new ArrayList<>();

        String nom       = extraire(champs, NOM,       erreurs, "Le champ Nom est obligatoire.");
        String prenom    = extraire(champs, PRENOM,    erreurs, "Le champ Prénom est obligatoire.");
        String telephone = extraire(champs, TELEPHONE, erreurs, "Le champ Téléphone est obligatoire.");
        String email     = extraire(champs, EMAIL,     erreurs, "Le champ Email est obligatoire.");
        String adresse   = extraire(champs, ADRESSE,   erreurs, "Le champ Adresse est obligatoire.");

        // ★ Sprint 3 — nom et prénom : des lettres (espaces, tirets et apostrophes
        // admis), jamais que des chiffres ou des symboles (TQ-04ter)
        if (nom != null && !NOM_VALIDE.matcher(nom).matches()) {
            erreurs.add("Le champ Nom est invalide (lettres uniquement).");
        }
        if (prenom != null && !NOM_VALIDE.matcher(prenom).matches()) {
            erreurs.add("Le champ Prénom est invalide (lettres uniquement).");
        }

        // ★ Sprint 3 — adresse : au moins 5 caractères dont une lettre (TQ-04ter)
        if (adresse != null && !adresseValide(adresse)) {
            erreurs.add("Le champ Adresse est invalide (adresse complète attendue, ex: 12 rue de Paris, Nice).");
        }

        // Validation du format email (RG7)
        if (email != null && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            erreurs.add("L'adresse email est invalide (ex: marie@gmail.com).");
        }

        // Validation du format téléphone (RG7) : 10 chiffres, numéro français (0X…)
        if (telephone != null && !telephone.matches("0[1-9]\\d{8}")) {
            erreurs.add("Le numéro de téléphone est invalide (ex: 0612345678).");
        }

        if (!erreurs.isEmpty()) {
            throw new ChampLivraisonInvalideException(erreurs);
        }

        return new InfosLivraison(nom, prenom, telephone, email, adresse);
    }

    /** Une adresse valide a au moins 5 caractères et contient une lettre. */
    private static boolean adresseValide(String adresse) {
        return adresse.length() >= LONGUEUR_MIN_ADRESSE
                && adresse.chars().anyMatch(Character::isLetter);
    }

    /**
     * Extrait et nettoie un champ de la map. Ajoute un message d'erreur si
     * le champ est absent ou vide.
     *
     * @param champs   map source
     * @param cle      clé du champ
     * @param erreurs  liste des erreurs à compléter
     * @param msgErreur message à ajouter si le champ est absent/vide
     * @return la valeur nettoyée (trim), ou {@code null} si absente/vide
     */
    private String extraire(Map<String, String> champs, String cle,
                             List<String> erreurs, String msgErreur) {
        String valeur = champs != null ? champs.get(cle) : null;
        if (valeur == null || valeur.trim().isEmpty()) {
            erreurs.add(msgErreur);
            return null;
        }
        return valeur.trim();
    }
}
