#!/bin/sh
set -eu

cd "$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
mkdir -p .deps

checksum() {
    if command -v shasum >/dev/null 2>&1; then
        shasum -a 256 "$1" | cut -d ' ' -f 1
    elif command -v sha256sum >/dev/null 2>&1; then
        sha256sum "$1" | cut -d ' ' -f 1
    else
        echo "Install shasum or sha256sum and run setup again." >&2
        exit 1
    fi
}

download() {
    url=$1
    destination=$2
    expected=$3
    if [ -f "$destination" ] && [ "$(checksum "$destination")" = "$expected" ]; then
        return
    fi
    echo "Downloading $url"
    curl --fail --location --retry 3 --output "$destination.part" "$url"
    if [ "$(checksum "$destination.part")" != "$expected" ]; then
        rm -f "$destination.part"
        echo "Checksum mismatch for $url" >&2
        exit 1
    fi
    mv "$destination.part" "$destination"
}

for command in curl tar; do
    if ! command -v "$command" >/dev/null 2>&1; then
        echo "Install $command and run setup again." >&2
        exit 1
    fi
done

java_is_21() {
    [ -x "$1" ] && "$1" -version 2>&1 | grep -Eq 'version "21([.+"]|$)'
}

if [ -n "${JAVA_HOME:-}" ] && java_is_21 "$JAVA_HOME/bin/java"; then
    :
elif command -v java >/dev/null 2>&1 && java_is_21 "$(command -v java)"; then
    JAVA_HOME=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^[[:space:]]*java.home = //p')
else
    case "$(uname -s)-$(uname -m)" in
        Darwin-arm64)
            platform=aarch64_mac
            jdk_sha=48067f2b7c958ed104a9d8a5749be7d25220b0a356b4d2d1bcfaab3e16ad0b14
            ;;
        Darwin-x86_64)
            platform=x64_mac
            jdk_sha=1b5eff1741bb83d32e2e19aade71452bb42e40f047c01d3e178d438304c9a26d
            ;;
        Linux-aarch64|Linux-arm64)
            platform=aarch64_linux
            jdk_sha=8c72816a6b308842d5ed1f13e5826b69c567da4784f7238d7e800efa71fe54b1
            ;;
        Linux-x86_64)
            platform=x64_linux
            jdk_sha=bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e
            ;;
        *)
            echo "Unsupported platform; install Java 21 and set JAVA_HOME." >&2
            exit 1
            ;;
    esac
    jdk_dir="$PWD/.deps/jdk-21.0.13.1+2"
    case "$platform" in
        *_mac) JAVA_HOME="$jdk_dir/Contents/Home" ;;
        *) JAVA_HOME="$jdk_dir" ;;
    esac
    if ! java_is_21 "$JAVA_HOME/bin/java"; then
        if [ -e "$jdk_dir" ]; then
            echo "Incomplete JDK at $jdk_dir; remove it and rerun setup." >&2
            exit 1
        fi
        jdk_file="OpenJDK21U-jdk_${platform}_hotspot_21.0.13.1_2.tar.gz"
        download "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/$jdk_file" \
            ".deps/$jdk_file" "$jdk_sha"
        tar -xzf ".deps/$jdk_file" -C .deps
    fi
fi
if ! java_is_21 "$JAVA_HOME/bin/java"; then
    echo "Java 21 could not be found at $JAVA_HOME." >&2
    exit 1
fi
export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"
export PATH

download 'https://cdn.modrinth.com/data/ZODdNTs0/versions/OYrK6jaC/miningworld-1.21.1-1.1.jar' \
    '.deps/miningworld-1.21.1-1.1.jar' \
    '1dd0746aae54dfa387079c638428ddadb2d4e2a3d582e63e887fa1b834779cae'

./gradlew build runGameTestServer
mkdir -p dist
cp build/libs/miningportal-1.0.0.jar dist/miningportal-1.0.0.jar
echo "Built dist/miningportal-1.0.0.jar. No server files were modified."
