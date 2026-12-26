# Git flow

A change moves up one step at a time. Nobody pushes directly to `dev`, `stage`, or `main`.

```text
feature/*  ──PR──▶  dev  ──PR──▶  stage  ──PR──▶  main
                     ▲                              ▲
                     └──PR──────  hotfix/*  ──────PR┘
```

## Permanent branches

| Branch | What it holds | Accepts pull requests from |
| --- | --- | --- |
| `dev` | Finished work; new branches start here | any branch |
| `stage` | A release candidate that is being tested | `dev` only |
| `main` | The released version; it must always work | `stage` or `hotfix/*` |

## Temporary branches

| Name | Purpose | Starts from | Merges into |
| --- | --- | --- | --- |
| `feature/…` | A new feature or task | `dev` | `dev` |
| `fix/…` | A bug that can wait for the next release | `dev` | `dev` |
| `hotfix/…` | A bug in `main` that cannot wait | `main` | `main`, then `dev` |

Include the task ID in the name, for example `feature/um-05-http-checker`.

## A normal task

1. Update `dev` and create a branch from it.
2. Write the code and its tests.
3. Open a pull request into `dev` with no more than 1,000 changed lines.
4. Merge it when all checks pass. Always choose **Create a merge commit**.

## A release

1. Open a pull request from `dev` into `stage`.
2. Start the service from `stage` and check it by hand.
3. If there is a bug, fix it in a `fix/…` branch, merge it into `dev`, and repeat step 1.
4. Open a pull request from `stage` into `main`.

## A hotfix

Use a hotfix only when the released version is broken: the service does not start, alerts are not sent, or there is a security problem.

1. Create `hotfix/…` from `main`.
2. Make the smallest possible fix and add a test for it.
3. Merge it into `main`.
4. Merge the same branch into `dev`, so the next release does not bring the bug back.

## Automatic checks

| Check | What it verifies |
| --- | --- |
| **Tests** | The project builds without warnings and every test passes |
| **Source branch** | The pull request comes from an allowed branch |

A local hook runs the build and the tests before every push. Enable it once after cloning:

```shell
git config core.hooksPath .githooks
```
