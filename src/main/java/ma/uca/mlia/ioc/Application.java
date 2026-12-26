package ma.uca.mlia.ioc;

import java.util.Arrays;

import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import ma.uca.mlia.ioc.config.ConfigIoc;
import ma.uca.mlia.ioc.metier.BanqueService;
import ma.uca.mlia.ioc.metier.BeanObserve;
import ma.uca.mlia.ioc.metier.CompteurOperations;
import ma.uca.mlia.ioc.metier.JournalConsole;

/**
 * Point d'entree de demonstration : affiche l'etat du conteneur, realise un
 * virement, puis observe les callbacks de destruction a la fermeture.
 */
public class Application {

    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(ConfigIoc.class)) {
            decrireConteneur(ctx);

            BanqueService banque = ctx.getBean(BanqueService.class);
            banque.ouvrir("MA001", 1000);
            banque.ouvrir("MA002", 250);
            banque.virement("MA001", "MA002", 300);

            banque.tous().forEach(c -> System.out.println("   " + c));

            JournalConsole journal = (JournalConsole) banque.getJournal();
            System.out.println("Journal (" + journal.getIdentifiant() + ") :");
            journal.getLignes().forEach(l -> System.out.println("   - " + l));

            System.out.println("Singleton : deux getBean(CompteurOperations) => meme instance ? "
                    + (ctx.getBean(CompteurOperations.class) == ctx.getBean(CompteurOperations.class)));

            System.out.println("Cycle de vie avant fermeture :");
            BeanObserve.EVENEMENTS.forEach(e -> System.out.println("   " + e));
        }
        System.out.println("Cycle de vie apres fermeture :");
        BeanObserve.EVENEMENTS.forEach(e -> System.out.println("   " + e));
    }

    private static void decrireConteneur(ApplicationContext ctx) {
        System.out.println("Beans declares dans le conteneur :");
        Arrays.stream(ctx.getBeanDefinitionNames())
                .filter(n -> !n.startsWith("org.springframework"))
                .sorted()
                .forEach(n -> System.out.println("   " + n + " -> " + ctx.getType(n).getSimpleName()));
        System.out.println();
    }
}
