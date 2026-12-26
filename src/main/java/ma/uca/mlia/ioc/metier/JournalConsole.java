package ma.uca.mlia.ioc.metier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Implementation par defaut du journal.
 * Porte un numero d'ordre de creation : il sert a prouver dans les tests
 * combien d'instances le conteneur a reellement construites (scope singleton
 * contre scope prototype).
 */
@Component
public class JournalConsole implements Journal {

    private static int compteurCreations;

    private final int identifiant;
    private final List<String> lignes = new ArrayList<>();

    public JournalConsole() {
        this.identifiant = ++compteurCreations;
    }

    @Override
    public void info(String message) {
        lignes.add(message);
    }

    public int getIdentifiant() {
        return identifiant;
    }

    public List<String> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    public static int getCompteurCreations() {
        return compteurCreations;
    }

    public static void reinitialiserCompteur() {
        compteurCreations = 0;
    }
}
