🦊 KitsuneGO

<p align="center">
  <strong>Learn Japanese Smarter. Remember Longer.</strong>
  <br />
  An intelligent Japanese vocabulary learning application powered by Spaced Repetition.
</p><p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" />
</p><p align="center">
  <a href="https://github.com/zimamkhoirulirsad-coder/KitsuneGO">Repository</a> •
  <a href="https://github.com/zimamkhoirulirsad-coder/KitsuneGO/issues">Report Bug</a> •
  <a href="https://github.com/zimamkhoirulirsad-coder/KitsuneGO/issues">Request Feature</a>
</p>---

📖 About KitsuneGO

KitsuneGO is an Android application designed to make learning Japanese vocabulary more effective, structured, and enjoyable.

Inspired by the popular Anki flashcard learning experience and the Japanese learning curriculum Irodori, KitsuneGO combines intelligent flashcards with the SM-2 Spaced Repetition Algorithm to help learners remember Japanese vocabulary over the long term.

Instead of repeatedly reviewing everything, KitsuneGO helps organize learning sessions around what you need to remember most.

Whether you're learning Hiragana, Katakana, Kanji, vocabulary, or Japanese grammar, KitsuneGO aims to provide a more organized learning experience.

✨ Key Features

📚 Smart Flashcards

- Japanese vocabulary flashcards.
- Kanji learning and memorization.
- Kana learning (Hiragana & Katakana).
- Bunpou (Japanese grammar).
- Kotoba (Japanese vocabulary).
- Custom flashcard decks.

🧠 Spaced Repetition System

Powered by the SM-2 algorithm, KitsuneGO schedules flashcard reviews based on your learning progress.

- Intelligent review scheduling.
- Optimized memorization intervals.
- Focus on difficult vocabulary.
- Long-term knowledge retention.

🎯 Custom Decks

Create and organize your own learning materials.

- Build personalized flashcard decks.
- Organize vocabulary by topic.
- Customize your learning experience.

☁️ Firebase Integration

Cloud-powered infrastructure for application services.

- Firebase Authentication.
- Cloud Firestore.
- Firebase App Check.
- Secure application configuration.

🤖 AI Integration

Designed with Firebase AI Logic integration for AI-powered learning capabilities.

---

🛠️ Tech Stack

Technology| Purpose
Kotlin| Primary programming language
Jetpack Compose| Modern Android UI
Material 3| UI components and design
Gradle Kotlin DSL| Build automation
Firebase Authentication| Authentication services
Cloud Firestore| Cloud database
Firebase App Check| Application security
Firebase AI Logic| AI integration
Kotlin Coroutines| Asynchronous operations
KSP| Kotlin symbol processing

---

🚀 Getting Started

Follow these instructions to set up KitsuneGO locally.

Prerequisites

Make sure you have installed:

- Android Studio (latest stable version recommended).
- JDK 11 or compatible Android Studio JDK.
- Android SDK 36.
- Git.
- A Firebase project.

1. Clone Repository

git clone https://github.com/zimamkhoirulirsad-coder/KitsuneGO.git

Navigate into the project:

cd KitsuneGO

2. Configure Firebase

Create a Firebase project through:

https://console.firebase.google.com/

Then:

1. Register an Android application using the project's application ID.
2. Download "google-services.json".
3. Place the file inside the "app/" directory.
4. Enable the Firebase services required by the application.
5. Configure Firebase App Check according to your development environment.

Important: Never commit private credentials, signing keys, or sensitive configuration files to a public repository.

3. Configure Environment

Create a local ".env" file if your local configuration requires it.

The repository includes an ".env.example" template.

cp .env.example .env

KitsuneGO uses Firebase AI Logic with App Check, so a client-side Gemini API key is not required by the provided environment template.

4. Build the Application

On Linux or macOS:

chmod +x gradlew
./gradlew assembleDebug

On Windows:

gradlew.bat assembleDebug

5. Run the Application

Open the project in Android Studio, wait for Gradle synchronization, select an Android device or emulator, and click Run.

---

📂 Project Structure

KitsuneGO/
│
├── app/
│   ├── src/
│   ├── build.gradle.kts
│   └── ...
│
├── gradle/
│   └── ...
│
├── public/
│   └── assets/
│
├── .env.example
├── .gitignore
├── build.gradle.kts
├── firebase.json
├── firebase-blueprint.json
├── firestore.rules
├── firestore.test.js
├── gradle.properties
├── gradlew
├── settings.gradle.kts
└── README.md

---

🗺️ Learning Categories

KitsuneGO is designed around several important areas of Japanese language learning.

Category| Description
Kana| Hiragana and Katakana
Kanji| Japanese characters and meanings
Kotoba| Vocabulary building
Bunpou| Japanese grammar
Custom Decks| Personalized learning materials

---

🧠 Why Spaced Repetition?

Traditional memorization often requires repeatedly studying the same material.

KitsuneGO uses the SM-2 (SuperMemo 2) algorithm to help schedule reviews at progressively longer intervals based on learning performance.

The goal is simple:

Study smarter, reduce unnecessary repetition, and improve long-term retention.

---

🔐 Security

Security is an important part of KitsuneGO.

- Firebase Authentication for authentication services.
- Firebase App Check for application verification.
- Firestore Security Rules for database access control.
- Environment-based configuration for sensitive values.
- Avoid committing API keys, service account credentials, and signing files.

If you discover a security vulnerability, please report it privately rather than publishing sensitive details in an issue.

---

🤝 Contributing

Contributions are welcome!

If you have ideas for improvements, bug fixes, or new learning features, feel free to contribute.

1. Fork this repository.
2. Create a new branch.

git checkout -b feature/your-feature

3. Commit your changes.

git commit -m "feat: add your feature"

4. Push your branch.

git push origin feature/your-feature

5. Open a Pull Request.

Please keep contributions clean, documented, and consistent with the existing project architecture.

---

📌 Roadmap

Potential future improvements:

- [ ] Enhanced learning statistics and progress tracking.
- [ ] Daily learning goals and streaks.
- [ ] JLPT-oriented vocabulary collections.
- [ ] Improved AI-powered learning assistance.
- [ ] Audio pronunciation and listening practice.
- [ ] Offline learning support.
- [ ] Additional flashcard customization.
- [ ] More learning materials based on Irodori.

---

📄 License

No license has currently been specified.

If you intend to distribute KitsuneGO as an open-source project, consider adding an appropriate "LICENSE" file.

---

👨‍💻 Author

KitsuneGO is developed and maintained by:

zimamkhoirulirsad-coder

- GitHub: "@zimamkhoirulirsad-coder" (https://github.com/zimamkhoirulirsad-coder)
- Repository: "KitsuneGO" (https://github.com/zimamkhoirulirsad-coder/KitsuneGO)

---

<p align="center">
  <strong>🦊 KitsuneGO — Make Japanese Learning a Daily Habit.</strong>
  <br />
  Learn • Review • Remember • Improve
</p>
