#!/bin/sh
# Enforces the branch/version policy from guidelines.md:
#   - master must never be a SNAPSHOT version
#   - develop must always be a SNAPSHOT version
#   - minimalj, all ext projects and themes have the version of ext/mj-parent
#
# Used both as a local git hook (see .githooks/pre-commit) and as a CI
# check (see .github/workflows/java-build.yaml).
#
# usage: check-branch-version.sh <branch>

set -e

branch="$1"
root=$(cd "$(dirname "$0")" && pwd)
pom="ext/mj-parent/pom.xml"

if [ -z "$branch" ]; then
	echo "usage: $0 <branch>" >&2
	exit 2
fi

# The first <version> is the one of the project (mj-parent) or of its <parent> (all others)
first_version() {
	grep -m1 -oE '<version>[^<]+</version>' "$1" | sed -e 's/<version>//' -e 's/<\/version>//'
}

cd "$root"
version=$(first_version "$pom")

for module in pom.xml ext/*/pom.xml ext/themes/*/pom.xml; do
	module_version=$(first_version "$module")
	if [ "$module_version" != "$version" ]; then
		echo "ERROR: $module has version $module_version instead of $version ($pom)" >&2
		exit 1
	fi
done

case "$branch" in
	master)
		case "$version" in
			*-SNAPSHOT)
				echo "ERROR: $pom version on branch 'master' must not be a SNAPSHOT (found $version)" >&2
				exit 1
				;;
		esac
		;;
	develop)
		case "$version" in
			*-SNAPSHOT) ;;
			*)
				echo "ERROR: $pom version on branch 'develop' must be a SNAPSHOT (found $version)" >&2
				exit 1
				;;
		esac
		;;
esac

exit 0
