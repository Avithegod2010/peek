# GitHub-based post-launch feedback monitoring

Preparation only. No workflow, label or setting has been created on GitHub.

## Free components already available

- **Issues** with the prepared forms in `.github/ISSUE_TEMPLATE/`
  (bug report, feature request) and `config.yml` linking to Discussions and
  the security policy.
- **Discussions** (after Anish enables it and creates Announcements, Q&A,
  Ideas/Feature requests and General in the GitHub UI — see
  `.github/DISCUSSIONS_SETUP.md`).
- **Labels** for triage: `bug`, `enhancement`, `question`, `documentation`,
  `privacy`, `security`, `needs-repro`, `upstream-change`. Suggested only;
  nothing was changed in repository settings.
- **GitHub Actions** on public repos can react to `discussion` and
  `discussion_comment` events. A small workflow could post a short ack and add
  a label — prepare it only after Anish approves the automation.
- **Watch / subscribe** to the repository for notifications. No external
  monitoring service or paid tool is needed.

## Weekly triage checklist (for Anish)

1. Read new Issues and Discussions; label them.
2. Separate "Instagram changed its page shape / rate-limited us" from genuine
   Peek bugs — both are valuable, but they are different fixes.
3. Mark reports that include sensitive data: ask for redaction, never ask for
   cookies, passphrases or session tokens. The issue form already warns about
   this.
4. Note recurring first-run confusion and feed it back into onboarding copy.
5. Close with a reason and a link to the fix or documentation.

## Privacy rule

Never paste a reporter's session cookie, backup passphrase, keystore or private
media into a public issue. Redact screenshots before attaching them. If a
report contains secrets, edit the issue and ask the reporter to rotate them.

## Not prepared yet

- No notification routing to Telegram or email has been configured — that
  would require Anish's approval and credentials.
- No automated sentiment or analytics tooling is proposed; it would conflict
  with the project's no-tracking position.
