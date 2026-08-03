# Contributing

## Branch protection on `master`

Collaborators other than the repo owner cannot push directly to `master`.
Every change from them goes through a pull request that must have:

- **1 approval from a Code Owner.** `.github/CODEOWNERS` maps `* @Alsecerc`,
  so specifically that approval is what's required, regardless of who else
  has write access to the repo.
- **The `test` status check passing.** This is the GitHub Actions job
  defined in `.github/workflows/tests.yml` — see
  [docs/contributing/ci-cd.md](../docs/contributing/ci-cd.md).
- **The branch up to date with `master`** before it can merge.

Force-pushes and branch deletion are disabled on `master` for everyone,
including the owner.

**The owner (`@Alsecerc`) is exempt from the approval and PR requirements**
(`enforce_admins` is off) and can still push or merge directly. This isn't
a loophole — it's the fix for a real GitHub limitation: **GitHub will not
let anyone approve their own pull request**, ever, under any setting. With
`@Alsecerc` as the only collaborator and the only Code Owner, turning
`enforce_admins` on made every PR from the owner permanently unmergeable —
verified by hitting `GraphQL: Review Can not approve your own pull request`
in practice, not just read from docs. Once a second collaborator exists,
they will still be fully blocked from direct pushes and still need the
owner's approval — the exemption only ever applies to the owner.

## Workflow (for collaborators other than the owner)

```bash
git checkout -b feature/whatever
# make changes, commit
git push -u origin feature/whatever
gh pr create --fill
# ask @Alsecerc to review/approve — you cannot approve your own PR
gh pr merge <PR#> --squash             # once approved and the "test" check is green
```

## Adjusting the rule

Branch protection lives on GitHub, not in this repo's files. To inspect or
change it:

```bash
gh api repos/Alsecerc/hospital-management-system/branches/master/protection
```

Toggle the admin-bypass bit with:

```bash
# disable enforcement (owner can push/merge directly again — current state)
gh api -X DELETE repos/Alsecerc/hospital-management-system/branches/master/protection/enforce_admins

# re-enable it (owner bound by the same rule as everyone else)
gh api -X POST repos/Alsecerc/hospital-management-system/branches/master/protection/enforce_admins
```

Re-enabling it only makes sense once there's a *second* Code Owner who can
approve the first owner's PRs — otherwise it recreates the self-approval
deadlock described above.
