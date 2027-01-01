#!/usr/bin/env bash
# 在 x86_64 Linux 上构建 jcc-ai 的可重复脚本（需网络）
set -euo pipefail
SDK=${ANDROID_HOME:-$HOME/android-sdk}
BT=$SDK/build-tools/34.0.0
mkdir -p "$SDK/cmdline-tools"
if [ ! -x "$BT/aapt2" ]; then
  url=https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  python3 - "$url" <<'PY'
import urllib.request,sys,zipfile
u=sys.argv[1]; d='/tmp/cmdtools.zip'
urllib.request.urlretrieve(u,d); zipfile.ZipFile(d).extractall('/tmp/cmd')
PY
  mkdir -p "$SDK/cmdline-tools/latest"; cp -r /tmp/cmd/cmdline-tools/* "$SDK/cmdline-tools/latest/"
  yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" "platforms;android-34" "build-tools;34.0.0" "platform-tools"
fi
echo "sdk.dir=$SDK" > local.properties
if [ ! -x /opt/gradle-8.7/bin/gradle ]; then
  python3 - <<'PY'
import urllib.request,zipfile
u='https://services.gradle.org/distributions/gradle-8.7-bin.zip'
urllib.request.urlretrieve(u,'/tmp/gradle-8.7-bin.zip')
zipfile.ZipFile('/tmp/gradle-8.7-bin.zip').extractall('/opt')
PY
fi
exec /opt/gradle-8.7/bin/gradle :app:assembleDebug
