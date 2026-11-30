# 🌯 Kebab Clicker

<p align="center">
  <strong>Build your own kebab empire!</strong>
  <br>
  A native Android clicker game where every tap brings you closer to becoming the ultimate kebab tycoon.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?logo=android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?logo=kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-blue" />
  <img src="https://img.shields.io/badge/Version-0.1.0%20beta-orange?" />
  <img src="https://img.shields.io/badge/Status-In%20Development-yellow" />
  <img src="https://img.shields.io/badge/License-Proprietary-red" />
</p>

---

## 📖 About the Game

**Kebab Clicker** is an incremental clicker game for Android where your goal is to build the biggest kebab empire possible.

Start with a single kebab, earn points by clicking, purchase upgrades, hire restaurant employees, unlock new mechanics and become a true kebab millionaire!

The game combines classic clicker gameplay with progression systems, special events, achievements, collectible skins and much more.

The project is developed as a **native Android application**, not an Electron application or a website wrapped inside an APK.

---

## ✨ Features

### 🌯 Core Gameplay
- Click kebabs to earn points.
- Increase your clicking power.
- Unlock passive income.
- Watch your kebab empire grow.
- Collect special bonus kebabs.
- Discover random legendary rewards.

### ⚡ Upgrade System
Purchase upgrades to improve your production.

Features include:
- Multiple upgrade levels.
- Increasing upgrade prices.
- Automatic point generation.
- Improved clicking power.
- Progression-based upgrades.

### 🔄 Rebirth System
Start your progression again and earn permanent progression benefits.

- Reset your regular progress.
- Earn Rebirth Points.
- Improve your long-term progression.
- Unlock additional progression opportunities.

### ⭐ Prestige System
Take your progression even further!

- Exchange your Rebirth progression for Prestige.
- Gain permanent production multipliers.
- Build stronger future runs.

### 🏪 Restaurant System
Build your own kebab restaurant!

- Unlock the restaurant.
- Purchase different restaurant employees.
- Increase passive production.
- Upgrade your restaurant economy.
- Generate additional points automatically.

### 🏆 Achievement System

Complete challenges and earn rewards.

Examples include:
- First Click.
- 100 Clicks.
- 1,000 Clicks.
- Golden Kebab.
- Legendary Kebab.
- Rebirth Master.
- Prestige.
- Restaurant Unlock.
- Upgrade Master.
- Millionaire.

Achievements track your progress and reward you with additional points.

### 🎪 Weekly Events

Special events rotate throughout the week.

Currently implemented events:

| Event | Schedule | Special Bonus |
|---|---|---|
| 🌟 Kebab Festival | Monday – Wednesday | Increased Golden Kebab spawn chance |
| 🏃 Kebab Marathon | Wednesday – Friday | Double clicking power |
| 🍔 Weekend of Flavors | Saturday – Sunday | Triple restaurant chef production |

Each event features:
- Special bonuses.
- Event currency.
- Exclusive shop items.
- Event-specific skins.
- Temporary boosts.

### 🎃 Halloween Event

A special Halloween-themed gameplay system.

Features:
- Halloween collectibles.
- Ghost encounters.
- Special Halloween kebabs.
- Halloween quests.
- Exclusive skins.
- Halloween shop.
- Special boosts.
- A Halloween boss.
- Exclusive rewards.

### 👹 Boss Battles

Encounter the Scary Kebab Boss!

- Attack the boss.
- Reduce its health.
- Complete Halloween challenges.
- Earn rewards for defeating it.

### 🌟 Special Kebabs

Discover special kebabs during gameplay.

**Golden Kebab**
- Appears randomly.
- Can be collected for bonus points.
- Has increased spawn chances during certain events.

**Legendary Kebab**
- Rare special collectible.
- Provides a significant point reward.

### 🎨 Skins

Customize the appearance of your kebab.

Available skins include:
- Classic Kebab.
- Festival Kebab.
- Marathon Kebab.
- Weekend Kebab.
- Pumpkin Kebab.
- Ghost Kebab.
- Vampire Kebab.

### 🎟️ Redeem Codes

Use special codes to unlock rewards.

The game includes:
- Reward codes.
- Bonus points.
- Temporary boosts.
- Rebirth rewards.
- Halloween-exclusive codes.

Each code can only be redeemed once.

### 📊 Statistics

Track your progress with gameplay statistics, including:
- Total clicks.
- Total points earned.
- Total playtime.
- Rebirth count.
- Upgrades purchased.

### 💾 Save System

Your game progress is stored locally using Android DataStore.

Saved information includes:
- Current points.
- Upgrade levels.
- Restaurant progression.
- Rebirth and Prestige progression.
- Achievements.
- Unlocked skins.
- Redeemed codes.
- Active boosts.
- Event-related progress.

