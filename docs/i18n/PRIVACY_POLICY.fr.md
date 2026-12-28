# Politique de Confidentialité — CoatCrew

**Date d'entrée en vigueur :** 28 décembre 2026  
**Éditeur :** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**Contact :** `maanindersinghsidhu@gmail.com`

## 1. Fonctionnement Local et Hors Ligne
CoatCrew stocke vos devis de peinture, dimensions de pièces, paramètres de substrat et préréglages de peinture localement sur votre appareil à l'aide de Room et Jetpack DataStore. Aucun compte ni connexion Internet n'est requis pour le calculateur principal, l'exportation CSV ou le chronomètre de chantier.

## 2. Synchronisation Cloud et Fonctionnalités IA Optionnelles (Pro)
- **Connexion Google optionnelle :** Si vous choisissez de vous connecter avec Google dans les paramètres, vos devis et préréglages sont synchronisés exclusivement sous votre enregistrement privé dans notre base de données cloud sécurisée Firestore (`coat-crew` sur le projet Firebase `fleet-04-maani`).
- **Évaluateur de Préparation IA par Photo :** Lorsque vous sélectionnez une photo via le sélecteur Android pour une inspection Pro par IA, l'image redimensionnée est envoyée en toute sécurité à Firebase AI Logic (`gemini-2.5-flash`) uniquement pour retourner des estimations structurées de couches et de préparation. CoatCrew ne lit jamais votre galerie en arrière-plan.
- **Google Play Billing :** Les abonnements et déblocages à vie sont traités directement par Google Play. CoatCrew ne collecte ni ne stocke les numéros de carte de paiement.

## 3. Permissions et Suppression des Données
CoatCrew demande zéro permission sensible à l'exécution (pas de localisation en arrière-plan, pas de contacts, pas d'autorisation de caméra). Vous pouvez supprimer des devis locaux à tout moment dans les Devis Enregistrés, vous déconnecter dans les Paramètres ou envoyer un e-mail à `maanindersinghsidhu@gmail.com` pour demander la suppression des enregistrements cloud.