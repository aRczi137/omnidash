"""Build, sign and (optionally) publish an OmniDash release to aRczi137/omnidash.

Without --publish: builds and verifies all release artifacts locally in
build/release/<tag>/ and refreshes work/blood-omnidash/dist/ (release-signed).

With --publish: also pushes a clean source snapshot to main on aRczi137/omnidash
(via a persistent local git mirror outside all working repos) and creates an
immutable GitHub Release with the 6 assets expected by helper/update.go and
helper/dash_update.go:

  OmniDash.apk, OmniDash.apk.sig
  Omni360Helper.exe, Omni360Helper.exe.sig, Omni360Helper-version.txt
  omnidash-release.json
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import release_keys

WD = Path(__file__).resolve().parent.parent
AGENT_ROOT = WD.parent.parent
HELPER_DIR = Path(os.environ.get("OMNIDASH_HELPER_DIR", str(AGENT_ROOT / "tmp-issue157" / "repo" / "helper")))
REPO = "aRczi137/omnidash"

TMP = Path(os.environ.get("TEMP", r"C:\Users\arek\AppData\Local\Temp"))
BLOOD = Path(os.environ.get("BLOOD_EXE", str(TMP / "opencode" / "blood-toolchain" / "bin" / "blood.exe")))
if not BLOOD.exists():
    b = shutil.which("blood")
    if b:
        BLOOD = Path(b)
GO = Path(os.environ.get("GO_EXE", str(TMP / "opencode" / "go-toolchain" / "go" / "bin" / "go.exe")))
if not GO.exists():
    g = shutil.which("go")
    if g:
        GO = Path(g)

SDK = Path(os.environ.get("ANDROID_HOME") or str(Path(os.environ["LOCALAPPDATA"]) / "Android" / "Sdk"))
BT_DIR = SDK / "build-tools" / "34.0.0"

RELEASE_ASSETS = [
    "OmniDash.apk",
    "OmniDash.apk.sig",
    "Omni360Helper.exe",
    "Omni360Helper.exe.sig",
    "Omni360Helper-version.txt",
    "omnidash-release.json",
]


def run(cmd: list[str], cwd: Path | None = None, check: bool = True, env: dict | None = None) -> subprocess.CompletedProcess:
    e = dict(os.environ)
    e["PYTHONIOENCODING"] = "utf-8"
    e["PATH"] = str(BLOOD.parent) + os.pathsep + str(GO.parent) + os.pathsep + e.get("PATH", "")
    if env:
        e.update(env)
    p = subprocess.run(cmd, cwd=str(cwd) if cwd else None, capture_output=True, env=e)
    if check and p.returncode != 0:
        print("FAILED:", " ".join(str(c) for c in cmd))
        print((p.stdout or b"").decode("utf-8", errors="replace")[-4000:])
        print((p.stderr or b"").decode("utf-8", errors="replace")[-4000:])
        sys.exit(p.returncode or 1)
    return p


def gh(*args: str, check: bool = True) -> subprocess.CompletedProcess:
    return run(["gh", *args], check=check)


def read_helper_version() -> str:
    txt = (HELPER_DIR / "version.go").read_text(encoding="utf-8")
    m = re.search(r'const helperVersion = "([^"]+)"', txt)
    if not m:
        sys.exit("could not read helperVersion from helper/version.go")
    return m.group(1)


def write_helper_version(v: str) -> None:
    if not re.match(r"^\d+\.\d+\.\d+$", v):
        sys.exit(f"invalid helper version {v} (expected MAJOR.MINOR.PATCH)")
    p = HELPER_DIR / "version.go"
    txt = p.read_text(encoding="utf-8")
    txt2, n = re.subn(r'const helperVersion = "[^"]+"', f'const helperVersion = "{v}"', txt, count=1)
    if n != 1:
        sys.exit("failed to update helperVersion in version.go")
    p.write_text(txt2, encoding="utf-8", newline="\n")


def write_version_files(version_name: str, version_code: int) -> None:
    if not re.match(r"^\d+\.\d+\.\d+$", version_name):
        sys.exit("version must be X.Y.Z")
    if version_code < 1:
        sys.exit("version_code must be >= 1")
    (WD / "version.json").write_text(
        json.dumps({"version_name": version_name, "version_code": version_code}, indent=2) + "\n",
        encoding="utf-8", newline="\n",
    )
    vb = (
        "namespace omnidash\n\n"
        "// Generated from version.json by scripts/package-apk.ps1 and scripts/release_dash.py.\n"
        f'const APP_VERSION_NAME: str = "{version_name}"\n'
        f"const APP_VERSION_CODE: i64 = {version_code}i64\n"
    )
    (WD / "version.blood").write_text(vb, encoding="utf-8", newline="\n")

    pb = WD / "package.blood"
    pt = pb.read_text(encoding="utf-8")
    pt = re.sub(r'version: "[^"]+"', f'version: "{version_name}"', pt, count=1)
    pb.write_text(pt, encoding="utf-8", newline="\n")

    mf = WD / "android" / "AndroidManifest.xml"
    mt = mf.read_text(encoding="utf-8")
    mt = re.sub(r'android:versionCode="\d+"', f'android:versionCode="{version_code}"', mt)
    mt = re.sub(r'android:versionName="[^"]+"', f'android:versionName="{version_name}"', mt)
    mf.write_text(mt, encoding="utf-8", newline="\n")


def bump_patch(v: str) -> str:
    a, b, c = (int(x) for x in v.split(".")[:3])
    return f"{a}.{b}.{c + 1}"


def remote_latest_app_code() -> int:
    p = gh("api", f"repos/{REPO}/releases/latest", check=False)
    if p.returncode != 0:
        return 0
    try:
        rel = json.loads(p.stdout.decode("utf-8"))
        for a in rel.get("assets", []):
            if a.get("name") == "omnidash-release.json":
                import urllib.request
                with urllib.request.urlopen(a["browser_download_url"], timeout=20) as r:
                    m = json.loads(r.read().decode("utf-8"))
                    return int(m.get("app_version_code", 0))
    except Exception as e:
        print(f"warning: could not read remote omnidash-release.json ({e})")
    return 0


def verify_apk(apk_path: Path, version_code: int, version_name: str, cert_sha256: str) -> None:
    apksigner = BT_DIR / "apksigner.bat"
    p = subprocess.run([str(apksigner), "verify", "--print-certs", str(apk_path)], capture_output=True)
    out = (p.stdout or b"").decode("utf-8", errors="replace")
    norm = re.sub(r"[^0-9a-f]", "", out.lower())
    # Extract signer SHA-256 digest line specifically.
    sha_m = re.search(r"Signer #1 certificate SHA-256 digest:\s*([0-9a-fA-F]+)", out)
    got_cert = sha_m.group(1).lower() if sha_m else ""
    if p.returncode != 0 or got_cert != cert_sha256.lower():
        sys.exit(f"APK is not signed with expected release cert ({got_cert} != {cert_sha256})")
    _ = norm

    aapt2 = BT_DIR / "aapt2.exe"
    b = subprocess.run([str(aapt2), "dump", "badging", str(apk_path)], capture_output=True)
    bout = (b.stdout or b"").decode("utf-8", errors="replace")
    if f"versionCode='{version_code}'" not in bout or f"versionName='{version_name}'" not in bout:
        sys.exit(f"aapt2 badging version mismatch:\n{bout[:800]}")
    if "android.permission.REQUEST_INSTALL_PACKAGES" not in bout:
        sys.exit("APK manifest is missing REQUEST_INSTALL_PACKAGES")
    print(f"Verified APK versionCode={version_code} versionName={version_name}, release cert OK")


def sync_source_mirror(tag: str, version_name: str) -> None:
    mirror = release_keys.secrets_dir() / "source-repo"
    mirror.mkdir(parents=True, exist_ok=True)
    git_dir = mirror / ".git"
    if not git_dir.exists():
        run(["git", "init", "-b", "main"], cwd=mirror)
        ident = gh("api", "user", "--jq", '"\\(.id)+\\(.login)@users.noreply.github.com"').stdout.decode().strip().strip('"')
        run(["git", "config", "user.name", "aRczi137"], cwd=mirror)
        run(["git", "config", "user.email", ident or "aRczi137@users.noreply.github.com"], cwd=mirror)
        run(["git", "remote", "add", "origin", f"https://github.com/{REPO}.git"], cwd=mirror)

    ignore_dirs = {".git", "build", "dist", "__pycache__", ".blood-cache", ".cache"}
    ignore_files = {"libomnidash.so"}

    # Remove everything in mirror except .git, then copy fresh source tree.
    for entry in mirror.iterdir():
        if entry.name == ".git":
            continue
        if entry.is_dir():
            shutil.rmtree(entry, ignore_errors=True)
        else:
            entry.unlink(missing_ok=True)

    def copy_tree(src: Path, dst: Path) -> None:
        dst.mkdir(parents=True, exist_ok=True)
        for item in sorted(src.iterdir()):
            if item.is_dir():
                if item.name in ignore_dirs:
                    continue
                copy_tree(item, dst / item.name)
            else:
                if item.name in ignore_files or item.suffix.lower() in (".keystore", ".jks", ".apk", ".exe"):
                    continue
                shutil.copy2(item, dst / item.name)

    copy_tree(WD, mirror)

    # Safety guard: never commit secrets even by accident.
    for p in mirror.rglob("*"):
        if p.is_file() and ".git" not in p.parts:
            if p.name in ("release-signing-key.pem", "keystore.properties", "keystore-pass.txt"):
                sys.exit(f"refusing to commit secret file {p}")

    run(["git", "add", "-A"], cwd=mirror)
    st = run(["git", "status", "--porcelain"], cwd=mirror).stdout.decode("utf-8", errors="replace").strip()
    if st:
        run(["git", "commit", "-m", f"OmniDash {version_name} ({tag})"], cwd=mirror)
    run(["git", "branch", "-M", "main"], cwd=mirror)
    push = run(["git", "push", "-u", "origin", "main"], cwd=mirror, check=False)
    if push.returncode != 0:
        # Bring in remote main if GitHub created an initial commit (non-force fast-forward merge).
        run(["git", "fetch", "origin"], cwd=mirror)
        run(["git", "merge", "origin/main", "--no-edit", "-m", f"Merge remote main for {tag}"], cwd=mirror)
        run(["git", "push", "-u", "origin", "main"], cwd=mirror)
    gh("repo", "edit", REPO, "--default-branch", "main")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", help="app versionName X.Y.Z (default: bump patch from version.json)")
    ap.add_argument("--version-code", type=int, help="Android versionCode (default: current + 1)")
    ap.add_argument("--helper-version", help="helperVersion X.Y.Z (default: unchanged from helper/version.go)")
    ap.add_argument("--tag", help="release tag (default: v<version>)")
    ap.add_argument("--notes", help="release notes markdown")
    ap.add_argument("--notes-file", help="path to release notes markdown file")
    ap.add_argument("--publish", action="store_true")
    ap.add_argument("--overwrite", action="store_true", help="allow replacing assets on an already existing tag (testing only)")
    ap.add_argument("--skip-tests", action="store_true")
    args = ap.parse_args()

    cur_ver = json.loads((WD / "version.json").read_text(encoding="utf-8"))
    version_name = args.version or bump_patch(cur_ver["version_name"])
    version_code = args.version_code if args.version_code is not None else int(cur_ver["version_code"]) + 1
    if args.publish and not args.overwrite:
        remote_code = remote_latest_app_code()
        if int(version_code) <= remote_code:
            sys.exit(f"published versionCode {version_code} must be greater than published GitHub release versionCode {remote_code}")

    helper_version = args.helper_version or read_helper_version()
    tag = args.tag or f"v{version_name}"

    print(f"Building OmniDash {version_name} (versionCode {version_code}), helper {helper_version}, tag {tag}, publish={args.publish}")
    keys = release_keys.ensure_keys(write_go=True)

    write_version_files(version_name, version_code)
    write_helper_version(helper_version)

    # Confirm updater points at OmniDash release repo.
    upd_go = (HELPER_DIR / "update.go").read_text(encoding="utf-8")
    if "api.github.com/repos/aRczi137/omnidash/releases/latest" not in upd_go:
        sys.exit("helper/update.go latestReleaseURL is not aRczi137/omnidash - refusing build")

    out_dir = WD / "build" / "release" / tag
    if out_dir.exists():
        shutil.rmtree(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    if not args.skip_tests:
        run([str(BLOOD), "check", "--all-errors"], cwd=WD)
        t = run([str(BLOOD), "test", "--engine", "vm"], cwd=WD)
        print(t.stdout.decode("utf-8", errors="replace").strip())
        run([str(GO), "vet", "."], cwd=HELPER_DIR)
        run([str(GO), "test", ".", "-count=1"], cwd=HELPER_DIR)
        print("Unit tests: Blood + Go passed.")

    run([str(BLOOD), "build", "omnidash.main", "--emit", "cdylib", "--target", "android-arm64", "-o", "libomnidash.so"], cwd=WD)

    apk_path = out_dir / "OmniDash.apk"
    ps = run([
        "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
        str(WD / "scripts" / "package-apk.ps1"),
        "-ProjectDir", str(WD), "-Output", str(apk_path), "-Release",
    ], cwd=WD, check=False)
    ps_out = (ps.stdout or b"").decode("utf-8", errors="replace")
    if "APK ready:" not in ps_out:
        print(ps_out)
        print((ps.stderr or b"").decode("utf-8", errors="replace"))
        sys.exit("package-apk.ps1 failed")

    verify_apk(apk_path, version_code, version_name, keys["cert_sha256"])

    exe_path = out_dir / "Omni360Helper.exe"
    run([str(GO), "build", "-ldflags", "-H=windowsgui", "-o", str(exe_path), "."], cwd=HELPER_DIR)
    vout = subprocess.run([str(exe_path), "-version"], capture_output=True)
    vtext = (vout.stdout or b"").decode("utf-8", errors="replace").strip()
    print("Helper -version:", vtext)
    if f"Omni360 Helper {helper_version} " not in vtext + " ":
        sys.exit(f"built helper reports wrong version: {vtext}")

    # Sign ECDSA .sig files (verified against helper/updatekey.go inside release_keys.sign_file).
    release_keys.sign_file(apk_path, Path(keys["ecdsa_key"]))
    release_keys.sign_file(exe_path, Path(keys["ecdsa_key"]))

    (out_dir / "Omni360Helper-version.txt").write_text(helper_version + "\n", encoding="ascii", newline="\n")
    apk_bytes = apk_path.read_bytes()
    manifest = {
        "app_version_name": version_name,
        "app_version_code": version_code,
        "helper_version": helper_version,
        "apk_file": "OmniDash.apk",
        "apk_size": len(apk_bytes),
        "apk_sha256": hashlib.sha256(apk_bytes).hexdigest(),
    }
    (out_dir / "omnidash-release.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8", newline="\n")

    notes = args.notes
    if args.notes_file:
        notes = Path(args.notes_file).read_text(encoding="utf-8")
    if not notes:
        notes = f"OmniDash {version_name}\n"
    notes_path = out_dir / "release-notes.md"
    notes_path.write_text(notes, encoding="utf-8", newline="\n")

    # Refresh dist/ with release-signed deliverables (user's install files).
    dist = WD / "dist"
    dist.mkdir(parents=True, exist_ok=True)
    shutil.copy2(apk_path, dist / "OmniDash.apk")
    shutil.copy2(exe_path, dist / "Omni360Helper.exe")
    print("Refreshed dist/ with release-signed APK and new helper.")

    asset_paths = [str(out_dir / name) for name in RELEASE_ASSETS]
    for p in asset_paths:
        if not Path(p).is_file() or Path(p).stat().st_size == 0:
            sys.exit(f"missing or empty asset {p}")

    if args.publish:
        rview = gh("repo", "view", REPO, check=False)
        if rview.returncode != 0:
            gh("repo", "create", REPO, "--public", "--description", "OmniDash Android app and PC helper updates for Omni360")

        existing = gh("release", "view", tag, "--repo", REPO, check=False)
        if existing.returncode == 0:
            if not args.overwrite:
                sys.exit(f"Release {tag} already exists on {REPO} - refusing to overwrite (use --overwrite only for explicit test tags)")
            gh("release", "upload", tag, *asset_paths, "--clobber", "--repo", REPO)
        else:
            sync_source_mirror(tag, version_name)
            gh("release", "create", tag, *asset_paths, "--repo", REPO,
               "--title", f"OmniDash {version_name}", "--notes-file", str(notes_path),
               "--target", "main", "--latest")

        # Verify latest release and asset set via GitHub API.
        api = gh("api", f"repos/{REPO}/releases/latest")
        rel = json.loads(api.stdout.decode("utf-8"))
        names = {a["name"] for a in rel.get("assets", [])}
        missing = [a for a in RELEASE_ASSETS if a not in names]
        print(f"Published release {rel['tag_name']} (draft={rel['draft']}, prerelease={rel['prerelease']}), assets={sorted(names)}")
        if rel["tag_name"] != tag or missing or rel["draft"] or rel["prerelease"]:
            sys.exit(f"Release verification failed: tag={rel['tag_name']} missing={missing}")

    print("DONE:", str(out_dir))


if __name__ == "__main__":
    main()
