#!/usr/bin/env bash
# Installs the tools build.sh expects (same as the README), for GitHub Actions on ubuntu-24.04.
set -euo pipefail
sudo apt-get update -q
sudo apt-get install -y -q apksigner zipalign dalvik-exchange aapt android-sdk-platform-23
# android.jar (API 35) to compile against: the runner's preinstalled Android SDK has it.
jar="$ANDROID_HOME/platforms/android-35/android.jar"
if [ ! -f "$jar" ]; then
  yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-35" > /dev/null
fi
echo "ANDROID_JAR=$jar" >> "$GITHUB_ENV"
echo "RES_JAR=/usr/lib/android-sdk/platforms/android-23/android.jar" >> "$GITHUB_ENV"
