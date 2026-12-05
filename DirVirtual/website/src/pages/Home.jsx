import { Link } from 'react-router-dom'
import Icon from '../components/Icons'
import CodeBlock from '../components/CodeBlock'
import { FEATURES, REQUIREMENTS, SITE, STATS, STEPS } from '../data/site'

const QUICK_START = `$ git clone ${SITE.cloneUrl}
$ cd NewBlackbox
$ ./gradlew assembleDebug

# → app/build/outputs/apk/debug/
#   BlackBox_${SITE.version}_universal-debug.apk`

export default function Home() {
  return (
    <div className="home">
      <section className="hero">
        <div className="hero-glow" aria-hidden="true" />
        <div className="grid-bg" aria-hidden="true" />

        <div className="container hero-grid">
          <div className="hero-copy">
            <span className="eyebrow">
              <span className="pulse-dot" />
              v{SITE.version} · Virtual Engine for Android
            </span>

            <h1>
              Clone any Android app.
              <br />
              <span className="text-gradient">Run it in a sandbox.</span>
            </h1>

            <p className="hero-lead">
              BlackBox is a userspace virtual engine that clones Android applications and runs
              them in isolated environments — with virtual UIDs, spoofed devices and fake
              locations. No root required.
            </p>

            <div className="hero-cta">
              <Link to="/download" className="btn btn-primary btn-lg">
                <Icon name="download" size={18} />
                Download APK
              </Link>
              <a
                href={SITE.repo}
                target="_blank"
                rel="noreferrer"
                className="btn btn-ghost btn-lg"
              >
                <Icon name="github" size={18} />
                Clone the repo
              </a>
            </div>

            <div className="hero-meta">
              <span>
                <Icon name="check" size={15} /> No root
              </span>
              <span>
                <Icon name="check" size={15} /> Android 5.0 – 14+
              </span>
              <span>
                <Icon name="check" size={15} /> ARM &amp; x86
              </span>
            </div>
          </div>

          <div className="hero-panel">
            <div className="hero-panel-glow" aria-hidden="true" />
            <CodeBlock
              code={QUICK_START}
              title="blackbox — quick start"
              className="hero-code"
            />

            <div className="float-card">
              <span className="float-card-icon">
                <Icon name="phone" size={18} />
              </span>
              <span className="float-card-body">
                <strong>Sandbox running</strong>
                <span>com.example.app · clone 2</span>
              </span>
              <span className="live-badge">LIVE</span>
            </div>
          </div>
        </div>

        <div className="container">
          <div className="stats-strip">
            {STATS.map((stat) => (
              <div className="stat" key={stat.label}>
                <span className="stat-value">{stat.value}</span>
                <span className="stat-label">{stat.label}</span>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container split">
          <div className="section-copy">
            <span className="eyebrow-plain">See it in action</span>
            <h2>Clone once. Test everything.</h2>
            <p>
              Add an app to BlackBox, launch a clone and use the floating controls to change
              the device profile on the fly. The demo shows installing, cloning and running
              apps side by side.
            </p>
            <ul className="check-list">
              <li>
                <Icon name="check" size={16} /> Install from an APK or from apps already on the
                device
              </li>
              <li>
                <Icon name="check" size={16} /> Spoof manufacturer, model, IMEI and fingerprint
              </li>
              <li>
                <Icon name="check" size={16} /> Feed fake GPS coordinates and toggle VPN mode
              </li>
              <li>
                <Icon name="check" size={16} /> Inspect logs while the clone runs
              </li>
            </ul>
            <Link to="/docs/app-management" className="text-link">
              Read the app management guide <Icon name="arrowRight" size={15} />
            </Link>
          </div>

          <figure className="demo-frame">
            <div className="window-bar">
              <span className="window-dots" aria-hidden="true">
                <i />
                <i />
                <i />
              </span>
              <span className="window-title">blackbox-demo.gif</span>
            </div>
            <img
              src="/media/usage.gif"
              alt="BlackBox cloning and launching an Android app"
              loading="lazy"
            />
            <figcaption>BlackBox running a cloned app in its virtual environment.</figcaption>
          </figure>
        </div>
      </section>

      <section className="section section-alt">
        <div className="container">
          <div className="section-head">
            <div>
              <span className="eyebrow-plain">Engine features</span>
              <h2>Everything a sandbox needs</h2>
            </div>
            <p>
              Built on the BlackBox core with improvements for modern Android releases — from
              UID spoofing to WebView and background job compatibility.
            </p>
          </div>

          <div className="feature-grid">
            {FEATURES.map((feature) => (
              <article className="feature-card" key={feature.title}>
                <span className="feature-icon">
                  <Icon name={feature.icon} size={20} />
                </span>
                <h3>{feature.title}</h3>
                <p>{feature.text}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="section-head centered">
            <div>
              <span className="eyebrow-plain">How it works</span>
              <h2>From APK to sandbox in three steps</h2>
            </div>
          </div>

          <div className="steps">
            {STEPS.map((step, index) => (
              <article className="step" key={step.title}>
                <span className="step-number">0{index + 1}</span>
                <span className="step-icon">
                  <Icon name={step.icon} size={22} />
                </span>
                <h3>{step.title}</h3>
                <p>{step.text}</p>
              </article>
            ))}
          </div>

          <div className="inline-cta">
            <span>
              <Icon name="info" size={16} /> Debug builds are intended for testing — build a
              signed release for distribution.
            </span>
            <Link to="/download" className="text-link">
              Get the APK <Icon name="arrowRight" size={15} />
            </Link>
          </div>
        </div>
      </section>

      <section className="section section-alt">
        <div className="container compat-grid">
          <div>
            <span className="eyebrow-plain">Compatibility</span>
            <h2>Runs where your test devices are</h2>
            <p className="muted">
              BlackBox supports 32-bit and 64-bit apps on Android 5.0 through Android 14 and
              beyond. Root is optional — the engine works entirely in userspace.
            </p>

            <div className="chip-row">
              <span className="chip">arm64-v8a</span>
              <span className="chip">armeabi-v7a</span>
              <span className="chip">x86</span>
              <span className="chip">Android 14+</span>
              <span className="chip">No root</span>
            </div>
          </div>

          <div className="requirements">
            {REQUIREMENTS.map((item) => (
              <div className="requirement" key={item.label}>
                <span>{item.label}</span>
                <strong>{item.value}</strong>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="cta-banner">
            <div className="cta-glow" aria-hidden="true" />
            <div>
              <span className="eyebrow-plain">Ready to sandbox?</span>
              <h2>Install the engine or build it yourself.</h2>
              <p>
                Grab the universal debug APK for a quick test, or clone the repository and
                compile a build for your own devices.
              </p>
            </div>
            <div className="cta-actions">
              <Link to="/download" className="btn btn-primary btn-lg">
                <Icon name="download" size={18} /> Download
              </Link>
              <Link to="/docs" className="btn btn-ghost btn-lg">
                <Icon name="book" size={18} /> Read the docs
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
