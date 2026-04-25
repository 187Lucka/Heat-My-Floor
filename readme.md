# 🏠 Heat My Floor — Projet GLO2004

## 📋 Description

**Heat My Floor** est une application Java développée avec **Swing** (aucune autre librairie externe utilisée) permettant de concevoir et visualiser une pièce rectangulaire ou irrégulière, d'y placer des meubles, de configurer des éléments chauffants et d'exporter la configuration actuelle au format **PNG**.
L'objectif est de fournir une base fonctionnelle pour la modélisation de pièces avant l'intégration de fonctionnalités avancées comme le thermostat.

---

## ✅ Fonctionnalités terminées

* ✅ **Suppression des popups** inutiles.
* ✅ **Création de pièce rectangulaire** (l'utilisateur peut changer la taille à tout moment).
* ✅ **Conversion des tailles** : les dimensions sont désormais exprimées **en pouces** plutôt qu’en pixels.
* ✅ **Zoom dynamique à la souris** : le zoom s’effectue **autour de la position du curseur**, pour une navigation fluide.
* ✅ **Affichage des coordonnées** : lorsqu’on survole un point, ses coordonnées sont affichées dans une zone dédiée.
* ✅ **Modification dynamique des dimensions de la pièce** : les meubles s’adaptent à la nouvelle taille (ex. un meuble centré reste centré).
* ✅ **Aucune dépendance externe** : utilisation exclusive de **Swing**.
* ✅ **Export PNG** : possibilité d’exporter la configuration actuelle de la pièce sous forme d’image.
* ✅ **Undo / Redo** : gestion des actions utilisateur pour revenir en arrière ou rétablir une action.
* ✅ **Éléments chauffants** : définir, afficher, modifier et supprimer des éléments chauffants (forme rectangulaire uniquement).
* ✅ **Ouvrir un projet** : possibilité de charger un projet existant à partir d'un fichier sauvegardé.
* ✅ **Nouveau projet** : création d'un projet vierge avec des paramètres par défaut.
* ✅ **Origine de la pièce (0,0)** : l'origine des coordonnées est fixée en bas à gauche pour une meilleure cohérence avec les conventions graphiques.
* ✅ **Pièce irrégulière** : permettre la création d'une pièce en **plaçant manuellement les points** du polygone dans l'interface.
* ✅ **Éléments chauffants sur pièces irrégulières** : placer des éléments chauffants sur les bords d'un polygone.

---

## 🎯 Utilisation de la fonctionnalité Pièce Irrégulière

### Activation du mode
1. Cliquez sur le bouton **"Pièce Irrégulière"** dans la barre d'outils
2. Une boîte de dialogue apparaîtra avec les instructions

### Création du polygone
1. **Cliquez** sur le panneau de dessin pour placer des points
2. Chaque clic ajoute un nouveau point au polygone
3. Un minimum de **3 points** est requis pour créer une pièce valide
4. Les points sont numérotés et reliés par des lignes

### Édition des points
1. Les points existants apparaissent comme des **cercles bleus**
2. **Cliquez et glissez** un point pour le déplacer
3. Le point sélectionné devient **rouge**
4. Les modifications sont enregistrées dans l'historique (Undo/Redo)

### Finalisation
1. Cliquez à nouveau sur **"Pièce Irrégulière"** pour désactiver le mode
2. Confirmez la finalisation si vous avez au moins 3 points
3. La pièce irrégulière est maintenant créée !

### Contraintes
- Les **meubles** doivent être entièrement **à l'intérieur** du polygone
- Les **éléments chauffants** ne peuvent être placés que sur les bords d'une pièce rectangulaire
- La forme du polygone est **automatiquement fermée** entre le dernier et le premier point

### Sauvegarde
- Les pièces irrégulières sont **sauvegardées** avec tous leurs points
- Le **chargement** d'un projet restaure correctement la forme du polygone

---

## 🚧 Fonctionnalités à implémenter

* ❌ **Thermostat** : ajout d'un élément thermostat configurable.
* ❌ **Nouvelle pièce** : ajout d'une nouvelle pièce dans le projet, avec des dimensions personnalisables.

---

## 🛠️ Technologies utilisées

* **Langage** : Java 21
* **Interface graphique** : Swing

---

## 📦 Export

L’application permet d’**exporter une image PNG** représentant la configuration actuelle de la pièce :

```bash
Export > Fichier PNG
```

---

## 👥 Auteurs

Projet réalisé dans le cadre du cours **GLO-2004 (Conception orientée objet)** à l’Université Laval.
**Équipe 61** — Automne 2025.
