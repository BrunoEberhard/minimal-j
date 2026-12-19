# Release management

Releases are triggered manually, from the developer's machine, on the master branch.

## Before starting

- Minimal-J, all ext projects and themes always have the same version, the one of `ext/mj-parent/pom.xml`.
  Only Minimal-J itself (`org.minimalj:minimalj`) is released to Maven Central. All modules including mj-parent
  are published on GitHub Packages by the CI.
- Everything intended for the release must already be merged from develop into master:

  ```
  git checkout master
  git pull origin master
  git merge develop
  ```

  Do not push this merge yet. Right after the merge, master is on a SNAPSHOT (inherited from develop), which
  would fail the branch/version policy (see guidelines.md) if pushed as its own commit - CI rejects a SNAPSHOT on
  master, and so does the local opt-in pre-commit hook, if you have it enabled. Leave the merge commit local; it
  gets pushed together with the release-version commit in step 2 below. If the local hook rejects the merge
  commit itself, that one commit can be made with `git commit --no-verify`.
- `~/.m2/settings.xml` must contain a `<server>` entry with id 'central' holding the Sonatype Central token
  (used by the central-publishing-maven-plugin, publishingServerId 'central'), and a GPG key must be
  available locally, since the sonatype-release profile signs every artifact with maven-gpg-plugin.
- The working copy must be clean, no uncommitted changes.

## Release steps

Always use the Maven wrapper `./mvnw` (Maven 3.8.6, see .mvn/wrapper), not a system Maven. With Maven
3.10 the central-publishing-maven-plugin 0.8.0 puts `maven-metadata-local.xml` and `_remote.repositories`
into the bundle, and Central rejects it with "Bundle has content that does NOT have a .pom file".

The maven-release-plugin (`release:prepare`) is not used: the version is inherited from `ext/mj-parent`,
which is not at the root of the repository.

Run from the master branch, at the root of the repository:

1. Set the release version in all modules, and check that everything builds:

   ```
   ./mvnw -f ext/mj-parent/pom.xml versions:set -DnewVersion=2.43.0 -DgenerateBackupPoms=false
   ./mvnw -f ext/mj-parent/pom.xml clean verify
   ```

2. Commit, tag and push:

   ```
   git commit -am "Release 2.43.0"
   git tag minimalj-2.43.0
   git push origin master minimalj-2.43.0
   ```

   Pushing master lets the CI publish all modules to GitHub Packages.

3. Upload Minimal-J to Maven Central. This runs with the pom.xml at the root, so only minimalj is uploaded:

   ```
   ./mvnw clean deploy -Psonatype-release
   ```

   This builds, signs (gpg) and uploads the artifact to the Sonatype Central staging area. The working copy must
   be exactly the tagged commit.

   mj-parent is not on Maven Central. So the flatten-maven-plugin replaces the published pom with one without
   parent (`target/.flattened-pom.xml`).

4. Open https://central.sonatype.com/publishing, find the new deployment and click 'Publish'. The
   sonatype-release profile does not auto-publish, this last step has to be done manually.

## Unofficial release (GitHub Packages only)

For intermediate or internal releases that should not go to Maven Central. The CI
(.github/workflows/java-build.yaml) runs `./mvnw deploy -P github-workflow -f ext/mj-parent/pom.xml` on every push
to master and develop, so pushing a release version to master already publishes it with all ext projects and
themes to https://maven.pkg.github.com/BrunoEberhard/minimal-j. No GPG key and no Sonatype token are needed.

Same preconditions as above, then do only steps 1 and 2. Check that the CI run on master succeeded, then
continue with 'After the release' below.

Notes:
- Release versions on GitHub Packages cannot be overwritten. Any later push to master with the same
  version fails the deploy step (HTTP 409). Every push to master needs a new version.
- The modules are deployed at the end, only if all of them were built successfully.
- Consumers need a `<server>` entry with id 'github' in their `~/.m2/settings.xml`, holding a GitHub
  personal access token with `read:packages`, even though the package is public.
- The same version can still be published to Maven Central later, from the tag:

  ```
  git checkout minimalj-2.43.0
  ./mvnw clean deploy -Psonatype-release
  ```

  Then publish it on https://central.sonatype.com/publishing as in step 4.

## After the release

Merge master back into develop to pick up whatever code changes were merged into
master for the release (master no longer bumps its own version, so this merge only brings code, not
a version change):

```
git checkout develop
git merge master
git push origin develop
```

If the pom.xml files conflict on the version line, keep develop's own SNAPSHOT version (develop tracks its
own next version independently of whatever was just released from master).
If develop is still on the SNAPSHOT of the version just released (e.g. 2.40.0-SNAPSHOT after releasing
2.40.0), move it to the next one:

```
./mvnw -f ext/mj-parent/pom.xml versions:set -DnewVersion=2.41.0-SNAPSHOT -DgenerateBackupPoms=false
```

Projects depending on the minimal-j SNAPSHOT (e.g. lisheane, property `minimalj.version`) then have to
follow, otherwise they no longer link to the minimal-j sources.
