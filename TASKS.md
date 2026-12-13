# ZynAddSubFX Android Port - TASKS

## Vision
Porter ZynAddSubFX en application Android standalone (sans VST), avec UX entièrement refaite en Jetpack Compose.
Le MIDI Android arrive après le MVP, au jalon M7.

## Contraintes / decisions initiales
- Platforme cible: Android standalone
- UI: Jetpack Compose (refonte complete)
- Pas de VST
- Pas de MIDI dans un premier temps
- `minSdk=29` (actuel)
- Backend audio cible: Oboe (AAudio prioritaire)
- ABI initiale: `arm64-v8a` (elargissement plus tard)

## Milestones

### M0 - Cadrage technique + extraction moteur headless (Step 1)
- [x] Importer le code source upstream ZynAddSubFX dans `third_party/zynaddsubfx/` (ou `native/upstream/zynaddsubfx/`)
- [x] Documenter la version upstream (commit/tag + licence)
- [x] Inventorier les modules:
  - [x] moteur synthese
  - [x] presets/serialization
  - [x] audio desktop backends
  - [x] MIDI desktop
  - [x] UI desktop
  - [x] VST/plugin
  - [x] dependances tierces
- [x] Classer chaque module: `KEEP`, `ADAPT`, `EXCLUDE (phase initiale)`
- [x] Identifier les points de couplage UI/desktop -> moteur
- [x] Definir la cible “headless engine” Android (rendu audio + presets + parametres)
- [x] Rediger `docs/porting/m0_inventory.md`
- [x] Rediger `docs/porting/m0_headless_target.md`
- [x] Definir l’arborescence native cible (sans implementer JNI complet)
- [x] Preparer un squelette `CMakeLists.txt` de plan (draft non branche si besoin)
- [x] Definir les risques + inconnues bloquantes avant M1
- [x] Documenter la strategie upstream pour Android (`third_party/zynaddsubfx` assume comme fork local vendored + base commit de reference)

