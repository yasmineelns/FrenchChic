package frenchchic.metier.persistance;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Crée la fabrique JPA ({@link EntityManagerFactory}) qui donne accès à
 * PostgreSQL.
 *
 * <p>Les paramètres de connexion sont lus dans le fichier {@code db.properties}
 * (clés {@code url}, {@code utilisateur}, {@code motDePasse}) situé dans le
 * dossier de lancement, ou à l'emplacement donné par
 * {@code -Dfrenchchic.config=chemin/vers/db.properties}. Ce fichier n'est pas
 * versionné : le mot de passe ne figure donc jamais dans Git (voir
 * {@code db.properties.example}).
 *
 * <p>{@code -Dfrenchchic.url=...} remplace seulement l'URL (utilisé par les
 * tests pour viser la base {@code frenchchic_test} avec le même compte).
 */
public final class ConnexionBD {

    /** Nom de l'unité de persistance déclarée dans persistence.xml. */
    private static final String UNITE_PERSISTANCE = "frenchchic";

    private ConnexionBD() {
    }

    /** Lit db.properties ; lève une {@link PersistanceException} s'il est absent. */
    private static Properties lireParametres() {
        Path chemin = Path.of(System.getProperty("frenchchic.config", "db.properties"));
        if (!Files.exists(chemin)) {
            throw new PersistanceException("Fichier de configuration introuvable : "
                    + chemin.toAbsolutePath()
                    + "\nCopiez db.properties.example en db.properties et renseignez le mot de passe.");
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(chemin)) {
            p.load(in);
        } catch (IOException e) {
            throw new PersistanceException("Lecture impossible de " + chemin, e);
        }
        return p;
    }

    /**
     * Crée la fabrique JPA avec les paramètres de db.properties.
     *
     * @return la fabrique, à fermer à l'arrêt de l'application
     * @throws PersistanceException si db.properties est introuvable
     */
    public static EntityManagerFactory creerFabrique() {
        Properties p = lireParametres();
        Map<String, String> surcharges = new HashMap<>();
        surcharges.put("jakarta.persistence.jdbc.url",
                System.getProperty("frenchchic.url",
                        p.getProperty("url", "jdbc:postgresql://localhost:5432/frenchchic")));
        surcharges.put("jakarta.persistence.jdbc.user",
                p.getProperty("utilisateur", "postgres"));
        surcharges.put("jakarta.persistence.jdbc.password",
                p.getProperty("motDePasse", ""));
        return Persistence.createEntityManagerFactory(UNITE_PERSISTANCE, surcharges);
    }
}
