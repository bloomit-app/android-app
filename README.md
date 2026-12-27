# Bloomit, application Android

Application d'habitudes de santé (physique et mentale) dans l'esprit de Tamagotchi, Forest ou Duolingo : un arbre virtuel grandit quand tu atteins tes objectifs du jour et flétrit quand tu oublies.

Kotlin et Jetpack Compose. Les données restent sur le téléphone en version gratuite ; avec un compte, l'app se connecte à l'API Bloomit (dossier `Bloomit backend`) pour Premium, la synchronisation et l'Arbre Duo.

## Parcours utilisateur

1. **Premier lancement** : prénom, questionnaire (4 questions), objectifs suggérés (pas, eau), puis "Planter ma graine". Le lien "J'ai déjà un compte" permet de se connecter d'abord : un compte déjà configuré saute le questionnaire.
2. **Accueil** : scène de l'arbre (stade, santé, série) avec un ciel qui suit l'heure (matin, midi, soir, nuit), puis une carte par habitude. Avec plus de 2 habitudes, la scène rétrécit en faisant défiler la page mais reste visible.
3. **Statistiques** : activité du jour, une carte par habitude, historique (7 jours gratuit, 30 jours Premium).
4. **Premium** : page d'offre avec les prix Google Play. Après l'achat, la page s'efface avec une animation et l'onglet devient l'espace **Bien-être** (nouvelles habitudes, Arbre Duo, jardin).
5. **Profil** : préférences, habitudes, Arbre Duo, abonnement, compte (connexion, synchronisation, Health Connect, déconnexion, suppression du compte).

Sur tous les écrans, l'en-tête reste en haut et se réduit quand on fait défiler. Raccourcis : balayer horizontalement change d'onglet, retour depuis un onglet ramène à l'accueil, appui long sur l'icône de l'app pour "Boire un verre" ou "Statistiques".

## Widgets

- **Mon arbre** (2 x 2) : l'arbre dans son décor, le ciel de l'heure et la série en cours.
- **Objectifs du jour** (4 x 2) : progression des habitudes et bouton "+ 25 cl" qui ajoute un verre d'eau sans ouvrir l'app.

Les widgets se mettent à jour quand l'app passe en arrière-plan, après le bouton d'eau et toutes les 15 minutes.

## Règles de l'arbre (`data/DayRules.kt`, mêmes règles côté serveur)

| Jours de croissance | Stade |
|---|---|
| 0 | Graine |
| 1 à 2 | Pousse |
| 3 à 6 | Jeune plant |
| 7 à 13 | Jeune arbre |
| 14 à 29 | Arbre |
| 30 et plus | Arbre en fleurs |

- Journée validée (toutes les habitudes actives atteintes) : série +1, croissance +1. Elle compte dès sa validation.
- Journée manquée : série à 0, l'arbre **flétrit** et reprend ses couleurs dès la prochaine journée validée.
- À partir du 2e jour manqué d'affilée : 2 jours de croissance perdus par jour manqué (l'arbre peut rapetisser).
- Le tout premier jour n'est jamais pénalisé.

## Gratuit et Premium

| | Gratuit | Premium |
|---|---|---|
| Habitudes | Marche, eau | et nutrition, sommeil, jeûne, cohérence cardiaque |
| Historique | 7 jours | 30 jours (calendrier, réussite par habitude) |
| Statistiques | Jour et semaine | et score bien-être, 7 ou 30 jours, nouvelles habitudes |
| Arbre | Chêne, décor Prairie | Cerisier, Érable, Jacaranda ; décors Montagne, Bord de mer, Forêt, Hiver ; Arbre Duo |
| Données | Sur le téléphone (exclues de la sauvegarde cloud Android) | Synchronisées sur le serveur et tous les appareils |
| Pas | Capteur du téléphone | et Health Connect (pas, eau, sommeil) |

