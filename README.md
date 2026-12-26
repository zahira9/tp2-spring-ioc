# TP 2 — Spring IoC : conteneur, injection, cycle de vie et scopes

Projet Maven autonome (sans Spring Boot) qui démontre **le conteneur IoC de Spring 6** :
construction du graphe d'objets, injection par constructeur, scopes, callbacks de cycle de
vie, et équivalence entre configuration **XML** et **Java Config**. Toutes les affirmations
du rapport sont adossées à un test JUnit exécuté.

## Résultats

```
mvn clean test   →  Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
```

```
mvn exec:java     (démo appliquée à une banque : virements, journal, cycle de vie)
```

## Le problème que résout l'IoC

Sans conteneur, le code métier choisit lui-même ses dépendances :

```java
BanqueService banque = new BanqueService(new JournalConsole()); // couplage fort
```

Le service est alors impossible à tester sans une vraie console, et changer d'implémentation
de journal oblige à modifier et recompiler la classe. Avec Spring, **le conteneur** construit
et injecte la dépendance ; la classe métier ne connaît que l'interface :

```java
@Service
public class BanqueService {
    private final Journal journal;

    @Autowired
    public BanqueService(Journal journal) {
        this.journal = journal;      // champ final : dépendance obligatoire
    }
}
```

## Les quatre modes de déclaration, tous vérifiés

| Mode | Fichier | Preuve dans le projet |
|---|---|---|
| Annotations + `@ComponentScan` | `ConfigIoc.java` | `leConteneurCreeLeGrapheDObjets` |
| Java Config `@Bean` | `ConfigIoc#beanObserve` | `ordreDuCycleDeVie` |
| XML historique | `src/main/resources/beans.xml` | `configurationXmlEquivalente` |
| Injection par constructeur | `BanqueService` | `leConteneurCreeLeGrapheDObjets` |

## Scopes

| Scope | Comportement | Test |
|---|---|---|
| `singleton` (défaut) | une seule instance, état partagé | `singletonParDefaut`, `etatPartageDuSingleton` |
| `prototype` | une instance par `getBean()` | `prototypeCreeUneInstanceParGetBean` |

```
Singleton : deux getBean(CompteurOperations) => même instance ? false   (prototype)
BanqueService : deux getBean(...) => même instance ?           true    (singleton)
```

Conséquence pratique : le singleton `BanqueService` conserve son `Map` de comptes entre deux
appels, alors que chaque `CompteurOperations` repart de 0.

## Cycle de vie — ordre réellement observé

```
1. constructeur demo-cycle-de-vie
2. setBeanName beanObserve
3. setApplicationContext
4. @PostConstruct
5. afterPropertiesSet (InitializingBean)
6. init-method personnalise
--- ctx.close() ---
8. @PreDestroy
9. destroy (DisposableBean)
10. destroy-method personnalise
```

Ce qui est **contre-intuitif** et que le test vérifie explicitement : `@PostConstruct`
s'exécute **avant** `afterPropertiesSet()`, alors que la documentation de l'interface
`InitializingBean` laisserait croire l'inverse. L'ordre ci-dessus a été relevé à
l'exécution (`mvn exec:java`) puis figé dans `ordreDuCycleDeVie`, pas recopié d'un cours.

Point analogue à la destruction : le `destroy-method` personnalisé s'exécute lui aussi,
d'où **trois** appels de destruction et non deux.

## Contenu du conteneur au démarrage

```
banqueService      -> BanqueService
beanObserve        -> BeanObserve
compteurOperations -> CompteurOperations
configIoc          -> ConfigIoc$$SpringCGLIB$$0
journalConsole     -> JournalConsole
```

`configIoc` apparaît sous la forme `$$SpringCGLIB$$0` : la classe de configuration est
sous-classée en CGLIB pour garantir que `@Bean` renvoie toujours le singleton.

## Les 10 tests

| Test | Ce qu'il prouve |
|---|---|
| `leConteneurCreeLeGrapheDObjets` | instanciation + injection sans `new` côté client |
| `singletonParDefaut` | identité d'instance (`isSameAs`) |
| `prototypeCreeUneInstanceParGetBean` | instances distinctes, états indépendants |
| `etatPartageDuSingleton` | l'état du singleton persiste entre appels |
| `virementEquilibre` | métier correct : débit + crédit, somme invariante |
| `virementRefuse` | exception métier et **soldes inchangés** |
| `ordreDuCycleDeVie` | les 6 callbacks d'initialisation dans l'ordre réel |
| `destructionALaFermeture` | les 3 callbacks de destruction à `close()` |
| `beanInconnu` | `NoSuchBeanDefinitionException` |
| `configurationXmlEquivalente` | le XML produit le même graphe (singleton/prototype) |

## Structure

```
tp2-spring-ioc/
├── pom.xml
├── src/main/java/ma/uca/mlia/ioc/
│   ├── Application.java              # démo exécutable
│   ├── modele/Compte.java
│   ├── metier/{Journal, JournalConsole, BanqueService,
│   │           CompteurOperations, BeanObserve}.java
│   └── config/ConfigIoc.java
├── src/main/resources/beans.xml      # déclaration XML équivalente
└── src/test/java/ma/uca/mlia/ioc/ConteneurIocTest.java
```

## Exécution

```bash
mvn clean test
mvn exec:java
```

Nécessite JDK 17+ et Maven. Analyse détaillée : [docs/RAPPORT-TP2.md](docs/RAPPORT-TP2.md).
