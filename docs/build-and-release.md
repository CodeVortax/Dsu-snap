# Build and release (for agents)

Dsu Snap is an Android app. **Never build on a phone or a local workstation** — every build runs in GitHub Actions on `ubuntu-latest`. Local Gradle runs on Termux are slow and have previously had to be killed; treat them as forbidden unless the user explicitly asks.

- CI workflow: [`.github/workflows/android.yml`](../.github/workflows/android.yml) — tests, builds, signs, attests, uploads artifacts.
- Release workflow: [`.github/workflows/release.yml`](../.github/workflows/release.yml) — same build, then publishes a GitHub Release on a `v*` tag.
- Verification details for consumers: [releases.md](releases.md).

## When to trigger a build

| Situation | Action |
| --- | --- |
| Source change that could break compilation or tests | Push to `master`; `android.yml` runs on every push. |
| Debug/unsigned APK only, want it now | `gh workflow run android.yml --repo CodeVortax/Dsu-snap --ref master` |
| User asks for a version bump or a downloadable APK | Follow [Bump the version](#bump-the-version), then push the `v*` tag. |
| Docs-only change | No build needed; CI will run anyway, that is fine. |

Do not trigger a release for work-in-progress code: `release.yml` publishes a GitHub Release for every `v*` tag, and published releases cannot be overwritten (the workflow refuses to re-upload to a non-draft release).

## Run a build and read the result

```sh
# push a build (this is what "do a build" means)
git push origin master

# watch it
gh run list --repo CodeVortax/Dsu-snap --limit 5
gh run watch <run-id> --repo CodeVortax/Dsu-snap

# logs of the failing step
gh run view <run-id> --repo CodeVortax/Dsu-snap --log-failed

# grab the APK when it is green
gh run download <run-id> --repo CodeVortax/Dsu-snap --name outputs-apk-release --dir dist
```

Artifact names: `outputs-apk-release` (android.yml), `dsu-snap-signed-apk` and `dsu-snap-release` (release.yml). The APK is `app-release.apk`, built signed when the signing secrets exist, otherwise `app-release-unsigned.apk`.

CI runs `./gradlew :app:testDebugUnitTest` before assembling, so a green run means the JVM unit tests passed too.

## Bump the version

Two values live in [`app/build.gradle.kts`](../app/build.gradle.kts) (`defaultConfig`):

```kotlin
this.versionCode = 27
this.versionName = "1.3.2"
```

Rules:

1. `versionCode` must strictly increase — Android refuses to install an APK over one with an equal or higher code. It is an integer, never a decimal.
2. `versionName` is user-visible and free-form (`1.4.0`, `1.4.0-beta.1`), but it must match the release tag.
3. Bump both in the same commit, plus the changelog entry. Bumping only one is a bug.

For Dsu Extended → Dsu Snap the fork restarted the line at `versionName = "1.3.2"` / `versionCode = 27`; the next release would be `versionName = "1.4.0"`, `versionCode = 28`.

Release procedure:

```sh
# 1. bump app/build.gradle.kts and commit
git commit -am "release: v1.4.0 (versionCode 28)"

# 2. tag must match versionName exactly, prefixed with v
git tag -a v1.4.0 -m "Dsu Snap v1.4.0"

# 3. push the commit first, then the tag (the tag triggers release.yml)
git push origin master
git push origin v1.4.0

# 4. the release is created as a draft: review, then publish
gh release view v1.4.0 --repo CodeVortax/Dsu-snap
gh release edit v1.4.0 --repo CodeVortax/Dsu-snap --draft=false
```

`release.yml` also accepts `workflow_dispatch` with `tag_name`, `publish`, and `draft` inputs when a tag already exists but the publish step failed.

## Signing secrets

The release APK is signed with the maintainer's keystore, supplied to Actions as four repository secrets on `CodeVortax/Dsu-snap`:

| Secret | Contents |
| --- | --- |
| `KEYSTORE_BASE64` | The `.jks` file, base64-encoded on a single line. |
| `SIGNING_STORE_PASSWORD` | Keystore password. |
| `SIGNING_KEY_ALIAS` | Key alias inside the keystore. |
| `SIGNING_KEY_PASSWORD` | Key password. |

They are consumed as `SIGNING_KEYSTORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, and `SIGNING_KEY_PASSWORD` by the Gradle signing config; the workflow decodes `KEYSTORE_BASE64` into `.sign/release.jks` for the job and deletes it on exit.

Both workflows verify the built APK's signer against the expected certificate digest and fail the run on a mismatch. The expected digest is `34857ca5fa3fcadb5b51e0221bbbf31926d9d32958742e663d9954d4cc757e73` (SHA-256, alias `focus`), hardcoded in `android.yml`, `release.yml`, and as the `AUTHOR_SIGN_DIGEST` default in `app/build.gradle.kts`. **If the keystore is ever replaced, update all three.**

To (re)create the secrets from a keystore — values are piped, never echoed, so they stay out of shell history and logs:

```sh
base64 -w0 release.jks | gh secret set KEYSTORE_BASE64 --repo CodeVortax/Dsu-snap
printf '%s' "$STORE_PASSWORD" | gh secret set SIGNING_STORE_PASSWORD --repo CodeVortax/Dsu-snap
printf '%s' "$KEY_ALIAS"      | gh secret set SIGNING_KEY_ALIAS --repo CodeVortax/Dsu-snap
printf '%s' "$KEY_PASSWORD"   | gh secret set SIGNING_KEY_PASSWORD --repo CodeVortax/Dsu-snap

gh secret list --repo CodeVortax/Dsu-snap
```

Read the certificate digest of an existing keystore with:

```sh
keytool -list -v -keystore release.jks -alias <alias> -storepass "$STORE_PASSWORD" | grep SHA256
```

Treat the keystore, the passwords, and the base64 blob as secrets: never commit them, never paste them into an issue, a logs attachment, or a PR body. Losing the keystore means future releases cannot install over existing ones — back it up off-device.

## Constraints

- JDK 21, Android SDK Platform 37 / Build Tools 37.0.0. CI installs them; do not lower `compileSdk` to fix a local build.
- `applicationId` is `com.dsu.snap` — different from upstream `com.dsu.extended`, so Dsu Snap installs alongside upstream but cannot upgrade it.
- Never commit `local.properties`, `.sign/`, or `keystore.properties`.
