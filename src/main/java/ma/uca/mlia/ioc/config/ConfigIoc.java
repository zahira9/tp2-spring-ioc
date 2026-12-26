package ma.uca.mlia.ioc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import ma.uca.mlia.ioc.metier.BeanObserve;

/**
 * Configuration Java (sans XML) : point d'entree du conteneur.
 * @ComponentScan decouvre les classes annotees (@Component, @Service),
 * @Bean enregistre les objets dont on maitrise la construction.
 */
@Configuration
@ComponentScan("ma.uca.mlia.ioc.metier")
public class ConfigIoc {

    @Bean(initMethod = "initialisationPersonnalisee", destroyMethod = "destructionPersonnalisee")
    public BeanObserve beanObserve() {
        return new BeanObserve("demo-cycle-de-vie");
    }
}
