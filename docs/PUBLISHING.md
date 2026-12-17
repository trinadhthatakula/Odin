# Publishing `odin` to Maven Central

## One-time setup

### 1. Central Portal account + namespace
1. Create an account at https://central.sonatype.com.
2. Register the namespace `com.trinadhthatakula` (shared with the `asgard` library).
3. Verify it via DNS: the portal gives you a verification token; add it as a TXT record on the
   `trinadhthatakula.com` apex (Cloudflare), then click verify. (A `com.` namespace is verified by
   domain ownership, not the GitHub-repo-token method used for `io.github.*` namespaces.)

### 2. User token
In the portal, generate a user token. It yields a username + password pair used as
`mavenCentralUsername` / `mavenCentralPassword`.

### 3. GPG signing key
```bash
gpg --full-generate-key                        # choose RSA, 4096 bits (plain --gen-key defaults to ECC)
gpg --list-secret-keys --keyid-format=long     # note the KEY_ID
gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>   # publish the public key
gpg --armor --export-secret-keys <KEY_ID>      # copy the ascii-armored private key
```

### 4. Local credentials (never commit these)
Add to `~/.gradle/gradle.properties`:
```properties
mavenCentralUsername=<token username>
mavenCentralPassword=<token password>
signingInMemoryKey=<ascii-armored private key, newlines as \n>
signingInMemoryKeyPassword=<key passphrase>
```

## Per-release

> **Build on JDK 21.** This project mandates JDK 21 (Zulu/Corretto). If your machine's default
> `java` is newer (e.g. JDK 26), the javadoc/Dokka step fails with an `IllegalArgumentException`.
> Either set `JAVA_HOME` to a JDK 21, or pass `-Dorg.gradle.java.home=/path/to/jdk-21` to the
> Gradle commands below. Read the current AGP/compiler versions in `gradle/libs.versions.toml` and `odin/build.gradle.kts`.

1. Bump `VERSION_NAME` in `gradle.properties` (SemVer).
- Optional local dry-run without a GPG key (SNAPSHOT versions are exempt from signing):
  `./gradlew publishToMavenLocal -PVERSION_NAME=<VERSION_NAME>-SNAPSHOT`
2. Publish:
   ```bash
   ./gradlew publishToMavenCentral --no-configuration-cache
   ```
3. With `automaticRelease = true` the deployment promotes itself; otherwise confirm it in the portal.
4. Verify the artifact appears at
   https://repo1.maven.org/maven2/com/trinadhthatakula/odin/ (allow time for sync).

## Maintaining the API dump

`odin/api/odin.api` is the frozen public ABI, enforced by a hand-wired
binary-compatibility-validator (BCV) task graph in `odin/build.gradle.kts` (AGP uses its built-in
Kotlin, which BCV does not auto-hook). The BCV worker classpath pins
`org.jetbrains.kotlin:kotlin-metadata-jvm` to the Kotlin version AGP bundles (read the current `bcvWorkerClasspath` pin) so the ABI reader parses `@Metadata` correctly.

**On any AGP upgrade:**
1. Bump the `kotlin-metadata-jvm` coordinate in `bcvWorkerClasspath` to match the new AGP-bundled
   Kotlin version.
2. Re-run `./gradlew :odin:apiDump` and review the diff to `odin/api/odin.api` before committing.

A stale pin can make the reader mis-parse `@Metadata` and produce a spurious dump diff (or let a real
ABI change slip through). Only `public`/`protected` declarations enter the dump — `internal` helpers
are excluded — so adding module-internal seams never requires a dump change.

## CI / automated publishing (GitHub Actions)

`.github/workflows/publish.yml` publishes automatically on every push to the **`production`** branch.

**Release flow:**
1. Implement on a topic branch, bump `VERSION_NAME`, review the additive API dump, and run
   `:odin:testDebugUnitTest :odin:lintDebug :odin:assembleRelease :odin:apiCheck` on JDK 21.
2. Publish a unique Maven Local candidate and validate the real consumer/device lifecycle contract.
   Thor supports `-PodinLocalVersion=<candidate>`; confirm the resolved Maven artifact with
   `:app:dependencyInsight --dependency com.trinadhthatakula:odin --configuration fossDebugRuntimeClasspath`.
3. After the required gates pass and the user authorizes release, integrate the topic change and
   push the validated release commit to `production` without force-pushing.
4. The workflow repeats the build/unit/lint/API gates, then runs `publishToMavenCentral` on JDK 21
   and auto-promotes the release. Verify the run and the published POM/AAR in Central.
5. Pin consumers to the Central version and rerun the consumer gates without the local override.

Pushing the same `VERSION_NAME` twice fails (Central rejects duplicate coordinates) — that is the
intended guard against accidental double-publishes. Always bump `VERSION_NAME` before releasing.

**Required repository secrets** (Settings → Secrets and variables → Actions → New repository secret).
The workflow maps each to the matching `ORG_GRADLE_PROJECT_*` Gradle property:

| Secret name | Value |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | Central Portal user-token username |
| `MAVEN_CENTRAL_PASSWORD` | Central Portal user-token password |
| `SIGNING_IN_MEMORY_KEY` | full armored private key — `gpg --armor --export-secret-keys <KEY_ID>` (paste the whole block, real newlines; GitHub secrets preserve them) |
| `SIGNING_IN_MEMORY_KEY_PASSWORD` | the GPG key passphrase |

To switch the trigger to a different branch (e.g. `main`) or to tag-based releases, edit the `on:`
block in `.github/workflows/publish.yml`.

## Provenance and GitHub release notes

The production workflow attests the release AAR only after the Maven publishing task succeeds.
If attestation fails, check Central before retrying because the version may already be published.
Download the published AAR from Central and verify the bytes with
`gh attestation verify <path-to-aar> --repo trinadhthatakula/Odin`.
Investigate any mismatch before announcing the release.

After creating the approved version tag, run **Actions → Draft release notes**
on main with the existing tag. Review the generated draft, add migration notes
and attach any assets before publishing. Immutable releases lock published assets
and their tags. Drafting does not publish to Maven or create a tag.
