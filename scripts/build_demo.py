"""Build the offline OmniDash Demo APK (separate package, sample data, no helper).

Usage: python scripts/build_demo.py
Output: build/OmniDash-Demo.apk and dist/OmniDash-Demo.apk

Temporarily switches DEMO_BUILD, the package/label in AndroidManifest.xml,
package.blood's FFI symbol list, version.json and the demo reader export, then
restores every touched file byte-for-byte before exiting.
"""
from pathlib import Path
import os
import shutil
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import release_dash as rd

WD = rd.WD
DEMO_PKG = "org.omnidash.demo"
DEMO_LABEL = "OmniDash Demo"
DEMO_VERSION_NAME = "0.23.0"
DEMO_VERSION_CODE = 23



READER_EXPORT_CLEAN = """

// Compiled only into the demo APK (appended temporarily by scripts/build_demo.py).
@export("blood_android_reader")
pub fn android_reader(handle: u64, mut out: [u8]) -> u64 {
    let res = std.hot.try_with_box_mut<State, Vec<u8>>(handle, |mut st| {
        if !st.model.reader_on { return Vec.new<u8>() }
        st.model.reader_proj.clone()
    })
    let packed = res ?? Vec.new<u8>()
    if packed.len() == 0u64 { return 0u64 }
    ed_receive_write(packed.view_of(), mut out)
}
"""


def verify_demo_apk(apk: Path) -> None:
    aapt2 = rd.BT_DIR / "aapt2.exe"
    p = subprocess.run([str(aapt2), "dump", "badging", str(apk)], capture_output=True)
    out = (p.stdout or b"").decode("utf-8", errors="replace")
    if p.returncode != 0:
        sys.exit(f"aapt2 dump badging failed for {apk}")
    if "package: name='org.omnidash.demo'" not in out:
        sys.exit(f"demo APK has wrong package name:\n{out[:500]}")
    if "application-label:'OmniDash Demo'" not in out:
        sys.exit(f"demo APK has wrong launcher label:\n{out[:500]}")
    if f"versionName='{DEMO_VERSION_NAME}'" not in out or f"versionCode='{DEMO_VERSION_CODE}'" not in out:
        sys.exit(f"demo APK has wrong version attributes:\n{out[:500]}")
    s = subprocess.run(
        [str(rd.BT_DIR / "apksigner.bat"), "verify", "--print-certs", str(apk)],
        capture_output=True,
    )
    if s.returncode != 0:
        sys.exit("demo APK signature verification failed")


def main() -> None:
    flag = WD / "demo.blood"
    manifest = WD / "android" / "AndroidManifest.xml"
    pkg_manifest = WD / "package.blood"
    ver_json = WD / "version.json"
    ver_blood = WD / "version.blood"
    so_path = WD / "libomnidash.so"
    backups: dict[Path, bytes] = {}
    for f in (flag, manifest, pkg_manifest, ver_json, ver_blood):
        backups[f] = f.read_bytes()
    so_bak = so_path.read_bytes() if so_path.exists() else None

    demo_fonts = WD / "android" / "demo-assets" / "fonts"
    assets_fonts = WD / "android" / "assets" / "fonts"
    copied_fonts: list[Path] = []

    flag_txt = backups[flag].decode("utf-8")
    if "const DEMO_BUILD: bool = false" not in flag_txt:
        sys.exit("demo.blood is missing 'const DEMO_BUILD: bool = false'")
    manifest_txt = backups[manifest].decode("utf-8")
    for needle in ('package="org.omnidash.app"', 'android:label="OmniDash"', "org.omnidash.app.apkprovider"):
        if needle not in manifest_txt:
            sys.exit(f"AndroidManifest.xml is missing expected text: {needle}")
    pkg_txt = backups[pkg_manifest].decode("utf-8")
    if '"blood_android_snapshot",' not in pkg_txt or '"blood_android_reader"' in pkg_txt:
        sys.exit("package.blood is not in the expected production state")

    try:
        flag.write_text(
            flag_txt.replace("const DEMO_BUILD: bool = false", "const DEMO_BUILD: bool = true", 1)
            + READER_EXPORT_CLEAN.lstrip("\n"),
            encoding="utf-8", newline="\n",
        )
        manifest_txt = manifest_txt.replace('package="org.omnidash.app"', f'package="{DEMO_PKG}"', 1)
        manifest_txt = manifest_txt.replace('android:label="OmniDash"', f'android:label="{DEMO_LABEL}"', 1)
        manifest_txt = manifest_txt.replace("org.omnidash.app.apkprovider", f"{DEMO_PKG}.apkprovider", 1)
        manifest.write_text(manifest_txt, encoding="utf-8", newline="\n")

        pkg_new = pkg_txt.replace('"blood_android_snapshot",', '"blood_android_snapshot",\n            "blood_android_reader",', 1)
        pkg_manifest.write_text(pkg_new, encoding="utf-8", newline="\n")

        ver_json.write_text(
            '{\n  "version_name": "' + DEMO_VERSION_NAME + '",\n  "version_code": ' + str(DEMO_VERSION_CODE) + '\n}\n',
            encoding="utf-8", newline="\n",
        )
        # package-apk.ps1 rewrites version.blood after blood build; write it now so lib gets demo version.
        ver_blood.write_text(
            "namespace omnidash\n\n"
            "// Generated from version.json by scripts/package-apk.ps1 and scripts/release_dash.py.\n"
            f'const APP_VERSION_NAME: str = "{DEMO_VERSION_NAME}"\n'
            f"const APP_VERSION_CODE: i64 = {DEMO_VERSION_CODE}i64\n",
            encoding="utf-8", newline="\n",
        )

        # IBM Plex fonts are production assets now; copy only any missing demo font.
        if demo_fonts.is_dir():
            assets_fonts.mkdir(parents=True, exist_ok=True)
            for src in sorted(demo_fonts.iterdir()):
                if src.is_file():
                    dst = assets_fonts / src.name
                    if dst.exists():
                        continue
                    shutil.copy2(src, dst)
                    copied_fonts.append(dst)

        rd.run([str(rd.BLOOD), "check", "--all-errors"], cwd=WD)
        rd.run([str(rd.BLOOD), "build", "omnidash.main", "--emit", "cdylib", "--target", "android-arm64", "-o", "libomnidash.so"], cwd=WD)

        apk = WD / "build" / "OmniDash-Demo.apk"
        ps = rd.run([
            "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
            str(WD / "scripts" / "package-apk.ps1"),
            "-ProjectDir", str(WD), "-Output", str(apk), "-Release",
        ], cwd=WD, check=False)
        ps_out = (ps.stdout or b"").decode("utf-8", errors="replace")
        if "APK ready:" not in ps_out:
            print(ps_out)
            print((ps.stderr or b"").decode("utf-8", errors="replace"))
            sys.exit("package-apk.ps1 failed for demo build")
        verify_demo_apk(apk)

        dist = WD / "dist"
        dist.mkdir(exist_ok=True)
        shutil.copy2(apk, dist / "OmniDash-Demo.apk")
        print("Demo APK ready:", apk)
        print("Copied to:", dist / "OmniDash-Demo.apk")
    finally:
        # Restore production sources byte-for-byte even when a build step fails.
        for f, data in backups.items():
            f.write_bytes(data)
        if so_bak is not None:
            so_path.write_bytes(so_bak)
        for dst in copied_fonts:
            dst.unlink(missing_ok=True)
        rd.run([str(rd.BLOOD), "check", "--all-errors"], cwd=WD, check=False)


if __name__ == "__main__":
    main()
