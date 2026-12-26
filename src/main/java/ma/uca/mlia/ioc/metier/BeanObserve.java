package ma.uca.mlia.ioc.metier;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * Bean instrumente pour observer le cycle de vie complet du conteneur.
 * Chaque etape ecrit dans un journal statique, ce qui permet de verifier
 * l'ordre reel des callbacks dans les tests.
 */
@SuppressWarnings("deprecation")
public class BeanObserve implements BeanNameAware, ApplicationContextAware,
        InitializingBean, DisposableBean {

    public static final java.util.List<String> EVENEMENTS = new java.util.ArrayList<>();

    private final String nom;
    private String nomDuBean;
    private boolean contextRecu;

    public BeanObserve(String nom) {
        this.nom = nom;
        trace("1. constructeur " + nom);
    }

    @Override
    public void setBeanName(String name) {
        this.nomDuBean = name;
        trace("2. setBeanName " + name);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.contextRecu = applicationContext != null;
        trace("3. setApplicationContext");
    }

    @Override
    public void afterPropertiesSet() {
        trace("5. afterPropertiesSet (InitializingBean)");
    }

    @PostConstruct
    public void apresInjection() {
        trace("4. @PostConstruct");
    }

    public void initialisationPersonnalisee() {
        trace("6. init-method personnalise");
    }

    public String decrire() {
        return "BeanObserve{" + nom + ", nomDuBean=" + nomDuBean + ", contextRecu=" + contextRecu + "}";
    }

    @PreDestroy
    public void avantDestruction() {
        trace("8. @PreDestroy");
    }

    @Override
    public void destroy() {
        trace("9. destroy (DisposableBean)");
    }

    public void destructionPersonnalisee() {
        trace("10. destroy-method personnalise");
    }

    private static void trace(String e) {
        EVENEMENTS.add(e + " @ " + System.nanoTime() % 1000000);
    }

    public static void reinitialiser() {
        EVENEMENTS.clear();
    }
}
