export const SITE = {
  name: 'BlackBox',
  tagline: 'Virtual engine for Android',
  version: '4.0.0',
  versionCode: 400,
  packageId: 'top.niunaijun.blackbox',
  license: 'Apache-2.0',
  repo: 'https://github.com/ALEX5402/NewBlackbox',
  cloneUrl: 'https://github.com/ALEX5402/NewBlackbox.git',
  minAndroid: 'Android 5.0 (API 21)',
  maxAndroid: 'Android 14+',
  ram: '2 GB recommended',
  storage: '~2 GB free',
}

export const APKS = [
  {
    id: 'universal',
    name: 'Universal',
    abi: 'All supported ABIs',
    file: 'BlackBox_4.0.0_universal-debug.apk',
    size: '10.0 MiB',
    bytes: 10490723,
    sha256: '41c241daf3c8febe3aca00f0a210191a96ea018b6f9dd51ff6ba5a1fb86068ce',
    recommended: true,
    description: 'One package for every device. Start here if you are not sure which build you need.',
  },
  {
    id: 'arm64',
    name: 'ARM64',
    abi: 'arm64-v8a',
    file: 'BlackBox_4.0.0_arm64-v8a-debug.apk',
    size: '10.0 MiB',
    bytes: 10490723,
    sha256: '41c241daf3c8febe3aca00f0a210191a96ea018b6f9dd51ff6ba5a1fb86068ce',
    recommended: false,
    description: 'For 64-bit ARM phones and tablets — most devices released since 2016.',
  },
  {
    id: 'armv7',
    name: 'ARMv7',
    abi: 'armeabi-v7a',
    file: 'BlackBox_4.0.0_armeabi-v7a-debug.apk',
    size: '9.6 MiB',
    bytes: 10090402,
    sha256: '99c432fa8f4bd3644e0784a55a6a440954c81c9d6eaa8b9863f82e3ec074d99c',
    recommended: false,
    description: 'For older or low-end 32-bit ARM devices.',
  },
]

export const FEATURES = [
  {
    icon: 'layers',
    title: 'Virtual app cloning',
    text: 'Run multiple isolated instances of the same app. Each clone gets its own data, cache and user id.',
  },
  {
    icon: 'shield',
    title: 'Sandboxed by design',
    text: 'Every virtual app runs in an isolated process with a virtual UID, storage and service container.',
  },
  {
    icon: 'lock',
    title: 'No root required',
    text: 'Pure userspace virtualization. Sideload the APK, grant permissions and start cloning — no superuser needed.',
  },
  {
    icon: 'cpu',
    title: 'Multi-ABI engine',
    text: 'ARM64, ARMv7 and x86 binaries are supported so 32-bit and 64-bit apps both run inside the sandbox.',
  },
  {
    icon: 'eye',
    title: 'Device spoofing',
    text: 'Present a different manufacturer, model, IMEI and build fingerprint to apps that check their environment.',
  },
  {
    icon: 'mapPin',
    title: 'Fake location',
    text: 'Feed sandboxed apps custom GPS coordinates to test location flows without leaving your desk.',
  },
  {
    icon: 'globe',
    title: 'WebView & GMS',
    text: 'Browser engines, Google accounts, Play Services and WebView-based apps keep working inside the clone.',
  },
  {
    icon: 'refresh',
    title: 'Background jobs',
    text: 'WorkManager, JobScheduler and long-running services are handled so cloned apps behave like installed ones.',
  },
]

export const STEPS = [
  {
    icon: 'download',
    title: 'Install BlackBox',
    text: 'Download the universal APK, allow installs from your browser if asked, then open the app and grant storage access.',
  },
  {
    icon: 'box',
    title: 'Add your app',
    text: 'Pick an app already on your device or import an APK. BlackBox copies it into its own virtual environment.',
  },
  {
    icon: 'zap',
    title: 'Clone and test',
    text: 'Launch the clone, change the device profile or network mode, and watch logcat while you test.',
  },
]

export const REQUIREMENTS = [
  { label: 'Android version', value: '5.0 (API 21) or newer' },
  { label: 'Tested through', value: 'Android 14+' },
  { label: 'Architectures', value: 'arm64-v8a · armeabi-v7a · x86' },
  { label: 'Memory', value: '2 GB RAM recommended' },
  { label: 'Storage', value: 'About 2 GB free' },
  { label: 'Root', value: 'Not required' },
]

export const STATS = [
  { value: '4.0.0', label: 'Current version' },
  { value: 'Android 5–14+', label: 'Supported range' },
  { value: '3 ABIs', label: 'ARM & x86' },
  { value: 'No root', label: 'Userspace engine' },
]
