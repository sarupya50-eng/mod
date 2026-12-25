import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Maximize2, X } from 'lucide-react';

export interface LauncherShot {
  id: string;
  label: string;
  title: string;
  caption: string;
  src: string;
  trimClass: string;
}

export const LAUNCHER_SCREENSHOTS: LauncherShot[] = [
  {
    id: 'play',
    label: 'Play',
    title: 'Play & Now Playing',
    caption: 'Frameless dark-glass home with profile selector, launch button, and live Spotify/YouTube equalizer.',
    src: '/assets/launcher/play.jpg',
    trimClass: 'w-full h-full object-cover object-center',
  },
  {
    id: 'looks',
    label: 'Looks',
    title: 'Skins & Capes (3D)',
    caption: '3D character preview with Front/Back view, Mojang lookup, PNG dropzone, and CustomSkinLoader.',
    src: '/assets/launcher/looks.jpg',
    trimClass: 'w-full h-full object-cover object-center',
  },
  {
    id: 'profiles',
    label: 'Mods',
    title: 'Profiles & Mod Manager',
    caption: 'Switch profiles, import local .jar files, search installed mods, and toggle them on or off.',
    src: '/assets/launcher/profiles-mods.jpg',
    trimClass: 'w-full h-full object-cover object-center',
  },
  {
    id: 'servers',
    label: 'Servers',
    title: 'Servers & Quick Join',
    caption: 'Add custom servers, check live player counts, copy IPs, and launch straight into any server.',
    src: '/assets/launcher/servers.jpg',
    trimClass: 'w-full h-full object-cover object-center',
  },
  {
    id: 'media',
    label: 'Media',
    title: 'Screenshots Gallery',
    caption: 'Browse, refresh, and open F2 captures from each profile right inside the launcher.',
    src: '/assets/launcher/media.jpg',
    trimClass: 'w-full h-full object-cover object-center',
  },
  {
    id: 'settings',
    label: 'Settings',
    title: 'Auto Reconnect & Java',
    caption: 'Sync Auto Reconnect to crowclient.json, pick delay timers, RAM, and JVM FPS presets.',
    src: '/assets/launcher/settings.jpg',
    trimClass: 'w-full h-full object-cover object-center',
  },
  {
    id: 'explore',
    label: 'Mod browser',
    title: 'Built-in Modrinth browser',
    caption: 'Search and install Sodium, Iris, FerriteCore, and more in one click.',
    src: '/assets/aistudio/image_ec6f1ab7.png',
    trimClass: 'w-full h-full object-cover object-top',
  },
  {
    id: 'signin',
    label: 'Sign in',
    title: 'Quick sign in',
    caption: 'Log in with Microsoft or jump right in with an offline username.',
    src: '/assets/aistudio/image_8c45f2fd.png',
    trimClass: 'w-full h-full object-cover object-[20%_60%] scale-[1.03] -translate-x-[1%]',
  },
  {
    id: 'splash',
    label: 'Startup',
    title: 'Startup screen',
    caption: 'Clean dark sky launch screen as Crow Client opens.',
    src: '/assets/aistudio/image_2ffb7068.png',
    trimClass: 'w-full h-full object-cover object-bottom scale-[1.015] translate-y-[0.6%]',
  },
];

interface LauncherScreenshotsProps {
  activeId: string;
  onSelect: (id: string) => void;
  compact?: boolean;
}