Le compte est facultatif. Un compte gratuit garde le profil et les réglages ; les journées restent sur le téléphone. Un membre gratuit d'un Arbre Duo profite de la synchronisation tant que son partenaire est Premium.

## Pas

- Le capteur de pas du téléphone (`Sensor.TYPE_STEP_COUNTER`) compte depuis le dernier redémarrage ; `StepCounter` garde la dernière valeur lue et en déduit les pas du jour, même après un redémarrage.
- Mise à jour en direct quand l'app est ouverte, et toutes les 15 minutes en arrière-plan (`StepSyncWorker`, WorkManager).
- La permission "Activité physique" est demandée à la première ouverture ; une carte sur l'accueil la propose à nouveau si elle a été refusée.
- Avec Premium, Health Connect peut compléter les pas, l'eau et le sommeil (Profil, Compte, interrupteur Health Connect). La valeur la plus haute est gardée.

## Compte, synchronisation et achats

- **Connexion** : Google (Credential Manager) ou e-mail et mot de passe. Les jetons sont chiffrés avec une clé du Android Keystore (`TokenStore`) et jamais sauvegardés dans le cloud.
- **Synchronisation** (`SyncManager`) : les changements partent quelques secondes après la dernière modification, à chaque ouverture de l'app et dans la tâche de fond. Le premier envoi Premium transfère tout l'historique du téléphone. Le serveur renvoie la progression de l'arbre, qui sert de référence entre les appareils.
- **Achats** (`BillingManager`, Google Play Billing 8) : l'achat est lié au compte avec `obfuscatedAccountId`, puis vérifié et acquitté par le serveur. "Restaurer mes achats" renvoie les achats actifs au serveur. La résiliation se fait dans le Play Store (lien depuis Profil, Abonnement).
- **Arbre Duo** : un membre Premium crée un code de 6 caractères (valable 48 h) et le partage ; le proche le saisit dans "Rejoindre avec un code". Les deux arbres s'affichent côte à côte sur l'accueil, et un arbre commun grandit les jours réussis à deux.
- En build debug sans Google Play (émulateur), le bouton d'achat utilise la route de test `dev-grant` du serveur si elle est activée (`GOOGLE_PLAY_DEV_GRANT=true`).

## Configuration

Par défaut, les builds **debug et release utilisent l'API de production** : `https://api.bloomit.escapin.dev/api/v1`.

À mettre dans `local.properties` (jamais commité) ou `~/.gradle/gradle.properties` :

```
bloomit.googleWebClientId=000000000000-xxxxxxxx.apps.googleusercontent.com
# Facultatif : faire pointer le build debug vers une API lancée sur l'ordinateur
# bloomit.debugApiUrl=http://10.0.2.2:8080/api/v1
# Facultatif : autre adresse de production
# bloomit.releaseApiUrl=https://api.bloomit.escapin.dev/api/v1
```

- `bloomit.googleWebClientId` : ID du client OAuth **Application Web** du projet Google Cloud (le même que `GOOGLE_WEB_CLIENT_ID` du serveur). Sans lui, le bouton Google affiche un message et l'e-mail reste disponible.
- `bloomit.debugApiUrl` : seulement pour tester une API locale. `10.0.2.2` est l'ordinateur vu depuis l'émulateur. Sur un vrai téléphone, utiliser l'IP de l'ordinateur et l'ajouter dans `app/src/debug/res/xml/network_security_config.xml`.
- `bloomit.releaseApiUrl` : adresse HTTPS de l'API de production.

Les étapes côté Google Cloud, Play Console (abonnement `bloomit_premium` avec les forfaits `monthly` et `yearly`) et Health Connect sont décrites dans le guide PDF et dans le README du serveur. Pour Google, il faut aussi un client OAuth **Android** avec le package `com.bloomit.android` et l'empreinte SHA-1 de la clé de signature (`./gradlew signingReport`).

Version minimale : Android 8 (API 26), pour Health Connect et `java.time`.

