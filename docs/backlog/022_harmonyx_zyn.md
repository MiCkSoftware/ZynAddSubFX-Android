# 022 — Pilotage de Zyn depuis HarmonyX

Décision du 22 novembre 2026. Zyn reste une application gratuite sous GPL. Un achat unique Google Play dans HarmonyX débloque la navigation dans les banques de Zyn, le choix d'un instrument par piste et le jeu depuis HarmonyX. Google Play encaisse dans HarmonyX.

## Parcours

Dans HarmonyX, choisir Zyn comme sortie, parcourir ses banques, choisir un son pour une piste et jouer un accord. Zyn est installé et son écran peut rester fermé. HarmonyX mémorise la référence du son avec le morceau et la restaure à la réouverture.

## Répartition

- **Zyn** héberge le moteur audio dans un service Android indépendant de `MainActivity`. Le service liste les banques et les instruments et charge un instrument existant sur une partie à partir d'un identifiant stable. Le catalogue et le chargement réutilisent `SynthEngine`. Zyn garde la maîtrise de ses fichiers, de son moteur et de ses sessions.
- **HarmonyX** affiche le catalogue, assigne les instruments aux pistes, conserve les références et envoie les notes et contrôles via Android MIDI. Il possède l'achat et sa restauration.
- L'interface entre les apps est documentée et limitée aux métadonnées du catalogue et aux commandes de chargement. Le MIDI standard et ces commandes sont utilisables par des clients compatibles. Le service et son interface sont publiés dans le dépôt GPL de Zyn. L'entrée MIDI de Zyn reste gratuite.

## Acceptation

- Sur Android 15 ou ultérieur, partir avec Zyn installé et son écran jamais ouvert depuis le démarrage. Parcourir une banque, charger un instrument et jouer un accord depuis HarmonyX.
- Vérifier la réouverture du morceau, le changement de son par piste, le focus audio et la libération des notes quand HarmonyX se déconnecte.
- Vérifier que le flux d'achat et de restauration reste dans HarmonyX et que l'APK Zyn contient le moteur et le service sans SDK ni permission Billing.
