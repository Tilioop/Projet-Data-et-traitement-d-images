# Projet-Data-et-traitement-d-images
## À propos
 
Ce projet implémente un **système de reconnaissance faciale** en Java basé sur l'**Analyse en Composantes Principales (ACP)** et la méthode des **eigenfaces**. À partir d'une image de visage inconnue, le système identifie automatiquement la personne correspondante parmi une base de référence.
 
L'approche est purement mathématique, sans deep learning ni GPU, et repose sur des notions d'algèbre linéaire telles que les matrices de covariance, les valeurs propres et la projection vectorielle. Les images sont prétraitées (conversion en niveaux de gris, redimensionnement), projetées dans un sous-espace réduit d'eigenfaces, puis comparées par distance euclidienne.
 
Le projet a été réalisé par une équipe de 5 étudiants de CY Tech (ING1), combinant formalisation mathématique et conception logicielle. L'interface, conçue selon la charte graphique de CY Tech, permet à l'utilisateur déposer une image pour obtenir l'identité la plus probable accompagnée d'un score de similarité.

1. introduction sur le contexte du projet

2. les membres du grp et qui fait quoi

3. les versions de java et javafx utiliser, et mentionne que les packages de javafx sont disponnibles dans le fichier ressources ...

4. Penser à ajouter la librairie EJML en ajoutant tous les fichiers .jar présents dans le dossier "LibrairieEJML" dans le BuildPath du projet

5. la base test1 contient 600 images, dont 150 ne sont pas presentes dans la dataset1.
   la base test0 contient 30 images, dont 12 ne sont pas presentes dans la dataset0.
6. le stockage des datasets est faits sur google drive, lien:https://drive.google.com/drive/folders/1ZGjdPFpfnsb8Jvu34qn6uWfKX1Cj2Oy_?usp=sharing
