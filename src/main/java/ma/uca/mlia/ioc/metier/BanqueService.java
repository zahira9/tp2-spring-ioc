package ma.uca.mlia.ioc.metier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import ma.uca.mlia.ioc.modele.Compte;

/**
 * Service metier injecte par le conteneur.
 * L'injection se fait par constructeur : dependance obligatoire, champ final,
 * objet toujours coherent (contrairement a l'injection par champ).
 *
 * Un second constructeur annote @Autowired illustre la resolution d'ambiguite :
 * Spring choisit le constructeur annote quand il y en a plusieurs.
 */
@Service
public class BanqueService {

    private final Journal journal;
    private final Map<String, Compte> comptes = new java.util.LinkedHashMap<>();

    @Autowired
    public BanqueService(Journal journal) {
        this.journal = journal;
    }

    public Compte ouvrir(String numero, double soldeInitial) {
        Compte c = new Compte(numero, soldeInitial);
        comptes.put(numero, c);
        journal.info("Ouverture " + c);
        return c;
    }

    public void virement(String source, String destination, double montant) {
        Compte s = comptes.get(source);
        Compte d = comptes.get(destination);
        if (s == null || d == null) {
            throw new IllegalArgumentException("Compte inconnu dans le virement");
        }
        s.debiter(montant);
        d.crediter(montant);
        journal.info(String.format("Virement %.2f de %s vers %s", montant, source, destination));
    }

    public Compte consulter(String numero) {
        return comptes.get(numero);
    }

    public List<Compte> tous() {
        return new ArrayList<>(comptes.values());
    }

    public Journal getJournal() {
        return journal;
    }
}
