"""Prepare the FFmpeg dependencies used for the FFShare Plus debug build."""
import hashlib
from pathlib import Path
import shutil
import subprocess
import tempfile
import urllib.request
import zipfile

COMMIT = "1022763a9488f0995db6505d4d4142347714758d"
APK = "https://github.com/caydey/ffshare/releases/download/u2.0.0/FFShare_2.0.0.apk"
SHA256 = "98036668fa334774dd592ca3c8d34834473c6beca201ce770d3803736ad707b3"
libs = Path(__file__).resolve().parent / "app/libs"
libs.mkdir(parents=True, exist_ok=True)
target = libs / "ffmpeg"
if target.exists() or (libs / "ffmpeg-kit-next-8.1.1.aar").is_file():
    print("FFmpeg dependencies already present.")
    raise SystemExit(0)

with tempfile.TemporaryDirectory(dir=libs) as temp:
    root = Path(temp)
    kit = root / "kit"
    subprocess.run(["git", "clone", "--depth", "1", "--branch", "v8.1.1",
                    "https://github.com/arthenica/ffmpeg-kit-next.git", str(kit)], check=True)
    if subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=kit).decode().strip() != COMMIT:
        raise SystemExit("Unexpected FFmpegKitNext revision")
    apk = root / "upstream.apk"
    urllib.request.urlretrieve(APK, apk)
    if hashlib.sha256(apk.read_bytes()).hexdigest() != SHA256:
        raise SystemExit("Unexpected FFShare APK checksum")
    out = root / "ffmpeg"
    shutil.copytree(kit / "android/ffmpeg-kit-next-android-lib/src/main/kotlin", out / "kotlin")
    shutil.copyfile(kit / "LICENSE", out / "LICENSE")
    with zipfile.ZipFile(apk) as archive:
        for abi in ("arm64-v8a", "armeabi-v7a"):
            dest = out / "jniLibs" / abi
            dest.mkdir(parents=True)
            for entry in archive.namelist():
                path = Path(entry)
                if path.parent == Path("lib") / abi and path.suffix == ".so":
                    (dest / path.name).write_bytes(archive.read(entry))
    out.rename(target)
print("FFmpeg dependencies ready.")