The game automatically saves your progress during gameplay.

### 🔊 Audio & Settings

Customize your gameplay experience.

Available settings:
- Sound effects toggle.
- Background music toggle.
- Sound volume.
- Music volume.
- Vibration toggle.
- Reset game progress.

---

## 🛠️ Technology Stack

Kebab Clicker is developed using modern Android technologies.

| Technology | Purpose |
|---|---|
| Kotlin | Main programming language |
| Jetpack Compose | Native user interface |
| Material 3 | UI components and styling |
| Android SDK | Android platform integration |
| Gradle | Build system |
| Navigation Compose | Screen navigation |
| ViewModel | Game state management |
| Kotlin Coroutines | Asynchronous operations |
| DataStore | Local save system |
| Kotlin Serialization | Game state serialization |

### Architecture

The project uses a modular structure to keep the code organized.

```text
KebabClicker/
│
├── app/
│   └── src/
│       └── main/
│           ├── java/com/kebabclicker/app/
│           │   │
│           │   ├── audio/
│           │   │   └── GameAudio.kt
│           │   │
│           │   ├── data/
│           │   │   ├── GameRepository.kt
│           │   │   └── Settings.kt
│           │   │
│           │   ├── game/
│           │   │   ├── GameLogic.kt
│           │   │   └── GameViewModel.kt
│           │   │
│           │   ├── model/
│           │   │   ├── Defs.kt
│           │   │   └── GameState.kt
│           │   │
│           │   ├── navigation/
│           │   │   └── Navigation.kt
│           │   │
│           │   ├── ui/
│           │   │   ├── components/
│           │   │   ├── screens/
│           │   │   └── theme/
│           │   │
│           │   ├── KebabApp.kt
│           │   └── MainActivity.kt
│           │
│           └── res/
│
├── original-web/
│   ├── index.html
│   ├── styles.css
│   └── script.js
│
├── gradle/
│
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

The `original-web` directory contains the original browser-game implementation.

---

## 📱 Android Requirements

| Requirement | Configuration |
|---|---|
| Platform | Android |
| Minimum Android SDK | 26 |
| Compile SDK | 35 |
| Target SDK | 35 |
| Java Compatibility | Java 17 |
| Kotlin | 2.0.21 |
| Application ID | `com.kebabclicker.app` |
| Current Version | 0.1.0 BETA |

---

## 🚀 Building the Project

Want to build Kebab Clicker yourself?

### Requirements

Install:
- Android Studio.
- Android SDK.
- JDK 17.
- Git.

### 1. Clone the Repository

```bash
git clone https://github.com/N0xifyy/KebabClicker.git
```

### 2. Open the Project

Open the cloned `KebabClicker` directory in Android Studio.

Wait for Gradle synchronization to finish.

### 3. Build the APK

On Windows:

```bash
gradlew.bat assembleDebug
```

On Linux/macOS:

```bash
./gradlew assembleDebug
```

### 4. Find Your APK

After a successful build, the APK will be located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it on your Android device and start playing!

---

## 🗺️ Development Roadmap

The following are potential future improvements, not claims about currently implemented functionality.

- [✓] Complete English localization.
- [✓] Additional seasonal events.
- [✓] Christmas event and exclusive Christmas rewards.
- [ ] More upgrades and restaurant buildings.
- [ ] Additional achievements.
- [ ] More collectible kebab skins.
- [ ] Expanded event progression.
- [ ] GitHub Releases update checker.
- [ ] Improved statistics.
- [ ] Google Sign-In integration.
- [ ] Google Play Games integration.
- [ ] Cloud save synchronization.
- [ ] Additional gameplay balancing.
- [ ] More animations and visual effects.

---

## 🤝 Contributing

Contributions, suggestions and bug reports are welcome!

If you find a bug or have an idea for a new feature:

1. Open an issue.
2. Describe the problem or suggestion.
3. Include screenshots or logs when relevant.
4. Wait for feedback before starting major changes.

Please avoid submitting unrelated changes or modifications that remove existing gameplay features.

---

## 🐛 Bug Reports

Found something broken?

When reporting a bug, please include:

- Android version.
- Device model.
- Game version.
- Description of the issue.
- Steps to reproduce it.
- Screenshots or logs if available.

---

## 👨‍💻 Developer

**Kebab Clicker**

Created by **N0xifyy**

A project focused on creating a fun and constantly evolving native Android clicker game.

---

## 📜 License

All rights reserved.

Unless explicitly stated otherwise, the source code, game assets, graphics, branding and other original project materials may not be redistributed, modified or used commercially without permission from the project owner.

---

<p align="center">
  <strong>🌯 Thanks for playing Kebab Clicker!</strong>
  <br>
  <i>Click. Upgrade. Rebirth. Build your kebab empire.</i>
</p>
