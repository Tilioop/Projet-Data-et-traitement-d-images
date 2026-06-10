# Projet Data et Traitement d'Images

## Description

Ce projet implémente un système de reconnaissance faciale en Java basé sur l'Analyse en Composantes Principales (ACP) et la méthode des eigenfaces. À partir d'une image de visage inconnue, le système identifie automatiquement la personne correspondante parmi une base de référence.

L'approche est purement mathématique, sans deep learning ni GPU, et repose sur des notions d'algèbre linéaire telles que les matrices de covariance, les valeurs propres et la projection vectorielle. Les images sont prétraitées (conversion en niveaux de gris, redimensionnement), projetées dans un sous-espace réduit d'eigenfaces, puis comparées par distance euclidienne.

Le projet a été réalisé par une équipe de 5 étudiants de CY Tech (ING1), combinant formalisation mathématique et conception logicielle. L'interface, conçue selon la charte graphique de CY Tech, permet à l'utilisateur déposer une image pour obtenir l'identité la plus probable accompagnée d'un score de similarité.

## Points forts

- Reconnaissance par eigenfaces (ACP) sans dépendance à des frameworks ML lourds.
- Outils de préparation des données inclus (`DataSets/rename.py`, `DataSets/original/*`, scripts de redimensionnement et conversion).
- Interface graphique simple avec JavaFX pour démonstrations et tests manuels.

## Structure du dépôt

- `src/` : code source Java (UI + logique de reconnaissance)
- `bin/` : classes compilées et ressources pour exécution
- `DataSets/` : jeux de données et scripts de préparation (`emotions.csv`, `rename.py`, `original/`)
- `resources/` : fichier css
- `app/`, `tools/`, `ui/` : packages et utilitaires (voir arborescence pour détails)
- `Tests/` : jeux de tests et images d'évaluation

## Prérequis

- Java >= 21 installé
- JavaFX SDK 21 (chemin d'exemple : `/opt/javafx-sdk-21.0.7/lib`)
- Python 3 (pour les scripts de préparation, ex. `rename.py`)

## Compilation et exécution

Exécuter le JAR fourni (méthode recommandée)

```bash
# Exécuter le JAR exécutable fourni
java --module-path /chemin/vers/javafx-sdk/lib \
     --add-modules javafx.controls,javafx.fxml \
     -jar Projet_Final_ING1.jar
```
Remplacez `/chemin/vers/javafx-sdk/lib` par le chemin réel du SDK JavaFX sur votre machine.   

Exemple sur Linux : `/opt/javafx-sdk-21.0.7/lib`   
Exemple sur Windows : `C:\javafx-sdk-21.0.7\lib`   
Exemple sur macOS : `/Users/nom/javafx-sdk-21.0.7/lib`   

Si vous souhaitez compiler et lancer depuis les sources (optionnel) :

```bash
# Compiler
export JAVAFX_LIB=/chemin/vers/javafx-sdk/lib

# Compiler
javac --module-path "$JAVAFX_LIB" \
      --add-modules javafx.controls,javafx.fxml \
      -d bin \
      $(find src -name '*.java')

# Copier les ressources
cp resources/style.css bin/

# Lancer
java --module-path "$JAVAFX_LIB" \
     --add-modules javafx.controls,javafx.fxml \
     -cp bin MainUI
```

Note sur Linux

Un warning GDK peut apparaître au lancement :
```bash
Gdk-WARNING: XSetErrorHandler() called with a GDK error trap pushed.
```
C'est un comportement connu de JavaFX sur Linux, sans impact sur le fonctionnement de l'application.   w

## Génération de la javadoc

Pour générer la javadoc :
```bash
javadoc -d docs \
        --module-path "/chemin/vers/javafx-sdk/lib" \
        --add-modules javafx.controls,javafx.fxml \
        -subpackages app:tools \
        -sourcepath src
```
Comme pour l'éxecution, il faut remplacer `/chemin/vers/javafx-sdk/lib` par le chemin réel du SDK JavaFX sur votre machine.  


## Préparation du jeu de données

- `DataSets/rename.py` : script Python pour renommer/normaliser les fichiers d'images.
- `DataSets/Original/*.sh` : scripts shell pour redimensionner et convertir en niveaux de gris (`resize.sh`, `scriptGrayScale.sh`).
- `DataSets/emotions.csv` : métadonnées / labels pour certaines images.

## Tests

Le dossier `Tests/` contient jeux d'images pour vérification manuelle. Pour valider :

- préparer les images d'évaluation dans le format attendu (taille, niveaux de gris),
- exécuter l'interface et charger les images de test,
- vérifier les correspondances retournées et ajuster les paramètres de prétraitement si nécessaire.

## Auteurs

BAZOGE–COVILLE Franck   
DULHOSTE Esteban   
FIKRI Younes   
MACHERET Emma   
PRETO Tilio   
