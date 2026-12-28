# CoatCrew (`coat-crew`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #63 of 150 (Wave 3 · Position #3/30)
- **Package ID:** `com.northfield.coatcrew`
- **Google Play Title (`<= 30` chars):** `CoatCrew: Paint Bid Estimator`
- **Cluster & Pillar:** `A2` — Civil, Exterior, Concrete, Framing, Roofing & Landscape Contractors (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **92/100**
- **Firebase Blaze Project:** `fleet-04-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `coat-crew-wfjd9`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `coat-crew`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#coat-crew`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Paint gallon, primer, prep-tier & crew labor bid builder for pros.
- **Competitor Gap Verified:** Play Store paint estimators are plagued by generic fixed-coverage assumptions (ignoring raw drywall vs rough siding porosity and 1st-vs-2nd coat coverage differences), rigid ugly PDF layouts with clipped logos, and aggressive paywalls triggered right at the client's kitchen table. CoatCrew delivers multi-coat substrate physics, crew-hour labor pricing, and clean client proposals offline.
- **Primary ASO Keyword:** `paint estimator app`
- **Secondary ASO Keywords:** `house painting bid builder`, `paint gallon calculator`, `painting contractor quote`, `interior paint takeoff`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Room-Deck Swipe Carousel & Bid Dock**
- **Design Archetype:** Studio Swatch & Margin Sheet
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F8F8F6` · Dark Surface: `#15171C`
  - Primary Accent: `#1E88E5` · Secondary Accent: `#F4B400`
- **Typography Pairing:** Outfit + JetBrains Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Room Wall-Unfold & Coat Layer Canvas letting contractors tap individual walls, ceilings, doors, and trim to toggle primer/finish coats with live 1-gal/5-gal bucket fill gauges
- **Native Android Superpower:** Persistent Notification Job-Timer allowing painters to start/pause prep vs spray room timers from the lockscreen to calibrate real crew sq-ft/hr rates, paired with a Glance Bid Widget
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Calculates interior walls, ceilings, baseboards, doors, and window trim plus exterior clapboard, stucco, and brick siding areas with automatic opening deductions; applies substrate porosity factors and separate 1st-coat (350-400 sq ft/gal) vs 2nd/3rd-coat (400-450 sq ft/gal) spread rates; adjusts brush/roll (+5%) vs airless spray (+18%) waste; separates primer vs finish sheen gallons; and calculates crew labor hours by prep tier (light sand, scrape/caulk, full prime) with overhead/margin pricing.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline multi-room & exterior painting gallon, primer, and crew labor bid calculator with zero login or ads
- Interactive Room Unfold Diagram to toggle wall, ceiling, trim, and door coat counts independently
- Substrate porosity & brush/roll vs airless sprayer waste multipliers for accurate gallon orders
- Instant plain-text & CSV paint store tint-list and room summary export

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`coatcrew_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`coatcrew_pro_yearly`): `$34.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`coatcrew_pro_lifetime`): `$59.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) room/siding photo prep-complexity & surface takeoff analyzer via Photo Picker
- Multi-device cloud sync & team bid backup via Firebase Auth (Google Sign-In + Identity Platform) and Named Cloud Firestore DB
- Branded client-ready PDF painting proposal with room-by-room sheen schedule, warranty terms, and option tiers
- Saved bid history margin analytics, custom Sherwin/Benjamin Moore product spread-rate presets, and labor rate matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal Room & Siding Prep Assessor via Firebase AI Logic (gemini-2.5-flash): pick photos of interior rooms or exterior facades via Photo Picker to detect trim density, vaulted ceilings, peeling/chalking prep severity, and approximate door/window deductions into structured coat/labor JSON bids.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`users/{uid}/painting_bids`, `users/{uid}/painting_bids/{bidId}/surfaces`, `users/{uid}/paint_sku_presets`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `e2e-feature-qa`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-interior-room-coat-bid.yaml`
- `.maestro/02-exterior-siding-primer-calc.yaml`
- `.maestro/03-pro-pdf-paint-proposal.yaml`
