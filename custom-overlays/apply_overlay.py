#!/usr/bin/env python3
"""Apply any full-file custom overlays onto the working tree.

Previously this directory stored full-file snapshots of Settings.java and
GmsCoreSupportPatch.java (now MicroGSupportPatch.java). Full-file snapshots rot
every time upstream adds settings or methods:
  - Settings.java rotted on 2026-11-07/08 and again on 2026-11-30 (missing 80
    upstream settings -> 135 "cannot find symbol" compile errors).
  - GmsCoreSupportPatch.java rotted when upstream renamed it to
    MicroGSupportPatch.java and added denySupervisedAccountCapability /
    isRemoteAuthSupported / isRemoteAuthEnabled.

Both files are now kept at upstream's version and patched programmatically by
scripts/ensure_gms_fork_markers.py and scripts/apply_custom_defaults.py, which
preserve all upstream additions while enforcing every fork customization.

Usage: python3 custom-overlays/apply_overlay.py   (run from the repo root)
"""
import shutil
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
OVERLAY_DIR = REPO_ROOT / "custom-overlays" / "files"

# Keep empty unless a file truly cannot be maintained via targeted patch scripts.
OVERLAY_FILES: list[str] = []


def main() -> int:
    applied = 0
    for rel in OVERLAY_FILES:
        src = OVERLAY_DIR / rel
        dst = REPO_ROOT / rel
        if not src.exists():
            print(f"Error: overlay file missing: {src}")
            return 1
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dst)
        print(f"Applied overlay: {rel}")
        applied += 1
    print(f"Overlay applied: {applied} file(s).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
