#!/usr/bin/env bash
#
# Posts the drafts whose row in TO-POST.md has the status "ready".
#
# Nothing is sent without --confirm. Run it once without, read what it prints,
# and only then run it again with.
#
#   ./specs/issues/post.sh            # prints what it would do
#   ./specs/issues/post.sh --confirm  # creates the issues and the comments
#
# A draft starts with REPO: and TITLE: lines followed by ---, and may carry a
# PREFIX: line for its title. Those lines are instructions and are stripped
# from what is posted. A draft with a COMMENT-ON: <number> line instead of
# TITLE: is posted as a comment on that issue.
#
# A draft links its reproducer zip, and any screenshot, as
# https://github.com/vaadin/hackathon-25-4/raw/COMMIT_SHA/specs/issues/projects/<file>.
# The files the issues link live in the pit-issues branch of vaadin/platform,
# one folder per issue, 25.4/<repo>-<number>/: the issue is created first, then
# its files are committed there and its links rewritten to that commit.

set -euo pipefail

cd "$(dirname "$0")/../.."

CONFIRM=no
[ "${1:-}" = "--confirm" ] && CONFIRM=yes

# A finding that is not new in this release goes out as "PiT 25.4: " instead,
# through a PREFIX: line in its draft header, or for a whole run through the
# environment.
PREFIX="${PREFIX:-Hackathon 25.4: }"
LINE=25.4
TRACKER=9642
TRACKER_REPO=vaadin/platform
DIR=specs/issues
# The worktree of the pit-issues branch of vaadin/platform.
PIT_ISSUES="${PIT_ISSUES:-$HOME/Github/platform/PiT/pit-issues}"
LINK="https://github.com/vaadin/hackathon-25-4/raw/COMMIT_SHA/$DIR/projects/"

header() {
    sed -n "1,/^---\$/s/^$2: //p" "$1" | head -1
}

# The files a draft links, by name.
linked() {
    grep -oE "$DIR/projects/[A-Za-z0-9._-]+\.(zip|png)" "$1" | sed "s#$DIR/projects/##" | sort -u || true
}

# The tracker's line for the issue goes under the heading it belongs to: PiT
# issues under "## PiT", hackathon ones under "## Hackathon", in the
# subsection of their area when the tracker has one.
add_to_tracker() {
    local url=$1 prefix=$2 repo=$3 body
    body=$(mktemp)
    gh issue view "$TRACKER" --repo "$TRACKER_REPO" --json body --jq .body > "$body"
    if grep -qF "$url" "$body"; then
        echo "    already in platform#$TRACKER"
    else
        python3 -I - "$body" "$url" "$prefix" "$repo" <<'EOF'
import sys
path, url, prefix, repo = sys.argv[1:]
lines = open(path).read().rstrip('\n').split('\n')
headings = [l.strip() for l in lines if l.startswith('#')]
if prefix.startswith('Hackathon'):
    area = ('### Design System' if repo in ('vaadin/flow-components', 'vaadin/web-components', 'vaadin/react-components')
            else '### Copilot' if 'copilot' in repo else '### Flow')
    wanted = [h for h in (area, '## Hackathon') if h in headings]
else:
    wanted = [h for h in ('## PiT', '## Non Blockers') if h in headings]
if wanted:
    heading = wanted[0]
    start = next(i for i, l in enumerate(lines) if l.strip() == heading)
    level = len(heading.split()[0])
    end = next((i for i in range(start + 1, len(lines))
                if lines[i].startswith('#') and len(lines[i].split()[0]) <= level), len(lines))
    while end > start + 1 and not lines[end - 1].strip():
        end -= 1
    lines.insert(end, f'- [ ] {url}')
else:
    lines += ['', '## Hackathon' if prefix.startswith('Hackathon') else '## PiT', '', f'- [ ] {url}']
open(path, 'w').write('\n'.join(lines) + '\n')
EOF
        gh issue edit "$TRACKER" --repo "$TRACKER_REPO" --body-file "$body" > /dev/null
        echo "    added to platform#$TRACKER"
    fi
    rm -f "$body"
}

# Commits the draft's files to the issue's folder of pit-issues, pushes, and
# prints the raw URL prefix of that folder at the new commit.
publish_files() {
    local draft=$1 repo=$2 number=$3 folder sha
    folder="$LINE/${repo#*/}-$number"
    mkdir -p "$PIT_ISSUES/$folder"
    for f in $(linked "$draft"); do
        cp "$DIR/projects/$f" "$PIT_ISSUES/$folder/$f"
    done
    git -C "$PIT_ISSUES" add -- "$folder"
    git -C "$PIT_ISSUES" commit -q -m "Add the files $repo#$number links"
    git -C "$PIT_ISSUES" push -q origin pit-issues
    sha=$(git -C "$PIT_ISSUES" rev-parse HEAD)
    echo "https://github.com/vaadin/platform/raw/$sha/$folder/"
}

