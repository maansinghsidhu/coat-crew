# Privacy Policy — CoatCrew

**Effective Date:** December 28, 2026  
**Publisher:** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**Contact:** `maanindersinghsidhu@gmail.com`

## 1. Local-First & Offline Operation
CoatCrew stores your painting bids, room measurements, substrate settings, and custom SKU presets locally on your device using Room and Jetpack DataStore. No account or internet connection is required for the core takeoff calculator, CSV tint-list export, or job timer.

## 2. Optional Cloud Sync & AI Features (Pro)
- **Optional Google Sign-In & Cloud Sync:** If you choose to sign in with Google in Settings, your bids and presets are synced exclusively under your private user record in our tenant-isolated Cloud Firestore database (`coat-crew` on Firebase project `fleet-04-maani`).
- **AI Photo Prep Assessor:** When you select a photo via Android's zero-permission Photo Picker for Pro AI inspection, the scaled image is sent securely to Firebase AI Logic (`gemini-2.5-flash`) solely to return structured coat and prep estimates. CoatCrew never reads your photo library in the background.
- **Google Play Billing:** Subscriptions and lifetime unlocks are processed directly by Google Play. CoatCrew does not collect or store payment card numbers.

## 3. Permissions & Data Deletion
CoatCrew requests zero dangerous runtime permissions (no background location, no contacts, no camera permission). You can delete local bids anytime in Saved Bids, sign out in Settings, or email `maanindersinghsidhu@gmail.com` to request cloud record deletion.
