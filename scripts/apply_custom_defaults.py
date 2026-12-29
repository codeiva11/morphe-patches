#!/usr/bin/env python3
"""Apply and verify all fork default values on YouTube Settings.java."""
import re
import sys
from pathlib import Path

SETTINGS_FILE = Path(
    "extensions/youtube/src/main/java/app/morphe/extension/youtube/settings/Settings.java"
)
CLIENT_TYPE_FILE = Path(
    "extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/spoof/ClientType.java"
)


def main() -> int:
    if not SETTINGS_FILE.exists():
        print(f"Error: {SETTINGS_FILE} not found!", file=sys.stderr)
        return 1

    if CLIENT_TYPE_FILE.exists():
        ct_text = CLIENT_TYPE_FILE.read_text(encoding="utf-8")
        if "ANDROID_CREATOR(" not in ct_text and "ANDROID_CREATOR," not in ct_text:
            print("Error: ClientType.ANDROID_CREATOR missing in ClientType.java!", file=sys.stderr)
            return 1

    content = SETTINGS_FILE.read_text(encoding="utf-8")

    rules = [
        (
            "HeaderLogo",
            r'(HEADER_LOGO\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_header_logo"\s*,\s*HeaderLogo\.)[A-Za-z0-9_]+',
            r"\g<1>PREMIUM",
        ),
        (
            "SwipeLeft",
            r'(SWIPE_LEFT_ZONE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_swipe_left_zone"\s*,\s*SwipeZoneAction\.)[A-Za-z0-9_]+',
            r"\g<1>BRIGHTNESS",
        ),
        (
            "SwipeRight",
            r'(SWIPE_RIGHT_ZONE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_swipe_right_zone"\s*,\s*SwipeZoneAction\.)[A-Za-z0-9_]+',
            r"\g<1>VOLUME",
        ),
        (
            "ClientType",
            r'(SPOOF_VIDEO_STREAMS_CLIENT_TYPE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_spoof_video_streams_client_type"\s*,\s*ClientType\.)[A-Za-z0-9_]+',
            r"\g<1>ANDROID_CREATOR",
        ),
        (
            "SbIntro",
            r'(SB_CATEGORY_INTRO\s*=\s*new\s*StringSetting\s*\(\s*"morphe_sb_intro"\s*,\s*)[A-Za-z0-9_]+(\.morpheKeyValue)',
            r"\g<1>SKIP_AUTOMATICALLY\g<2>",
        ),
        (
            "QueueType",
            r'(QUEUE_TYPE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_queue_type"\s*,\s*QueueType\.)[A-Za-z0-9_]+',
            r"\g<1>MORPHE",
        ),
    ]

    counts = []
    for label, pattern, repl in rules:
        content, count = re.subn(pattern, repl, content)
        counts.append(f"{label}={count}")
        if count != 1:
            print(f"Error: Expected 1 match for {label}, got {count}!", file=sys.stderr)
            return 1

    SETTINGS_FILE.write_text(content, encoding="utf-8")
    print(f"Patched: {', '.join(counts)}")
    print("Settings.java successfully updated with all fork defaults.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
