<h1><img src="docs/assets/dsu-extended-icon.svg" width="48" height="48" align="absmiddle" alt=""> Dsu Snap</h1>

Dsu Snap is an Android app for installing, inspecting, and managing Generic System Images (GSIs) through Android's Dynamic System Updates (DSU) framework. It supports Root, Shizuku, Dhizuku, and ADB script modes.

> **Fork notice:** This repository, **Dsu Snap** (repo name `Dsu-snap`), is a fork of [**Dsu Extended**](https://github.com/kerneldroid/Dsu-Extended) by [@kerneldroid](https://github.com/kerneldroid) — originally started as a fork of DSU-Sideloader by [@senodroid](https://github.com/senodroid). The upstream project is the source of this codebase; this fork is maintained by [@CodeVortax](https://github.com/CodeVortax). All credit for the original app, design, and features belongs to the upstream authors and contributors listed under [Credits](#credits).

[Upstream releases](https://github.com/kerneldroid/Dsu-Extended/releases/latest) · [Dsu Snap releases](https://github.com/CodeVortax/Dsu-snap/releases) · [Upstream User Wiki](https://github.com/kerneldroid/Dsu-Extended/wiki) · [Upstream source](https://github.com/kerneldroid/Dsu-Extended) · [Verify a release](docs/releases.md) · [Contributors](HELPED.md)

## Get started

1. Install the release APK on a device running Android 10 (API 29) or later with Project Treble and dynamic partitions.
2. Open **Dsu Snap** and grant access to a working folder when prompted.
3. Choose an installation mode (Root, Shizuku / Nightzuku, Dhizuku, or ADB script), select a GSI image (`.img`, `.img.gz`, `.img.xz`, or `.zip`), review the pre-install compatibility report, and start installation.

See the [Upstream User Wiki](https://github.com/kerneldroid/Dsu-Extended/wiki) for privilege mode details, partition management, boot safety, and troubleshooting.

## Features

- **Flexible privilege modes:** Works with Root (built-in `IDynamicSystemService` installer), Shizuku / Nightzuku, Dhizuku, system-app mode, or generated ADB scripts.
- **Pre-install compatibility check:** Reads the image without modifying the device, checks Treble, dynamic partitions, ABI, Android SDK/VNDK cross-version support, and free storage, and reports explicit risks before writing.
- **Partition manager & read-only inspector:** Add, replace, export, or delete DSU backing images and inspect installed GSI partitions (metadata, file tree, and file export) with root access.
- **Safe reboot controls & widget:** Distinguishes one-shot and sticky DSU boot modes, requires double confirmation before sticky reboots, and provides a home-screen widget.
- **GSI-focused diagnostics:** Captures filtered DSU/GSI logcat, kernel (`dmesg`, `last_kmsg`, `pstore`), and session snapshots for faster troubleshooting.

## Screenshots

<details>
<summary>Install, Partitions, Inspector, and Logs</summary>

| Install | Partitions | Inspector | Logs |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/install.webp" width="180" alt="Install screen"> | <img src="docs/images/partitions.webp" width="180" alt="Partitions screen"> | <img src="docs/images/inspector.webp" width="180" alt="Inspector screen"> | <img src="docs/images/logs.webp" width="180" alt="Logs screen"> |

</details>

## Build from source

Use JDK 21 and Android SDK Platform 37. The Gradle wrapper builds the debug APK and runs the JVM unit test suite.

```sh
git clone https://github.com/CodeVortax/Dsu-snap.git
cd Dsu-snap
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Official Dsu Snap APKs are built, signed, tested, and attested by GitHub Actions rather than locally. See [docs/build-and-release.md](docs/build-and-release.md) for triggering a build, bumping the version, and managing the signing secrets.

To build the unmodified upstream code instead, clone [kerneldroid/Dsu-Extended](https://github.com/kerneldroid/Dsu-Extended).

## Contributing

- Use this fork's [Issues](https://github.com/CodeVortax/Dsu-snap/issues) to report a bug or propose an improvement against this fork.
- Bugs and feature requests that affect the original app should go to [upstream issues](https://github.com/kerneldroid/Dsu-Extended/issues).
- See [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.
- Keep `upstream` configured (`git remote add upstream https://github.com/kerneldroid/Dsu-Extended.git`) and rebase on it so changes stay easy to send upstream.

## License

Licensed under the [Apache License 2.0](LICENSE).

## Credits

**Upstream — [Dsu Extended](https://github.com/kerneldroid/Dsu-Extended):**

- **Main Developer:** [@kerneldroid](https://github.com/kerneldroid) — original author and maintainer of Dsu Extended.
- **Original Fork Author:** [@senodroid](https://github.com/senodroid) — author of DSU-Sideloader, which Dsu Extended was forked from.
- **Partition Manager inspiration:** [DSU-Sideloader-Plus](https://github.com/yangFenTuoZi/DSU-Sideloader-Plus) by [@yangFenTuoZi](https://github.com/yangFenTuoZi)
- **Contributors:** [@xiang473535976](https://github.com/xiang473535976), [@sunuazizrahayu](https://github.com/sunuazizrahayu), and everyone in [HELPED.md](HELPED.md)

**This fork — Dsu Snap:**

- **Fork Maintainer:** [@CodeVortax](https://github.com/CodeVortax)
- **Based on:** [kerneldroid/Dsu-Extended](https://github.com/kerneldroid/Dsu-Extended) (upstream, unmodified base)