### M1 - Integration NDK/CMake + JNI minimal
- [x] Ajouter `externalNativeBuild` dans `app/build.gradle.kts`
- [x] Ajouter config NDK/ABIs (`arm64-v8a`)
- [x] Creer `app/src/main/cpp/` + `CMakeLists.txt`
- [x] Compiler une librairie native minimale `.so`
- [x] Exposer JNI test (`nativeGetVersion`, `nativeInit`)
- [x] Charger la lib depuis Kotlin
- [x] Valider appel JNI dans l’app
- [x] Ajouter ABI `x86_64` pour support emulateur/dev
- [ ] Evaluer support ABI `x86` (32-bit) selon besoin reel (legacy/emulateurs)
- [x] Ajouter une probe de compilation upstream Zyn (headers + generation `zyn-version.h`/`zyn-config.h`)
- [x] Compiler un premier fichier upstream Zyn dans `zynbridge` (`src/globals.cpp`)
- [x] Integrer `rtosc` C minimal + `Misc/Util.cpp` + `Containers/ScratchString.cpp` dans `zynbridge`
- [x] Integrer `rtosc-cpp` (lot principal) + `src/version.cpp` dans `zynbridge`
- [x] Integrer `tlsf` + `Misc/Allocator.cpp` dans `zynbridge`
- [x] Integrer `Misc/MsgParsing.cpp`, `Schema.cpp`, `CallbackRepeater.cpp`, `MemLocker.cpp`, `WavFile.cpp`
- [x] Integrer `mxml` (vendored) + `Misc/XMLwrapper.cpp` dans `zynbridge`
- [x] Compiler `Params/Controller.cpp` dans `zynbridge`
- [x] Compiler `Misc/Config.cpp` dans `zynbridge`
- [x] Compiler `DSP/FFTwrapper.cpp` dans `zynbridge` (via shim `fftw3f` temporaire pour debloquer l'integration)
- [x] Compiler `Effects/*`, `Part.cpp`, `Bank.cpp`, `BankDb.cpp`, `Recorder.cpp` et `Master.cpp` dans `zynbridge` (avec stubs Android temporaires pour `Nio`/`PresetExtractor`/`bankPorts`)

### M2 - Audio temps reel Android (premier son)
- [OPT] Integrer Oboe (optionnel pour robustesse/portabilite; non bloquant pour MIDI Android)
- [x] Mettre en place pipeline audio callback natif
- [x] Produire un son test (sinus si moteur Zyn non pret)
- [x] UI Compose minimale: init/start/test/stop
- [x] Ajouter seam natif `render(...)` + `noteOn/noteOff` (stub, pret pour Zyn)
- [x] Brancher un backend de rendu `zyn-master` experimental dans `ZynAndroidEngine` (fallback sinus conserve)
- [x] Gerer lifecycle audio (pause/resume) (auto-stop/auto-resume de base)
- [x] Valider stabilite start/stop repetee

### M3 - Jouabilite sans MIDI
- [x] Brancher `noteOn/noteOff` reels vers moteur (backend `zyn-master` experimental)
- [x] Clavier virtuel Compose (mini clavier tactile 1 octave + release)
- [x] Preset de test embarque
- [x] Presets de demo embarques (.xmz assets) + chargement local via `Master::loadXML`
- [x] Parametre de base: volume master (slider UI -> moteur)
- [x] Ajouter un bouton `Panic` (reset voix/FX) pour recuperer des notes fantomes / etats bloques
- [x] Parametres de jeu de base (velocity clavier + octave shift)
- [x] Demo jouable tactile stable

### M4 - Architecture propre moteur/UI
- [x] Creer facade Kotlin `SynthEngine`
- [x] Ajouter queue de commandes UI -> audio
- [ ] Stabiliser contrat de parametres (`id`, type, bornes)
- [x] Ajouter logs/diagnostics JNI natifs
- [ ] Eviter locks/allocations sur audio thread

### M5 - Refonte UX Compose complete
- [x] Definir une navigation Android de base (Performance / Presets / Instrument Editor / FX)
- [x] Composants synth de base (knobs, sliders, switches, selectors, clavier, courbes)
- [x] Gestion etat de l’editeur via `InstrumentEditorViewModel`
- [ ] Portrait/paysage + tablette
- [ ] Mode clavier plein ecran avec UX audio minimale
- [x] Export XIZ depuis l’editeur d’instrument
- [x] Parite ADsynth Voice ciblee : Filter, Modulator et Modulator Oscillator
- [x] QA UX rapide ADsynth Voice (navigation, sections, oscillateurs et gestes)
- [ ] Import XIZ/banques via SAF
- [ ] UX de sauvegarde/restauration d’etat complete
- [ ] UX master controls, insertion/system effects, sends, microtonal configuration, MIDI mapping, and full bank management.

## UI - Inventaire des ecrans natifs et parite Android

Cette matrice recense les surfaces UI fonctionnelles du frontend FLTK natif (`third_party/zynaddsubfx/src/UI/`) et leur equivalent Android actuel. Les statuts sont :

- **Implemente** : parcours Android utilisable et branche au moteur.
- **Partiel** : une partie de l’ecran ou des parametres est disponible.
- **Absent** : aucun equivalent Android complet.
- **Hors perimetre initial** : explicitement reporte (MIDI/VST, par exemple).

Les chemins Android de cette matrice suivent une notation stable :

- `.` represente une navigation vers un ecran.
- `/` represente une section ou un controleur embarque dans l'ecran parent.
- `[]` represente une collection et indique sa cardinalite.

Exemples :

- ecran Voice : `Main.Part.Part[1..16].Add.Voice[1..8]` ;
- cutoff du filtre : `Main.Part.Part[1..16].Add.Voice[1..8]/Filter/Cutoff` ;
- preview du modulateur : `Main.Part.Part[1..16].Add.Voice[1..8]/Modulation/OscillatorPreview` ;
- editeur ouvert au tap : `Main.Part.Part[1..16].Add.Voice[1..8].ModulatorOscillator`.

### Bilan Part / ADsynth — 7 novembre 2026

ADsynth est termine fonctionnellement dans le perimetre Android retenu. Les validations audio/appareil etendues sont differees par decision de Mick jusqu'a SUBsynth, PADsynth et FX complets ; elles ne sont pas declarees reussies et ne bloquent pas leur backlog d'implementation.

- [x] Mute parts/kits : correction du premier kit en mode non-kit, test audible rapporte OK par Mick ; test natif `testNonKitMute` ajoute, execution non documentee.
- [x] Vue Part/instrument : kits parents, moteurs ADD/SUB/PAD independants, mute, stereo par moteur et portamento regroupes. Verification etendue incluse dans la campagne finale.
- [x] Gestes continus et liste Voice : validations utilisateur du 31 octobre ; ecritures live, etat transitoire reduit et reconciliation en fin/annulation. Traces : [gestes](docs/backlog/archive/perf_gestes_addsynth.md), [Voice](docs/backlog/archive/voice_list.md).
- [x] En-tetes ON/C/P, Polarity, clipboard Amplitude de voix, masquage des modules OFF et knobs enum implementes. Archives historiques : [modules](docs/backlog/archive/003_feat_enveloppes_01.md), [choix enum](docs/backlog/archive/008_feat_enum_long_press.md). Leurs anciennes mentions de QA ouverte sont reportees a la validation finale.
- [x] Resonance : navigation, dessin et clipboard, validation utilisateur du 1 novembre ; commit natif en fin de geste.
- [x] Champs ADD/Voice : fade-in, bend, offset et phase randomness branches ; lecture/ecriture JNI et XIZ couverts dans le rapport ADD. [Trace historique](docs/backlog/archive/005_feat_parite_champs_addsynth.md).
- [x] OscilGen Voice/Modulator : parametres avances, vues natives, actions harmoniques, clipboard et XIZ ; valide par Mick le 6 novembre. Auto clear desktop volontairement hors perimetre. [Bilan](docs/qa_addsynth_audio_xiz.md#clôture-oscilgen-006).
- [x] Filtre global ADD : types et bornes par categorie, controles Comb HPF/LPF, lecture/ecriture XML presents dans les modifications locales du 7 novembre. Test `globalFilterCategoriesAndCombControlsSurviveXizReload` ajoute ; execution de cette nouvelle regression non documentee dans le rapport disponible.
- [x] QA automatisee ADD historique : 24 tests JVM et 17 tests instrumentes dans le dernier bilan OscilGen ; compilation Kotlin et 24 tests JVM reverifies le 7 novembre. [Rapport et limites](docs/qa_addsynth_audio_xiz.md).
- [ ] Validation finale commune ADD/SUB/PAD/FX : ecoute, routages, gestes, accessibilite, appareil et stress, apres achevement fonctionnel SUB+PAD+FX. Voir lot 021 ci-dessous et [checklist ADD conservee](docs/qa_addsynth_audio_xiz.md#validation-finale-restante).

### Backlog prioritaire SUBsynth / PADsynth / FX

Contexte, dependances et criteres detailles : [index du backlog](docs/backlog/README.md). Les tests locaux restent propres a chaque lot ; seule la campagne finale globale est differee. Les numeros ordonnent le travail sans exiger une nouvelle analyse generale.

**Conception UX avec Mick requise avant implementation** pour le lot 019. Les designs 014/015 puis le prototype FX 016/018 ont été validés explicitement ; réutiliser les composants ADD existants.

FX 016–018 : prototype accepté par Mick puis implémenté le 14 novembre. [Design et accord](docs/fx_design_proposal.md), [mapping](docs/fx_parameter_contract.md), [tests et limites](docs/qa_fx_016_018.md). 38 tests JVM, contrat natif hôte et builds ARM64/x86_64/AndroidTest réussis ; aucun essai appareil. Les éventuelles coupures pendant édition (`editorSkips`) restent à qualifier sur appareil.

Navigation FX révisée à la demande de Mick : trois lignes ON/OFF dans la Part ; boutons Edit (Part controls) et FX (Performance) dans Play ; deux encarts Master/System et Insert, sans combo Scope. Bypass Master natif persistant. [Détails et validation locale](docs/qa_fx_016_018.md#itération-navigation-demandée-par-mick).

Assignation Insert ajoutée après accord de Mick le 15 novembre : knob Source Off/Master/Part 1..16, commit au relâchement, propriétaire Master et persistance session ; tests natifs/JVM et builds réussis. Routages Part/System restants au lot 019.

Routing System → System ajouté avec accord de Mick : six envois vers les slots suivants, 0..127, setter Master existant et persistance XMZ. Tests natifs/JVM et builds réussis ; espacement RECP rétabli. Chaînes Part et QA audio/appareil restent ouvertes.

Performance A/B implémenté le 15 novembre à la demande de Mick : A Master/Channel/Velocity/Octave ; B Tempo/Pitch/Modulation/Sustain. File de commandes native, tempo global persistant, contrôleurs sur le canal Play. [Vérifications et limites](docs/qa_performance_ab.md).

- [x] 010 — Modules communs SUB/PAD implementes : adressage moteur, enveloppes (dont bandwidth), filtres, LFO PAD, previews et clipboard natifs ; activation des parametres par Part. 27 tests JVM et contrat natif hote OK, builds Android ARM64/x86_64 OK. [Rapport et limites](docs/qa_common_modules_sub_pad.md) ; audio/appareil differe au lot 021, persistance transverse au lot 020.
- [x] 011 — Mapping SUB complet Amp/Frequency/Bandwidth/Filter, controles ADD et enums knob/popup ; 29 tests JVM, contrat natif hote et builds ARM64/x86_64 OK. [Rapport et limites](docs/qa_subsynth_011_012.md). QA appareil/audio differee (021).
- [x] 012 — UX harmonique ADD adaptee aux 64 rangs SUB, magnitude/largeur, Overtones complet, preview natif, Clear et clipboard isole ; proposition validee par Mick le 8 novembre avec knobs/popup pour les enums. [Preuves et limites](docs/qa_subsynth_011_012.md).

Cloture de la serie SUBsynth 010–012 acceptee par Mick le 8 novembre 2026, apres les iterations UX. [Bilan final et limites](docs/qa_subsynth_011_012.md). PADsynth 013–015 a été testé sur Android. La persistance transverse 020 est validée et la campagne audio/appareil 021 reste ouverte.

- [x] 013 — parametres de jeu PAD complets ; [rapport, tests ADB et limites](docs/qa_padsynth_013_015.md).
- [x] 014 — profil, positions, oscillateur et resonance PAD ; [rapport, tests ADB et limites](docs/qa_padsynth_013_015.md).
- [x] 015 — qualite et regeneration PAD asynchrone avec Apply/annulation ; [rapport, tests ADB et limites](docs/qa_padsynth_013_015.md).

Iteration UX PAD : Amp / PAD / Frequency / Filter ; Spectrum puis Quality dans PAD, sans sous-onglets ; Oscillator/Resonance/Overtones/Profile en cartes graphiques compactes apres les trois knobs Spectrum. Apply commun colore/clignotant a droite de l’entete PAD ; fonds harmonises. 32 tests JVM et parcours Compose Nokia passes ; Pixel conserve pendant les essais de Mick. [Details](docs/qa_padsynth_013_015.md#regroupement-des-parametres-pad--8-novembre-2026).
- [x] 016 — Contrat et éditeur de slot communs Part/Insert/System, Off, type/preset/bypass Part/reset/clipboard ; [rapport et limites](docs/qa_fx_016_018.md).
- [x] 017 — Six effets courants, contrôles/presets natifs, modes et temps/tempo ; [mapping](docs/fx_parameter_contract.md) et [vérifications](docs/qa_fx_016_018.md).
- [x] 018 — EQ huit bandes/courbe native, Dynamic Filter/Formant, Sympathetic/Reverse complets dans le prototype ; [rapport](docs/qa_fx_016_018.md). Ajustements sur pièce et écoute comparative 021 conservés.
- [x] 019 — Routages FX Part / Kit, Insert et System. Essais fonctionnels validés par Mick. [Bilan](docs/qa_fx_016_018.md#validation-utilisateur-des-routages-fx).
- [x] 020 — Contrats et persistance XIZ/XMZ SUB, PAD et FX validés sur émulateur Android. [Rapport des tests](docs/qa_persistence_sub_pad_fx.md).
- [ ] [021 — Validation finale audio/appareil ADD, SUB, PAD et FX](docs/backlog/021_qa_finale_audio_appareil.md) en cours sur Nokia X20. [Mesures, reprise audio corrigée et cas restants](docs/qa_finale_audio_appareil.md).

Chaque lot termine met a jour TASKS.md, TODO.md et l'index, conserve les preuves utiles, retire les references vers son prompt puis supprime ce fichier. Les archives ADD sont des traces, pas de nouveaux chantiers a relancer.

### Navigation principale et performance

- [x] Clôturé le 22 novembre 2026 avec l’accord de Mick. Le glissé joue les notes successives sur les deux claviers et le tap ouvre les menus de knobs. Les tests instrumentés clavier, FX et PAD passent sur émulateur Pixel 8a. L’option de geste reste suivie dans [TODO.md](TODO.md#feature-à-prévoir) et le rendu audio sur appareil au lot 021.

| Surface native | Nature Android | Ecran parent Android | Chemin Android | Etat | Suite logique |
|---|---|---|---|---|---|
| Master / Main window | Ecran | Application | `Main` | **Partiel** | Completer effets, sends, meters, menus et etat global |
| Simple Master window | Ecran alternatif | Application | `Main.Performance` | **Absent** | Decider si Performance remplace ce mode |
| Panel window | Section | `Main` | `/Parts` | **Partiel** | Consolider mixer, VU et selection de partie |
| Virtual Keyboard | Controleur | Variable | `/Keyboard` | **Implemente** | Ajouter mode plein ecran et velocity avancee |
| Bank window / BankView | Ecran | `Main` | `.Presets` | **Partiel** | Favoris, tags, recherche et import/export |
| PresetsUI | Dialogue / actions | Variable | `/PresetActions` | **Partiel** | Copy/paste Voice et modules presents ; valider leur round-trip et completer reset/undo |
| About / Copyright | Ecran | `Main` | `.About` | **Absent** | Ajouter About/Licences GPL Android |
| ConfigUI / Settings | Ecran | `Main` | `.Settings` | **Absent** | Definir le perimetre Settings Android |
| MicrotonalUI | Ecran | `Main` | `.Microtonal` | **Absent** | Porter apres les controles master de base |
| NioUI | Remplacement plateforme | Application | Configuration audio Android | **Hors perimetre initial** | Remplace par Android/Oboe-AAudio |
| MIDI learn / MIDI settings | Ecran | `Main` | `.Midi` | **Hors perimetre initial** | M7 - Android MIDI |

### Editeurs d’instruments et moteurs

| Surface native | Nature Android | Ecran parent Android | Chemin Android | Etat | Suite logique |
|---|---|---|---|---|---|
| PartUI / Instrument Kit | Ecran | `Main.Part` | `.Part[1..16]` | **Partiel** | Stabiliser Kit et activations ADD/SUB/PAD |
| ADnoteUI - Global Parameters | Sections | `Main.Part.Part[1..16].Add` | `/Amplitude`, `/Frequency`, `/Filter` | **Implemente** | Champs et modules branches ; validation finale commune differee |
| ADnoteUI - Voice list | Section / navigation | `Main.Part.Part[1..16].Add` | `/VoiceList` | **Implemente** | Feature validee ; QA etendue dans la campagne finale commune |
| ADnoteUI - Voice Parameters | Ecran | `Main.Part.Part[1..16].Add` | `.Voice[1..8]` | **Implemente** | Champs et clipboard branches ; validation finale commune differee |
| Voice Filter | Section | `Main.Part.Part[1..16].Add.Voice[1..8]` | `/Filter` | **Implemente** | Formant present ; valider valeurs et rendu audible |
| Voice Modulator | Section | `Main.Part.Part[1..16].Add.Voice[1..8]` | `/Modulation` | **Implemente** | QA audio approfondie des modes et routages |
| ADnoteUI - Voice Oscillator | Preview + ecran | `Main.Part.Part[1..16].Add.Voice[1..8]` | `/OscillatorPreview` -> `.Oscillator` | **Implemente** | Validé par Mick le 6 novembre 2026 |
| ADnoteUI - Modulator Oscillator | Preview + ecran | `Main.Part.Part[1..16].Add.Voice[1..8]` | `/Modulation/OscillatorPreview` -> `.ModulatorOscillator` | **Implemente** | Validé par Mick le 6 novembre 2026 |
| OscilGenUI / OscilEditor | Controleur d'ecran | Ecrans Oscillator | `/Parameters`, `/Harmonics`, `/Phases` | **Implemente** | Paramètres avancés, quatre vues natives et actions harmoniques. Validé par Mick le 6 novembre 2026 |
| ResonanceUI | Preview + ecran | `Main.Part.Part[1..16].Add` | `/ResonancePreview` -> `.Resonance` | **Implemente** | Tests utilisateur valides le 1 novembre 2026 |
| EnvelopeUI / EnvelopeFreeEdit | Controleur | Variable | `/Amplitude|Frequency|Filter|Modulation/Envelope` | **Implemente** | ADD/SUB/PAD branches, dont bandwidth SUB ; validation finale commune differee (021) |
| LFOUI | Controleur | Variable | `/Amplitude|Frequency|Filter/LFO` | **Implemente** | ADD/PAD branches ; pas de LFO SUB natif ; validation finale commune differee (021) |
| FilterUI | Section reutilisable | Variable | `/Filter` | **Implemente** | ADD et Formant branches ; extension SUB/PAD/FX suivie dans le backlog |
| SUBnoteUI | Ecran moteur | `Main.Part.Part[1..16]` | `.Sub` | **Implemente** | Lots 010/011/012 : mapping, modules, harmoniques/overtones ; QA finale appareil/audio differee (021) |
| PADnoteUI | Ecran moteur | `Main.Part.Part[1..16]` | `.Pad` | **Implemente** | Lots 010/013/014/015 ; [QA et limites](docs/qa_padsynth_013_015.md), validations transverses 020/021 conservees |

### Effets et outils graphiques

| Surface native | Nature Android | Ecran parent Android | Chemin Android | Etat | Suite logique |
|---|---|---|---|---|---|
| EffUI - Reverb | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Reverb` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Echo | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Echo` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Chorus/Flange | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Chorus` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Phaser | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Phaser` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Alienwah | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Alienwah` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Distortion/Overdrive | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Distortion` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - EQ | Section + controleur | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Eq` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Dynamic Filter | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/DynamicFilter` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Sympathetic strings | Section FX | `Main.Part.Part[1..16].Fx` | `/Fx[1..3]/Sympathetic` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| EffUI - Reverse | Section FX | Main / Part selon scope | `/Fx/Reverse` | **Implemente** | Prototype 016–018 ; Part/Insert/System, [rapport et limites](docs/qa_fx_016_018.md) ; routages 019 et QA 021 ouverts |
| Formant Filter window | Editeur integre | Ecran Filter concerne | `/Formant` | **Implemente** | Voyelles, formants et sequence presents ; QA audio et gestes restante |
| PAD harmonic profile / overtone graph | Controleur graphique | `Main.Part.Part[1..16].Pad` | `/Profile`, `/Spectrum` | **Implemente** | Lot 014 : profil/positions natifs, sous-ecrans avec preview reduite au scroll ; [QA](docs/qa_padsynth_013_015.md) |

### Avancement et priorites UI


Priorites suivantes :

1. Exécuter la validation finale audio et appareil ADD, SUB, PAD et FX (021).
2. Reprendre les autres sujets M5 : adaptations ecrans, Settings, About/Licences, microtonalite et banques. MIDI reste reporte a M7.

### M6 - Presets historiques (compatibilite)
- [ ] Inventorier formats historiques supportes upstream
- [ ] Porter parsing/serialization necessaires
- [ ] Import via SAF (Storage Access Framework)
- [ ] Export presets/banks
- [ ] Gestion compat/migration + messages d’erreur
- [ ] Corpus de tests de presets

### M7 - MIDI Android
- [x] Intégrer l'entrée MIDI 1.0 via Android MIDI et sélectionner un port dans Settings.
- [x] Recevoir les notes avec vélocité, la modulation, le sustain et le pitch bend.
- [x] Vérifier le port MIDI virtuel sur émulateur Android 16 Ko. Signal audio mesuré, modulation, sustain et pitch bend reçus. Le passage sur Off relâche les contrôles actifs.
- [ ] Qualifier les contrôleurs USB et BLE physiques, avec débranchement et reconnexion.
- [ ] Mapper le changement de programme et la sélection de banque.
- [ ] Tests latence / notes bloquees
- [ ] [022 — Pilotage de Zyn depuis HarmonyX](docs/backlog/022_harmonyx_zyn.md)

### M8 - Portage fonctionnel avance / parite
- [x] Completer SUB/PAD : lots 010 a 015 ; [bilan PAD et limites 020/021](docs/qa_padsynth_013_015.md)
- [ ] Remplacer le shim `fftw3f` temporaire par une solution FFT production (FFTW Android buildable ou alternative compatible)
- [x] Tenter integration `FFTW3F_NATIVE` via `third_party/fftw3` et documenter le blocage actuel (vendor incomplet: codelets generes manquants, symboles `solvtab_*` au link)
- [x] Preparer un switch CMake pour selectionner le backend FFT (shim actuel vs futur backend prod)
- [ ] Completer FX Part/Insert/System et routages : [lots 016 a 019](docs/backlog/README.md)
- [ ] Banque/favoris/recherche/tags
- [ ] Export audio offline (optionnel)
- [ ] Documenter ecarts restants vs desktop

### M9 - Performance, QA, release
- [ ] Profiling CPU/memoire multi-appareils
- [ ] Optimisations (buffers, NEON si utile, allocations)
- [ ] Mesurer et reduire la latence "premiere note" apres chargement de preset (ex: `Supersaw` ~300-400ms observes en debug)
- [ ] Tests stress (polyphonie, presets, lifecycle)
- [ ] Stabilisation crashes / logs
- [ ] CI Android + builds beta/release
- [ ] Definir matrice ABI release (ex: `arm64-v8a` obligatoire, `x86_64` dev/emulateur, `armeabi-v7a`/`x86` selon besoin)
- [ ] Checklist de publication
- [ ] Pour l'alpha experimentale Play, ajouter la mention d'engagement a respecter les regles pour les contenus familiaux si applicable
- [ ] Pour l'alpha experimentale Play, exposer les licences et un lien vers le code source correspondant
- [ ] Ajouter un ecran `About / Licences` dans l'app avec notice GPL adaptee Android (copyright, absence de garantie, lien vers licence et code source), au lieu de reprendre tel quel le bloc interactif type `show w` / `show c`
- [ ] Definir strategie audio release: conserver AAudio direct ou migrer vers Oboe apres profiling/stress tests

## Tests transverses (a maintenir)
- [ ] Start/stop audio repete sans crash
- [ ] Reprise apres pause/resume Android
- [ ] JNI robuste aux parametres invalides
- [ ] Chargement preset invalide sans crash
- [ ] Rotation ecran sans perte d’etat critique
- [ ] Bench CPU/polyphonie sur appareils de test
- [ ] Mesurer la latence entre `noteOn` et emission audible apres chargement de preset (first-note warmup), logguer les presets lents
- [ ] Verifier compatibilite page size 16 KB pour toutes les libs natives (`arm64-v8a`, `x86_64`) avant publication
- [ ] Verifier absence de notes fantomes / accumulation d'effets apres changements repetes de presets (tester `All Notes Off` + `Panic`)
- [ ] Exercer les stress tests manuels debug (note burst / reload preset) et analyser `aaudioErrCb`, `aaudioXruns`, recoveries

## Definition de Done par etape
- Build reproducible
- Demo manuelle documentee
- Risques / limites connus documentes
- TODOs de l’etape suivante clairement listes

## Publication / Licence (GPL)
- [ ] Verifier et documenter precisement les licences de tous les composants embarques (`third_party/zynaddsubfx`, `rtosc`, `mxml`, FFT de production, etc.)
- [ ] Ajouter une mention explicite de `FFTW3` (GPL v2) dans les notices tierces de release, meme si deja transitivement utilise via Zyn
- [ ] Ajouter une notice tierce explicite pour `Mini-XML (mxml)` (Apache 2.0 + exception GPL/LGPL) avec `LICENSE` + `NOTICE`
- [ ] Ajouter une notice tierce explicite pour `rtosc` (licence type MIT) dans la doc de distribution
- [ ] Ajouter une notice tierce explicite pour `tlsf` (BSD) dans la doc de distribution
- [ ] Produire un fichier unique `THIRD_PARTY_NOTICES` (ou `LICENSES.md`) listant composant, licence, source et texte applicable
- [ ] Definir la strategie de publication du fork Android (repo public + instructions de build + notices de licence)
- [ ] Documenter les etapes GitHub pour publier la "source correspondante complete" (option repo vendored complet recommandee, option patch-only reproductible)
- [ ] Documenter le "minimum publiable" pour distribution binaire (source correspondante + patches + scripts/build files + notices)
- [ ] Decider explicitement le perimetre proprietaire vs open-source AVANT refonte UX majeure (si GUI proprietaire souhaitee, evaluer une separation technique/licence reelle)
- [ ] Ajouter un fichier `docs/porting/LICENSE_DISTRIBUTION_NOTES.md` (obligations GPL, attribution, offre de source, checklist release)
- [ ] Verifier la compatibilite de la strategie retenue avec la distribution Android (APK/AAB) avant publication
