## What changed

<!-- Short summary and why. Link the issue if there is one. -->

## Verification

- [ ] `:app:testDebugUnitTest` passes (or I explained the failure).
- [ ] `compileDebugAndroidTestKotlin` passes.
- [ ] `:app:lintDebug` run; CI is the lint authority if the local run hit the known `local.properties` false positive.
- [ ] Device/instrumented tests run where needed, and I stated the device and result. I did not claim a device pass I did not run.
- [ ] Screenshot goldens left to CI (Linux); no baselines recorded on Windows.

## Dependencies

- [ ] No dependency change, **or** `gradle/verification-metadata.xml` was regenerated for debug, release, test, instrumentation and lint.
- [ ] If metadata changed, it came from the cold-runner `security-metadata.yml` artifact and was committed verbatim (not hand-written); the branch ref, not `main`, was used.

## Documentation

- [ ] README / `docs/` / CHANGELOG updated where behaviour or contributor workflow changed.
- [ ] No website, landing page or `docs/site` files added (out of scope by owner instruction).

## UI evidence

- [ ] Before/after screenshots for visible UI changes; third-party public content and private data redacted.
- [ ] No screenshots containing cookies, session tokens, passwords, backup passphrases or private media.

## Privacy and security

- [ ] Privacy/security impact described, with reference to the threat model where relevant.
- [ ] No new network destination outside Instagram/CDN, DuckDuckGo name discovery and the cookie-free GitHub update check; allowlist and redirects respected.
- [ ] Local-only storage and encryption behaviour preserved; private data not written to durable plaintext or public gallery.
- [ ] No package id, signing config, version number or release-workflow change without owner approval.
- [ ] No repository settings changed; no tag, push, release or submission performed by this PR.

## Secrets check

- [ ] I reviewed the complete diff: no keystores, keystore/key passwords, API keys, cookies, session tokens, backup passphrases, account credentials or private media.
- [ ] No Gitleaks or CI secret-scan finding left unaddressed.

DCO sign-off is not required. Contributions are under the MIT licence.
