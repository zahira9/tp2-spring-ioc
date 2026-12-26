# Rapport TP 2 — Spring IoC

## 1. Objectif

Comprendre et **démontrer par l'exécution** le fonctionnement du conteneur d'inversion de
contrôle de Spring : comment il découvre, construit, assemble et détruit les objets d'une
application, et ce que cela change pour la testabilité et le couplage.

## 2. Démarche

Le TP a été construit comme une application métier minimale mais réaliste (gestion de comptes
bancaires et de virements) instrumentée pour révéler le comportement du conteneur :

1. un service métier `BanqueService` dépendant de l'interface `Journal` ;
2. une implémentation `JournalConsole` qui compte ses propres instanciations ;
3. un bean `BeanObserve` qui journalise chaque callback de cycle de vie ;
4. un bean `CompteurOperations` en scope prototype ;
5. un fichier `beans.xml` reproduisant le même graphe en XML ;
6. dix tests JUnit vérifiant chaque affirmation.

L'intérêt de cette instrumentation : au lieu d'affirmer « Spring appelle `@PostConstruct`
avant `afterPropertiesSet` », le projet **affiche l'ordre réel** et le test le fige. Cela a
d'ailleurs révélé une erreur dans la première version du test (voir §6).

## 3. Inversion de contrôle et injection de dépendances

### 3.1 Sans conteneur

```java
Journal journal = new JournalConsole();          // choix figé dans le code
BanqueService banque = new BanqueService(journal);
```

Deux conséquences fâcheuses : `BanqueService` dépend d'une classe concrète, et tout test
écrit dans la console réelle. Le câblage est dupliqué à chaque point d'entrée.

### 3.2 Avec le conteneur

```java
@Configuration
@ComponentScan("ma.uca.mlia.ioc.metier")
public class ConfigIoc { }
```

```java
try (AnnotationConfigApplicationContext ctx =
         new AnnotationConfigApplicationContext(ConfigIoc.class)) {
    BanqueService banque = ctx.getBean(BanqueService.class);
}
```

Le conteneur lit les métadonnées, instancie `JournalConsole` puis `BanqueService`, résout le
paramètre du constructeur et referme le contexte proprement en fin de bloc `try-with-resources`
(ce qui déclenche les callbacks de destruction).

### 3.3 Pourquoi l'injection par constructeur

| Critère | Constructeur | Champ (`@Autowired`) | Setter |
|---|---|---|---|
| Dépendance obligatoire | oui (compilateur) | non | non |
| Champ `final` (immuabilité) | oui | non | non |
| Testable sans Spring | oui | non | oui |
| Détection des cycles | oui | non | non |

Le projet n'utilise que l'injection par constructeur.

## 4. Scopes : mesure plutôt qu'affirmation

```
BanqueService   (singleton)    : getBean == getBean → true
CompteurOperations (prototype) : getBean == getBean → false
```

Le test `prototypeCreeUneInstanceParGetBean` va plus loin que la simple identité :

```
c1.incrementer() → 1
c1.incrementer() → 2
c2.getValeur()   → 0      // état totalement indépendant
```

À l'inverse, `etatPartageDuSingleton` ouvre un compte via une référence puis le retrouve via
une **autre** référence obtenue du conteneur : la `Map` interne est la même.

## 5. Cycle de vie

### 5.1 Interface observée

`BeanObserve` implémente `BeanNameAware`, `ApplicationContextAware`, `InitializingBean`,
`DisposableBean` et porte `@PostConstruct` / `@PreDestroy`. Le `@Bean` déclare en plus
`initMethod` et `destroyMethod`, ce qui couvre les **six mécanismes** possibles.

### 5.2 Relevé réel (sortie de `mvn exec:java`)

```
Cycle de vie avant fermeture :
   1. constructeur demo-cycle-de-vie
   2. setBeanName beanObserve
   3. setApplicationContext
   4. @PostConstruct
   5. afterPropertiesSet (InitializingBean)
   6. init-method personnalise
Cycle de vie après fermeture :
   ...
   8. @PreDestroy
   9. destroy (DisposableBean)
   10. destroy-method personnalise
```

La numérotation 7 est volontairement laissée libre pour `BeanPostProcessor.postProcessBeforeInitialization`
(étape interne, non implémentée ici).

### 5.3 Trois enseignements

1. **`@PostConstruct` passe avant `afterPropertiesSet`.** Beaucoup de supports de cours
   présentent l'ordre inverse. L'explication : `@PostConstruct` est traité par
   `CommonAnnotationBeanPostProcessor`, enregistré comme `postProcessBeforeInitialization`,
   tandis que `afterPropertiesSet` est appelé par `AbstractAutowireCapableBeanFactory.invokeInitMethods`
   après les post-processeurs. Spring 6 a encore renforcé ce point en dépréciant
   `InitializingBean` au profit de l'annotation standard Jakarta.
2. **Les dépendances `Aware` sont injectées avant les callbacks d'initialisation**, donc
   `setBeanName` et `setApplicationContext` voient toujours des valeurs renseignées.
3. **`destroy` est aussi multiple** : `@PreDestroy`, `DisposableBean.destroy` puis
   `destroy-method` s'exécutent tous les trois. Un développeur qui compte sur un seul
   nettoyage peut ainsi libérer deux fois une ressource.

## 6. Erreurs rencontrées et corrigées

Trois échecs de test ont été rencontrés, tous instructifs :

| Symptôme | Cause | Correction |
|---|---|---|
| `Expected size: 6 but was: 0` | `BeanObserve.reinitialiser()` était appelé **après** la création du contexte, effaçant les 6 événements déjà enregistrés | réinitialiser **avant** `new AnnotationConfigApplicationContext(...)` |
| `"5. @PostConstruct" to start with "4. afterPropertiesSet"` | le test affirmait l'ordre du cours, faux | inversé et documenté comme un résultat de mesure |
| `Expected size: 8 but was: 9` | le `destroy-method` personnalisé s'exécute **en plus** de `@PreDestroy` et `destroy` | assertion portée à 9 événements |

Ces trois corrections montrent l'intérêt de tester le comportement réel plutôt que de
recopier une description : deux des trois erreurs venaient d'une idée reçue.

## 7. Équivalence XML / annotations

`beans.xml` déclare :

```xml
<bean id="journal" class="ma.uca.mlia.ioc.metier.JournalConsole"/>
<bean id="banque" class="ma.uca.mlia.ioc.metier.BanqueService">
  <constructor-arg ref="journal"/>
</bean>
<bean id="compteur" class="ma.uca.mlia.ioc.metier.CompteurOperations" scope="prototype"/>
```

Le test `configurationXmlEquivalente` charge ce fichier avec `ClassPathXmlApplicationContext`
et vérifie :

- `banque.getJournal() == journal` → la même instance est injectée ;
- `xml.isSingleton("banque")` et `xml.isPrototype("compteur")` ;
- deux `getBean("compteur")` renvoient des instances différentes ;
- un compte ouvert via le service XML apparaît bien dans le journal XML.

Le XML reste utile pour la maintenance d'applications anciennes, mais n'apporte aucun
avantage fonctionnel : il perd la vérification à la compilation et la navigation dans l'IDE.

## 8. Limites

- Pas de Spring Boot : l'objectif est le conteneur nu. Spring Boot ajoute l'auto-configuration,
  étudiée dans le TP 6.
- Un seul profil, pas de `@Profile` ni de `@Qualifier` : la sélection entre plusieurs
  implémentations est traitée dans le TP 3 (OCP et stratégies d'injection).
- Aucune persistance : les comptes vivent en mémoire ; Hibernate arrive au TP 4.
