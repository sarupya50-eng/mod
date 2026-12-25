import { useState } from 'react';
import {
  ArrowDownToLine,
  ArrowUpRight,
  Check,
  ChevronDown,
  Copy,
  Layers,
  Menu,
  Play,
  Server,
  ShieldCheck,
  Terminal,
  X,
  Zap,
} from 'lucide-react';
import { CrowMark } from './components/CrowMark';
import { LAUNCHER_SCREENSHOTS, LauncherScreenshots } from './components/LauncherScreenshots';
import { ModV2Preview } from './components/ModV2Preview';
import { DEFAULT_PERFORMANCE_MODS } from './data/launcherData';

const JAVA_GUIDE = [
  { mc: 'Minecraft 26.x', java: 'Java 25' },
  { mc: '1.20.5 – 1.21.x', java: 'Java 21' },
  { mc: '1.18 – 1.20.4', java: 'Java 17' },
  { mc: '1.17', java: 'Java 16' },
  { mc: '1.16.5 & older', java: 'Java 8' },
];

const FAQ_ITEMS = [
  {
    q: 'Is Crow Client free to use?',
    a: 'Yes. Crow Client is free with no subscriptions or locked performance features. All built-in optimization mods and Modrinth browsing are included out of the box.',
  },
  {
    q: 'Can I sign in with Microsoft or play offline?',
    a: 'Both work right from the sign-in screen. Use your Microsoft account for online servers and synced skins, or pick an offline username to jump straight into singleplayer or offline servers.',
  },
  {
    q: 'Can I add my own Fabric mods and shaders?',
    a: 'Yes. Search and install mods, resource packs, and shaders directly from Modrinth inside the launcher, or pick multiple mods at once with Select mode.',
  },
  {
    q: 'Do I have to install Sodium and Lithium manually?',
    a: 'No. On first launch, Crow Client automatically grabs the matching versions of eight proven Fabric optimization and HUD mods so you are ready to play right away.',
  },
  {
    q: 'Why does Windows show a SmartScreen warning?',
    a: 'Because early builds are not code-signed yet, Windows Defender may pop up a prompt the first time you open it. Click More info and then Run anyway to continue.',
  },
  {
    q: 'When will the Windows installer be ready?',
    a: 'The installer and portable .exe builds will go live right here as soon as the launcher wraps up. Until then, you can run or package Crow Client directly from source.',
  },
];

