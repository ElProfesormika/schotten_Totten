#!/usr/bin/env bash
# Exécute les tests JUnit du moteur.
cd "$(dirname "$0")" || exit 1

if command -v mvn >/dev/null 2>&1; then
  MVN="mvn"
elif [[ -x "${HOME}/.local/opt/maven/bin/mvn" ]]; then
  MVN="${HOME}/.local/opt/maven/bin/mvn"
else
  echo "Maven est introuvable. Installe-le ou place-le dans ~/.local/opt/maven." >&2
  exit 1
fi

exec "${MVN}" -Dmaven.repo.local="${HOME}/.m2/repository" test
