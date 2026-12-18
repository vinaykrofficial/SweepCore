#!/usr/bin/env python3
"""Automated release archiver for SweepCore.

Organizes older APK binaries from ``releases/`` into ``releases/archive/`` and
marks (or optionally prunes) superseded GitHub releases while retaining the
newest stable and dev builds.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

SEMVER_TAG_RE = re.compile(
    r"v?(?P<major>\d+)\.(?P<minor>\d+)\.(?P<patch>\d+)(?:-(?P<pre>[0-9A-Za-z.-]+))?"
)
GITHUB_API_BASE = "https://api.github.com"


@dataclass(frozen=True)
class VersionKey:
    major: int
    minor: int
    patch: int
    is_prerelease: bool
    pre_number: int
    raw: str

    def sort_tuple(self) -> tuple[int, int, int, int, int, str]:
        # Stable builds sort after prereleases for identical X.Y.Z
        stable_rank = 0 if self.is_prerelease else 1
        return (
            self.major,
            self.minor,
            self.patch,
            stable_rank,
            self.pre_number,
            self.raw,
        )


def parse_version(text: str) -> VersionKey | None:
    match = SEMVER_TAG_RE.search(text)
    if not match:
        return None
    pre = match.group("pre")
    pre_num = 0
    if pre:
        digits = re.search(r"(\d+)", pre)
        pre_num = int(digits.group(1)) if digits else 0
    return VersionKey(
        major=int(match.group("major")),
        minor=int(match.group("minor")),
        patch=int(match.group("patch")),
        is_prerelease=bool(pre),
        pre_number=pre_num,
        raw=text,
    )


def format_size(num_bytes: int) -> str:
    value = float(num_bytes)
    for unit in ("B", "KB", "MB", "GB"):
        if value < 1024.0 or unit == "GB":
            return f"{value:.2f} {unit}" if unit in ("MB", "GB") else f"{int(value)} {unit}"
        value /= 1024.0
    return f"{num_bytes} B"


def git_mv_or_move(src: Path, dst: Path, repo_root: Path) -> None:
    dst.parent.mkdir(parents=True, exist_ok=True)
    tracked = subprocess.run(
        ["git", "-C", str(repo_root), "ls-files", "--error-unmatch", str(src)],
        capture_output=True,
        text=True,
    )
    if tracked.returncode == 0:
        subprocess.run(
            ["git", "-C", str(repo_root), "mv", "-f", str(src), str(dst)],
            check=True,
        )
    else:
        shutil.move(str(src), str(dst))


def regenerate_archive_manifest(archive_dir: Path) -> None:
    apks = sorted(archive_dir.glob("*.apk"))
    lines = [
        "# SweepCore Archived Releases",
        "",
        f"Last updated: {datetime.now(timezone.utc).strftime('%Y-%m-%d %H:%M UTC')}",
        "",
        "| File | Version | Channel | Size |",
        "| :--- | :--- | :--- | ---: |",
    ]
    ranked: list[tuple[VersionKey, Path]] = []
    for apk in apks:
        ver = parse_version(apk.name)
        if ver is not None:
            ranked.append((ver, apk))
    ranked.sort(key=lambda item: item[0].sort_tuple(), reverse=True)

    for ver, apk in ranked:
        channel = "Pre-release" if ver.is_prerelease else "Stable"
        ver_label = f"v{ver.major}.{ver.minor}.{ver.patch}" + (
            f"-dev.{ver.pre_number}" if ver.is_prerelease else ""
        )
        size_label = format_size(apk.stat().st_size)
        lines.append(f"| `{apk.name}` | `{ver_label}` | {channel} | {size_label} |")

    if not ranked:
        lines.append("| _No archived APKs yet_ | — | — | — |")

    (archive_dir / "MANIFEST.md").write_text("\n".join(lines) + "\n", encoding="utf-8")


def archive_local_apks(
    repo_root: Path,
    keep_stable: int,
    keep_dev: int,
    dry_run: bool,
) -> list[str]:
    releases_dir = repo_root / "releases"
    archive_dir = releases_dir / "archive"
    if not releases_dir.is_dir():
        return []

    stable: list[tuple[VersionKey, Path]] = []
    dev: list[tuple[VersionKey, Path]] = []
    for apk in sorted(releases_dir.glob("*.apk")):
        ver = parse_version(apk.name)
        if ver is None:
            continue
        if ver.is_prerelease:
            dev.append((ver, apk))
        else:
            stable.append((ver, apk))

    stable.sort(key=lambda item: item[0].sort_tuple(), reverse=True)
    dev.sort(key=lambda item: item[0].sort_tuple(), reverse=True)

    to_archive = stable[max(0, keep_stable) :] + dev[max(0, keep_dev) :]
    actions: list[str] = []
    for _, apk in to_archive:
        dst = archive_dir / apk.name
        msg = f"[local] Move {apk.relative_to(repo_root)} -> {dst.relative_to(repo_root)}"
        actions.append(msg)
        print(msg)
        if not dry_run:
            git_mv_or_move(apk, dst, repo_root)

    if to_archive and not dry_run:
        regenerate_archive_manifest(archive_dir)
    return actions


def resolve_github_token() -> str | None:
    env_token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if env_token:
        return env_token.strip()
    proc = subprocess.run(["gh", "auth", "token"], capture_output=True, text=True)
    if proc.returncode == 0 and proc.stdout.strip():
        return proc.stdout.strip()
    return None


def infer_repo_slug(repo_root: Path) -> str:
    env_repo = os.environ.get("GITHUB_REPOSITORY")
    if env_repo:
        return env_repo.strip()
    proc = subprocess.run(
        ["git", "-C", str(repo_root), "remote", "get-url", "origin"],
        capture_output=True,
        text=True,
    )
    if proc.returncode == 0:
        url = proc.stdout.strip()
        match = re.search(r"github\.com[:/](?P<slug>[^/]+/[^/.]+?)(?:\.git)?$", url)
        if match:
            return match.group("slug")
    raise RuntimeError("Could not determine GitHub repository slug; pass --repo owner/name")


def gh_request(
    method: str,
    url: str,
    token: str,
    payload: dict[str, Any] | None = None,
) -> Any:
    headers = {
        "Accept": "application/vnd.github+json",
        "Authorization": f"Bearer {token}",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "SweepCore-Release-Archiver",
    }
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    if data is not None:
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            raw = resp.read().decode("utf-8")
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"GitHub API {method} {url} failed ({exc.code}): {body}") from exc


def fetch_all_releases(repo_slug: str, token: str) -> list[dict[str, Any]]:
    releases: list[dict[str, Any]] = []
    page = 1
    while True:
        url = f"{GITHUB_API_BASE}/repos/{repo_slug}/releases?per_page=100&page={page}"
        batch = gh_request("GET", url, token)
        if not batch:
            break
        releases.extend(batch)
        if len(batch) < 100:
            break
        page += 1
    return releases


def archive_github_releases(
    repo_slug: str,
    token: str,
    keep_stable: int,
    keep_dev: int,
    delete_old_dev: bool,
    dry_run: bool,
) -> list[str]:
    latest_id: int | None = None
    try:
        latest_rel = gh_request("GET", f"{GITHUB_API_BASE}/repos/{repo_slug}/releases/latest", token)
        latest_id = latest_rel.get("id") if latest_rel else None
    except RuntimeError:
        latest_id = None

    all_releases = fetch_all_releases(repo_slug, token)
    stable: list[tuple[VersionKey, dict[str, Any]]] = []
    dev: list[tuple[VersionKey, dict[str, Any]]] = []

    for rel in all_releases:
        if rel.get("draft"):
            continue
        tag = rel.get("tag_name") or ""
        ver = parse_version(tag)
        if ver is None:
            continue
        if rel.get("prerelease") or ver.is_prerelease:
            dev.append((ver, rel))
        else:
            stable.append((ver, rel))

    stable.sort(key=lambda item: item[0].sort_tuple(), reverse=True)
    dev.sort(key=lambda item: item[0].sort_tuple(), reverse=True)

    archived_notice = "> **Archived Release** — Superseded by a newer SweepCore release."
    actions: list[str] = []

    # Never archive the active GitHub 'latest' release
    kept_stable = stable[: max(1, keep_stable)]
    old_stable = [item for item in stable[max(1, keep_stable) :] if item[1].get("id") != latest_id]
    old_dev = dev[max(0, keep_dev) :]

    for _, rel in old_stable:
        tag = rel["tag_name"]
        title = rel.get("name") or tag
        if title.startswith("[Archived]"):
            continue
        new_title = f"[Archived] {title}"
        body = (rel.get("body") or "").strip()
        new_body = body if archived_notice in body else f"{archived_notice}\n\n{body}".strip()
        msg = f"[github] Mark superseded stable release {tag} as [Archived] (prerelease=true)"
        actions.append(msg)
        print(msg)
        if not dry_run:
            gh_request(
                "PATCH",
                f"{GITHUB_API_BASE}/repos/{repo_slug}/releases/{rel['id']}",
                token,
                payload={"name": new_title, "body": new_body, "prerelease": True},
            )

    for _, rel in old_dev:
        tag = rel["tag_name"]
        if delete_old_dev:
            msg = f"[github] Delete old dev pre-release {tag}"
            actions.append(msg)
            print(msg)
            if not dry_run:
                gh_request(
                    "DELETE",
                    f"{GITHUB_API_BASE}/repos/{repo_slug}/releases/{rel['id']}",
                    token,
                )
        else:
            title = rel.get("name") or tag
            if title.startswith("[Archived]"):
                continue
            new_title = f"[Archived] {title}"
            body = (rel.get("body") or "").strip()
            new_body = body if archived_notice in body else f"{archived_notice}\n\n{body}".strip()
            msg = f"[github] Mark old dev pre-release {tag} as [Archived]"
            actions.append(msg)
            print(msg)
            if not dry_run:
                gh_request(
                    "PATCH",
                    f"{GITHUB_API_BASE}/repos/{repo_slug}/releases/{rel['id']}",
                    token,
                    payload={"name": new_title, "body": new_body, "prerelease": True},
                )

    _ = kept_stable
    return actions


def main() -> int:
    parser = argparse.ArgumentParser(description="Archive older SweepCore APKs and GitHub releases.")
    parser.add_argument("--keep-stable", type=int, default=2, help="Number of newest stable releases to keep active (default: 2)")
    parser.add_argument("--keep-dev", type=int, default=2, help="Number of newest dev pre-releases to keep active (default: 2)")
    parser.add_argument("--archive-local", action="store_true", help="Archive old APKs from releases/ to releases/archive/")
    parser.add_argument("--archive-github", action="store_true", help="Archive old GitHub releases via REST API")
    parser.add_argument("--delete-old-dev", action="store_true", help="Delete dev pre-releases older than --keep-dev on GitHub instead of marking them [Archived]")
    parser.add_argument("--repo", default="", help="GitHub owner/repo slug (auto-detected from git remote if omitted)")
    parser.add_argument("--dry-run", action="store_true", help="Show planned archive operations without modifying files or GitHub")
    args = parser.parse_args()

    if not args.archive_local and not args.archive_github:
        args.archive_local = True
        args.archive_github = True

    repo_root = Path(__file__).resolve().parent.parent
    total_actions: list[str] = []

    if args.archive_local:
        total_actions.extend(
            archive_local_apks(
                repo_root=repo_root,
                keep_stable=args.keep_stable,
                keep_dev=args.keep_dev,
                dry_run=args.dry_run,
            )
        )

    if args.archive_github:
        token = resolve_github_token()
        if not token:
            print("No GITHUB_TOKEN / gh auth token found; skipping GitHub release archival.", file=sys.stderr)
        else:
            slug = args.repo or infer_repo_slug(repo_root)
            total_actions.extend(
                archive_github_releases(
                    repo_slug=slug,
                    token=token,
                    keep_stable=args.keep_stable,
                    keep_dev=args.keep_dev,
                    delete_old_dev=args.delete_old_dev,
                    dry_run=args.dry_run,
                )
            )

    if not total_actions:
        print("Nothing to archive — releases are already within retention limits.")
    else:
        mode = "DRY-RUN" if args.dry_run else "DONE"
        print(f"[{mode}] Processed {len(total_actions)} archive action(s).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
