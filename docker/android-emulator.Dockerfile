FROM ghcr.io/cirruslabs/android-sdk:35

# The base image is a build-only SDK image. Add the emulator runtime and one
# system image so we can run the APK without Android Studio.
ENV ANDROID_AVD_HOME=/root/.android/avd
ENV PATH=${PATH}:/opt/android-sdk-linux/emulator:/opt/android-sdk-linux/platform-tools

RUN yes | /opt/android-sdk-linux/cmdline-tools/latest/bin/sdkmanager --licenses >/dev/null \
    && /opt/android-sdk-linux/cmdline-tools/latest/bin/sdkmanager \
        "emulator" \
        "system-images;android-35;default;x86_64"
