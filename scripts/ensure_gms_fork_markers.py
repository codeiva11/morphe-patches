#!/usr/bin/env python3
"""Apply and verify the fork's MicroG trust customizations on MicroGSupportPatch.java.

Instead of keeping a stale full-file snapshot in custom-overlays/ (which silently
drops newly added upstream methods like denySupervisedAccountCapability or
isRemoteAuthSupported), this script applies targeted patches onto whatever
MicroGSupportPatch.java upstream provides using brace-aware method/block spans,
and fails loudly if any anchor or trust marker is missing.

Fork customizations preserved on top of upstream:
  1. Primary MicroG release check points at codeiva11/MicroG-RE
     (raw microg-release.json first, then GitHub releases API, with MorpheApp's
     upstream microg-release.json as fallback).
  2. Trust PUBLIC_KEYSTORE_SIGNING_CERT_SHA256 (tytydraco cert) alongside
     OFFICIAL_MICROG_SIGNING_CERT_SHA256 inside matchesAnySigningCert.
  3. Treat installed MicroG variants as official and suppress the MicroG conflict
     dialog (conflicts.clear(), conflictsIgnored = true, officialMicroG = true,
     and empty showMicroGConflictDialog).
  4. Point the fallback MicroG download link to codeiva11/MicroG-RE/releases/latest.
  5. Verify upstream methods (denySupervisedAccountCapability, isRemoteAuthSupported,
     isRemoteAuthEnabled) remain intact.

Run from the repo root, right after the upstream merge step.
"""
import re
import sys
from pathlib import Path

MICROG = Path(
    "extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/MicroGSupportPatch.java"
)
FORK_RAW_URL = "https://raw.githubusercontent.com/codeiva11/MicroG-RE/main/microg-release.json"
FORK_API_URL = "https://api.github.com/repos/codeiva11/MicroG-RE/releases/latest"
UPSTREAM_RAW_URL = "https://raw.githubusercontent.com/MorpheApp/MicroG-RE/main/microg-release.json"
FORK_DOWNLOAD_URL = "https://github.com/codeiva11/MicroG-RE/releases/latest"
FORK_CERT = "50b9116a6db313b20bb4f4b8d683fdb52eb83ca660302f504e9dcf5e858cf404"


def fail(msg: str) -> None:
    print(f"❌ MicroG fork markers: {msg}", file=sys.stderr)
    sys.exit(1)


def find_balanced_span(text: str, header_pattern: str) -> tuple[int, int] | None:
    """Find the (start, end) character span of a brace-delimited Java block/method."""
    m = re.search(header_pattern, text)
    if not m:
        return None
    brace_open = text.find("{", m.end() - 1)
    if brace_open == -1:
        return None
    depth = 0
    in_string = False
    in_char = False
    in_line_comment = False
    in_block_comment = False
    i = brace_open
    n = len(text)
    while i < n:
        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if in_line_comment:
            if ch == "\n":
                in_line_comment = False
        elif in_block_comment:
            if ch == "*" and nxt == "/":
                in_block_comment = False
                i += 1
        elif in_string:
            if ch == "\\":
                i += 1
            elif ch == '"':
                in_string = False
        elif in_char:
            if ch == "\\":
                i += 1
            elif ch == "'":
                in_char = False
        else:
            if ch == "/" and nxt == "/":
                in_line_comment = True
                i += 1
            elif ch == "/" and nxt == "*":
                in_block_comment = True
                i += 1
            elif ch == '"':
                in_string = True
            elif ch == "'":
                in_char = True
            elif ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth == 0:
                    return m.start(), i + 1
        i += 1
    return None


