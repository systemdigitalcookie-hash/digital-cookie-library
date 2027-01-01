# Stores a file as a git blob and prints its id as a notice: the build machine's own file store can't be read from here.
base64 -w0 "$2" | jq -Rs '{content: ., encoding: "base64"}' > /tmp/blob.json
echo "::notice title=$1::$(gh api "repos/$GITHUB_REPOSITORY/git/blobs" --input /tmp/blob.json --jq .sha)"
