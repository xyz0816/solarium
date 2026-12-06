# SOLARIUM

**A sunlit botanical glass terrarium & Swiss tactile pocket instrument for Solana Seeker — powered by Coingecko API.**

Solarium replaces anxious dark-mode crypto dashboards with a calm, physically reactive native Android instrument that only makes sense on a phone. Built from the official Solana Mobile Kotlin Jetpack Compose + Seeker Connect template (`npx solana-mobile@latest create solarium -t kotlin-compose-minimal`), Solarium turns live Coingecko market depth, historical market eras, and Solana wallet health into living flora, gravity-tilted water, watch-crown haptics, and verifiable Mobile Wallet Adapter seals.

- **Installable Android APK (GitHub Release v2.5.0):** https://github.com/xyz0816/solarium/releases/tag/v2.5.0
- **Demo Video (YouTube):** https://youtu.be/wirlWuTM0Zc
- **Zero-Key-Leak Backend Proxy:** https://solarium-api.jingqi-horror-site.workers.dev
- **Track:** Long Tail Hackathon (Coingecko API × Superteam) — Seeker Mobile Apps

---

## Screenshots (v2.0 Captured Live on Android 15 + Verified Fake Wallet MWA)

| Sanctuary Terrarium | Interactive Specimen Sheet (GT Score + Jupiter) | Explore 51M+ & xStocks | 2013–2026 Chrono Growth | Hardware, MWA Tx & Live Push |
| --- | --- | --- | --- | --- |
| ![Sanctuary](docs/screenshots/01-sanctuary.png) | ![Specimen Sheet](docs/screenshots/02-specimen-sheet.png) | ![Explore](docs/screenshots/03-explore.png) | ![Chrono](docs/screenshots/04-chrono.png) | ![Field](docs/screenshots/05-field-notes.png) |

---

## Why Solarium Only Makes Sense on a Phone

1. **Gravity-Tilted Living Glass Terrarium (`TerrariumInstrumentCanvas.kt`):** Uses Android's native `SensorManager` (`TYPE_ACCELEROMETER`) so tilting your Seeker physically tilts the translucent water surface, refracts glass highlights, and sways living botanical flora. Water height maps directly to your holdings' real Coingecko pool liquidity depth; tokenized stocks (`NVDAx`, `GOOGLx`, `TSLAx`, `MSTRx`) and stablecoins anchor the floor as sculpted mineral stones.
2. **Eyes-Free Pocket Haptics & Acoustic Watch Crown (`HapticAcousticEngine.kt`):** Synthesizes native Android `VibrationEffect` primitives (`PRIMITIVE_TICK`, `PRIMITIVE_QUICK_RISE`, custom multi-pulse waveforms) and soft procedural marimba/wood PCM chimes via `AudioTrack`. Tap the glass dome or shake your phone in your pocket to *feel* live market momentum without staring at red/green candles.
3. **Desk Face-Down Zen Shield (`MotionSensorController.kt`):** Flip your Seeker face-down on your desk (`gravityZ < -8.2 m/s²`) to arm Zen Shield quiet mode.
4. **Tactile Spam-Weed Pruning:** Unindexed or spoofed phishing airdrops detected by Coingecko Analyst API (such as fake `USDC` tokens with `$0.0008` pool liquidity) grow as withered coral thorns on the glass wall. Tap **Prune** to snip them off with crisp shear haptics and restore water clarity.
5. **13-Year Horological Chrono Crown (`2013–2026`):** Scrub the watch crown across real Coingecko `days=max` historical market eras (`SOL`, `BTC`, `JUP`, `PAXG` Gold) — every era clicks under your thumb with watch-crown haptic detents while morphing the terrarium's bloom and daylight mood.
6. **Hold-to-Seal Cryptographic MWA Proof & Native Android Home-Screen Widget:** Press and hold the ceramic seal bar with escalating haptic tension to sign a timestamped Solarium Ecosystem Proof via **Seeker Connect / Mobile Wallet Adapter** (`signMessages`), and pin the native Kotlin **`SolariumWidgetProvider`** right onto your Seeker home screen.

---

## How Coingecko API Is Used

**Zero API keys ship inside the APK or repository.** All requests flow through our lightweight Cloudflare Worker proxy (`https://solarium-api.jingqi-horror-site.workers.dev`, with `COINGECKO_API_KEY` stored exclusively in Cloudflare Worker Secrets):

- `GET /onchain/wallets/{wallet}/balances?networks=solana&per_page=50` *(Analyst exclusive)* — Reads SPL & Token-2022 wallet holdings (including regulated tokenized stocks like `NVDAx`, `GOOGLx`, `TSLAx`, `MSTRx`), detects **Seeker Genesis Token (SGT)** and **`SKR`**, and isolates near-zero-liquidity phishing airdrop weeds.
- `GET /onchain/networks/solana/tokens/multi/{addresses}` & `GET /onchain/networks/solana/tokens/{address}?include=top_pools` — Live USD pricing, 24h momentum, and total pool liquidity depth driving terrarium water height and botanical flora scale.
- `GET /onchain/networks/solana/pools/{pool}/ohlcv/hour?aggregate=4&limit=42` — Real 7-day 4-hour OHLCV arc traced around the upper horological watch bezel.
- `GET /onchain/networks/solana/pools/{pool}/trades` — Live DEX buy vs. sell USD volume ratio driving leaf sway cadence and haptic heartbeat BPM.
- `GET /coins/{id}/market_chart?vs_currency=usd&days=max` — Powers the 2013–2026 Horological Chrono Crown for `SOL`, `BTC`, `JUP`, and `PAXG` (Tokenized Gold).
- `GET /simple/price` — Real-time spot telemetry and 24h changes for the Pocket Pulse heartbeat and Home-Screen Widget.

*Market and on-chain data powered by [Coingecko API](https://www.coingecko.com/en/api/?utm_source=solarium&utm_medium=referral).*

---

## How Solana Mobile Is Used

- **Official Template Foundation:** Scaffolded with `npx solana-mobile@latest create solarium -t kotlin-compose-minimal` (100% pure native Kotlin + Jetpack Compose, zero WebView/PWA wrapping).
- **Seeker Connect & Mobile Wallet Adapter (`MainViewModel.kt`):** Uses `com.solanamobile:seeker-connect:0.2.0` (`MwaSeekerLink`, `SharedPreferencesAuthorizationCache`, `SeekerConnectDialogs`) for seamless wallet connection, session restore, and real cryptographic message signing (`seekerConnect.signMessages(...)`) verified against the official Solana Mobile **Fake Wallet** on Android 15.
- **Digital Asset Links & Seeker dApp Store Readiness:** Hosts `/.well-known/assetlinks.json` and `/favicon.ico` on the companion Worker domain, detects **Seeker Genesis Token (SGT)** & **`SKR`**, and includes a ready-to-publish `publishing/config.yaml` manifest for the Solana dApp Store.

---

## Build & Run Locally

### Prerequisites
- JDK 21 (`JAVA_HOME`)
- Android SDK (API 35+, `ANDROID_HOME` configured in `local.properties`)
- Android device or emulator with [Solana Mobile Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases) (or Phantom / Solflare / Seeker Seed Vault) installed

### Steps

```bash
git clone https://github.com/xyz0816/solarium.git
cd solarium
cp .env.example .env
# Build installable native Android APK
./gradlew assembleDebug
# Install on connected Android device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Privacy

Solarium stores signed seal receipts and pruned spam-mint preferences locally on your device via Android `SharedPreferences`. No private keys ever leave your Solana wallet app.
