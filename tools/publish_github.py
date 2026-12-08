#!/usr/bin/env python3
"""Publish the current git tree to a GitHub repository via the REST API.

Usage:
    python tools/publish_github.py --token <PAT> [--repo leteciel-control] [--private]

Why not `git push`: this machine's Schannel cannot acquire client credentials, so
git-over-HTTPS fails with SEC_E_NO_CREDENTIALS. Python's OpenSSL stack works, so we
replay the git tree (blobs -> tree -> commit -> ref) through the REST API instead.
"""
import argparse
import base64
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

API = "https://api.github.com"


def call(token, method, path, payload=None):
    data = None if payload is None else json.dumps(payload).encode()
    req = urllib.request.Request(API + path, data=data, method=method)
    req.add_header("Authorization", "Bearer " + token)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("X-GitHub-Api-Version", "2022-11-28")
    if data is not None:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            body = resp.read()
            return resp.status, (json.loads(body) if body else None)
    except urllib.error.HTTPError as exc:
        text = exc.read().decode("utf-8", "replace")
        print(f"HTTP {exc.code} {method} {path}: {text[:400]}", file=sys.stderr)
        raise


def ensure_not_empty(token, owner, repo):
    """GitHub returns 409 "Git Repository is empty" for blob endpoints until the first
    commit exists, so bootstrap the default branch with a throwaway file."""
    try:
        _, ref = call(token, "GET", f"/repos/{owner}/{repo}/git/ref/heads/main")
        return ref["object"]["sha"]
    except urllib.error.HTTPError as exc:
        # empty repositories answer 409 ("Git Repository is empty"), populated ones 404
        if exc.code not in (404, 409):
            raise
    _, res = call(token, "PUT", f"/repos/{owner}/{repo}/contents/.gitkeep", {
        "message": "chore: bootstrap repository",
        "content": "",
        "branch": "main",
    })
    sha = res["commit"]["sha"]
    print(f"bootstrapped empty repository with {sha[:7]}")
    return sha


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--token", default=os.environ.get("GITHUB_TOKEN"))
    ap.add_argument("--repo", default="leteciel-control")
    ap.add_argument("--description", default="LETECIEL USB DAC 控制台 · Material 3 Expressive 重制版")
    ap.add_argument("--public", action="store_true")
    ap.add_argument("--message", help="commit message (defaults to the last local commit)")
    args = ap.parse_args()
    if not args.token:
        sys.exit("missing --token (or GITHUB_TOKEN)")

    _, user = call(args.token, "GET", "/user")
    owner = user["login"]
    print(f"authenticated as {owner}")

    try:
        call(args.token, "GET", f"/repos/{owner}/{args.repo}")
        print(f"repo {owner}/{args.repo} already exists, pushing into it")
    except urllib.error.HTTPError as exc:
        if exc.code != 404:
            raise
        call(args.token, "POST", "/user/repos", {
            "name": args.repo,
            "description": args.description,
            "private": not args.public,
            "has_issues": True,
            "has_wiki": False,
        })
        print(f"created {owner}/{args.repo} (private={not args.public})")

    parent = ensure_not_empty(args.token, owner, args.repo)

    files = subprocess.check_output(["git", "ls-files"], text=True).splitlines()
    tree = []
    for path in files:
        with open(path, "rb") as fh:
            blob = base64.b64encode(fh.read()).decode()
        _, res = call(args.token, "POST", f"/repos/{owner}/{args.repo}/git/blobs",
                      {"content": blob, "encoding": "base64"})
        tree.append({"path": path.replace("\\", "/"), "mode": "100644",
                     "type": "blob", "sha": res["sha"]})
        print(f"  blob {path} -> {res['sha'][:7]}")

    _, t = call(args.token, "POST", f"/repos/{owner}/{args.repo}/git/trees", {"tree": tree})
    message = args.message or subprocess.check_output(
        ["git", "log", "-1", "--pretty=%B"], text=True, encoding="utf-8"
    ).strip()
    parents = [parent] if parent else []
    _, c = call(args.token, "POST", f"/repos/{owner}/{args.repo}/git/commits",
                {"message": message, "tree": t["sha"], "parents": parents})
    if parent:
        call(args.token, "PATCH", f"/repos/{owner}/{args.repo}/git/refs/heads/main",
             {"sha": c["sha"], "force": True})
    else:
        call(args.token, "POST", f"/repos/{owner}/{args.repo}/git/refs",
             {"ref": "refs/heads/main", "sha": c["sha"]})
    print(f"pushed {len(files)} files, commit {c['sha'][:7]} -> https://github.com/{owner}/{args.repo}")


if __name__ == "__main__":
    main()
