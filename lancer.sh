#!/usr/bin/env bash
# Lance la console du jeu avec les sources actuelles.
cd "$(dirname "$0")" || exit 1

if command -v mvn >/dev/null 2>&1; then
  MVN="mvn"
elif [[ -x "${HOME}/.local/opt/maven/bin/mvn" ]]; then
  MVN="${HOME}/.local/opt/maven/bin/mvn"
else
  echo "Maven est introuvable. Installe-le ou place-le dans ~/.local/opt/maven." >&2
  exit 1
fi

"${MVN}" -q -Dmaven.repo.local="${HOME}/.m2/repository" -DskipTests package || exit 1
exec java -jar target/schotten-totten-1.0-SNAPSHOT.jar
