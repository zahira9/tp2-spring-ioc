package ma.uca.mlia.ioc.metier;

import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

/**
 * Bean a cycle de vie court : une instance par appel de getBean().
 * Sert a demontrer la difference singleton / prototype.
 */
@Component
@Scope("prototype")
public class CompteurOperations {

    private int valeur;

    public int incrementer() {
        return ++valeur;
    }

    public int getValeur() {
        return valeur;
    }
}
