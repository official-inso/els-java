# Publishing `els-java` to Maven Central

This document walks through the one-time setup required to publish releases
to Maven Central via the [Sonatype Central Portal](https://central.sonatype.com).
Once configured, every git tag `v*.*.*` triggers an automatic release through
`.github/workflows/release.yml`.

## Prerequisites (one-time)

### 1. Sonatype Central Portal account

1. Sign up at <https://central.sonatype.com> (GitHub OAuth works).
2. Verify the namespace `io.github.official-inso` — already done; status
   "Verified" in the **Namespace** tab on the Publishing dashboard.

### 2. GPG signing key

Maven Central requires every artifact to be signed.

```bash
# Generate a new key (RSA 4096, no passphrase via UI prompt)
gpg --full-generate-key

# Inspect the key id
gpg --list-secret-keys --keyid-format=long
#   sec   rsa4096/<KEY_ID> 2026-05-15 [SC]
#         <FINGERPRINT>

# Publish the public part so Maven Central can verify signatures
gpg --keyserver keys.openpgp.org --send-keys <FINGERPRINT>

# Export the *secret* key in ASCII-armored form (single line for GitHub Secret)
gpg --export-secret-keys --armor <FINGERPRINT> | pbcopy
```

### 3. Sonatype user token

In the Central Portal:
1. Click your avatar → **View Account**.
2. **Generate User Token** → save the displayed `username` and `password`.
   They are not the same as your portal login.

### 4. GitHub Actions secrets

In `https://github.com/official-inso/els-java/settings/secrets/actions/new`,
add four secrets:

| Name | Value |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | Sonatype user token *username* |
| `MAVEN_CENTRAL_PASSWORD` | Sonatype user token *password* |
| `SIGNING_KEY` | ASCII-armored GPG private key (the full block, including BEGIN/END lines) |
| `SIGNING_PASSWORD` | GPG key passphrase (empty string is OK if the key has no passphrase) |

## Release flow

1. Bump `version=X.Y.Z` in `gradle.properties` (or change `VERSION_NAME` in
   the workflow input).
2. Commit, push to `main`.
3. Tag the release:

   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```

4. `.github/workflows/release.yml` runs:
   - `./gradlew build` (compile + tests, fails the release if anything is broken).
   - `./gradlew publishAndReleaseToMavenCentral`
     (via the `com.vanniktech.maven.publish` plugin, which signs all
     artifacts, uploads the bundle, polls Sonatype for validation, and
     auto-releases when validation passes).
5. The release appears at
   `https://central.sonatype.com/artifact/io.github.official-inso/els-core/X.Y.Z`
   within ~30 minutes (initial cache propagation can take up to 2 hours).

## Local dry-run

Before tagging, validate the artifacts locally with:

```bash
./gradlew publishToMavenLocal
```

This drops a fully signed bundle into `~/.m2/repository/io/github/official-inso/`.
Inspect the `.pom`, `-sources.jar`, `-javadoc.jar`, and `.asc` signatures —
they should match what gets uploaded to Sonatype.

You can also test the upload path (without auto-release) by setting:

```bash
ORG_GRADLE_PROJECT_mavenCentralUsername=...
ORG_GRADLE_PROJECT_mavenCentralPassword=...
ORG_GRADLE_PROJECT_signingInMemoryKey="$(cat /path/to/private.asc)"
ORG_GRADLE_PROJECT_signingInMemoryKeyPassword=...
./gradlew publishToMavenCentral
```

The artifacts will appear as a Pending deployment in the Central Portal UI;
you can drop the deployment manually instead of releasing it.

## Troubleshooting

### "Invalid Authorization" on push

Re-check `MAVEN_CENTRAL_USERNAME` / `MAVEN_CENTRAL_PASSWORD` — these are the
**user token** values, not your portal login. Regenerate from the portal if
unsure.

### Validation fails on missing POM fields

The vanniktech plugin's POM config (in the root `build.gradle.kts`) covers
all Sonatype-required fields (`name`, `description`, `url`, `licenses`,
`developers`, `scm`, `issueManagement`). If you removed any of them,
restore from git history.

### Signature verification fails

Either the public key never landed on `keys.openpgp.org` (give it a few
minutes after `gpg --send-keys`), or the `SIGNING_KEY` secret was truncated
on paste. Re-export with `gpg --export-secret-keys --armor` and paste the
full block including `-----BEGIN PGP PRIVATE KEY BLOCK-----` /
`-----END PGP PRIVATE KEY BLOCK-----` lines.
