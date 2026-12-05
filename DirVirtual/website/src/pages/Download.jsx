import { Link } from 'react-router-dom'
import CodeBlock, { CopyButton } from '../components/CodeBlock'
import Icon from '../components/Icons'
import { APKS, REQUIREMENTS, SITE } from '../data/site'

const BUILD_COMMANDS = `$ git clone ${SITE.cloneUrl}
$ cd NewBlackbox
$ ./gradlew assembleDebug

# Output: app/build/outputs/apk/debug/`

const INSTALL_STEPS = [
  {
    title: 'Download an APK',
    text: 'Pick the universal build below and wait for the download to finish.',
  },
  {
    title: 'Allow the install',
    text: 'If your browser asks, enable “Install unknown apps” for that browser, then open the file.',
  },
  {
    title: 'Open BlackBox',
    text: 'Launch the app and grant storage access when prompted. Android 12+ may also ask for notification access.',
  },
  {
    title: 'Add your first app',
    text: 'Tap the add button, choose an installed app or an APK, and BlackBox copies it into the sandbox.',
  },
]

export default function Download() {
  return (
    <div className="page">
      <section className="page-hero">
        <div className="hero-glow small" aria-hidden="true" />
        <div className="container">
          <span className="eyebrow">
            <span className="pulse-dot" />
            Download · v{SITE.version}
          </span>
          <h1>Take the engine for a spin.</h1>
          <p className="page-lead">
            Debug builds of BlackBox {SITE.version}, built from this repository. Pick the
            universal package unless you specifically need a smaller ABI-specific build.
          </p>
          <div className="release-meta">
            <span className="pill">Version {SITE.version}</span>
            <span className="pill">Build {SITE.versionCode}</span>
            <span className="pill">{SITE.packageId}</span>
            <span className="pill warn">Debug signed</span>
          </div>
        </div>
      </section>

      <section className="container section-tight">
        <div className="notice">
          <Icon name="alert" size={18} />
          <p>
            <strong>These are debug builds.</strong> They are signed with the debug key and are
            meant for testing. To publish or distribute the app, build a signed release variant
            with your own keystore.
          </p>
        </div>

        <div className="apk-grid">
          {APKS.map((apk) => (
            <article
              className={`apk-card ${apk.recommended ? 'featured' : ''}`}
              key={apk.id}
            >
              {apk.recommended && <span className="apk-flag">Recommended</span>}

              <div className="apk-head">
                <span className="apk-icon">
                  <Icon name="box" size={22} />
                </span>
                <div>
                  <h2>{apk.name}</h2>
                  <span className="apk-abi">{apk.abi}</span>
                </div>
              </div>

              <p className="apk-desc">{apk.description}</p>

              <div className="apk-meta">
                <span>
                  <Icon name="hardDrive" size={14} /> {apk.size}
                </span>
                <span>
                  <Icon name="phone" size={14} /> .apk
                </span>
              </div>

              <a
                className="btn btn-primary apk-download"
                href={`/downloads/${apk.file}`}
                download={apk.file}
              >
                <Icon name="download" size={17} /> Download APK
              </a>

              <details className="sha">
                <summary>SHA-256 checksum</summary>
                <div className="sha-row">
                  <code>{apk.sha256}</code>
                  <CopyButton text={apk.sha256} label="" className="icon-btn" />
                </div>
              </details>
            </article>
          ))}
        </div>

        <p className="helper-line">
          <Icon name="info" size={15} />
          Not sure which to choose? The universal build runs on all supported devices. You can
          check your ABI under Settings → About phone → Processor info.
        </p>
      </section>

      <section className="container section">
        <div className="split align-start">
          <div>
            <span className="eyebrow-plain">Installation</span>
            <h2>Install in four steps</h2>
            <ol className="step-list">
              {INSTALL_STEPS.map((step, index) => (
                <li key={step.title}>
                  <span className="step-list-num">{index + 1}</span>
                  <div>
                    <strong>{step.title}</strong>
                    <p>{step.text}</p>
                  </div>
                </li>
              ))}
            </ol>
            <Link to="/docs/installation-and-setup" className="text-link">
              Full installation and setup guide <Icon name="arrowRight" size={15} />
            </Link>
          </div>

          <aside className="side-card">
            <h3>
              <Icon name="cpu" size={18} /> Requirements
            </h3>
            <ul className="spec-list">
              {REQUIREMENTS.map((item) => (
                <li key={item.label}>
                  <span>{item.label}</span>
                  <strong>{item.value}</strong>
                </li>
              ))}
            </ul>
            <div className="side-note">
              <Icon name="alert" size={15} />
              Some apps detect virtualization or refuse to run in a sandbox. That is expected
              behaviour, not an installation problem.
            </div>
          </aside>
        </div>
      </section>

      <section className="section section-alt">
        <div className="container">
          <div className="section-head">
            <div>
              <span className="eyebrow-plain">Test your app</span>
              <h2>What to check once it is running</h2>
            </div>
            <p>
              BlackBox gives you a disposable environment. Use it to verify installs, first-run
              flows and behaviour under a different device profile.
            </p>
          </div>

          <div className="test-grid">
            <article className="test-card">
              <span className="feature-icon">
                <Icon name="layers" size={20} />
              </span>
              <h3>Install and launch</h3>
              <p>
                Add your APK or an already-installed app, then launch it from the BlackBox home
                screen. Check that the first-run flow completes.
              </p>
              <Link to="/docs/app-management">App management guide →</Link>
            </article>
            <article className="test-card">
              <span className="feature-icon">
                <Icon name="eye" size={20} />
              </span>
              <h3>Spoof the device</h3>
              <p>
                Change the device model, brand, IMEI or build fingerprint from the clone
                settings and confirm your app reacts the way you expect.
              </p>
              <Link to="/docs/advanced-features">Advanced features →</Link>
            </article>
            <article className="test-card">
              <span className="feature-icon">
                <Icon name="fileCode" size={20} />
              </span>
              <h3>Read the logs</h3>
              <p>
                Use logcat while testing. BlackBox writes a device info header at startup, which
                makes UID and permission failures easier to spot.
              </p>
              <Link to="/docs/troubleshooting">Troubleshooting →</Link>
            </article>
          </div>
        </div>
      </section>

      <section className="container section" id="build">
        <div className="split align-start">
          <div>
            <span className="eyebrow-plain">Developers</span>
            <h2>Build from source</h2>
            <p className="muted">
              You need Android Studio (Arctic Fox or newer), JDK 17, Android SDK 34+ and NDK
              29.0.13846066. The Gradle wrapper handles the rest.
            </p>

            <div className="chip-row">
              <span className="chip">JDK 17</span>
              <span className="chip">SDK 34+</span>
              <span className="chip">NDK 29.0.13846066</span>
            </div>

            <Link to="/docs/api-reference" className="text-link">
              Explore the BlackBox core API <Icon name="arrowRight" size={15} />
            </Link>
          </div>

          <CodeBlock
            code={BUILD_COMMANDS}
            title="build from source"
            className="shadow-code"
          />
        </div>
      </section>
    </div>
  )
}
