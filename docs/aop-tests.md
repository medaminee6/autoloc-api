# Spring AOP - AutoLoc

Classes de production ajoutees dans `tn.esprit.autoloc.config` :
`AopConfiguration`, `ServicePointcuts`, `LoggingAspect`, `PerformanceAspect`,
`ExceptionHandlingAspect`.

Le pointcut selectionne les methodes publiques des services AutoLoc, y compris
les sous-packages. Les controles et repositories ne sont pas dans ce pointcut.
`@Before` affiche methode et parametres, `@AfterReturning` le succes,
`@After` la fin, `@Around` la duree et un WARN au-dela de 1000 ms,
`@AfterThrowing` la methode et l'exception. Le resultat et les exceptions sont
propages sans modification. Le gestionnaire d'erreurs REST existant reste actif.

## Afficher les logs dans IntelliJ

1. Recharger Maven apres la modification de `pom.xml`.
2. Ouvrir `src/test/java/tn/esprit/autoloc/support/AopDemoApplication.java`.
3. Lancer son `main` avec le triangle vert. Les trois scenarios apparaissent
   dans la console **Run** : creation de l'agence med med, agence inexistante,
   puis operation lente avec alerte WARN.

Cette demonstration utilise H2 en memoire. Elle ne se connecte pas a MySQL et
ne publie aucun endpoint. Le ralentissement est present uniquement dans un bean
de test ; aucun service de production n'est volontairement ralenti.

## Verification

```powershell
.\mvnw.cmd -B '-Dtest=AopServiceTests,Atelier9QueryTests,SchedulerServiceTests' test
```

Les tests verifient de vrais proxies Spring, les parametres, le retour DTO,
la propagation des exceptions, les methodes void, l'appel unique de proceed(),
le seuil de lenteur et l'exclusion des repositories. Les anciens tests des
recherches et des schedulers verifient les regressions.
