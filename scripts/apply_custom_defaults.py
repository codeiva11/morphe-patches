#!/usr/bin/env python3
import re
import sys
from pathlib import Path

settings_file = Path("extensions/youtube/src/main/java/app/morphe/extension/youtube/settings/Settings.java")
if not settings_file.exists():
    print(f"Error: {settings_file} not found!")
    sys.exit(1)

content = settings_file.read_text(encoding="utf-8")

# 1. Header logo -> PREMIUM
content, c1 = re.subn(
    r'(HEADER_LOGO\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_header_logo"\s*,\s*HeaderLogo\.)[A-Za-z0-9_]+',
    r'\g<1>PREMIUM',
    content
)

# 2. Swipe left zone -> BRIGHTNESS
content, c2 = re.subn(
    r'(SWIPE_LEFT_ZONE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_swipe_left_zone"\s*,\s*SwipeZoneAction\.)[A-Za-z0-9_]+',
    r'\g<1>BRIGHTNESS',
    content
)

# 3. Swipe right zone -> VOLUME
content, c3 = re.subn(
    r'(SWIPE_RIGHT_ZONE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_swipe_right_zone"\s*,\s*SwipeZoneAction\.)[A-Za-z0-9_]+',
    r'\g<1>VOLUME',
    content
)

# 4. Spoof video streams client type -> ANDROID_CREATOR (Android Studio)
content, c4 = re.subn(
    r'(SPOOF_VIDEO_STREAMS_CLIENT_TYPE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_spoof_video_streams_client_type"\s*,\s*ClientType\.)[A-Za-z0-9_]+',
    r'\g<1>ANDROID_CREATOR',
    content
)

# 5. SponsorBlock intro category -> SKIP_AUTOMATICALLY
content, c5 = re.subn(
    r'(SB_CATEGORY_INTRO\s*=\s*new\s*StringSetting\s*\(\s*"morphe_sb_intro"\s*,\s*)[A-Za-z0-9_]+(\.morpheKeyValue)',
    r'\g<1>SKIP_AUTOMATICALLY\g<2>',
    content
)

# 6. Play next in queue -> QueueType.MORPHE
content, c6 = re.subn(
    r'(QUEUE_TYPE\s*=\s*new\s*EnumSetting<[^>]*>\s*\(\s*"morphe_queue_type"\s*,\s*QueueType\.)[A-Za-z0-9_]+',
    r'\g<1>MORPHE',
    content
)

settings_file.write_text(content, encoding="utf-8")
print(
    f"Patched: HeaderLogo={c1}, SwipeLeft={c2}, SwipeRight={c3}, "
    f"ClientType={c4}, SbIntro={c5}, QueueType={c6}"
)
if 0 in (c1, c2, c3, c4, c5, c6):
    print("Warning: One or more settings could not be matched!")
    sys.exit(1)
print("Settings.java successfully updated with all fork defaults.")
