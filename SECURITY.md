# Security

## Reporting a vulnerability

Please report it privately through
[GitHub's private vulnerability reporting](https://github.com/arfaouiahmed1/RepForge/security/advisories/new),
not as a public issue. Include what you found, how to reproduce it, and the version or
commit. The maintainer aims to reply within a week.

## Supported versions

There is no public release yet. Once there is, fixes go to the latest release only.

## What the project does to stay safe

- Pushes to `main` and every pull request are scanned for committed secrets (gitleaks), and
  pull requests get dependency review. CodeQL analyses the workflows and the Python code.
- GitHub Actions are pinned to commit SHAs and run with read-only permissions unless a job
  needs more.
- Release signing keys exist only as encrypted GitHub secrets. Release artefacts ship with
  `SHA256SUMS` and build provenance attestations.
- The apps request no permissions and disable Android backup; the backend image runs as a
  non-root user.

RepForge will store training and body data. When that data exists, this file and a privacy
policy will say where it is kept and how to delete it.
