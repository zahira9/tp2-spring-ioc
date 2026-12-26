package ma.uca.mlia.ioc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import ma.uca.mlia.ioc.config.ConfigIoc;
import ma.uca.mlia.ioc.metier.BanqueService;
import ma.uca.mlia.ioc.metier.BeanObserve;
import ma.uca.mlia.ioc.metier.CompteurOperations;
import ma.uca.mlia.ioc.metier.Journal;
import ma.uca.mlia.ioc.metier.JournalConsole;
import ma.uca.mlia.ioc.modele.Compte;

class ConteneurIocTest {

    private AnnotationConfigApplicationContext ctx;

    @BeforeEach
    void ouvrir() {
        JournalConsole.reinitialiserCompteur();
        BeanObserve.reinitialiser();
        ctx = new AnnotationConfigApplicationContext(ConfigIoc.class);
    }

    @AfterEach
    void fermer() {
        ctx.close();
    }

    @Test
    @DisplayName("Le conteneur instancie et injecte le service sans aucun new dans le code client")
    void leConteneurCreeLeGrapheDObjets() {
        BanqueService banque = ctx.getBean(BanqueService.class);
        assertThat(banque).isNotNull();
        assertThat(banque.getJournal()).isInstanceOf(Journal.class);
    }

    @Test
    @DisplayName("Le scope singleton renvoie toujours la meme instance")
    void singletonParDefaut() {
        BanqueService a = ctx.getBean(BanqueService.class);
        BanqueService b = ctx.getBean(BanqueService.class);
        assertThat(a).isSameAs(b);
        assertThat(java.util.Objects.hashCode(a)).isEqualTo(java.util.Objects.hashCode(b));
    }

    @Test
    @DisplayName("Le scope prototype cree une instance par demande")
    void prototypeCreeUneInstanceParGetBean() {
        CompteurOperations c1 = ctx.getBean(CompteurOperations.class);
        CompteurOperations c2 = ctx.getBean(CompteurOperations.class);
        assertThat(c1).isNotSameAs(c2);
        assertThat(c1.incrementer()).isEqualTo(1);
        assertThat(c1.incrementer()).isEqualTo(2);
        assertThat(c2.getValeur()).isZero();
    }

    @Test
    @DisplayName("Le singleton conserve son etat entre deux appels")
    void etatPartageDuSingleton() {
        BanqueService banque = ctx.getBean(BanqueService.class);
        banque.ouvrir("MA001", 500);
        assertThat(ctx.getBean(BanqueService.class).consulter("MA001")).isNotNull();
        assertThat(ctx.getBean(BanqueService.class).tous()).hasSize(1);
    }

    @Test
    @DisplayName("Le virement debite le source et credite la destination")
    void virementEquilibre() {
        BanqueService banque = ctx.getBean(BanqueService.class);
        banque.ouvrir("MA001", 1000);
        banque.ouvrir("MA002", 100);

        banque.virement("MA001", "MA002", 250);

        Compte source = banque.consulter("MA001");
        Compte cible = banque.consulter("MA002");
        assertThat(source.getSolde()).isEqualTo(750.0);
        assertThat(cible.getSolde()).isEqualTo(350.0);
        assertThat(source.getSolde() + cible.getSolde()).isEqualTo(1100.0);
    }

    @Test
    @DisplayName("Un virement invalide est refuse sans modifier les soldes")
    void virementRefuse() {
        BanqueService banque = ctx.getBean(BanqueService.class);
        banque.ouvrir("MA001", 100);
        banque.ouvrir("MA002", 0);

        assertThatThrownBy(() -> banque.virement("MA001", "MA002", 500))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Solde insuffisant");

        assertThat(banque.consulter("MA001").getSolde()).isEqualTo(100.0);
        assertThatThrownBy(() -> banque.virement("MA001", "ZZZ", 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Les callbacks de cycle de vie s'executent dans l'ordre attendu")
    void ordreDuCycleDeVie() {
        java.util.List<String> evenements = BeanObserve.EVENEMENTS.stream()
                .map(e -> e.substring(0, e.indexOf(" @ ")))
                .toList();

        assertThat(evenements).hasSize(6);
        assertThat(evenements.get(0)).startsWith("1. constructeur");
        assertThat(evenements.get(1)).startsWith("2. setBeanName");
        assertThat(evenements.get(2)).startsWith("3. setApplicationContext");
        // Spring 6 execute les methodes @PostConstruct avant l'interface
        // InitializingBean#afterPropertiesSet (les deux passent par
        // CommonAnnotationBeanPostProcessor puis SpringBeanPostProcessor).
        assertThat(evenements.get(3)).startsWith("4. @PostConstruct");
        assertThat(evenements.get(4)).startsWith("5. afterPropertiesSet");
        assertThat(evenements.get(5)).startsWith("6. init-method");

        BeanObserve observe = ctx.getBean(BeanObserve.class);
        assertThat(observe.decrire()).contains("nomDuBean=beanObserve", "contextRecu=true");
    }

    @Test
    @DisplayName("Les callbacks de destruction s'executent a la fermeture du conteneur")
    void destructionALaFermeture() {
        BeanObserve.reinitialiser();
        AnnotationConfigApplicationContext local = new AnnotationConfigApplicationContext(ConfigIoc.class);
        local.getBean(BeanObserve.class);
        assertThat(BeanObserve.EVENEMENTS).hasSize(6);
        local.close();

        java.util.List<String> evenements = BeanObserve.EVENEMENTS.stream()
                .map(e -> e.substring(0, e.indexOf(" @ ")))
                .toList();
        assertThat(evenements).hasSize(9);
        assertThat(evenements.get(6)).startsWith("8. @PreDestroy");
        assertThat(evenements.get(7)).startsWith("9. destroy");
        assertThat(evenements.get(8)).startsWith("10. destroy-method");
    }

    @Test
    @DisplayName("Un bean inconnu leve NoSuchBeanDefinitionException")
    void beanInconnu() {
        assertThatThrownBy(() -> ctx.getBean(Comparable.class))
                .isInstanceOf(org.springframework.beans.factory.NoSuchBeanDefinitionException.class);
    }

    @Test
    @DisplayName("La configuration XML produit le meme graphe que les annotations")
    void configurationXmlEquivalente() {
        try (ClassPathXmlApplicationContext xml = new ClassPathXmlApplicationContext("beans.xml")) {
            JournalConsole journal = xml.getBean("journal", JournalConsole.class);
            BanqueService banque = xml.getBean("banque", BanqueService.class);

            assertThat(banque.getJournal()).isSameAs(journal);
            assertThat(xml.isSingleton("banque")).isTrue();
            assertThat(xml.isPrototype("compteur")).isTrue();
            assertThat(xml.getBean("compteur")).isNotSameAs(xml.getBean("compteur"));

            banque.ouvrir("XML01", 40);
            assertThat(journal.getLignes()).hasSize(1).first().asString().contains("XML01");
        }
    }
}
