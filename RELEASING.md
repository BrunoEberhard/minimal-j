# Release management

Releases are triggered manually, from the developer's machine, on the master branch.

## Before starting

- Everything intended for the release must already be merged from develop into master:

  ```
  git checkout master
  git pull origin master
  git merge develop
  ```

  Do not push this merge yet. Right after the merge, master's pom.xml is a SNAPSHOT (inherited
  from develop), which would fail the branch/version policy (see guidelines.md) if pushed as its
  own commit - CI rejects a SNAPSHOT on master, and so does the local opt-in pre-commit hook, if
  you have it enabled. Leave the merge commit local; it gets pushed together with the
  release-version commit in step 2 below, by which point the version is no longer a SNAPSHOT. If
  the local hook is enabled and rejects the merge commit itself, that one commit can be made with
  `git commit --no-verify` - it's a transient local state, immediately superseded by release:prepare.
- pom.xml on master must be on a SNAPSHOT version after the merge (the maven-release-plugin
  requires this to know what version to release) - the merge above satisfies this as a purely
  local, not-yet-pushed state.
- `~/.m2/settings.xml` must contain a `<server>` entry with id 'central' holding the Sonatype Central token
  (used by the central-publishing-maven-plugin, publishingServerId 'central'), and a GPG key must be
  available locally, since the sonatype-release profile signs every artifact with maven-gpg-plugin.
- The working copy must be clean, no uncommitted changes.

## Release steps

Always use the Maven wrapper `./mvnw` (Maven 3.8.6, see .mvn/wrapper), not a system Maven. With Maven
3.10 the central-publishing-maven-plugin 0.8.0 puts `maven-metadata-local.xml` and `_remote.repositories`
into the bundle, and Central rejects it with "Bundle has content that does NOT have a .pom file".

Run from the master branch:

1. ```
   ./mvnw release:prepare -Psonatype-release -DupdateWorkingCopyVersions=false -DpushChanges=false
   ```

   Interactively asks for the release version and the tag name. To run it non-interactively pass them
   explicitly, for example:

   ```
   ./mvnw release:prepare -Psonatype-release -DupdateWorkingCopyVersions=false -DpushChanges=false -DreleaseVersion=2.40.0 -Dtag=minimalj-2.40.0
   ```

   release:prepare always creates two local commits on master and tags the first one:
   - '[maven-release-plugin] prepare release minimalj-X' sets the release version (tagged),
   - a second commit that puts the pom back on a SNAPSHOT. Without `-DupdateWorkingCopyVersions=false`
     it is 'prepare for next development iteration' (next SNAPSHOT), with the flag it is
     'rollback changes from release preparation' (the previous SNAPSHOT). The flag does not suppress
     this commit.

   Either way master would end up on a SNAPSHOT, which violates the branch policy (see guidelines.md).
   `-DpushChanges=false` keeps both commits and the tag local, so the second commit can be dropped
   before anything is pushed.

2. Drop the second commit and push master and the tag:

   ```
   git log --oneline -2     # HEAD must be the 'rollback changes ...' commit
   git reset --hard HEAD~1
   git push origin master minimalj-2.40.0
   ```

   release.properties stays (untracked), release:perform needs it. Pushing the release version to
   master also lets the CI deploy it to GitHub Packages.

3. ```
   ./mvnw release:perform -Psonatype-release -Darguments=-Psonatype-release
   ```

   Checks out the tag into target/checkout and runs 'deploy' there, which builds, signs (gpg) and uploads
   the artifacts to the Sonatype Central staging area. The tag must already be on origin (step 2).
   The `-Darguments=-Psonatype-release` is required because release:perform runs the actual build in a
   separate, forked Maven process which does not inherit the `-P` flag given on the command line. The
   forked process uses the same Maven installation, so with `./mvnw` it is Maven 3.8.6 as well.

4. Open https://central.sonatype.com/publishing, find the new deployment and click 'Publish'. The
   sonatype-release profile does not auto-publish, this last step has to be done manually.

## Unofficial release (GitHub Packages only)

For intermediate or internal releases that should not go to Maven Central. The CI
(.github/workflows/java-build.yaml) runs `./mvnw deploy -P github-workflow` on every push to master,
so pushing a release version to master already publishes it (minimal-j and ext/uitest) to
https://maven.pkg.github.com/BrunoEberhard/minimal-j. No GPG key and no Sonatype token are needed.

Same preconditions as above (develop merged into master, merge commit not yet pushed, clean working copy).
Then do steps 1 and 2 without the sonatype-release profile, and skip steps 3 and 4:

```
./mvnw release:prepare -DupdateWorkingCopyVersions=false -DpushChanges=false -DreleaseVersion=2.41.0 -Dtag=minimalj-2.41.0
git log --oneline -2     # HEAD must be the 'rollback changes ...' commit
git reset --hard HEAD~1
git push origin master minimalj-2.41.0
rm release.properties    # only release:perform would need it
```

Check that the CI run on master succeeded, then continue with 'After the release' below.

Notes:
- Release versions on GitHub Packages cannot be overwritten. Any later push to master with the same
  version fails the deploy step (HTTP 409). Every push to master needs a new version.
- Consumers need a `<server>` entry with id 'github' in their `~/.m2/settings.xml`, holding a GitHub
  personal access token with `read:packages`, even though the package is public.
- The same version can still be published to Maven Central later, from the tag:

  ```
  git checkout minimalj-2.41.0
  ./mvnw deploy -Psonatype-release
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

If pom.xml conflicts on the version line, keep develop's own SNAPSHOT version (develop tracks its
own next version independently of whatever was just released from master).
If develop is still on the SNAPSHOT of the version just released (e.g. 2.40.0-SNAPSHOT after releasing
2.40.0), move it to the next one:

```
./mvnw versions:set -DnewVersion=2.41.0-SNAPSHOT -DgenerateBackupPoms=false
```

Projects depending on the minimal-j SNAPSHOT (e.g. lisheane, property `minimalj.version`) then have to
follow, otherwise they no longer link to the minimal-j sources.