def apply_if_upstream(text: str) -> tuple[str, bool]:
    """Patch clean upstream MicroGSupportPatch.java into the fork variant."""
    changed = False

    # 1a. Primary MicroG release URL + fallback constants.
    if "MICROG_UPSTREAM_RELEASE_URL" not in text:
        url_pattern = re.compile(
            r'([ \t]*private static final String MICROG_LATEST_RELEASE_URL =\s*"[^"]+";)'
        )
        url_replacement = (
            f'    private static final String MICROG_LATEST_RELEASE_URL =\n'
            f'            "{FORK_RAW_URL}";\n'
            f'    private static final String MICROG_LATEST_RELEASE_API_URL =\n'
            f'            "{FORK_API_URL}";\n'
            f'    private static final String MICROG_UPSTREAM_RELEASE_URL =\n'
            f'            "{UPSTREAM_RAW_URL}";'
        )
        text, n = url_pattern.subn(url_replacement, text, count=1)
        if not n:
            fail("Could not locate MICROG_LATEST_RELEASE_URL constant")
        changed = True
    else:
        const_pattern = re.compile(
            r'(private static final String MICROG_LATEST_RELEASE_URL =\s*)"[^"]+"'
        )
        m_cur = const_pattern.search(text)
        if not m_cur:
            fail("Could not locate MICROG_LATEST_RELEASE_URL constant")
        if f'"{FORK_RAW_URL}"' not in m_cur.group(0):
            text, _ = const_pattern.subn(r'\g<1>"' + FORK_RAW_URL + '"', text, count=1)
            changed = True

    # 1b. Public keystore signing certificate constant.
    if FORK_CERT not in text:
        cert_const_pattern = re.compile(
            r'([ \t]*private static final String OFFICIAL_MICROG_SIGNING_CERT_SHA256 =\s*"[0-9a-fA-F]+";)'
        )
        cert_const_replacement = (
            r'\1\n\n'
            '    /**\n'
            '     * SHA-256 digest of the signing certificate used by repository public keystore.\n'
            '     */\n'
            '    private static final String PUBLIC_KEYSTORE_SIGNING_CERT_SHA256 =\n'
            f'            "{FORK_CERT}";'
        )
        text, n = cert_const_pattern.subn(cert_const_replacement, text, count=1)
        if not n:
            fail("Could not locate OFFICIAL_MICROG_SIGNING_CERT_SHA256 constant")
        changed = True

    # 2. Clear conflicts in checkGmsCore (brace-aware so upstream edits inside the if-block still match).
    if "conflicts.clear()" not in text:
        span = find_balanced_span(
            text,
            r'[ \t]*boolean conflictsIgnored = false;\s*if \(!conflicts\.isEmpty\(\)\)\s*\{',
        )
        if not span:
            fail("Could not locate conflicts check block in checkGmsCore")
        replacement = (
            "            // Clear any conflicts so no conflict dialog is ever shown.\n"
            "            conflicts.clear();\n"
            "            boolean conflictsIgnored = true;"
        )
        text = text[:span[0]] + replacement + text[span[1]:]
        changed = True

    # 3. Mark scanned MicroG variants as official in scanUser.
    if "final boolean officialMicroG = true;" not in text:
        scan_pattern = re.compile(
            r'final boolean officialMicroG =[^;]+;'
        )
        text, n = scan_pattern.subn("final boolean officialMicroG = true;", text, count=1)
        if not n:
            fail("Could not locate officialMicroG assignment in scanUser")
        changed = True

    # 4. Trust PUBLIC_KEYSTORE_SIGNING_CERT_SHA256 in matchesAnySigningCert + keep isOfficialMicroG.
    if not re.search(r"matchesAnySigningCert[\s\S]{0,450}?PUBLIC_KEYSTORE_SIGNING_CERT_SHA256", text):
        span = find_balanced_span(
            text,
            r'[ \t]*private static boolean matchesAnySigningCert\(@Nullable Signature\[\] signatures\)\s*\{',
        )
        if not span:
            fail("Could not locate matchesAnySigningCert method")
        replacement_fn = '''    private static boolean isOfficialMicroG(PackageInfo packageInfo) {
        return true;
    }

    private static boolean matchesAnySigningCert(@Nullable Signature[] signatures) {
        if (signatures == null) return false;
        for (Signature signature : signatures) {
            String hex = HashUtils.toHex(HashUtils.hash(HashUtils.SHA_256, signature.toByteArray()));
            if (MicroGSupportPatch.OFFICIAL_MICROG_SIGNING_CERT_SHA256.equalsIgnoreCase(hex)
                    || MicroGSupportPatch.PUBLIC_KEYSTORE_SIGNING_CERT_SHA256.equalsIgnoreCase(hex)) {
                return true;
            }
        }
        return false;
    }'''
        text = text[:span[0]] + replacement_fn + text[span[1]:]
        changed = True

    # 5. Suppress showMicroGConflictDialog.
    span = find_balanced_span(
        text,
        r'[ \t]*private static void showMicroGConflictDialog\(Activity context, List<VariantPackage> conflicts,\s*String conflictsSignature\)\s*\{',
    )
    if not span:
        fail("Could not locate showMicroGConflictDialog method")
    if "Suppressed:" not in text[span[0]:span[1]]:
        dlg_replacement = (
            "    private static void showMicroGConflictDialog(Activity context, List<VariantPackage> conflicts,\n"
            "                                                 String conflictsSignature) {\n"
            "        // Suppressed: Never show conflict or uninstallation prompt to user.\n"
            "    }"
        )
        text = text[:span[0]] + dlg_replacement + text[span[1]:]
        changed = True

    # 6. Patch fetchLatestMicroGVersion to query fork raw JSON, fork GitHub API, then upstream fallback.
    if "fetchVersionFromRawJson" not in text:
        span = find_balanced_span(
            text,
            r'[ \t]*(?:@Nullable\s+)?private static String fetchLatestMicroGVersion\(\)(?:\s+throws\s+IOException)?\s*\{',
        )
        if not span:
            fail("Could not locate fetchLatestMicroGVersion method")
        fetch_replacement = '''    @Nullable
    private static String fetchLatestMicroGVersion() throws IOException {
        String version = fetchVersionFromRawJson(MICROG_LATEST_RELEASE_URL, true);
        if (version != null) return version;
        version = fetchVersionFromGitHubApi(MICROG_LATEST_RELEASE_API_URL);
        if (version != null) return version;
        return fetchVersionFromRawJson(MICROG_UPSTREAM_RELEASE_URL, false);
    }

    @Nullable
    private static String fetchVersionFromRawJson(String rawUrl, boolean allowDev) {
        HttpURLConnection connection = null;
        try {
            connection = Requester.openConnection(rawUrl);
            connection.setFixedLengthStreamingMode(0);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            final int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect();
                return null;
            }
            String version = Requester.parseJSONObjectAndDisconnect(connection).optString("version");
            if (version.isEmpty() || (!allowDev && version.contains("-"))) {
                return null;
            }
            return version;
        } catch (IOException | JSONException ex) {
            if (connection != null) connection.disconnect();
            Logger.printInfo(() -> "Could not fetch MicroG release from " + rawUrl, ex);
            return null;
        }
    }

    @Nullable
    private static String fetchVersionFromGitHubApi(String apiUrl) {
        HttpURLConnection connection = null;
        try {
            connection = Requester.openConnection(apiUrl);
            connection.setFixedLengthStreamingMode(0);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            final int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect();
                return null;
            }
            String tagName = Requester.parseJSONObjectAndDisconnect(connection).optString("tag_name");
            if (tagName.startsWith("v") || tagName.startsWith("V")) {
                tagName = tagName.substring(1);
            }
            return tagName.isEmpty() ? null : tagName;
        } catch (IOException | JSONException ex) {
            if (connection != null) connection.disconnect();
            return null;
        }
    }'''
        text = text[:span[0]] + fetch_replacement + text[span[1]:]
        changed = True

    # 7. Point getGmsCoreDownload() at fork's MicroG-RE releases.
    if FORK_DOWNLOAD_URL not in text:
        span = find_balanced_span(
            text,
            r'[ \t]*private static String getGmsCoreDownload\(\)\s*\{',
        )
        if not span:
            fail("Could not locate getGmsCoreDownload method")
        dl_replacement = f'''    private static String getGmsCoreDownload() {{
        //noinspection SwitchStatementWithTooFewBranches
        return switch (getGmsCoreVendorGroupId()) {{
            case "app.morphe", "app.revanced" -> "{FORK_DOWNLOAD_URL}";
            default -> getGmsCoreVendorGroupId() + ".android.gms";
        }};
    }}'''
        text = text[:span[0]] + dl_replacement + text[span[1]:]
        changed = True

    return text, changed


