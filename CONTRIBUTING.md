# Contributing to Gungun (গুনগুন) Music

Thank you for your interest in contributing to Gungun Music! We welcome contributions from developers, designers, and music enthusiasts worldwide.

---

## 1. Code of Conduct

Please maintain a respectful, welcoming, and inclusive environment for all community members.

---

## 2. Getting Started

1. **Fork the Repository**:
   Fork `https://github.com/OffensiveKrish/GUNGUN` to your GitHub account.
2. **Clone your fork**:
   ```bash
   git clone https://github.com/<your-username>/GUNGUN.git
   cd GUNGUN
   git submodule update --init --recursive
   ```
3. **Create a Feature Branch**:
   ```bash
   git checkout -b feat/your-feature-name
   ```

---

## 3. Development Guidelines

- **Architecture Standards**: Follow Clean Architecture and guidelines documented in [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).
- **String Resources**: Add new English strings to `app/src/main/res/values/gungun_strings.xml`. Do not hardcode strings in Compose files.
- **Testing**: Test your changes on an emulator or physical device before opening a Pull Request:
  ```bash
  ./gradlew :app:assembleFossDebug
  ```

---

## 4. Commit Message Convention

Follow standard Conventional Commits:

- `feat(player): add volume balance controls`
- `fix(lyrics): resolve word-sync offset on high-latency tracks`
- `docs(readme): update build instructions`
- `refactor(network): optimize cipher deobfuscation loop`

---

## 5. Submitting a Pull Request

1. Ensure your branch is rebased on latest `main`.
2. Push your branch to your fork.
3. Open a Pull Request against `OffensiveKrish/GUNGUN:main`.
4. Provide a clear description of the feature or bug fix and include screenshots if UI changes were made.
