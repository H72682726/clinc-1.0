#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out lib
dependency() {
    local file="lib/${1##*/}"
    if [[ ! -f "$file" ]]; then
        curl --fail --location --silent --show-error "https://repo.maven.apache.org/maven2/$1" -o "$file"
    fi
    if [[ "$(shasum -a 256 "$file" | cut -d ' ' -f 1)" != "$2" ]]; then
        echo "Checksum mismatch for $file. Remove the damaged download and retry." >&2
        exit 1
    fi
}
dependency 'com/formdev/flatlaf/3.5.4/flatlaf-3.5.4.jar' '3c34b6aeb2f170a954c4358647eb43b68b447a2c351ff311072f7157a5d4e2fe'
dependency 'com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar' 'd77962877d010777cff997015da90ee689f0f4bb76848340e1488f2b83332af5'
deps="lib/flatlaf-3.5.4.jar:lib/mysql-connector-j-8.4.0.jar"
javac --release 17 -encoding UTF-8 -cp "$deps" -d out src/*.java
if [[ "${1:-}" = test ]]; then
    javac --release 17 -encoding UTF-8 -cp "out:$deps" -d out test/*.java
    java -cp "out:$deps" ClinicTest
else
    java -cp "out:$deps" MainFrame
fi