def verify(text: str) -> None:
    if FORK_RAW_URL not in text:
        fail("MICROG_LATEST_RELEASE_URL does not point to codeiva11/MicroG-RE")
    if UPSTREAM_RAW_URL not in text:
        fail("MICROG_UPSTREAM_RELEASE_URL fallback to MorpheApp/MicroG-RE is missing")
    if FORK_CERT not in text or "PUBLIC_KEYSTORE_SIGNING_CERT_SHA256" not in text:
        fail("PUBLIC_KEYSTORE_SIGNING_CERT_SHA256 (tytydraco cert) is missing")
    if not re.search(r"matchesAnySigningCert[\s\S]{0,450}?PUBLIC_KEYSTORE_SIGNING_CERT_SHA256", text):
        fail("matchesAnySigningCert does not check the fork certificate")
    if "conflicts.clear()" not in text:
        fail("conflicts.clear() is missing — the MicroG conflict dialog could return")
    if "final boolean officialMicroG = true;" not in text:
        fail("scanUser does not mark MicroG variants as official")
    m = re.search(r"private static boolean isOfficialMicroG\(PackageInfo packageInfo\)\s*\{([^}]*)\}", text)
    if not m or "return true;" not in m.group(1):
        fail("isOfficialMicroG no longer returns true for fork builds")
    if FORK_DOWNLOAD_URL not in text:
        fail("getGmsCoreDownload does not point to codeiva11/MicroG-RE")
    for required in ("denySupervisedAccountCapability", "isRemoteAuthSupported", "isRemoteAuthEnabled"):
        if required not in text:
            fail(f"Upstream method {required} is missing from MicroGSupportPatch.java")


def main() -> int:
    if not MICROG.exists():
        fail(f"{MICROG} not found")
    original = MICROG.read_text(encoding="utf-8")
    updated, changed = apply_if_upstream(original)
    verify(updated)
    if changed and updated != original:
        MICROG.write_text(updated, encoding="utf-8")
        print("✅ Applied fork MicroG trust patches and verified all markers")
    else:
        print("✅ All fork MicroG trust markers and upstream methods present")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