## Structure du code (`app/src/main/java/com/bloomit/android`)

```
BloomItApplication.kt       crée les objets partagés et planifie la tâche de fond
MainActivity.kt             activité unique, raccourcis, capteur de pas en direct, synchro au retour dans l'app
HealthPermissionsActivity   explication des données de santé demandée par Health Connect
data/
  model/                    AppState, Account, Habit, DayRecord, Tree (stades, décors, moments de la journée), ProfileQuestion
  repository/               BloomItRepository, LocalBloomItRepository, AppStateCodec (JSON), stockage, PreviewData
  remote/                   ApiClient (HTTP, rafraîchissement des jetons), BloomItApi, TokenStore (Keystore)
  sync/                     SyncManager : connexion, réglages, journées, progression, Premium et Duo
  steps/                    StepCounter (capteur de pas)
  health/                   HealthConnectManager
  billing/                  BillingManager (Google Play Billing)
  DayRules.kt               règles de série, croissance et flétrissement
  AppContainer.kt           création des objets partagés
work/                       StepSyncWorker (toutes les 15 minutes)
widget/                     widgets Glance "Mon arbre" et "Objectifs du jour"
ui/
  BloomItApp.kt             premier lancement, connexion ou navigation principale
  MainViewModel.kt          état et actions partagés, compte, achats, Duo
  components/               en-têtes repliables, barre de navigation, cartes, tuiles, contrôles, confettis
  tree/                     TreeArt, TreeScene, Scenery (ciel et décors), TreeBitmap (widgets), TreeGeometry et TreePalettes (générés)
  screen/                   auth, onboarding, home, stats, history, habits, premium, wellness, profile, profilesetup
util/                       mise en forme des valeurs (pas, litres, heures)
```

## Tests

```
./gradlew test
```

`DayRulesTest` (règles de l'arbre) et `ProfileAndSkyTest` (codes du questionnaire, moments de la journée).

## Design (`design/`)

- `trees/` : tous les états de l'arbre en SVG (importables dans Figma) et `tree_states_preview.png`.
- `icons_figma/` : exports bruts du Figma ; `icons_custom/` : icônes complémentaires dans le même style ; `icons/` : aperçu des icônes normalisées.
- `launcher/` : icône de l'application (aperçu, version Play Store 512 px), une feuille seule sur fond clair.
- `Arbre_Solo.svg`, `Arbre_Duo.svg` : maquettes d'origine.

### Régénérer les ressources

```
pip install svgelements pillow       # et rsvg-convert pour les aperçus
python3 tools/tree_generator.py      # SVG des arbres, TreeGeometry.kt et TreePalettes.kt
python3 tools/build_icons.py         # res/drawable/ic_*.xml (24 dp, teintables)
python3 tools/build_launcher.py      # icône adaptative, monochrome et mipmaps
```

## Configuration Android

- Icône adaptative (feuille du logo sur fond vert clair) avec calque monochrome (icônes à thème Android 13 et plus).
- Écran de démarrage Android 12 et plus (`values-v31/themes.xml`) et fond de démarrage pour les versions antérieures.
- Raccourcis d'icône (`res/xml/shortcuts.xml`), retour prédictif, langue de l'app (`locales_config.xml`).
- Sauvegarde : données locales exclues du cloud et gardées lors d'un transfert d'appareil ; jetons de session jamais copiés.
- Réseau : HTTPS uniquement en release, HTTP autorisé vers l'ordinateur de développement en debug.

## Pistes suivantes

- Rappels quotidiens ("Ton arbre a soif") avec WorkManager et la permission de notifications.
- Lecture Health Connect en arrière-plan (permission `READ_HEALTH_DATA_IN_BACKGROUND`), aujourd'hui faite à l'ouverture de l'app.
- Police des maquettes à ajouter dans `res/font` (voir `ui/theme/Type.kt`).
