// Points Download at the newest stable release's APK, or the newest pre-release while there is no stable one.
// Without the API (offline, rate-limited) it stays on the releases page.
const RELEASES_API = "https://api.github.com/repos/VibeyFin/VibeyFin/releases?per_page=20";

async function linkLatestApk() {
  const button = document.getElementById("download");
  const response = await fetch(RELEASES_API, { headers: { Accept: "application/vnd.github+json" } });
  if (!response.ok) return;
  const releases = await response.json();
  const release = releases.find((candidate) => !candidate.prerelease) ?? releases[0];
  const apk = release?.assets?.find((asset) => asset.name.endsWith(".apk"));
  if (!apk) return;
  button.href = apk.browser_download_url;
  button.textContent = `Download for Android (${release.tag_name})`;
}

linkLatestApk().catch(() => {});
