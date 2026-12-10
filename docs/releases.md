# Releases and verification

This repository is a fork of [kerneldroid/Dsu-Extended](https://github.com/kerneldroid/Dsu-Extended), published as **Dsu Snap** and maintained by [@CodeVortax](https://github.com/CodeVortax). Dsu Snap builds are released from this repository and must be verified against `CodeVortax/Dsu-snap`, not upstream:

```sh
gh attestation verify ./app-release.apk \
  --repo CodeVortax/Dsu-snap \
  --signer-workflow CodeVortax/Dsu-snap/.github/workflows/release.yml
```

The fork does **not** share the upstream signing key, so the certificate digest below does not apply to fork builds.

## Upstream (Dsu Extended)

All official Dsu Extended releases are built, tested, signed, and attested in GitHub Actions CI. Open the [upstream GitHub Releases page](https://github.com/kerneldroid/Dsu-Extended/releases) to download upstream release files. Upstream is maintained by [@kerneldroid](https://github.com/kerneldroid) and started as a fork of DSU-Sideloader by [@senodroid](https://github.com/senodroid).

## Dsu Snap (this fork)

Release assets of **Dsu Snap** releases (built by [`release.yml`](../.github/workflows/release.yml)):

| File | What it verifies |
| --- | --- |
| `Dsu-Snap-v<version>.apk` | Android installer signed with the Dsu Snap release key (versioned name). |
| `app-release.apk` | The same build under a stable name; this is what the in-app updater downloads. |
| `SHA256SUMS` | Expected SHA-256 digests of both APK names. |
| `dsu-snap-provenance.sigstore.json` | Sigstore build provenance bundle linking the APK digest to the Dsu Snap release workflow. |

## Verify a downloaded APK

Download `Dsu-Snap-v<version>.apk` (or `app-release.apk`) and `SHA256SUMS` from the same release and verify the checksum:

```sh
sha256sum --check SHA256SUMS
```

To verify build provenance with the [GitHub CLI](https://cli.github.com/) (`gh auth login` required):

```sh
gh attestation verify ./Dsu-Snap-v1.4.0.apk \
  --repo CodeVortax/Dsu-snap \
  --signer-workflow CodeVortax/Dsu-snap/.github/workflows/release.yml
```

To verify offline using the downloaded provenance bundle, add `--bundle ./dsu-snap-provenance.sigstore.json`.

You can also inspect the Android signing certificate with `apksigner verify --print-certs app-release.apk` from Android SDK Build Tools. The expected SHA-256 certificate digest for **upstream** Dsu Extended releases is:

```text
f20611c8371f47af456a81d3682e31955655fec43178bb5d5d6d40778e85878b
```

The expected digest for **Dsu Snap** releases, and how the signing secrets are configured, is documented in [build-and-release.md](build-and-release.md).