export default function App() {
  const [activeShot, setActiveShot] = useState(LAUNCHER_SCREENSHOTS[0].id);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [downloadTab, setDownloadTab] = useState<'release' | 'source'>('release');
  const [copiedCmd, setCopiedCmd] = useState<string | null>(null);
  const [openFaq, setOpenFaq] = useState<number>(0);
  const [releaseModalOpen, setReleaseModalOpen] = useState(false);

  const handleCopy = (key: string, text: string) => {
    navigator.clipboard?.writeText(text).catch(() => {});
    setCopiedCmd(key);
    window.setTimeout(() => setCopiedCmd((cur) => (cur === key ? null : cur)), 1600);
  };

  const scrollToId = (id: string) => {
    setMobileMenuOpen(false);
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
  };

  return (
    <div className="min-h-screen bg-[#040507] text-[#f4f6fa] relative selection:bg-[#2574d9]/40 selection:text-white">
      {/* Sticky 3-Zone Top Bar */}
      <header className="sticky top-0 z-40 px-4 pt-3 pb-2">
        <div className="max-w-[1160px] mx-auto h-15 px-4 sm:px-5 rounded-[16px] bg-[#080a0f]/88 backdrop-blur-xl border border-white/[0.08] flex items-center justify-between gap-8 shadow-[0_14px_48px_rgba(0,0,0,0.55)]">
          {/* Brand */}
          <a
            href="#home"
            className="flex items-center gap-2.5 text-[17px] font-extrabold font-display tracking-[-0.02em] whitespace-nowrap shrink-0"
          >
            <CrowMark className="w-7 h-7 drop-shadow-[0_0_14px_rgba(57,140,255,0.45)]" />
            <span>
              <span className="text-white">CROW</span>
              <span className="text-[#6db4ff]">CLIENT</span>
            </span>
          </a>

          {/* Navigation */}
          <nav className="hidden md:flex items-center gap-7 text-[14px] font-medium text-[#9fa8b8]">
            <a href="#features" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Features
            </a>
            <a href="#mods" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Mods
            </a>
            <a href="#screenshots" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Screenshots
            </a>
            <a href="#mod-preview" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Mod preview
            </a>
            <a href="#faq" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              FAQ
            </a>
          </nav>

          {/* Primary Action */}
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={() => scrollToId('download')}
              className="hidden sm:inline-flex items-center gap-1.5 h-9 px-4 rounded-[10px] bg-[#2574d9] hover:bg-[#3285ee] text-white text-[13px] font-semibold transition-colors cursor-pointer whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#6db4ff]"
            >
              <span>Download</span>
              <ArrowDownToLine className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              aria-label={mobileMenuOpen ? 'Close menu' : 'Open menu'}
              onClick={() => setMobileMenuOpen((v) => !v)}
              className="md:hidden h-9 w-9 rounded-[10px] border border-white/[0.12] flex items-center justify-center text-white cursor-pointer"
            >
              {mobileMenuOpen ? <X className="w-4 h-4" /> : <Menu className="w-4 h-4" />}
            </button>
          </div>
        </div>

        {/* Mobile Nav Drawer */}
        {mobileMenuOpen && (
          <div className="md:hidden max-w-[1160px] mx-auto mt-2 p-2.5 rounded-[16px] bg-[#0a0c12]/98 backdrop-blur-xl border border-white/[0.12] flex flex-col gap-1">
            {[
              { id: 'features', label: 'Features' },
              { id: 'mods', label: 'Mods' },
              { id: 'screenshots', label: 'Screenshots' },
              { id: 'mod-preview', label: 'Mod preview' },
              { id: 'faq', label: 'FAQ' },
              { id: 'download', label: 'Download' },
            ].map((link) => (
              <button
                key={link.id}
                type="button"
                onClick={() => scrollToId(link.id)}
                className="w-full text-left px-3.5 py-2.5 rounded-xl text-[15px] font-medium text-[#e4e8f0] hover:bg-white/[0.06] cursor-pointer"
              >
                {link.label}
              </button>
            ))}
          </div>
        )}
      </header>
      <main>
        {/* ============ HERO + PRODUCT SHOWCASE ============ */}
        <section id="home" className="relative overflow-hidden px-4 sm:px-6 pt-10 pb-20 sm:pt-14 sm:pb-28">
          {/* Horizon grid behind the hero */}
          <div className="crow-hero-grid pointer-events-none absolute inset-0" />
          <div
            className="pointer-events-none absolute top-[-120px] left-1/2 -translate-x-1/2 w-[920px] h-[520px] rounded-full blur-[110px] opacity-65"
            style={{
              background:
                'radial-gradient(circle, rgba(37,116,217,0.3) 0%, rgba(21,67,140,0.14) 48%, transparent 72%)',
            }}
          />

          <div className="relative z-10 max-w-[1120px] mx-auto flex flex-col items-center">
            {/* Rounded Hero Rectangle */}
            <div className="w-full max-w-[940px] relative overflow-hidden rounded-[28px] border border-white/[0.1] bg-gradient-to-br from-[#0c0e13] via-[#08090d] to-[#0b0e15] px-6 py-14 sm:px-12 sm:py-18 text-center shadow-[0_32px_100px_rgba(0,0,0,0.88)]">
              {/* Soft liquid-light drift inside the rectangle */}
              <div
                className="crow-liquid-bg pointer-events-none absolute -inset-12 opacity-70 blur-[44px]"
                style={{
                  background:
                    'radial-gradient(ellipse 38% 30% at 22% 38%, rgba(28,88,162,0.48), transparent 72%), radial-gradient(ellipse 36% 32% at 78% 28%, rgba(22,78,136,0.42), transparent 72%), radial-gradient(ellipse 42% 28% at 52% 84%, rgba(18,59,108,0.4), transparent 72%)',
                }}
              />

              <div className="relative z-10 flex flex-col items-center">
                <div className="mb-6">
                  <CrowMark className="w-[74px] h-[74px] sm:w-[84px] sm:h-[84px] drop-shadow-[0_0_28px_rgba(47,123,255,0.48)] crow-float" />
                </div>

                <p className="text-[14px] font-semibold text-[#7cb8ff] mb-4">
                  Free Minecraft Java Edition Launcher
                </p>

                <h1
                  className="font-display font-extrabold tracking-[-0.032em] leading-[1.03] text-white max-w-3xl"
                  style={{ fontSize: 'clamp(2.65rem, 5.8vw, 4.65rem)', textWrap: 'balance' }}
                >
                  The clean Minecraft client built for{' '}
                  <span className="bg-gradient-to-r from-[#8ac5ff] via-[#5aa3ff] to-[#2e7dff] bg-clip-text text-transparent">
                    pure speed.
                  </span>
                </h1>

                <p className="mt-6 max-w-[560px] text-[16px] sm:text-[17.5px] leading-[1.65] text-[#9fa8b8]">
                  Boost your FPS with pre-configured optimization mods, browse Modrinth right inside the launcher, and keep every setup tidy in one install.
                </p>

                <div className="mt-9 flex flex-wrap items-center justify-center gap-3.5">
                  <button
                    type="button"
                    onClick={() => scrollToId('download')}
                    className="inline-flex items-center gap-2 h-12 px-7 rounded-[12px] bg-[#2574d9] hover:bg-[#3285ee] text-white text-[15px] font-semibold transition-colors shadow-[0_12px_36px_rgba(37,116,217,0.38)] cursor-pointer whitespace-nowrap"
                  >
                    <ArrowDownToLine className="w-4 h-4" />
                    <span>Download for Windows</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => scrollToId('screenshots')}
                    className="inline-flex items-center gap-2 h-12 px-6 rounded-[12px] bg-[#13161e] hover:bg-[#1a1f2a] border border-white/[0.14] text-[#edf0f5] text-[15px] font-semibold transition-colors cursor-pointer whitespace-nowrap"
                  >
                    <span>See screenshots</span>
                    <ArrowUpRight className="w-4 h-4" />
                  </button>
                </div>

                <div className="mt-6 flex flex-wrap items-center justify-center gap-x-3 gap-y-1 text-[13px] font-medium text-[#7e8797]">
                  <span>Windows 10 &amp; 11</span>
                  <span aria-hidden="true">·</span>
                  <span>Free to use</span>
                  <span aria-hidden="true">·</span>
                  <span>Microsoft &amp; offline sign-in</span>
                </div>
              </div>
            </div>

            {/* Real Screenshot Showcase (anchored for #screenshots) */}
            <div id="screenshots" className="w-full max-w-[1040px] mt-16 sm:mt-20 scroll-mt-24 text-left">
              <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-5">
                <div>
                  <p className="text-[13px] font-semibold text-[#6db4ff] mb-1">Real screenshots</p>
                  <h2 className="text-[24px] sm:text-[30px] font-bold tracking-[-0.02em] text-white">
                    Inside Crow Client
                  </h2>
                </div>

                <div className="inline-flex flex-wrap items-center gap-1 p-1 rounded-[12px] bg-[#0a0c12] border border-white/[0.1] self-start sm:self-auto">
                  {LAUNCHER_SCREENSHOTS.map((shot) => {
                    const active = activeShot === shot.id;
                    return (
                      <button
                        key={shot.id}
                        type="button"
                        onClick={() => setActiveShot(shot.id)}
                        className={`px-3.5 py-1.5 rounded-[8px] text-[13px] font-semibold transition-colors cursor-pointer whitespace-nowrap ${
                          active
                            ? 'bg-[#1b3154] text-white'
                            : 'text-[#9aa3b2] hover:text-white'
                        }`}
                      >
                        {shot.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              <LauncherScreenshots activeId={activeShot} onSelect={setActiveShot} />

              <p className="mt-4 text-center text-[13px] text-[#788191]">
                Click any screenshot for full view. More pictures will be added as the full build finishes.
              </p>
            </div>
          </div>
        </section>

        {/* ============ FEATURES BENTO GRID ============ */}
        <section id="features" className="px-4 sm:px-6 py-20 sm:py-24 border-t border-white/[0.06] scroll-mt-20">
          <div className="max-w-[1140px] mx-auto">
            <div className="max-w-2xl mb-12">
              <p className="text-[13px] font-semibold text-[#6db4ff] mb-2">Features</p>
              <h2
                className="text-[32px] sm:text-[44px] font-bold tracking-[-0.028em] text-white leading-[1.08]"
                style={{ textWrap: 'balance' }}
              >
                Built to launch fast and stay out of your way.
              </h2>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {/* Wide feature 1 */}
              <div className="lg:col-span-2 rounded-[22px] p-7 sm:p-8 bg-gradient-to-br from-[#0c1018] to-[#080a0f] border border-white/[0.08] flex flex-col justify-between">
                <div>
                  <div className="w-10 h-10 rounded-[12px] bg-[#2574d9]/15 border border-[#6db4ff]/25 flex items-center justify-center text-[#7cb8ff] mb-5">
                    <Zap className="w-5 h-5" />
                  </div>
                  <h3 className="text-[23px] font-bold text-white tracking-[-0.015em] mb-2.5">
                    High FPS from the very first launch
                  </h3>
                  <p className="text-[15px] text-[#9aa3b2] leading-relaxed max-w-xl">
                    Skip hunting down jars across ten tabs. Crow Client pulls the right versions of eight proven Fabric optimization and HUD mods automatically, so your game feels smooth right away.
                  </p>
                </div>
                <div className="mt-7 pt-5 border-t border-white/[0.07] flex flex-wrap gap-x-6 gap-y-2 text-[13.5px] font-medium text-[#c5cede]">
                  <span>Fabric pre-installed</span>
                  <span>Sodium &amp; Lithium ready</span>
                  <span>AxolotlClient HUD included</span>
                </div>
              </div>

              {/* Feature 2 */}
              <div className="rounded-[22px] p-7 sm:p-8 bg-[#090b10] border border-white/[0.08] flex flex-col justify-between">
                <div>
                  <div className="w-10 h-10 rounded-[12px] bg-white/[0.05] border border-white/[0.1] flex items-center justify-center text-[#7cb8ff] mb-5">
                    <Play className="w-5 h-5" />
                  </div>
                  <h3 className="text-[21px] font-bold text-white tracking-[-0.015em] mb-2.5">
                    Snappy repeat launches
                  </h3>
                  <p className="text-[15px] text-[#9aa3b2] leading-relaxed">
                    Once your files are downloaded, Crow skips re-checking thousands of assets every time you click Play. Re-verify anytime in Settings.
                  </p>
                </div>
              </div>

              {/* Feature 3 */}
              <div className="rounded-[22px] p-7 sm:p-8 bg-[#090b10] border border-white/[0.08] flex flex-col justify-between">
                <div>
                  <div className="w-10 h-10 rounded-[12px] bg-white/[0.05] border border-white/[0.1] flex items-center justify-center text-[#7cb8ff] mb-5">
                    <ShieldCheck className="w-5 h-5" />
                  </div>
                  <h3 className="text-[21px] font-bold text-white tracking-[-0.015em] mb-2.5">
                    Microsoft or offline
                  </h3>
                  <p className="text-[15px] text-[#9aa3b2] leading-relaxed">
                    Sign in with Microsoft for online play and synced skins, or start playing with an offline username in seconds. Logins stay encrypted on your PC.
                  </p>
                </div>
              </div>

              {/* Feature 4 */}
              <div className="rounded-[22px] p-7 sm:p-8 bg-[#090b10] border border-white/[0.08] flex flex-col justify-between">
                <div>
                  <div className="w-10 h-10 rounded-[12px] bg-white/[0.05] border border-white/[0.1] flex items-center justify-center text-[#7cb8ff] mb-5">
                    <Layers className="w-5 h-5" />
                  </div>
                  <h3 className="text-[21px] font-bold text-white tracking-[-0.015em] mb-2.5">
                    Separate profiles &amp; RAM
                  </h3>
                  <p className="text-[15px] text-[#9aa3b2] leading-relaxed">
                    Keep PvP, survival, and shader packs separated in clean profiles. Give heavy packs more memory without touching your lightweight setup.
                  </p>
                </div>
              </div>

              {/* Feature 5 */}
              <div className="rounded-[22px] p-7 sm:p-8 bg-[#090b10] border border-white/[0.08] flex flex-col justify-between">
                <div>
                  <div className="w-10 h-10 rounded-[12px] bg-white/[0.05] border border-white/[0.1] flex items-center justify-center text-[#7cb8ff] mb-5">
                    <Server className="w-5 h-5" />
                  </div>
                  <h3 className="text-[21px] font-bold text-white tracking-[-0.015em] mb-2.5">
                    One-click server join
                  </h3>
                  <p className="text-[15px] text-[#9aa3b2] leading-relaxed">
                    Launch directly into multiplayer from the Servers tab. Add your own favorite servers cleanly without digging through menus.
                  </p>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* ============ BUILT-IN MODS ============ */}
        <section id="mods" className="px-4 sm:px-6 py-20 sm:py-24 border-t border-white/[0.06] scroll-mt-20">
          <div className="max-w-[1140px] mx-auto">
            <div className="flex flex-col md:flex-row md:items-end justify-between gap-6 mb-11">
              <div className="max-w-xl">
                <p className="text-[13px] font-semibold text-[#6db4ff] mb-2">Built-in mod stack</p>
                <h2
                  className="text-[32px] sm:text-[42px] font-bold tracking-[-0.028em] text-white leading-[1.08]"
                  style={{ textWrap: 'balance' }}
                >
                  Eight mods installed automatically.
                </h2>
              </div>
              <p className="text-[15px] text-[#949dad] max-w-sm leading-relaxed">
                Need shaders, minimaps, or extra tweaks? Open Explore inside Crow Client to browse Modrinth and install them with one click.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
              {DEFAULT_PERFORMANCE_MODS.map((mod) => (
                <div
                  key={mod.id}
                  className="rounded-[18px] p-5 bg-[#090b10] border border-white/[0.08] hover:border-white/[0.16] transition-colors flex flex-col justify-between gap-4"
                >
                  <div>
                    <div className="text-[12px] font-medium text-[#7cb8ff] mb-2">
                      {mod.category}
                    </div>
                    <h3 className="text-[17px] font-bold text-white">{mod.title}</h3>
                    <p className="text-[13.5px] text-[#949dad] leading-relaxed mt-1.5 line-clamp-2">
                      {mod.description}
                    </p>
                  </div>
                  <div className="pt-3 border-t border-white/[0.06] text-[12.5px] text-[#7c8596] tabular-nums">
                    By {mod.author}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* ============ FAQ + JAVA GUIDE ============ */}
        <section id="faq" className="px-4 sm:px-6 py-20 sm:py-24 border-t border-white/[0.06] scroll-mt-20">
          <div className="max-w-[1140px] mx-auto grid grid-cols-1 lg:grid-cols-[1.5fr_1fr] gap-10 lg:gap-14 items-start">
            {/* FAQ Accordion */}
            <div>
              <p className="text-[13px] font-semibold text-[#6db4ff] mb-2">FAQ</p>
              <h2 className="text-[32px] sm:text-[40px] font-bold tracking-[-0.025em] text-white leading-[1.1] mb-8">
                Common questions
              </h2>

              <div className="rounded-[20px] border border-white/[0.08] bg-[#090b10] divide-y divide-white/[0.07] overflow-hidden">
                {FAQ_ITEMS.map((item, idx) => {
                  const isOpen = openFaq === idx;
                  return (
                    <div key={item.q}>
                      <button
                        type="button"
                        onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                        aria-expanded={isOpen}
                        className="w-full px-6 py-4.5 flex items-center justify-between gap-4 text-left hover:bg-white/[0.02] transition-colors cursor-pointer"
                      >
                        <span className="text-[15.5px] font-semibold text-white">
                          {item.q}
                        </span>
                        <ChevronDown
                          className={`w-4 h-4 text-[#8c95a5] shrink-0 transition-transform duration-200 ${
                            isOpen ? 'rotate-180 text-[#7cb8ff]' : ''
                          }`}
                        />
                      </button>
                      {isOpen && (
                        <div className="px-6 pb-5 text-[14.5px] text-[#9aa3b2] leading-relaxed">
                          {item.a}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>

            {/* Java Compatibility Side Card */}
            <div className="lg:pt-[84px]">
              <div className="rounded-[20px] p-6 bg-[#090b10] border border-white/[0.08]">
                <h3 className="text-[19px] font-bold text-white mb-1.5">
                  Java version guide
                </h3>
                <p className="text-[14px] text-[#949dad] leading-relaxed mb-5">
                  Crow checks your Java automatically before launch and tells you if a version needs an update.
                </p>

                <div className="divide-y divide-white/[0.07] border-y border-white/[0.07]">
                  {JAVA_GUIDE.map((row) => (
                    <div
                      key={row.mc}
                      className="py-3 flex items-center justify-between gap-3 text-[14px]"
                    >
                      <span className="font-medium text-white tabular-nums">{row.mc}</span>
                      <span className="font-semibold text-[#7cb8ff] tabular-nums">{row.java}</span>
                    </div>
                  ))}
                </div>

                <div className="mt-5 text-[13px] text-[#848d9d] leading-relaxed">
                  Both an installer and a portable Windows build are planned. Profiles stay organized inside one folder.
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* ============ MOD V2.0 PREVIEW ============ */}
        <section id="mod-preview" className="px-4 sm:px-6 py-20 sm:py-24 border-t border-white/[0.06] scroll-mt-20">
          <div className="max-w-[1140px] mx-auto">
            <div className="flex flex-col md:flex-row md:items-end justify-between gap-6 mb-9">
              <div className="max-w-2xl">
                <p className="text-[13px] font-semibold text-[#6db4ff] mb-2">Crow Client Mod v1.2.0 · Fabric ~1.21.4</p>
                <h2
                  className="text-[32px] sm:text-[42px] font-bold tracking-[-0.028em] text-white leading-[1.08]"
                  style={{ textWrap: 'balance' }}
                >
                  Futuristic command deck, zero bloat.
                </h2>
                <p className="mt-3 text-[15px] text-[#9aa3b2] leading-relaxed">
                  Real Crow Client logo and smooth crossfaded looping video wallpaper — paired with 106 crisp icon-only modules (zero card images), synthesized Voice &amp; UI chimes, and rebuilt Startup, Title, Singleplayer, Create World, Multiplayer, World Load &amp; always-on Reconnect screens.
                </p>
              </div>
              <a
                href="/downloads/crowclient-mod-1.21.x.zip"
                download="crowclient-mod-1.21.x.zip"
                className="inline-flex items-center gap-2 h-11 px-5 rounded-[12px] bg-[#2574d9] hover:bg-[#3285ee] text-white text-[14px] font-semibold transition-colors whitespace-nowrap shrink-0 self-start md:self-auto"
              >
                <ArrowDownToLine className="w-4 h-4" />
                <span>Download Mod Zip</span>
              </a>
            </div>

            <ModV2Preview />
          </div>
        </section>

        {/* ============ DOWNLOAD CTA BAND ============ */}
        <section id="download" className="px-4 sm:px-6 py-20 sm:py-24 border-t border-white/[0.06] scroll-mt-20">
          <div className="max-w-[920px] mx-auto relative overflow-hidden rounded-[28px] p-8 sm:p-14 bg-gradient-to-b from-[#0e1524] via-[#090d16] to-[#07090f] border border-white/[0.1] text-center shadow-[0_32px_95px_rgba(0,0,0,0.72)]">
            <div
              className="pointer-events-none absolute -top-24 left-1/2 -translate-x-1/2 w-[540px] h-[240px] rounded-full blur-[90px] opacity-60"
              style={{ background: 'radial-gradient(circle, rgba(47,123,255,0.42), transparent 72%)' }}
            />

            <div className="relative z-10">
              <p className="text-[13px] font-semibold text-[#7cb8ff] mb-2">Get started</p>
              <h2
                className="text-[32px] sm:text-[48px] font-extrabold tracking-[-0.03em] text-white leading-[1.06]"
                style={{ textWrap: 'balance' }}
              >
                Ready to play with Crow?
              </h2>
              <p className="mt-4 text-[15.5px] sm:text-[16.5px] text-[#a3acb9] max-w-lg mx-auto leading-relaxed">
                The direct Windows download goes live when the full launcher is finished. In the meantime, you can run or build Crow Client from source.
              </p>

              {/* Segmented Toggle */}
              <div className="inline-flex items-center gap-1 p-1 rounded-[12px] bg-white/[0.05] border border-white/[0.1] mt-8">
                <button
                  type="button"
                  onClick={() => setDownloadTab('release')}
                  className={`px-4 py-2 rounded-[9px] text-[13px] font-semibold cursor-pointer transition-colors ${
                    downloadTab === 'release' ? 'bg-[#2574d9] text-white' : 'text-[#9aa3b2] hover:text-white'
                  }`}
                >
                  Windows app
                </button>
                <button
                  type="button"
                  onClick={() => setDownloadTab('source')}
                  className={`px-4 py-2 rounded-[9px] text-[13px] font-semibold cursor-pointer transition-colors ${
                    downloadTab === 'source' ? 'bg-[#2574d9] text-white' : 'text-[#9aa3b2] hover:text-white'
                  }`}
                >
                  Run from source
                </button>
              </div>

              {downloadTab === 'release' ? (
                <div className="mt-8 flex flex-col items-center gap-4">
                  <div className="flex flex-wrap items-center justify-center gap-3">
                    <a
                      href="/downloads/crow-client-launcher-v2.zip"
                      download="crow-client-launcher-v2.zip"
                      className="inline-flex items-center gap-2 h-12 px-7 rounded-[12px] bg-[#2574d9] hover:bg-[#3285ee] text-white text-[15px] font-semibold transition-colors cursor-pointer whitespace-nowrap shadow-[0_10px_32px_rgba(37,116,217,0.34)]"
                    >
                      <ArrowDownToLine className="w-4 h-4" />
                      <span>Download Launcher v2.0 (.zip)</span>
                    </a>
                    <a
                      href="/downloads/crowclient-mod-1.21.x.zip"
                      download="crowclient-mod-1.21.x.zip"
                      className="inline-flex items-center gap-2 h-12 px-6 rounded-[12px] bg-white/[0.06] hover:bg-white/[0.11] border border-white/[0.14] text-white text-[15px] font-semibold transition-colors cursor-pointer whitespace-nowrap"
                    >
                      <ArrowDownToLine className="w-4 h-4" />
                      <span>Download Mod Zip (1.21.x)</span>
                    </a>
                  </div>
                  <p className="text-[13px] text-[#848d9d]">
                    Electron desktop launcher v2.0 (run <code className="text-[#a8c8ff]">start.bat</code> or build .exe with <code className="text-[#a8c8ff]">build-exe.bat</code>) · Fabric 1.21.x mod included
                  </p>
                </div>
              ) : (
                <div className="mt-8 text-left max-w-lg mx-auto flex flex-col gap-3">
                  <div className="rounded-[14px] p-4 bg-[#06080d] border border-white/[0.1]">
                    <div className="flex items-center justify-between gap-2 mb-2">
                      <span className="inline-flex items-center gap-1.5 text-[13px] font-semibold text-white">
                        <Terminal className="w-3.5 h-3.5 text-[#6db4ff]" />
                        Start locally
                      </span>
                      <button
                        type="button"
                        onClick={() => handleCopy('start', 'npm install && npm start')}
                        className="text-[12px] font-semibold text-[#7cb8ff] hover:text-white inline-flex items-center gap-1 cursor-pointer"
                      >
                        {copiedCmd === 'start' ? (
                          <Check className="w-3.5 h-3.5 text-emerald-400" />
                        ) : (
                          <Copy className="w-3.5 h-3.5" />
                        )}
                        <span>{copiedCmd === 'start' ? 'Copied' : 'Copy'}</span>
                      </button>
                    </div>
                    <code className="block text-[13px] font-mono text-[#d4dbe6]">
                      npm install &amp;&amp; npm start
                    </code>
                  </div>

                  <div className="rounded-[14px] p-4 bg-[#06080d] border border-white/[0.1]">
                    <div className="flex items-center justify-between gap-2 mb-2">
                      <span className="inline-flex items-center gap-1.5 text-[13px] font-semibold text-white">
                        <Terminal className="w-3.5 h-3.5 text-[#6db4ff]" />
                        Package the Windows .exe
                      </span>
                      <button
                        type="button"
                        onClick={() => handleCopy('dist', 'npm install && npm run dist')}
                        className="text-[12px] font-semibold text-[#7cb8ff] hover:text-white inline-flex items-center gap-1 cursor-pointer"
                      >
                        {copiedCmd === 'dist' ? (
                          <Check className="w-3.5 h-3.5 text-emerald-400" />
                        ) : (
                          <Copy className="w-3.5 h-3.5" />
                        )}
                        <span>{copiedCmd === 'dist' ? 'Copied' : 'Copy'}</span>
                      </button>
                    </div>
                    <code className="block text-[13px] font-mono text-[#d4dbe6]">
                      npm install &amp;&amp; npm run dist
                    </code>
                  </div>

                  <p className="text-[13px] text-[#949dad] text-center mt-1 leading-relaxed">
                    Or double-click <span className="text-white font-medium">start.bat</span> /{' '}
                    <span className="text-white font-medium">build-exe.bat</span> in your project folder.
                  </p>
                </div>
              )}
            </div>
          </div>
        </section>
      </main>

      {/* Multi-Column Footer */}
      <footer className="border-t border-white/[0.08] px-4 sm:px-6 pt-14 pb-10">
        <div className="max-w-[1140px] mx-auto">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-[1.6fr_1fr_1fr_1fr] gap-10 pb-12">
            <div>
              <a
                href="#home"
                className="inline-flex items-center gap-2.5 font-display font-extrabold text-[17px]"
              >
                <CrowMark className="w-6 h-6" />
                <span>
                  <span className="text-white">CROW</span>
                  <span className="text-[#6db4ff]">CLIENT</span>
                </span>
              </a>
              <p className="mt-3 text-[14px] text-[#848d9d] leading-relaxed max-w-xs">
                A clean, fast Minecraft Java Edition launcher built around Fabric, Sodium, and Modrinth.
              </p>
            </div>

            <div>
              <div className="text-[13px] font-semibold text-white mb-3.5">Product</div>
              <ul className="space-y-2.5 text-[14px] text-[#8d96a6]">
                <li>
                  <a href="#features" className="hover:text-white transition-colors">
                    Features
                  </a>
                </li>
                <li>
                  <a href="#mods" className="hover:text-white transition-colors">
                    Built-in mods
                  </a>
                </li>
                <li>
                  <a href="#screenshots" className="hover:text-white transition-colors">
                    Screenshots
                  </a>
                </li>
              </ul>
            </div>

            <div>
              <div className="text-[13px] font-semibold text-white mb-3.5">Resources</div>
              <ul className="space-y-2.5 text-[14px] text-[#8d96a6]">
                <li>
                  <a href="#faq" className="hover:text-white transition-colors">
                    FAQ
                  </a>
                </li>
                <li>
                  <a href="#faq" className="hover:text-white transition-colors">
                    Java guide
                  </a>
                </li>
                <li>
                  <button
                    type="button"
                    onClick={() => {
                      setDownloadTab('source');
                      scrollToId('download');
                    }}
                    className="hover:text-white transition-colors cursor-pointer"
                  >
                    Run from source
                  </button>
                </li>
              </ul>
            </div>

            <div>
              <div className="text-[13px] font-semibold text-white mb-3.5">Community</div>
              <ul className="space-y-2.5 text-[14px] text-[#8d96a6]">
                <li>
                  <button
                    type="button"
                    onClick={() => setReleaseModalOpen(true)}
                    className="hover:text-white transition-colors cursor-pointer"
                  >
                    Discord (coming soon)
                  </button>
                </li>
                <li>
                  <a href="#download" className="hover:text-white transition-colors">
                    Download
                  </a>
                </li>
              </ul>
            </div>
          </div>

          <div className="pt-6 border-t border-white/[0.06] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2 text-[13px] text-[#6e7787]">
            <span>© 2026 Crow Client</span>
            <span>Not affiliated with Mojang AB or Microsoft.</span>
          </div>
        </div>
      </footer>

      {/* Release Notice Modal */}
      {releaseModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-sm"
          onClick={() => setReleaseModalOpen(false)}
        >
          <div
            className="w-full max-w-md rounded-[20px] p-6 bg-[#0b0e15] border border-white/[0.14] shadow-[0_24px_80px_rgba(0,0,0,0.88)]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4 mb-3">
              <div className="flex items-center gap-2.5">
                <CrowMark className="w-6 h-6" />
                <h3 className="text-[19px] font-bold text-white">Crow Client release</h3>
              </div>
              <button
                type="button"
                aria-label="Close modal"
                onClick={() => setReleaseModalOpen(false)}
                className="p-1 rounded-lg text-[#8e95a3] hover:text-white hover:bg-white/[0.08] cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-[14.5px] text-[#a3acb9] leading-relaxed">
              The official Windows download and Discord invite link will be connected here as soon as the launcher build is ready. You can run or package it from source right now.
            </p>
            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => {
                  setDownloadTab('source');
                  setReleaseModalOpen(false);
                  scrollToId('download');
                }}
                className="h-10 px-4 rounded-[10px] bg-[#2574d9] hover:bg-[#3285ee] text-[13px] font-semibold text-white cursor-pointer"
              >
                View build steps
              </button>
              <button
                type="button"
                onClick={() => setReleaseModalOpen(false)}
                className="h-10 px-4 rounded-[10px] bg-white/[0.08] hover:bg-white/[0.14] text-[13px] font-semibold text-white cursor-pointer"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