export function LauncherScreenshots({
  activeId,
  onSelect,
  compact = false,
}: LauncherScreenshotsProps) {
  const [lightboxOpen, setLightboxOpen] = useState(false);

  const activeIdx = Math.max(
    0,
    LAUNCHER_SCREENSHOTS.findIndex((s) => s.id === activeId),
  );
  const current = LAUNCHER_SCREENSHOTS[activeIdx];

  const step = (dir: -1 | 1) => {
    const nextIdx = (activeIdx + dir + LAUNCHER_SCREENSHOTS.length) % LAUNCHER_SCREENSHOTS.length;
    onSelect(LAUNCHER_SCREENSHOTS[nextIdx].id);
  };

  useEffect(() => {
    if (!lightboxOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setLightboxOpen(false);
      if (e.key === 'ArrowLeft') step(-1);
      if (e.key === 'ArrowRight') step(1);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  });

  return (
    <div className="flex flex-col gap-4">
      {/* Main featured screenshot frame */}
      <div className="rounded-[22px] p-[6px] bg-gradient-to-b from-white/[0.14] via-white/[0.04] to-white/[0.03] shadow-[0_36px_110px_rgba(0,0,0,0.88),0_0_90px_rgba(47,123,255,0.14)]">
        <div className="rounded-[16px] overflow-hidden bg-[#06070b] border border-white/[0.08]">
          {/* Minimal window bar */}
          <div className="h-11 px-4 sm:px-5 flex items-center justify-between gap-3 bg-[#090b11] border-b border-white/[0.07]">
            <div className="flex items-center gap-2 min-w-0">
              <span className="text-[13px] font-semibold text-white whitespace-nowrap">
                {current.title}
              </span>
              <span className="hidden sm:inline text-[#5c6473]" aria-hidden="true">
                ·
              </span>
              <span className="hidden sm:inline text-[13px] text-[#949dad] truncate">
                {current.caption}
              </span>
            </div>
            <button
              type="button"
              onClick={() => setLightboxOpen(true)}
              className="inline-flex items-center gap-1.5 text-[12.5px] font-semibold text-[#7cb8ff] hover:text-white transition-colors cursor-pointer shrink-0 whitespace-nowrap"
            >
              <Maximize2 className="w-3.5 h-3.5" />
              <span>Full view</span>
            </button>
          </div>

          {/* Screenshot viewport */}
          <button
            type="button"
            onClick={() => setLightboxOpen(true)}
            className="group relative block w-full aspect-[16/9.6] overflow-hidden bg-[#050608] cursor-zoom-in focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#398cff]"
            aria-label={`Open ${current.title} full size`}
          >
            <img
              key={current.id}
              src={current.src}
              alt={`Crow Client — ${current.title}`}
              referrerPolicy="no-referrer"
              className={`${current.trimClass} crow-view-enter`}
            />
          </button>
        </div>
      </div>

      {/* 3-image thumbnail selector strip */}
      {!compact && (
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
          {LAUNCHER_SCREENSHOTS.map((shot) => {
            const selected = shot.id === current.id;
            return (
              <button
                key={shot.id}
                type="button"
                onClick={() => onSelect(shot.id)}
                className={`group text-left rounded-[16px] p-2.5 bg-[#090b10] border transition-all cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#398cff] ${
                  selected
                    ? 'border-[#398cff]/70 bg-[#0d121d]'
                    : 'border-white/[0.08] hover:border-white/[0.2]'
                }`}
              >
                <div className="relative aspect-[16/9.6] w-full overflow-hidden rounded-[10px] bg-[#050608]">
                  <img
                    src={shot.src}
                    alt={shot.title}
                    referrerPolicy="no-referrer"
                    className={`${shot.trimClass} transition-opacity duration-200 ${
                      selected ? '' : 'opacity-72 group-hover:opacity-100'
                    }`}
                  />
                </div>
                <div className="px-1 pt-3 pb-0.5">
                  <div className="text-[14px] font-semibold text-white">{shot.title}</div>
                  <div className="text-[12.5px] text-[#8f98a8] mt-0.5 line-clamp-1">
                    {shot.caption}
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      )}

      {/* Fullscreen Lightbox */}
      {lightboxOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 sm:p-8 bg-black/90 backdrop-blur-md"
          onClick={() => setLightboxOpen(false)}
        >
          <div
            className="relative w-full max-w-6xl flex flex-col gap-3"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-4 px-1">
              <div className="min-w-0">
                <div className="text-[15px] font-bold text-white">{current.title}</div>
                <div className="text-[13px] text-[#9aa2b1] truncate">{current.caption}</div>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <span className="text-[13px] font-medium tabular-nums text-[#9aa2b1] mr-1">
                  {activeIdx + 1} of {LAUNCHER_SCREENSHOTS.length}
                </span>
                <button
                  type="button"
                  onClick={() => step(-1)}
                  aria-label="Previous screenshot"
                  className="h-9 w-9 rounded-[10px] bg-white/[0.08] hover:bg-white/[0.16] border border-white/[0.14] flex items-center justify-center text-white cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => step(1)}
                  aria-label="Next screenshot"
                  className="h-9 w-9 rounded-[10px] bg-white/[0.08] hover:bg-white/[0.16] border border-white/[0.14] flex items-center justify-center text-white cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => setLightboxOpen(false)}
                  aria-label="Close fullscreen view"
                  className="h-9 w-9 rounded-[10px] bg-white/[0.08] hover:bg-white/[0.16] border border-white/[0.14] flex items-center justify-center text-white cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
            </div>

            <div className="w-full max-h-[82vh] aspect-[16/9.6] overflow-hidden rounded-[16px] border border-white/[0.14] bg-[#050608] shadow-[0_30px_100px_rgba(0,0,0,0.9)]">
              <img
                src={current.src}
                alt={`Crow Client — ${current.title}`}
                referrerPolicy="no-referrer"
                className={current.trimClass}
              />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
