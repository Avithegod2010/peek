# Security policy

## Reporting a vulnerability

Please report security issues privately, not in a public issue:

- Open a private advisory: https://github.com/AviTheGod2010/peek/security/advisories/new

Include what you did, what happened, and the version you tested. I aim to acknowledge
within a week. This is a personal project with no bug bounty, so please do not expect payment.

Never send a backup file, its passphrase, session cookies, signing keys or private media in a
report. A description and a synthetic reproduction are enough; if a file is essential, say so
first and I will tell you a safe way to share a minimal, sanitised case.

## Supported versions

Fixes land on the latest release. Older versions are not maintained. The current release is
1.7.0 (`versionCode` 10); 1.6.0 is the last version before the portable backup format.

## Scope

In scope: anything in this repository that compromises the user's data, device or accounts.
Out of scope: findings that require a rooted device or physical access with an unlocked bootloader
unless the repository explicitly claims protection against that.