DRAFTS=()
while IFS='|' read -r _ draft _ _ _ _ _ status _; do
    draft=$(echo "$draft" | tr -d '`[]' | xargs)
    status=$(echo "$status" | xargs)
    [ "$status" = "ready" ] && DRAFTS+=("$draft")
done < <(grep -E '^\| `?[0-9]' "$DIR/TO-POST.md" || true)

if [ ${#DRAFTS[@]} -eq 0 ]; then
    echo "No row in $DIR/TO-POST.md has the status ready."
    exit 0
fi

problems=0

if [ "$(git -C "$PIT_ISSUES" branch --show-current 2>/dev/null)" != pit-issues ]; then
    echo "! $PIT_ISSUES is not the worktree of the pit-issues branch of vaadin/platform. Set PIT_ISSUES."
    problems=1
elif [ -n "$(git -C "$PIT_ISSUES" status --porcelain --untracked-files=no)" ]; then
    echo "! $PIT_ISSUES has uncommitted changes."
    problems=1
fi

for draft in "${DRAFTS[@]}"; do
    file="$DIR/$draft"
    if [ ! -f "$file" ]; then
        echo "! $file is listed and does not exist."
        problems=1
        continue
    fi
    [ -n "$(header "$file" REPO)" ] || { echo "! $draft has no REPO: line."; problems=1; }
    [ -n "$(header "$file" TITLE)$(header "$file" COMMENT-ON)" ] \
        || { echo "! $draft has neither TITLE: nor COMMENT-ON:."; problems=1; }
    for f in $(linked "$file"); do
        [ -f "$DIR/projects/$f" ] || { echo "! $DIR/projects/$f, linked from $draft, does not exist."; problems=1; }
    done
done

if [ "$problems" -ne 0 ] && [ "$CONFIRM" = yes ]; then
    echo
    echo "Nothing was sent."
    exit 1
fi
[ "$problems" -ne 0 ] && echo

for draft in "${DRAFTS[@]}"; do
    file="$DIR/$draft"
    [ -f "$file" ] || continue
    repo=$(header "$file" REPO)
    title=$(header "$file" TITLE)
    target=$(header "$file" COMMENT-ON)
    own=$(header "$file" PREFIX)
    prefix=${own:+$own }
    prefix=${prefix:-$PREFIX}
    files=$(linked "$file" | xargs)
    body=$(mktemp)
    # Until the files are committed under the issue's number, the links point at the branch.
    sed '1,/^---$/d' "$file" | sed "s#$LINK#https://github.com/vaadin/platform/tree/pit-issues/#g" > "$body"

    if [ "$CONFIRM" != yes ]; then
        if [ -n "$target" ]; then
            echo "WOULD COMMENT on $repo#$target  (from $draft, $(wc -c < "$body" | xargs) bytes)"
        else
            echo "WOULD POST to $repo: $prefix$title  (from $draft, $(wc -c < "$body" | xargs) bytes)"
            echo "    and add it to platform#$TRACKER"
        fi
        [ -n "$files" ] && echo "    then commit $files to pit-issues and link them by SHA"
        rm -f "$body"
        continue
    fi

    if [ -n "$target" ]; then
        url=$(gh issue comment "$target" --repo "$repo" --body-file "$body")
        number=$target
    else
        url=$(gh issue create --repo "$repo" --title "$prefix$title" --body-file "$body")
        number=${url##*/}
    fi
    if [ -n "$files" ]; then
        base=$(publish_files "$file" "$repo" "$number")
        sed '1,/^---$/d' "$file" | sed "s#$LINK#$base#g" > "$body"
        if [ -n "$target" ]; then
            gh api -X PATCH "repos/$repo/issues/comments/${url##*#issuecomment-}" -F "body=@$body" > /dev/null
        else
            gh api -X PATCH "repos/$repo/issues/$number" -F "body=@$body" > /dev/null
        fi
        echo "    linked $base"
    fi
    echo "$draft -> $url" | tee -a "$DIR/posted.txt"
    [ -z "$target" ] && add_to_tracker "$url" "$prefix" "$repo"
    rm -f "$body"
done

echo
if [ "$CONFIRM" = yes ]; then
    echo "Done. Put each link at the end of its feedback row and set its TO-POST.md status to posted."
else
    echo "Dry run. Nothing was sent. Re-run with --confirm to post."
fi
