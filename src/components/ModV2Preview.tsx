import { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowLeftRight,
  ArrowUpRight,
  Copy,
  Dice5,
  Globe,
  HardDrive,
  LayoutGrid,
  Pause,
  Play,
  Plus,
  RefreshCw,
  RotateCcw,
  Search,
  Server,
  Settings,
  Shield,
  SkipBack,
  SkipForward,
  Sliders,
  Star,
  Trash2,
  Volume2,
  VolumeX,
  WifiOff,
  X,
} from 'lucide-react';
import { CrowMark } from './CrowMark';
import { CrowIcon } from './CrowIcon';
import { SkinViewerCard } from './SkinViewerCard';
import { getModConfigSchema } from '../data/modConfigSchemas';
import type { ModConfigField } from '../data/modConfigSchemas';
import {
  CATEGORY_COLORS,
  CATEGORY_LIST,
  CROW_MOD_CATALOG,
  INITIAL_SERVERS,
  INITIAL_WORLDS,
} from '../data/crowModulesData';
import type {
  CrowModCategory,
  CrowPreviewMod,
  CrowServerItem,
  CrowWorldItem,
} from '../data/crowModulesData';
import { playCrowSfx, speakCrowVoice, stopCrowVoice } from '../utils/crowAudio';

type ScreenId =
  | 'splash'
  | 'title'
  | 'worlds'
  | 'create'
  | 'multiplayer'
  | 'loading'
  | 'menu'
  | 'hud'
  | 'reconnect';

type MenuTabId = 'mods' | 'waypoints' | 'settings';

interface ThemePreset {
  name: string;
  hex: string;
  light: string;
}

interface ToastItem {
  id: number;
  title: string;
  subtitle: string;
  color: string;
}

const LIVE_WALLPAPER_SRC = '/assets/crow-bg-loop.mp4';
const LIVE_WALLPAPER_POSTER = '/assets/crow-bg-poster.jpg';

const THEME_PRESETS: ThemePreset[] = [
  { name: 'Cobalt', hex: '#2e86ff', light: '#74b6ff' },
  { name: 'Cyan', hex: '#06b6d4', light: '#67e8f9' },
  { name: 'Emerald', hex: '#10b981', light: '#6ee7b7' },
  { name: 'Violet', hex: '#8b5cf6', light: '#c4b5fd' },
  { name: 'Rose', hex: '#f43f5e', light: '#fda4af' },
  { name: 'Amber', hex: '#f59e0b', light: '#fcd34d' },
];

const SWATCHES = ['#ffffff', '#38bdf8', '#22c98a', '#a86bff', '#ffb636', '#ff5e7e', '#2ad4e8', '#fb923c'];

const MEDIA_TRACKS = [
  { source: 'Spotify', title: 'Blinding Lights', artist: 'The Weeknd', color: '#1db954' },
  { source: 'YouTube', title: 'Crow Lofi Beats', artist: 'Crow Radio', color: '#ff4d67' },
  { source: 'SoundCloud', title: 'Midnight Drift', artist: 'KXST', color: '#ff7a2f' },
  { source: 'Apple Music', title: 'Starboy', artist: 'Daft Punk', color: '#fc3c44' },
] as const;

const DISCONNECT_REASONS = [
  'Connection timed out: no further information',
  'Server restarting · Back online shortly',
  'Internal Exception: java.net.SocketException: Connection reset',
] as const;

const LOAD_TIPS = [
  'Press Right Shift anytime to open the 106-module command deck',
  'Tap H in-game to drag, snap, and resize every HUD widget',
  'Hold C to zoom smoothly — scroll wheel adjusts magnification',
  'Press V anytime for smooth 360° FreeLook',
];

const AVATAR_PALETTE = ['#2e86ff', '#10b981', '#8b5cf6', '#f59e0b', '#f43f5e', '#06b6d4'];

function hexToRgba(hex: string, alpha: number) {
  const clean = hex.replace('#', '');
  const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean;
  const r = parseInt(full.slice(0, 2), 16) || 0;
  const g = parseInt(full.slice(2, 4), 16) || 0;
  const b = parseInt(full.slice(4, 6), 16) || 0;
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function getAvatarColor(username: string): string {
  const clean = username || 'Player';
  let hash = 7;
  for (let i = 0; i < clean.length; i++) hash = hash * 31 + clean.toLowerCase().charCodeAt(i);
  return AVATAR_PALETTE[Math.abs(hash) % AVATAR_PALETTE.length];
}

function PlayerAvatar({ name, size = 20 }: { name: string; size?: number }) {
  const base = getAvatarColor(name);
  return (
    <span
      style={{
        width: size,
        height: size,
        background: `radial-gradient(circle at 35% 28%, ${hexToRgba(base, 0.96)}, ${hexToRgba(base, 0.62)})`,
      }}
      className="relative inline-flex items-center justify-center shrink-0 overflow-hidden rounded-full border border-white/35"
      aria-hidden="true"
    >
      <svg viewBox="0 0 24 24" className="w-[74%] h-[74%]" fill="none">
        <circle cx="12" cy="8.8" r="3.9" fill="#fff" />
        <path d="M5 19.6c0-3.3 3.1-5.6 7-5.6s7 2.3 7 5.6" fill="#fff" fillOpacity="0.92" />
      </svg>
    </span>
  );
}

function SignalBars({ pingMs, compact = false }: { pingMs: number; compact?: boolean }) {
  const color = pingMs < 35 ? '#34d399' : pingMs < 70 ? '#fbbf24' : '#f87171';
  const filled = pingMs < 25 ? 4 : pingMs < 50 ? 3 : pingMs < 90 ? 2 : 1;
  return (
    <div className={`flex items-center ${compact ? 'gap-1' : 'gap-1.5'} tabular-nums`}>
      <div className="flex items-end gap-[2px] h-3">
        {[4, 6, 9, 12].map((h, i) => (
          <span
            key={i}
            style={{ height: h, backgroundColor: i < filled ? color : 'rgba(255,255,255,0.16)' }}
            className="w-[2.5px] rounded-[1px]"
          />
        ))}
      </div>
      <span style={{ color }} className={`${compact ? 'text-[10px]' : 'text-[11px]'} font-bold`}>
        {pingMs} ms
      </span>
    </div>
  );
}

const RADAR_DOTS = (() => {
  const dots: { x: number; y: number; ring: number }[] = [];
  const size = 11;
  const half = (size - 1) / 2;
  for (let gz = 0; gz < size; gz++) {
    for (let gx = 0; gx < size; gx++) {
      const dx = gx - half;
      const dz = gz - half;
      const dist = Math.hypot(dx, dz);
      if (dist <= 5.1) dots.push({ x: (dx / 5.1) * 42, y: (dz / 5.1) * 42, ring: dist / 5.1 });
    }
  }
  return dots;
})();

const DEFAULT_LEFT_POS: Record<string, { x: number; y: number }> = {
  fps: { x: 18, y: 18 },
  ping: { x: 18, y: 54 },
  coordinates: { x: 18, y: 90 },
  memory: { x: 18, y: 126 },
  toggle_sprint: { x: 18, y: 176 },
  armor_status: { x: 18, y: 214 },
};

const DEFAULT_RIGHT_POS: Record<string, { rx: number; y: number }> = {
  target: { rx: 18, y: 54 },
  potion_status: { rx: 18, y: 132 },
  keystrokes: { rx: 18, y: 312 },
};

export function ModV2Preview() {
  const [screen, setScreen] = useState<ScreenId>('title');
  const [menuTab, setMenuTab] = useState<MenuTabId>('mods');
  const [theme, setTheme] = useState<ThemePreset>(THEME_PRESETS[0]);

  // Wallpaper smooth load
  const [videoReady, setVideoReady] = useState(false);
  const [videoFailed, setVideoFailed] = useState(false);
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const [parallax, setParallax] = useState({ x: 0, y: 0 });

  // Audio & Futuristic Voice FX
  const [sfxEnabled, setSfxEnabled] = useState(true);
  const [voiceEnabled, setVoiceEnabled] = useState(true);

  // Glass controls
  const [blurStrength, setBlurStrength] = useState(16);
  const [glassOpacity, setGlassOpacity] = useState(52);
  const [cornerRadius, setCornerRadius] = useState(16);
  const [smartHud, setSmartHud] = useState(true);
  const [hudContext, setHudContext] = useState<'idle' | 'combat' | 'bow' | 'build'>('combat');

  // Profiles & Accounts
  const [profiles, setProfiles] = useState(['Main', 'PvP', 'Crystal', 'Survival', 'Recording']);
  const [activeProfile, setActiveProfile] = useState('Main');
  const [newProfileName, setNewProfileName] = useState('');
  const [accounts, setAccounts] = useState(['sarupya', 'CrowAlt', 'BuildMode']);
  const [username, setUsername] = useState('sarupya');
  const [accountModalOpen, setAccountModalOpen] = useState(false);
  const [newAccountName, setNewAccountName] = useState('');
  const [accountError, setAccountError] = useState('');

  // 106-Mod State
  const [mods, setMods] = useState<CrowPreviewMod[]>(CROW_MOD_CATALOG);
  const [activeCategory, setActiveCategory] = useState<CrowModCategory>('All');
  const [filterMode, setFilterMode] = useState<'all' | 'on' | 'fav'>('all');
  const [search, setSearch] = useState('');
  const [optionsModId, setOptionsModId] = useState<string | null>(null);

  // Waypoints
  const [waypoints, setWaypoints] = useState([
    { name: 'Main Base', coords: '142, 64, -88 · Overworld', color: '#38bdf8', on: true },
    { name: 'Nether Hub', coords: '18, 120, -11 · Nether', color: '#ff5e7e', on: true },
    { name: 'End Portal', coords: '-1120, 34, 794 · Overworld', color: '#a86bff', on: false },
  ]);

  // Singleplayer & Create World State
  const [worlds, setWorlds] = useState<CrowWorldItem[]>(INITIAL_WORLDS);
  const [selectedWorldId, setSelectedWorldId] = useState(INITIAL_WORLDS[0].id);
  const [worldSearch, setWorldSearch] = useState('');
  const [worldModeFilter, setWorldModeFilter] = useState<'All' | CrowWorldItem['mode']>('All');
  const [newWorldName, setNewWorldName] = useState('Neo Survival');
  const [newWorldSeed, setNewWorldSeed] = useState('-4829104721');
  const [newWorldMode, setNewWorldMode] = useState<CrowWorldItem['mode']>('Survival');
  const [newWorldDiff, setNewWorldDiff] = useState<CrowWorldItem['difficulty']>('Normal');
  const [newWorldType, setNewWorldType] = useState<'Default' | 'Superflat' | 'Amplified' | 'Large'>('Default');
  const [newBonusChest, setNewBonusChest] = useState(false);
  const [newCommands, setNewCommands] = useState(true);
  const [newStarterWp, setNewStarterWp] = useState(true);

  // Multiplayer State
  const [servers, setServers] = useState<CrowServerItem[]>(INITIAL_SERVERS);
  const [selectedServerId, setSelectedServerId] = useState(INITIAL_SERVERS[0].id);
  const [serverSearch, setServerSearch] = useState('');
  const [serverRefreshing, setServerRefreshing] = useState(false);
  const [addServerOpen, setAddServerOpen] = useState(false);
  const [directConnectOpen, setDirectConnectOpen] = useState(false);
  const [directAddress, setDirectAddress] = useState('play.crowsmp.net');
  const [newSrvName, setNewSrvName] = useState('');
  const [newSrvAddr, setNewSrvAddr] = useState('');
  const [activeServer, setActiveServer] = useState<CrowServerItem>(INITIAL_SERVERS[0]);

  // Loading screens
  const [splashProgress, setSplashProgress] = useState(0);
  const [splashRunId, setSplashRunId] = useState(0);
  const [worldLoadPct, setWorldLoadPct] = useState(0);
  const [worldLoadRunId, setWorldLoadRunId] = useState(0);
  const [worldLoadTitle, setWorldLoadTitle] = useState('Crow Survival S2');
  const [tipIdx, setTipIdx] = useState(0);

  // Auto Reconnect
  const [autoReconnect, setAutoReconnect] = useState(true);
  const [reconnectDelaySec, setReconnectDelaySec] = useState(5);
  const [reconnectPaused, setReconnectPaused] = useState(false);
  const [reconnectLeftMs, setReconnectLeftMs] = useState(5000);
  const [reconnectAttempt, setReconnectAttempt] = useState(1);
  const [disconnectReasonIdx, setDisconnectReasonIdx] = useState(0);

  // Media / Now Playing
  const [mediaTrackIdx, setMediaTrackIdx] = useState(0);
  const [mediaPlaying, setMediaPlaying] = useState(true);
  const [mediaProgress, setMediaProgress] = useState(44);
  const currentTrack = MEDIA_TRACKS[mediaTrackIdx];

  // Right-side skin & Discord Rich Presence preview
  const [skinStyle, setSkinStyle] = useState<'crow' | 'knight' | 'stealth' | 'cyber'>('crow');
  const [discordRpc, setDiscordRpc] = useState(true);
  const [sessionSec, setSessionSec] = useState(252);
  useEffect(() => {
    const id = window.setInterval(() => setSessionSec((s) => s + 1), 1000);
    return () => window.clearInterval(id);
  }, []);
  const sessionLabel = `${String(Math.floor(sessionSec / 60)).padStart(2, '0')}:${String(sessionSec % 60).padStart(2, '0')}`;

  // Per-mod config values
  const [modConfigs, setModConfigs] = useState<Record<string, Record<string, boolean | number | string>>>({});
  const getCfgVal = (modId: string, field: ModConfigField): boolean | number | string => {
    const saved = modConfigs[modId]?.[field.key];
    return saved !== undefined ? saved : field.defaultValue;
  };
  const setCfgVal = (modId: string, key: string, val: boolean | number | string) => {
    sfx('click');
    setModConfigs((prev) => ({
      ...prev,
      [modId]: { ...(prev[modId] || {}), [key]: val },
    }));
  };
  const resetModCfg = (mod: CrowPreviewMod) => {
    sfx('click');
    setModConfigs((prev) => {
      const next = { ...prev };
      delete next[mod.id];
      return next;
    });
    updateMod(mod.id, { showBg: true, textShadow: true, scale: 1.0, color: '#ffffff' }, 'Defaults restored');
  };

  // Clock
  const [clockLabel, setClockLabel] = useState('12:00');
  useEffect(() => {
    const update = () => setClockLabel(new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }));
    update();
    const id = window.setInterval(update, 15000);
    return () => window.clearInterval(id);
  }, []);

  // Toasts
  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const toastSeq = useRef(1);
  const pushToast = (title: string, subtitle: string, color = theme.light) => {
    const id = toastSeq.current++;
    setToasts((prev) => [...prev.slice(-2), { id, title, subtitle, color }]);
    window.setTimeout(() => setToasts((prev) => prev.filter((t) => t.id !== id)), 2400);
  };

  // HUD drag state
  const [positions, setPositions] = useState(DEFAULT_LEFT_POS);
  const [rightPositions, setRightPositions] = useState(DEFAULT_RIGHT_POS);
  const dragRef = useRef<{ id: string; side: 'left' | 'right'; sx: number; sy: number; ox: number; oy: number } | null>(null);
  const hudBoxRef = useRef<HTMLDivElement | null>(null);
  const [draggingId, setDraggingId] = useState<string | null>(null);
  const [snapCenter, setSnapCenter] = useState({ x: false, y: false });

  // Smooth video play + anti-stall watchdog
  useEffect(() => {
    const vid = videoRef.current;
    if (!vid || videoFailed) return;
    vid.muted = true;
    vid.defaultMuted = true;
    const ensurePlay = () => {
      if (document.visibilityState === 'hidden') return;
      if (vid.paused && !videoFailed) {
        const p = vid.play();
        if (p && typeof p.catch === 'function') p.catch(() => {});
      }
    };
    ensurePlay();
    document.addEventListener('visibilitychange', ensurePlay);
    let lastTime = vid.currentTime;
    const watchdog = window.setInterval(() => {
      if (document.visibilityState === 'hidden' || videoFailed) return;
      if (vid.readyState >= 2 && (vid.paused || Math.abs(vid.currentTime - lastTime) < 0.001)) {
        ensurePlay();
      }
      lastTime = vid.currentTime;
    }, 1800);
    return () => {
      document.removeEventListener('visibilitychange', ensurePlay);
      window.clearInterval(watchdog);
    };
  }, [screen, videoFailed]);

  // Now playing ticker
  useEffect(() => {
    if (!mediaPlaying) return;
    const t = window.setInterval(() => setMediaProgress((p) => (p >= 100 ? 0 : p + 0.8)), 500);
    return () => window.clearInterval(t);
  }, [mediaPlaying]);

  // Boot splash animation
  useEffect(() => {
    if (screen !== 'splash') return;
    setSplashProgress(0);
    let pct = 0;
    const timer = window.setInterval(() => {
      pct = Math.min(100, pct + (pct < 40 ? 5 : pct < 80 ? 4 : 6));
      setSplashProgress(pct);
      if (pct >= 100) {
        window.clearInterval(timer);
        window.setTimeout(() => setScreen((c) => (c === 'splash' ? 'title' : c)), 420);
      }
    }, 58);
    return () => window.clearInterval(timer);
  }, [screen, splashRunId]);

  // World load radar animation
  useEffect(() => {
    if (screen !== 'loading') return;
    setWorldLoadPct(0);
    setTipIdx((n) => (n + 1) % LOAD_TIPS.length);
    let pct = 0;
    const timer = window.setInterval(() => {
      pct = Math.min(100, pct + (pct < 38 ? 5 : pct < 82 ? 4 : 6));
      setWorldLoadPct(pct);
      if (pct >= 100) {
        window.clearInterval(timer);
        window.setTimeout(() => setScreen((c) => (c === 'loading' ? 'hud' : c)), 460);
      }
    }, 62);
    return () => window.clearInterval(timer);
  }, [screen, worldLoadRunId]);

  // Auto reconnect countdown
  useEffect(() => {
    if (screen !== 'reconnect' || !autoReconnect || reconnectPaused) return;
    const t = window.setInterval(() => {
      setReconnectLeftMs((prev) => {
        if (prev <= 100) {
          setReconnectAttempt((a) => (a >= 5 ? 1 : a + 1));
          playCrowSfx('connect', sfxEnabled);
          pushToast('Auto Reconnecting', activeServer.address, theme.light);
          return reconnectDelaySec * 1000;
        }
        return prev - 100;
      });
    }, 100);
    return () => window.clearInterval(t);
  }, [screen, autoReconnect, reconnectPaused, reconnectDelaySec, activeServer.address, sfxEnabled, theme.light]);

  const sfx = (kind: Parameters<typeof playCrowSfx>[0]) => playCrowSfx(kind, sfxEnabled);
  const voice = (text: string) => speakCrowVoice(text, voiceEnabled);

  const goScreen = (next: ScreenId, cue?: string) => {
    if (next === 'splash') {
      setSplashRunId((n) => n + 1);
      sfx('boot');
    } else if (next === 'loading') {
      setWorldLoadRunId((n) => n + 1);
      sfx('worldCreate');
    } else if (next === 'reconnect') {
      setReconnectLeftMs(reconnectDelaySec * 1000);
      sfx('disconnect');
    } else {
      sfx('tab');
    }
    setScreen(next);
    setOptionsModId(null);
    if (cue) voice(cue);
  };

  const getMod = (id: string) => mods.find((m) => m.id === id) || mods[0];
  const optionsMod = optionsModId ? mods.find((m) => m.id === optionsModId) || null : null;
  const enabledModCount = useMemo(() => mods.filter((m) => m.enabled).length, [mods]);

  const filteredMods = useMemo(() => {
    const q = search.trim().toLowerCase();
    return mods
      .filter((m) => activeCategory === 'All' || m.category === activeCategory)
      .filter((m) => (filterMode === 'on' ? m.enabled : filterMode === 'fav' ? m.favorite : true))
      .filter((m) => !q || m.name.toLowerCase().includes(q) || m.desc.toLowerCase().includes(q) || m.category.toLowerCase().includes(q));
  }, [mods, activeCategory, filterMode, search]);

  const filteredWorlds = useMemo(() => {
    const q = worldSearch.trim().toLowerCase();
    return worlds
      .filter((w) => worldModeFilter === 'All' || w.mode === worldModeFilter)
      .filter((w) => !q || w.name.toLowerCase().includes(q) || w.seed.includes(q));
  }, [worlds, worldSearch, worldModeFilter]);

  const filteredServers = useMemo(() => {
    const q = serverSearch.trim().toLowerCase();
    return [...servers]
      .sort((a, b) => Number(b.favorite) - Number(a.favorite))
      .filter((s) => !q || s.name.toLowerCase().includes(q) || s.address.toLowerCase().includes(q) || s.motd.toLowerCase().includes(q));
  }, [servers, serverSearch]);

  const updateMod = (id: string, patch: Partial<CrowPreviewMod>, toastMsg?: string, toastColor?: string) => {
    setMods((prev) => prev.map((m) => (m.id === id ? { ...m, ...patch } : m)));
    if (toastMsg) {
      const target = mods.find((m) => m.id === id);
      pushToast(target?.name || 'Module', toastMsg, toastColor || theme.light);
    }
  };

  const toggleMod = (id: string) => {
    const target = mods.find((m) => m.id === id);
    if (!target) return;
    const next = !target.enabled;
    sfx(next ? 'toggleOn' : 'toggleOff');
    updateMod(id, { enabled: next }, next ? 'Enabled' : 'Disabled', next ? '#34d399' : '#f87171');
    if (id === 'voice_announcer') setVoiceEnabled(next);
    if (id === 'cyber_ui_sfx') setSfxEnabled(next);
    if (id === 'motion_blur' || id === 'block_overlay' || id === 'static_fov') {
      voice(`${target.name} ${next ? 'engaged' : 'offline'}`);
    }
  };

  const toggleFav = (id: string) => {
    sfx('click');
    setMods((prev) => prev.map((m) => (m.id === id ? { ...m, favorite: !m.favorite } : m)));
  };

  const refreshServers = () => {
    setServerRefreshing(true);
    sfx('ping');
    window.setTimeout(() => {
      setServers((prev) =>
        prev.map((s) => ({
          ...s,
          pingMs: Math.max(11, Math.min(89, s.pingMs + Math.round((Math.random() - 0.5) * 14))),
        })),
      );
      setServerRefreshing(false);
      pushToast('Server Ping', 'All latencies refreshed', '#34d399');
    }, 450);
  };

  const joinServer = (srv: CrowServerItem) => {
    setActiveServer(srv);
    setWorldLoadTitle(srv.name);
    goScreen('loading', `Connecting to ${srv.name}`);
    pushToast('Connecting', srv.address, theme.light);
  };

  const addServer = () => {
    const name = newSrvName.trim() || newSrvAddr.trim();
    const addr = newSrvAddr.trim();
    if (!addr) return;
    const srv: CrowServerItem = {
      id: `srv_${Date.now()}`,
      name,
      address: addr,
      motd: 'Custom added server · Ready to join',
      players: '— / —',
      pingMs: 28,
      version: '1.21.4',
      region: 'CUSTOM',
      favorite: true,
      online: true,
    };
    setServers((prev) => [srv, ...prev]);
    setSelectedServerId(srv.id);
    setNewSrvName('');
    setNewSrvAddr('');
    setAddServerOpen(false);
    sfx('toggleOn');
    pushToast('Server Added', addr, '#34d399');
  };

  const createWorld = () => {
    const name = newWorldName.trim() || 'New World';
    const created: CrowWorldItem = {
      id: `w_${Date.now()}`,
      name,
      mode: newWorldMode,
      difficulty: newWorldDiff,
      seed: newWorldSeed || String(Math.floor(Math.random() * 9999999999)),
      played: 'Just now',
      version: '1.21.4',
      size: '12 MB',
      icon: newWorldMode === 'Hardcore' ? 'crown' : newWorldMode === 'Creative' ? 'layers' : 'compass',
    };
    setWorlds((prev) => [created, ...prev]);
    setSelectedWorldId(created.id);
    setWorldLoadTitle(name);
    if (newStarterWp) {
      setWaypoints((prev) => [{ name: `${name} Spawn`, coords: '0, 72, 0 · Overworld', color: theme.light, on: true }, ...prev.slice(0, 4)]);
    }
    goScreen('loading', `Generating ${name}`);
  };

  const duplicateWorld = (w: CrowWorldItem) => {
    const copy: CrowWorldItem = { ...w, id: `w_${Date.now()}`, name: `${w.name} Copy`, played: 'Just now' };
    setWorlds((prev) => [copy, ...prev]);
    sfx('toggleOn');
    pushToast('World Duplicated', copy.name, theme.light);
  };

  const onHudDown = (e: React.PointerEvent, id: string, side: 'left' | 'right') => {
    if (side === 'left') {
      const pos = positions[id];
      if (!pos) return;
      dragRef.current = { id, side, sx: e.clientX, sy: e.clientY, ox: pos.x, oy: pos.y };
    } else {
      const pos = rightPositions[id];
      if (!pos) return;
      dragRef.current = { id, side, sx: e.clientX, sy: e.clientY, ox: pos.rx, oy: pos.y };
    }
    setDraggingId(id);
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  };

  const onHudMove = (e: React.PointerEvent) => {
    if (!dragRef.current || !hudBoxRef.current) return;
    const rect = hudBoxRef.current.getBoundingClientRect();
    const { id, side, sx, sy, ox, oy } = dragRef.current;
    let ny = Math.max(8, Math.min(rect.height - 48, oy + (e.clientY - sy)));
    const cy = Math.abs(ny + 14 - rect.height / 2) < 10;
    if (cy) ny = Math.round(rect.height / 2 - 14);
    else ny = Math.round(ny / 4) * 4;

    if (side === 'left') {
      let nx = Math.max(8, Math.min(rect.width - 130, ox + (e.clientX - sx)));
      const cx = Math.abs(nx + 58 - rect.width / 2) < 10;
      nx = cx ? Math.round(rect.width / 2 - 58) : Math.round(nx / 4) * 4;
      setSnapCenter({ x: cx, y: cy });
      setPositions((prev) => ({ ...prev, [id]: { x: nx, y: ny } }));
    } else {
      let nrx = Math.max(8, Math.min(rect.width - 148, ox - (e.clientX - sx)));
      const cx = Math.abs(rect.width - nrx - 68 - rect.width / 2) < 10;
      nrx = cx ? Math.round(rect.width / 2 - 68) : Math.round(nrx / 4) * 4;
      setSnapCenter({ x: cx, y: cy });
      setRightPositions((prev) => ({ ...prev, [id]: { rx: nrx, y: ny } }));
    }
  };

  const onHudUp = () => {
    dragRef.current = null;
    setDraggingId(null);
    setSnapCenter({ x: false, y: false });
  };

  const navTabs: { id: ScreenId; label: string }[] = [
    { id: 'splash', label: 'Startup' },
    { id: 'title', label: 'Title' },
    { id: 'worlds', label: 'Singleplayer' },
    { id: 'create', label: 'Create World' },
    { id: 'multiplayer', label: 'Multiplayer' },
    { id: 'loading', label: 'World Load' },
    { id: 'menu', label: 'Right Shift' },
    { id: 'hud', label: 'HUD' },
    { id: 'reconnect', label: 'Reconnect' },
  ];

  const fpsMod = getMod('fps');
  const pingMod = getMod('ping');
  const coordsMod = getMod('coordinates');
  const sprintMod = getMod('toggle_sprint');
  const ksMod = getMod('keystrokes');
  const armorMod = getMod('armor_status');
  const potMod = getMod('potion_status');

  const isBlurredBackdrop =
    screen === 'menu' ||
    screen === 'worlds' ||
    screen === 'create' ||
    screen === 'multiplayer' ||
    screen === 'loading' ||
    screen === 'reconnect';

  return (
    <div className="flex flex-col gap-3.5">
      {/* Top Interactive Switcher + Voice/SFX + Theme Bar */}
      <div className="flex flex-wrap items-center justify-between gap-2.5">
        <div className="inline-flex flex-wrap items-center gap-1 p-1 rounded-[14px] bg-[#080b12] border border-white/[0.1]">
          {navTabs.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => goScreen(t.id)}
              style={
                screen === t.id
                  ? { backgroundColor: theme.hex, boxShadow: `0 4px 16px ${hexToRgba(theme.hex, 0.35)}` }
                  : undefined
              }
              className={`px-3 py-1.5 rounded-[10px] text-[12px] font-semibold transition-all cursor-pointer whitespace-nowrap ${
                screen === t.id ? 'text-white' : 'text-[#9aa3b2] hover:text-white'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-2 text-[12px]">
          <button
            type="button"
            onClick={() => {
              const next = !voiceEnabled;
              setVoiceEnabled(next);
              if (next) speakCrowVoice('Crow Client voice online', true);
              else stopCrowVoice();
              playCrowSfx(next ? 'toggleOn' : 'toggleOff', sfxEnabled);
            }}
            style={
              voiceEnabled
                ? { borderColor: hexToRgba(theme.light, 0.5), backgroundColor: hexToRgba(theme.hex, 0.16), color: theme.light }
                : undefined
            }
            className="h-8 px-2.5 rounded-[9px] border border-white/[0.12] bg-white/[0.04] text-[#9aa3b2] hover:text-white inline-flex items-center gap-1.5 font-semibold cursor-pointer transition-colors"
            title="Toggle futuristic voice announcer"
          >
            {voiceEnabled ? <Volume2 className="w-3.5 h-3.5" /> : <VolumeX className="w-3.5 h-3.5" />}
            <span>Voice</span>
          </button>

          <div className="inline-flex items-center gap-1.5 px-2.5 h-8 rounded-[9px] bg-[#080b12] border border-white/[0.1]">
            {THEME_PRESETS.map((preset) => (
              <button
                key={preset.name}
                type="button"
                title={preset.name}
                aria-label={`Theme ${preset.name}`}
                onClick={() => {
                  setTheme(preset);
                  sfx('click');
                  pushToast('Theme', preset.name, preset.light);
                }}
                style={{ backgroundColor: preset.hex }}
                className={`w-3.5 h-3.5 rounded-full cursor-pointer transition-transform hover:scale-125 ${
                  theme.name === preset.name ? 'ring-2 ring-white ring-offset-1 ring-offset-[#080b12]' : 'opacity-75'
                }`}
              />
            ))}
          </div>
        </div>
      </div>

      {/* Main Futuristic Client Viewport */}
      <div
        style={{ boxShadow: `0 32px 100px rgba(0,0,0,0.88), 0 0 80px ${hexToRgba(theme.hex, 0.14)}` }}
        className="rounded-[24px] p-[5px] bg-gradient-to-b from-white/[0.16] via-white/[0.06] to-white/[0.02]"
      >
        <div
          onMouseMove={(e) => {
            if (screen !== 'title') return;
            const rect = e.currentTarget.getBoundingClientRect();
            setParallax({
              x: -((e.clientX - rect.left) / Math.max(1, rect.width) - 0.5) * 14,
              y: -((e.clientY - rect.top) / Math.max(1, rect.height) - 0.5) * 9,
            });
          }}
          onMouseLeave={() => setParallax({ x: 0, y: 0 })}
          className="relative w-full min-h-[548px] sm:min-h-[590px] rounded-[19px] overflow-hidden border border-white/[0.1] bg-[#050810] flex items-center justify-center"
        >
          {/* Real looping wallpaper video with instant poster underneath & smooth crossfade */}
          <div
            aria-hidden="true"
            style={{
              transform: `translate3d(${screen === 'title' ? parallax.x : 0}px, ${screen === 'title' ? parallax.y : 0}px, 0)`,
              willChange: 'transform',
            }}
            className="pointer-events-none absolute -inset-4 overflow-hidden transition-transform duration-300 ease-out"
          >
            <img
              src={LIVE_WALLPAPER_POSTER}
              alt="Crow Client wallpaper"
              className="absolute inset-0 w-full h-full object-cover crow-video-breathe"
            />
            {!videoFailed && (
              <video
                ref={videoRef}
                src={LIVE_WALLPAPER_SRC}
                poster={LIVE_WALLPAPER_POSTER}
                autoPlay
                loop
                muted
                playsInline
                preload="auto"
                onCanPlay={() => setVideoReady(true)}
                onLoadedData={() => setVideoReady(true)}
                onPlaying={() => setVideoReady(true)}
                onStalled={() => {
                  const v = videoRef.current;
                  if (v) v.play().catch(() => {});
                }}
                onWaiting={() => {
                  const v = videoRef.current;
                  if (v && v.paused) v.play().catch(() => {});
                }}
                onSuspend={() => {
                  const v = videoRef.current;
                  if (v && v.paused) v.play().catch(() => {});
                }}
                onError={() => setVideoFailed(true)}
                style={{ transform: 'translateZ(0)', backfaceVisibility: 'hidden' }}
                className={`absolute inset-0 w-full h-full object-cover crow-video-breathe transition-opacity duration-500 ${
                  videoReady ? 'opacity-100' : 'opacity-0'
                }`}
              />
            )}
          </div>

          {/* Separate GPU blur layer (prevents video stutter!) */}
          {isBlurredBackdrop && (
            <div
              aria-hidden="true"
              style={{ backdropFilter: `blur(${screen === 'menu' ? blurStrength : 14}px)` }}
              className="pointer-events-none absolute inset-0 bg-[#04070e]/52 transition-opacity duration-300"
            />
          )}

          {/* Subtle gradient scrim + corner cyber grid */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 bg-gradient-to-b from-[#04070e]/55 via-transparent to-[#03050a]/82"
          />

          {/* ==================== 1. STARTUP BOOT ==================== */}
          {screen === 'splash' && (
            <div className="absolute inset-0 z-30 flex flex-col items-center justify-between p-6 bg-gradient-to-b from-[#060b16] via-[#04070f] to-[#020409] crow-view-enter">
              <div className="w-full flex items-center justify-between">
                <span className="text-[11px] font-mono text-[#7c8fa8]">BOOT · FABRIC 1.21.4</span>
                <button
                  type="button"
                  onClick={() => {
                    setSplashRunId((n) => n + 1);
                    sfx('boot');
                    voice('Crow Client initializing');
                  }}
                  className="inline-flex items-center gap-1.5 px-3 h-7 rounded-[8px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.12] text-[11px] font-semibold text-[#cbd5e1] cursor-pointer"
                >
                  <RotateCcw className="w-3 h-3" /> Replay
                </button>
              </div>

              <div className="flex flex-col items-center my-auto w-full max-w-[330px]">
                <div className="relative flex items-center justify-center mb-6">
                  <svg className="w-28 h-28 -rotate-90" viewBox="0 0 100 100">
                    <circle cx="50" cy="50" r="45" stroke="rgba(255,255,255,0.1)" strokeWidth="3" fill="none" />
                    <circle
                      cx="50"
                      cy="50"
                      r="45"
                      stroke={theme.light}
                      strokeWidth="3"
                      fill="none"
                      strokeLinecap="round"
                      strokeDasharray={282.7}
                      strokeDashoffset={282.7 - (282.7 * splashProgress) / 100}
                      className="transition-[stroke-dashoffset] duration-75"
                    />
                  </svg>
                  <CrowMark className="w-14 h-14 absolute crow-float drop-shadow-[0_0_24px_rgba(46,134,255,0.5)]" />
                </div>

                <div className="font-display font-extrabold text-[28px] tracking-[0.14em] leading-none mb-2">
                  <span className="text-white">CROW </span>
                  <span style={{ color: theme.light }}>CLIENT</span>
                </div>
                <div className="text-[11px] font-mono tracking-[0.1em] uppercase text-[#7f93b0] mb-7">
                  {mods.length} modules · Fabric 1.21.4
                </div>

                <div className="w-full h-[5px] rounded-full bg-white/[0.12] overflow-hidden">
                  <div
                    style={{
                      width: `${splashProgress}%`,
                      background: `linear-gradient(90deg, ${theme.hex}, ${theme.light})`,
                      boxShadow: `0 0 16px ${theme.light}`,
                    }}
                    className="h-full rounded-full transition-[width] duration-75"
                  />
                </div>
                <div className="w-full mt-2.5 flex items-center justify-between text-[11px] font-mono tabular-nums">
                  <span className="text-[#9eb0cc]">
                    {splashProgress < 25
                      ? 'Loading core UI engine...'
                      : splashProgress < 55
                      ? 'Initializing Voice & SFX Engine...'
                      : splashProgress < 88
                      ? `Registering ${mods.length} modules...`
                      : 'System ready.'}
                  </span>
                  <span style={{ color: theme.light }} className="font-bold">
                    {splashProgress}%
                  </span>
                </div>
              </div>

              <div className="text-[10.5px] font-mono text-[#64748b]">
                v1.2.0 · OpenGL Smooth Engine · Zero Mod-Card Images
              </div>
            </div>
          )}

          {/* ==================== 2. FUTURISTIC TITLE SCREEN ==================== */}
          {screen === 'title' && (
            <div className="relative z-10 w-full min-h-[548px] sm:min-h-[590px] flex flex-col items-center justify-between p-4 sm:p-5 crow-view-enter">
              {/* Top Telemetry Bar */}
              <div className="w-full flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-1.5">
                  <div className="h-8 px-3 rounded-[10px] bg-[#070b14]/78 border border-white/[0.14] backdrop-blur-xl flex items-center gap-2 text-[11.5px] font-mono text-[#e2e8f0] tabular-nums">
                    <span className="w-1.5 h-1.5 rounded-full bg-[#34d399]" />
                    <span>{clockLabel}</span>
                    <span className="text-white/25">|</span>
                    <span className="text-[#7cf0ba] font-bold">248 FPS</span>
                    <span className="text-white/25 hidden sm:inline">|</span>
                    <span className="hidden sm:inline text-[#38bdf8] font-bold">18 ms</span>
                  </div>
                </div>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      sfx('click');
                      setAccountModalOpen(true);
                    }}
                    className="h-8 pl-1.5 pr-2.5 rounded-[10px] bg-[#070b14]/78 hover:bg-[#0d1424] border border-white/[0.16] text-[11.5px] font-semibold text-white backdrop-blur-xl inline-flex items-center gap-1.5 cursor-pointer"
                  >
                    <PlayerAvatar name={username} size={18} />
                    <span>{username}</span>
                    <ArrowLeftRight className="w-3 h-3" style={{ color: theme.light }} />
                  </button>
                  <button
                    type="button"
                    onClick={() => goScreen('splash', 'Rebooting Crow Client')}
                    className="h-8 px-2.5 rounded-[10px] bg-[#070b14]/78 hover:bg-[#0d1424] border border-white/[0.14] text-[11px] font-semibold text-[#cbd5e1] backdrop-blur-xl inline-flex items-center gap-1.5 cursor-pointer"
                  >
                    <RotateCcw className="w-3 h-3" />
                    <span className="hidden sm:inline">Boot</span>
                  </button>
                </div>
              </div>

              {/* Center Deck + Right-Side Skin / Controls / Discord */}
              <div className="w-full my-auto py-2 grid grid-cols-1 lg:grid-cols-[1fr_204px] gap-4 items-center">
                {/* Center Command Deck */}
                <div className="flex flex-col items-center w-full max-w-[520px] mx-auto">
                  <CrowMark className="w-16 h-16 sm:w-[70px] sm:h-[70px] crow-float drop-shadow-[0_0_28px_rgba(46,134,255,0.52)] mb-3" />
                  <div className="font-display font-extrabold text-[34px] sm:text-[42px] tracking-[0.1em] leading-none drop-shadow-[0_6px_24px_rgba(0,0,0,0.8)]">
                    <span className="text-white">CROW </span>
                    <span style={{ color: theme.light }}>CLIENT</span>
                  </div>
                  <p className="mt-2 mb-6 text-[11px] font-mono tracking-[0.16em] uppercase text-[#c7d6ec]/90">
                    {mods.length} modules · Fabric 1.21.4 · Voice FX
                  </p>

                  {/* Primary Singleplayer & Multiplayer Tiles */}
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 w-full">
                    {[
                      { id: 'worlds' as ScreenId, label: 'Singleplayer', sub: `${worlds.length} worlds · Smooth UI`, icon: 'box', cue: 'Singleplayer worlds' },
                      { id: 'multiplayer' as ScreenId, label: 'Multiplayer', sub: `${servers.length} servers · Live ms`, icon: 'globe', cue: 'Multiplayer server browser' },
                    ].map((btn) => (
                      <button
                        key={btn.id}
                        type="button"
                        onClick={() => goScreen(btn.id, btn.cue)}
                        style={{ backgroundColor: `rgba(8, 12, 22, ${Math.min(0.86, glassOpacity / 100 + 0.24)})` }}
                        className="group p-3.5 rounded-[15px] border border-white/[0.18] hover:border-white/[0.45] backdrop-blur-xl flex items-center gap-3 text-left transition-all hover:-translate-y-[1px] cursor-pointer shadow-[0_14px_34px_rgba(0,0,0,0.45)]"
                      >
                        <span
                          style={{ backgroundColor: hexToRgba(theme.hex, 0.22), borderColor: hexToRgba(theme.light, 0.4) }}
                          className="w-10 h-10 rounded-[11px] border flex items-center justify-center shrink-0"
                        >
                          <CrowIcon name={btn.icon} className="w-5 h-5" color={theme.light} />
                        </span>
                        <div className="min-w-0 flex-1">
                          <div className="font-display font-bold text-[15px] text-white leading-tight">{btn.label}</div>
                          <div className="text-[11px] text-[#9eb0cc] mt-0.5 truncate">{btn.sub}</div>
                        </div>
                        <ArrowUpRight className="w-4 h-4 text-white/40 group-hover:text-white transition-colors shrink-0" />
                      </button>
                    ))}
                  </div>

                  {/* Main Mod Menu Bar */}
                  <button
                    type="button"
                    onClick={() => {
                      setMenuTab('mods');
                      goScreen('menu', 'Mod command deck online');
                    }}
                    style={{
                      backgroundColor: hexToRgba(theme.hex, 0.9),
                      borderColor: hexToRgba(theme.light, 0.78),
                      boxShadow: `0 14px 36px ${hexToRgba(theme.hex, 0.44)}, inset 0 1px 0 rgba(255,255,255,0.28)`,
                    }}
                    className="mt-2.5 w-full h-11 rounded-[13px] border flex items-center justify-center gap-2 font-display font-bold text-[14px] text-white cursor-pointer hover:brightness-110 transition-all"
                  >
                    <Sliders className="w-4 h-4" />
                    <span>Open Command Deck</span>
                    <span className="text-white/75 font-mono text-[11px] font-medium">
                      · {mods.length} MODS · RSHIFT
                    </span>
                  </button>

                  {/* Quick Utility Pair */}
                  <div className="mt-2.5 grid grid-cols-2 gap-2 w-full">
                    {[
                      { label: 'Waypoints', icon: 'pin', action: () => { setMenuTab('waypoints'); goScreen('menu', 'Waypoints'); } },
                      { label: 'HUD Editor', icon: 'layout', action: () => goScreen('hud', 'HUD editor active') },
                    ].map((item) => (
                      <button
                        key={item.label}
                        type="button"
                        onClick={item.action}
                        className="h-9 rounded-[11px] bg-[#070b14]/76 hover:bg-[#10182b] border border-white/[0.14] hover:border-white/[0.3] backdrop-blur-xl inline-flex items-center justify-center gap-1.5 text-[12px] font-semibold text-[#e2e8f0] hover:text-white cursor-pointer transition-all"
                      >
                        <CrowIcon name={item.icon} className="w-3.5 h-3.5" color={theme.light} />
                        <span>{item.label}</span>
                      </button>
                    ))}
                  </div>
                </div>

                {/* Right Side: Name on top + Skin + Quick Rejoin + Discord Play */}
                <div className="flex flex-col items-center lg:items-end gap-2 w-full">
                  <SkinViewerCard
                    username={username}
                    accentHex={theme.hex}
                    accentLight={theme.light}
                    profileName={activeProfile}
                    skinStyle={skinStyle}
                    onCycleSkin={() => {
                      const order: Array<'crow' | 'knight' | 'stealth' | 'cyber'> = ['crow', 'knight', 'stealth', 'cyber'];
                      setSkinStyle((cur) => order[(order.indexOf(cur) + 1) % order.length]);
                      sfx('click');
                    }}
                    onSwitchAccount={() => {
                      sfx('click');
                      setAccountModalOpen(true);
                    }}
                  />

                  {/* Discord Rich Presence (Playing) Card */}
                  <button
                    type="button"
                    onClick={() => {
                      const next = !discordRpc;
                      setDiscordRpc(next);
                      sfx(next ? 'toggleOn' : 'toggleOff');
                      pushToast('Discord Presence', next ? 'Showing Play status' : 'Hidden on Discord', '#5865F2');
                    }}
                    title="Click to toggle Discord Rich Presence"
                    className={`w-full sm:w-[192px] p-2.5 rounded-[12px] border text-left transition-all cursor-pointer ${
                      discordRpc
                        ? 'bg-[#0b0f1e]/88 border-[#5865F2]/55 hover:border-[#5865F2]'
                        : 'bg-[#070b14]/70 border-white/[0.12] opacity-65'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-1.5 mb-1.5">
                      <span className="text-[9px] font-mono font-bold uppercase tracking-[0.08em] text-[#8ea1ff]">
                        {discordRpc ? 'Discord · Playing' : 'Discord · Hidden'}
                      </span>
                      <span className={`w-1.5 h-1.5 rounded-full ${discordRpc ? 'bg-[#3ba55d]' : 'bg-[#64748b]'}`} />
                    </div>
                    <div className="flex items-center gap-2">
                      <div className="w-8 h-8 rounded-[8px] bg-[#101828] border border-white/[0.14] flex items-center justify-center shrink-0">
                        <CrowMark className="w-5 h-5" />
                      </div>
                      <div className="min-w-0 leading-tight">
                        <div className="text-[11px] font-bold text-white truncate">Crow Client 1.21.4</div>
                        <div className="text-[9.5px] text-[#9eb0cc] truncate">
                          Main Menu · {enabledModCount} ON
                        </div>
                        <div className="text-[9px] font-mono text-[#7c8ea8] tabular-nums">
                          {sessionLabel} elapsed
                        </div>
                      </div>
                    </div>
                  </button>
                </div>
              </div>

              {/* Bottom Bar: Left Music Player + Right Quick Rejoin & Profile */}
              <div className="w-full flex flex-wrap items-end justify-between gap-2.5">
                {/* Bottom-Left Music Player (Now Playing) */}
                <div className="flex items-center gap-2.5 p-2 pr-2.5 rounded-[12px] bg-[#070b14]/84 border border-white/[0.16] shadow-[0_12px_32px_rgba(0,0,0,0.48)] max-w-[300px] w-full sm:w-auto">
                  <div
                    style={{ backgroundColor: hexToRgba(currentTrack.color, 0.2), borderColor: hexToRgba(currentTrack.color, 0.48) }}
                    className="w-8 h-8 rounded-[8px] border flex items-end justify-center gap-[2px] pb-1.5 shrink-0"
                  >
                    {[6, 12, 8, 14].map((h, i) => (
                      <span
                        key={i}
                        style={{
                          height: mediaPlaying ? `${Math.max(4, (h + Math.round(mediaProgress) + i * 3) % 16)}px` : 3,
                          backgroundColor: currentTrack.color,
                        }}
                        className="w-[2.5px] rounded-full transition-all"
                      />
                    ))}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="text-[11.5px] font-bold text-white truncate leading-tight">
                      {currentTrack.title}
                    </div>
                    <div className="flex items-center gap-1.5 text-[9.5px] font-mono text-[#9eb0cc] truncate">
                      <span style={{ color: currentTrack.color }}>{currentTrack.source}</span>
                      <span>·</span>
                      <span className="truncate">{currentTrack.artist}</span>
                    </div>
                    <div className="mt-1 w-full h-[2px] rounded-full bg-white/[0.12] overflow-hidden">
                      <div style={{ width: `${mediaProgress}%`, backgroundColor: currentTrack.color }} className="h-full rounded-full transition-[width] duration-300" />
                    </div>
                  </div>
                  <div className="flex items-center gap-0.5 shrink-0">
                    <button
                      type="button"
                      aria-label="Previous track"
                      onClick={() => { sfx('click'); setMediaTrackIdx((i) => (i - 1 + MEDIA_TRACKS.length) % MEDIA_TRACKS.length); }}
                      className="w-6 h-6 rounded-[6px] hover:bg-white/[0.1] flex items-center justify-center text-white cursor-pointer"
                    >
                      <SkipBack className="w-3 h-3" />
                    </button>
                    <button
                      type="button"
                      aria-label={mediaPlaying ? 'Pause' : 'Play'}
                      onClick={() => { sfx('click'); setMediaPlaying((v) => !v); }}
                      style={{ backgroundColor: currentTrack.color }}
                      className="w-6 h-6 rounded-[6px] flex items-center justify-center text-white cursor-pointer"
                    >
                      {mediaPlaying ? <Pause className="w-3 h-3" /> : <Play className="w-3 h-3" />}
                    </button>
                    <button
                      type="button"
                      aria-label="Next track"
                      onClick={() => { sfx('click'); setMediaTrackIdx((i) => (i + 1) % MEDIA_TRACKS.length); }}
                      className="w-6 h-6 rounded-[6px] hover:bg-white/[0.1] flex items-center justify-center text-white cursor-pointer"
                    >
                      <SkipForward className="w-3 h-3" />
                    </button>
                  </div>
                </div>

                {/* Bottom-Right Quick Rejoin + Profile Pill */}
                <div className="flex flex-wrap items-center justify-end gap-2 ml-auto">
                  <button
                    type="button"
                    onClick={() => {
                      setMenuTab('settings');
                      goScreen('menu');
                    }}
                    className="h-9 px-3 rounded-[11px] bg-[#070b14]/78 border border-white/[0.15] inline-flex items-center gap-2 text-[11.5px] font-semibold text-[#e2e8f0] cursor-pointer hover:border-white/[0.35]"
                  >
                    <span>{activeProfile}</span>
                    <span className="text-white/30">·</span>
                    <span style={{ color: theme.light }} className="font-mono">{enabledModCount} ON</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => joinServer(activeServer)}
                    style={{ borderColor: hexToRgba(theme.light, 0.38) }}
                    className="h-9 pl-2.5 pr-3 rounded-[11px] bg-[#070b14]/82 hover:bg-[#10182c] border inline-flex items-center gap-2.5 cursor-pointer transition-all"
                  >
                    <span className="w-2 h-2 rounded-full bg-[#34d399]" />
                    <div className="text-left leading-tight">
                      <div className="text-[11px] font-bold text-white">{activeServer.name}</div>
                      <div className="text-[9.5px] font-mono text-[#9eb0cc]">{activeServer.address}</div>
                    </div>
                    <SignalBars pingMs={activeServer.pingMs} compact />
                    <ArrowUpRight className="w-3.5 h-3.5" style={{ color: theme.light }} />
                  </button>
                </div>
              </div>
            </div>
          )}

          {/* ==================== 3. SINGLEPLAYER (SELECT WORLD) ==================== */}
          {screen === 'worlds' && (
            <div className="relative z-10 w-full max-w-[820px] m-3 sm:m-5 p-4 sm:p-5 rounded-[20px] bg-[#070c16]/90 border border-white/[0.18] shadow-[0_30px_90px_rgba(0,0,0,0.65)] flex flex-col gap-3.5 crow-view-enter">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <span
                    style={{ backgroundColor: hexToRgba(theme.hex, 0.2), borderColor: hexToRgba(theme.light, 0.45) }}
                    className="w-9 h-9 rounded-[11px] border flex items-center justify-center"
                  >
                    <CrowIcon name="box" className="w-4.5 h-4.5" color={theme.light} />
                  </span>
                  <div>
                    <h3 className="font-display font-bold text-[17px] text-white leading-tight">Singleplayer Worlds</h3>
                    <p className="text-[11px] font-mono text-[#8fa3bf]">{worlds.length} saves · Instant launch</p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => goScreen('create', 'Creating new world')}
                    style={{ backgroundColor: theme.hex, borderColor: theme.light }}
                    className="h-8 px-3.5 rounded-[10px] border text-[12px] font-bold text-white inline-flex items-center gap-1.5 cursor-pointer hover:brightness-110"
                  >
                    <Plus className="w-3.5 h-3.5" /> New World
                  </button>
                  <button
                    type="button"
                    onClick={() => goScreen('title')}
                    className="h-8 px-3 rounded-[10px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.14] text-[12px] font-semibold text-white inline-flex items-center gap-1 cursor-pointer"
                  >
                    <ArrowLeft className="w-3.5 h-3.5" /> Back
                  </button>
                </div>
              </div>

              {/* Filter & Search Bar */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-1">
                  {(['All', 'Survival', 'Creative', 'Hardcore'] as const).map((m) => (
                    <button
                      key={m}
                      type="button"
                      onClick={() => { sfx('click'); setWorldModeFilter(m); }}
                      style={worldModeFilter === m ? { backgroundColor: hexToRgba(theme.hex, 0.85), borderColor: theme.light } : undefined}
                      className={`px-2.5 h-7 rounded-[8px] border text-[11px] font-semibold cursor-pointer ${
                        worldModeFilter === m ? 'text-white' : 'bg-white/[0.04] border-white/[0.1] text-[#9eb0cc] hover:text-white'
                      }`}
                    >
                      {m}
                    </button>
                  ))}
                </div>
                <div className="relative">
                  <Search className="w-3.5 h-3.5 text-[#7888a0] absolute left-2.5 top-1/2 -translate-y-1/2" />
                  <input
                    type="text"
                    value={worldSearch}
                    onChange={(e) => setWorldSearch(e.target.value)}
                    placeholder="Search worlds or seed..."
                    className="h-7 w-48 pl-8 pr-2.5 rounded-[8px] bg-[#04070d]/85 border border-white/[0.14] text-[11.5px] text-white outline-none focus:border-white/40"
                  />
                </div>
              </div>

              {/* World Grid */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 max-h-[320px] overflow-y-auto pr-0.5">
                {filteredWorlds.map((w) => {
                  const sel = selectedWorldId === w.id;
                  const modeCol = w.mode === 'Hardcore' ? '#f87171' : w.mode === 'Creative' ? '#38bdf8' : '#34d399';
                  return (
                    <div
                      key={w.id}
                      onClick={() => { sfx('click'); setSelectedWorldId(w.id); }}
                      style={sel ? { backgroundColor: hexToRgba(theme.hex, 0.14), borderColor: theme.light } : undefined}
                      className={`p-3 rounded-[14px] border transition-all cursor-pointer flex flex-col gap-2.5 ${
                        sel ? 'shadow-[0_12px_30px_rgba(0,0,0,0.38)]' : 'bg-white/[0.03] hover:bg-white/[0.07] border-white/[0.1]'
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2.5">
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span
                            style={{ backgroundColor: hexToRgba(modeCol, 0.16), borderColor: hexToRgba(modeCol, 0.42) }}
                            className="w-10 h-10 rounded-[11px] border flex items-center justify-center shrink-0"
                          >
                            <CrowIcon name={w.icon} className="w-5 h-5" color={modeCol} />
                          </span>
                          <div className="min-w-0">
                            <div className="font-display font-bold text-[14px] text-white truncate">{w.name}</div>
                            <div className="text-[10.5px] font-mono text-[#9eb0cc] mt-0.5 truncate">
                              <span style={{ color: modeCol }}>{w.mode}</span> · {w.difficulty} · {w.version}
                            </div>
                          </div>
                        </div>
                        <span className="text-[10px] font-mono text-[#7c8ea8] shrink-0">{w.size}</span>
                      </div>

                      <div className="flex items-center justify-between gap-2 pt-2 border-t border-white/[0.08] text-[10px] font-mono text-[#8fa3bf]">
                        <span className="truncate">Seed: {w.seed}</span>
                        <div className="flex items-center gap-1 shrink-0" onClick={(e) => e.stopPropagation()}>
                          <button
                            type="button"
                            onClick={() => {
                              setWorldLoadTitle(w.name);
                              goScreen('loading', `Loading ${w.name}`);
                            }}
                            style={{ backgroundColor: hexToRgba(theme.hex, 0.9) }}
                            className="px-2.5 h-6 rounded-[6px] text-[10px] font-sans font-bold text-white cursor-pointer hover:brightness-110"
                          >
                            Play
                          </button>
                          <button
                            type="button"
                            aria-label="Duplicate world"
                            onClick={() => duplicateWorld(w)}
                            className="w-6 h-6 rounded-[6px] bg-white/[0.06] hover:bg-white/[0.14] flex items-center justify-center text-[#cbd5e1] cursor-pointer"
                          >
                            <Copy className="w-3 h-3" />
                          </button>
                          <button
                            type="button"
                            aria-label="Delete world"
                            onClick={() => {
                              setWorlds((prev) => prev.filter((item) => item.id !== w.id));
                              sfx('toggleOff');
                            }}
                            className="w-6 h-6 rounded-[6px] bg-white/[0.06] hover:bg-[#be3450] flex items-center justify-center text-[#cbd5e1] hover:text-white cursor-pointer"
                          >
                            <Trash2 className="w-3 h-3" />
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <div className="text-[11px] font-mono text-[#7c8ea8] inline-flex items-center gap-1.5">
                  <HardDrive className="w-3.5 h-3.5" /> Auto-backup enabled via Crash Guard
                </div>
                <button
                  type="button"
                  onClick={() => {
                    const target = worlds.find((w) => w.id === selectedWorldId) || worlds[0];
                    if (target) {
                      setWorldLoadTitle(target.name);
                      goScreen('loading', `Entering ${target.name}`);
                    }
                  }}
                  style={{ backgroundColor: theme.hex, borderColor: theme.light, boxShadow: `0 10px 28px ${hexToRgba(theme.hex, 0.36)}` }}
                  className="h-9 px-6 rounded-[11px] border text-[12.5px] font-bold text-white cursor-pointer hover:brightness-110"
                >
                  Play Selected World
                </button>
              </div>
            </div>
          )}

          {/* ==================== 4. CREATE NEW WORLD ==================== */}
          {screen === 'create' && (
            <div className="relative z-10 w-full max-w-[680px] m-3 sm:m-5 p-5 rounded-[20px] bg-[#070c16]/92 border border-white/[0.2] shadow-[0_30px_90px_rgba(0,0,0,0.68)] flex flex-col gap-4 crow-view-enter">
              <div className="flex items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <span
                    style={{ backgroundColor: hexToRgba(theme.hex, 0.22), borderColor: hexToRgba(theme.light, 0.45) }}
                    className="w-9 h-9 rounded-[11px] border flex items-center justify-center"
                  >
                    <Plus className="w-4.5 h-4.5" style={{ color: theme.light }} />
                  </span>
                  <div>
                    <h3 className="font-display font-bold text-[17px] text-white leading-tight">Create New World</h3>
                    <p className="text-[11px] font-mono text-[#8fa3bf]">Generator · 1.21.4 World Engine</p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => goScreen('worlds')}
                  className="h-8 px-3 rounded-[10px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.14] text-[12px] font-semibold text-white cursor-pointer"
                >
                  Cancel
                </button>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                <label className="flex flex-col gap-1.5">
                  <span className="text-[10.5px] font-mono uppercase tracking-[0.06em] text-[#9eb0cc]">World Name</span>
                  <input
                    type="text"
                    value={newWorldName}
                    onChange={(e) => setNewWorldName(e.target.value)}
                    className="h-10 px-3.5 rounded-[11px] bg-[#04070e]/90 border border-white/[0.16] text-[13px] font-semibold text-white outline-none focus:border-white/50"
                  />
                </label>

                <label className="flex flex-col gap-1.5">
                  <span className="text-[10.5px] font-mono uppercase tracking-[0.06em] text-[#9eb0cc]">World Seed</span>
                  <div className="flex gap-1.5">
                    <input
                      type="text"
                      value={newWorldSeed}
                      onChange={(e) => setNewWorldSeed(e.target.value)}
                      className="h-10 min-w-0 flex-1 px-3.5 rounded-[11px] bg-[#04070e]/90 border border-white/[0.16] text-[12.5px] font-mono text-white outline-none focus:border-white/50"
                    />
                    <button
                      type="button"
                      title="Random seed"
                      onClick={() => {
                        sfx('click');
                        setNewWorldSeed(String(Math.floor(Math.random() * 9999999999) - 5000000000));
                      }}
                      className="w-10 h-10 rounded-[11px] bg-white/[0.07] hover:bg-white/[0.14] border border-white/[0.16] flex items-center justify-center text-white cursor-pointer"
                    >
                      <Dice5 className="w-4 h-4" />
                    </button>
                  </div>
                </label>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                <div className="flex flex-col gap-1.5">
                  <span className="text-[10.5px] font-mono uppercase tracking-[0.06em] text-[#9eb0cc]">Game Mode</span>
                  <div className="grid grid-cols-2 gap-1.5">
                    {(['Survival', 'Creative', 'Hardcore', 'Spectator'] as const).map((m) => (
                      <button
                        key={m}
                        type="button"
                        onClick={() => { sfx('click'); setNewWorldMode(m); }}
                        style={newWorldMode === m ? { backgroundColor: hexToRgba(theme.hex, 0.88), borderColor: theme.light } : undefined}
                        className={`h-9 rounded-[10px] border text-[12px] font-semibold cursor-pointer ${
                          newWorldMode === m ? 'text-white' : 'bg-white/[0.04] border-white/[0.12] text-[#cbd5e1]'
                        }`}
                      >
                        {m}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="flex flex-col gap-3">
                  <div className="flex flex-col gap-1.5">
                    <span className="text-[10.5px] font-mono uppercase tracking-[0.06em] text-[#9eb0cc]">Difficulty</span>
                    <div className="grid grid-cols-4 gap-1">
                      {(['Peaceful', 'Easy', 'Normal', 'Hard'] as const).map((d) => (
                        <button
                          key={d}
                          type="button"
                          onClick={() => { sfx('click'); setNewWorldDiff(d); }}
                          style={newWorldDiff === d ? { backgroundColor: hexToRgba(theme.hex, 0.82), borderColor: theme.light } : undefined}
                          className={`h-8 rounded-[8px] border text-[10.5px] font-semibold cursor-pointer ${
                            newWorldDiff === d ? 'text-white' : 'bg-white/[0.04] border-white/[0.1] text-[#9eb0cc]'
                          }`}
                        >
                          {d.slice(0, 4)}
                        </button>
                      ))}
                    </div>
                  </div>
                  <div className="flex flex-col gap-1.5">
                    <span className="text-[10.5px] font-mono uppercase tracking-[0.06em] text-[#9eb0cc]">Terrain Preset</span>
                    <div className="grid grid-cols-4 gap-1">
                      {(['Default', 'Superflat', 'Amplified', 'Large'] as const).map((wt) => (
                        <button
                          key={wt}
                          type="button"
                          onClick={() => { sfx('click'); setNewWorldType(wt); }}
                          style={newWorldType === wt ? { backgroundColor: hexToRgba(theme.hex, 0.82), borderColor: theme.light } : undefined}
                          className={`h-8 rounded-[8px] border text-[10.5px] font-semibold cursor-pointer ${
                            newWorldType === wt ? 'text-white' : 'bg-white/[0.04] border-white/[0.1] text-[#9eb0cc]'
                          }`}
                        >
                          {wt === 'Superflat' ? 'Flat' : wt === 'Amplified' ? 'Amp' : wt}
                        </button>
                      ))}
                    </div>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                {[
                  { label: 'Allow Commands', val: newCommands, set: setNewCommands },
                  { label: 'Bonus Chest', val: newBonusChest, set: setNewBonusChest },
                  { label: 'Spawn Waypoint', val: newStarterWp, set: setNewStarterWp },
                ].map((opt) => (
                  <button
                    key={opt.label}
                    type="button"
                    onClick={() => { sfx(opt.val ? 'toggleOff' : 'toggleOn'); opt.set(!opt.val); }}
                    className="h-10 px-3 rounded-[11px] bg-white/[0.04] border border-white/[0.12] flex items-center justify-between text-[11.5px] font-semibold text-white cursor-pointer"
                  >
                    <span>{opt.label}</span>
                    <span
                      style={opt.val ? { backgroundColor: theme.hex } : undefined}
                      className={`w-8 h-4.5 rounded-full relative transition-colors ${opt.val ? '' : 'bg-[#263044]'}`}
                    >
                      <span
                        className={`absolute top-[2px] left-[2px] w-3.5 h-3.5 rounded-full bg-white transition-transform ${
                          opt.val ? 'translate-x-3.5' : ''
                        }`}
                      />
                    </span>
                  </button>
                ))}
              </div>

              <button
                type="button"
                onClick={createWorld}
                style={{ backgroundColor: theme.hex, borderColor: theme.light, boxShadow: `0 12px 32px ${hexToRgba(theme.hex, 0.42)}` }}
                className="h-11 rounded-[12px] border text-[13.5px] font-display font-bold text-white cursor-pointer hover:brightness-110"
              >
                Create &amp; Launch World
              </button>
            </div>
          )}

          {/* ==================== 5. MULTIPLAYER (SERVER BROWSER) ==================== */}
          {screen === 'multiplayer' && (
            <div className="relative z-10 w-full max-w-[840px] m-3 sm:m-5 p-4 sm:p-5 rounded-[20px] bg-[#070c16]/90 border border-white/[0.18] shadow-[0_30px_90px_rgba(0,0,0,0.65)] flex flex-col gap-3.5 crow-view-enter">
              <div className="flex flex-wrap items-center justify-between gap-2.5">
                <div className="flex items-center gap-3">
                  <span
                    style={{ backgroundColor: hexToRgba(theme.hex, 0.2), borderColor: hexToRgba(theme.light, 0.45) }}
                    className="w-9 h-9 rounded-[11px] border flex items-center justify-center"
                  >
                    <Globe className="w-4.5 h-4.5" style={{ color: theme.light }} />
                  </span>
                  <div>
                    <h3 className="font-display font-bold text-[17px] text-white leading-tight">Multiplayer Servers</h3>
                    <p className="text-[11px] font-mono text-[#8fa3bf]">{servers.length} saved · Live latency meter</p>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-1.5">
                  <button
                    type="button"
                    onClick={refreshServers}
                    className="h-8 px-2.5 rounded-[9px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.14] text-[11.5px] font-semibold text-white inline-flex items-center gap-1.5 cursor-pointer"
                  >
                    <RefreshCw className={`w-3.5 h-3.5 ${serverRefreshing ? 'animate-spin' : ''}`} /> Ping
                  </button>
                  <button
                    type="button"
                    onClick={() => { sfx('click'); setDirectConnectOpen((v) => !v); setAddServerOpen(false); }}
                    className="h-8 px-2.5 rounded-[9px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.14] text-[11.5px] font-semibold text-white cursor-pointer"
                  >
                    Direct
                  </button>
                  <button
                    type="button"
                    onClick={() => { sfx('click'); setAddServerOpen((v) => !v); setDirectConnectOpen(false); }}
                    style={{ backgroundColor: theme.hex, borderColor: theme.light }}
                    className="h-8 px-3 rounded-[9px] border text-[11.5px] font-bold text-white inline-flex items-center gap-1 cursor-pointer"
                  >
                    <Plus className="w-3.5 h-3.5" /> Add
                  </button>
                  <button
                    type="button"
                    onClick={() => goScreen('title')}
                    className="h-8 px-3 rounded-[9px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.14] text-[11.5px] font-semibold text-white cursor-pointer"
                  >
                    Back
                  </button>
                </div>
              </div>

              {directConnectOpen && (
                <div className="p-2.5 rounded-[12px] bg-[#04070e]/90 border border-white/[0.14] flex gap-2">
                  <input
                    type="text"
                    value={directAddress}
                    onChange={(e) => setDirectAddress(e.target.value)}
                    placeholder="play.example.com"
                    className="h-8 min-w-0 flex-1 px-3 rounded-[8px] bg-white/[0.05] border border-white/[0.12] text-[12px] font-mono text-white outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => {
                      const addr = directAddress.trim();
                      if (!addr) return;
                      joinServer({
                        id: 'direct',
                        name: addr,
                        address: addr,
                        motd: 'Direct connect',
                        players: '—',
                        pingMs: 22,
                        version: '1.21.4',
                        region: 'DIRECT',
                        favorite: false,
                        online: true,
                      });
                    }}
                    style={{ backgroundColor: theme.hex }}
                    className="h-8 px-4 rounded-[8px] text-[11.5px] font-bold text-white cursor-pointer"
                  >
                    Connect
                  </button>
                </div>
              )}

              {addServerOpen && (
                <div className="p-2.5 rounded-[12px] bg-[#04070e]/90 border border-white/[0.14] flex flex-wrap gap-2">
                  <input
                    type="text"
                    value={newSrvName}
                    onChange={(e) => setNewSrvName(e.target.value)}
                    placeholder="Server name"
                    className="h-8 flex-1 min-w-[120px] px-3 rounded-[8px] bg-white/[0.05] border border-white/[0.12] text-[12px] text-white outline-none"
                  />
                  <input
                    type="text"
                    value={newSrvAddr}
                    onChange={(e) => setNewSrvAddr(e.target.value)}
                    placeholder="Server IP / domain"
                    className="h-8 flex-1 min-w-[150px] px-3 rounded-[8px] bg-white/[0.05] border border-white/[0.12] text-[12px] font-mono text-white outline-none"
                  />
                  <button
                    type="button"
                    onClick={addServer}
                    style={{ backgroundColor: theme.hex }}
                    className="h-8 px-4 rounded-[8px] text-[11.5px] font-bold text-white cursor-pointer"
                  >
                    Save
                  </button>
                </div>
              )}

              <div className="relative">
                <Search className="w-3.5 h-3.5 text-[#7888a0] absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={serverSearch}
                  onChange={(e) => setServerSearch(e.target.value)}
                  placeholder="Search servers or IP..."
                  className="h-8 w-full pl-8 pr-3 rounded-[9px] bg-[#04070d]/85 border border-white/[0.12] text-[12px] text-white outline-none focus:border-white/40"
                />
              </div>

              <div className="flex flex-col gap-2 max-h-[300px] overflow-y-auto pr-0.5">
                {filteredServers.map((srv) => {
                  const sel = selectedServerId === srv.id;
                  return (
                    <div
                      key={srv.id}
                      onClick={() => { sfx('click'); setSelectedServerId(srv.id); setActiveServer(srv); }}
                      style={sel ? { backgroundColor: hexToRgba(theme.hex, 0.14), borderColor: theme.light } : undefined}
                      className={`p-3 rounded-[13px] border flex flex-wrap items-center justify-between gap-3 cursor-pointer transition-all ${
                        sel ? 'shadow-[0_10px_28px_rgba(0,0,0,0.36)]' : 'bg-white/[0.03] hover:bg-white/[0.07] border-white/[0.1]'
                      }`}
                    >
                      <div className="flex items-center gap-3 min-w-0 flex-1">
                        <span
                          style={{ backgroundColor: hexToRgba(theme.hex, 0.16), borderColor: hexToRgba(theme.light, 0.35) }}
                          className="w-10 h-10 rounded-[11px] border flex items-center justify-center shrink-0"
                        >
                          <Server className="w-4.5 h-4.5" style={{ color: theme.light }} />
                        </span>
                        <div className="min-w-0">
                          <div className="flex items-center gap-2">
                            <span className="font-display font-bold text-[14px] text-white truncate">{srv.name}</span>
                            <span className="text-[9.5px] font-mono px-1.5 py-[1px] rounded-[4px] bg-white/[0.08] text-[#9eb0cc]">
                              {srv.region}
                            </span>
                            <span className="text-[9.5px] font-mono text-[#7c8ea8] hidden sm:inline">{srv.version}</span>
                          </div>
                          <div className="text-[11px] text-[#9eb0cc] truncate mt-0.5">{srv.motd}</div>
                        </div>
                      </div>

                      <div className="flex items-center gap-3 shrink-0" onClick={(e) => e.stopPropagation()}>
                        <div className="hidden sm:flex flex-col items-end">
                          <SignalBars pingMs={srv.pingMs} />
                          <span className="text-[10px] font-mono text-[#7f93b0] mt-0.5">{srv.players}</span>
                        </div>
                        <button
                          type="button"
                          aria-label="Favorite server"
                          onClick={() => {
                            sfx('click');
                            setServers((prev) => prev.map((x) => (x.id === srv.id ? { ...x, favorite: !x.favorite } : x)));
                          }}
                          className="w-7 h-7 rounded-[7px] hover:bg-white/[0.1] flex items-center justify-center cursor-pointer"
                        >
                          <Star
                            className={`w-3.5 h-3.5 ${srv.favorite ? 'fill-[#fbbf24] text-[#fbbf24]' : 'text-[#64748b]'}`}
                          />
                        </button>
                        <button
                          type="button"
                          onClick={() => joinServer(srv)}
                          style={{ backgroundColor: theme.hex }}
                          className="h-8 px-3.5 rounded-[9px] text-[11.5px] font-bold text-white cursor-pointer hover:brightness-110"
                        >
                          Join
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => goScreen('reconnect', 'Connection lost. Auto reconnect engaged')}
                  className="h-8 px-3 rounded-[9px] bg-[#ff5e7e]/14 hover:bg-[#ff5e7e]/24 border border-[#ff5e7e]/40 text-[11.5px] font-semibold text-[#fda4af] inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <WifiOff className="w-3.5 h-3.5" /> Test Disconnect / Reconnect
                </button>
                <button
                  type="button"
                  onClick={() => joinServer(servers.find((s) => s.id === selectedServerId) || activeServer)}
                  style={{ backgroundColor: theme.hex, borderColor: theme.light }}
                  className="h-9 px-6 rounded-[11px] border text-[12.5px] font-bold text-white cursor-pointer hover:brightness-110"
                >
                  Join Selected Server
                </button>
              </div>
            </div>
          )}

          {/* ==================== 6. WORLD LOADING ==================== */}
          {screen === 'loading' && (
            <div className="relative z-10 w-full max-w-[420px] m-4 p-6 rounded-[22px] bg-[#070c16]/92 border border-white/[0.2] shadow-[0_30px_90px_rgba(0,0,0,0.68)] flex flex-col items-center gap-4 crow-view-enter">
              <CrowMark className="w-12 h-12 drop-shadow-[0_0_20px_rgba(46,134,255,0.45)] crow-float" />

              <div className="relative w-[112px] h-[112px] rounded-full bg-[#04070e]/85 border border-white/[0.14] flex items-center justify-center">
                <svg viewBox="-52 -52 104 104" className="w-[104px] h-[104px]">
                  {RADAR_DOTS.map((d, idx) => {
                    const threshold = d.ring * 92;
                    const fill =
                      worldLoadPct >= threshold + 16
                        ? theme.light
                        : worldLoadPct >= threshold + 4
                        ? hexToRgba(theme.hex, 0.85)
                        : worldLoadPct >= threshold - 10
                        ? 'rgba(124,155,255,0.5)'
                        : 'rgba(255,255,255,0.12)';
                    return <circle key={idx} cx={d.x} cy={d.y} r="2.7" fill={fill} className="transition-colors duration-150" />;
                  })}
                </svg>
              </div>

              <div className="text-center">
                <div className="font-display font-bold text-[17px] text-white">{worldLoadTitle}</div>
                <div className="text-[11px] font-mono text-[#9eb0cc] mt-0.5">
                  {worldLoadPct >= 95 ? 'Entering world...' : worldLoadPct < 20 ? 'Allocating chunks...' : 'Building smooth terrain...'}
                </div>
              </div>

              <div className="grid grid-cols-4 gap-1.5 w-full text-[9.5px] font-mono">
                {[
                  { label: 'INIT', at: 15 },
                  { label: 'CHUNKS', at: 45 },
                  { label: 'LIGHT', at: 75 },
                  { label: 'READY', at: 95 },
                ].map((s) => {
                  const done = worldLoadPct >= s.at;
                  return (
                    <div
                      key={s.label}
                      style={done ? { borderColor: hexToRgba(theme.light, 0.5), color: theme.light, backgroundColor: hexToRgba(theme.hex, 0.14) } : undefined}
                      className="h-6 rounded-[6px] border border-white/[0.1] bg-white/[0.03] flex items-center justify-center font-bold text-[#64748b]"
                    >
                      {s.label}
                    </div>
                  );
                })}
              </div>

              <div className="w-full">
                <div className="flex justify-end text-[11px] font-mono font-bold mb-1" style={{ color: theme.light }}>
                  {worldLoadPct}%
                </div>
                <div className="h-[6px] w-full rounded-full bg-white/[0.12] overflow-hidden">
                  <div
                    style={{
                      width: `${worldLoadPct}%`,
                      background: `linear-gradient(90deg, ${theme.hex}, ${theme.light})`,
                      boxShadow: `0 0 14px ${theme.light}`,
                    }}
                    className="h-full rounded-full transition-[width] duration-75"
                  />
                </div>
              </div>

              <p className="text-[10.5px] text-center text-[#7f93b0] leading-snug">{LOAD_TIPS[tipIdx]}</p>
            </div>
          )}

          {/* ==================== 7. RIGHT SHIFT COMMAND DECK ==================== */}
          {screen === 'menu' && (
            <div
              style={{
                backgroundColor: `rgba(7, 11, 20, ${Math.min(0.94, glassOpacity / 100 + 0.28)})`,
                borderRadius: `${cornerRadius}px`,
              }}
              className="relative z-10 w-full max-w-[980px] m-2.5 sm:m-4 overflow-hidden border border-white/[0.2] shadow-[0_32px_96px_rgba(0,0,0,0.68),inset_0_1px_0_rgba(255,255,255,0.16)]"
            >
              {/* Header */}
              <div className="h-12 px-3.5 bg-[#050811]/85 border-b border-white/[0.12] flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 shrink-0">
                  <CrowMark className="w-5 h-5" />
                  <span className="font-display font-extrabold text-[13.5px] whitespace-nowrap">
                    <span className="text-white">CROW </span>
                    <span style={{ color: theme.light }}>DECK</span>
                  </span>
                </div>

                <div className="flex items-center gap-1 overflow-x-auto">
                  {(
                    [
                      { id: 'mods', label: `Mods (${mods.length})` },
                      { id: 'waypoints', label: 'Waypoints' },
                      { id: 'settings', label: 'Settings' },
                    ] as const
                  ).map((tab) => (
                    <button
                      key={tab.id}
                      type="button"
                      onClick={() => {
                        sfx('tab');
                        setMenuTab(tab.id);
                        setOptionsModId(null);
                      }}
                      style={menuTab === tab.id ? { backgroundColor: hexToRgba(theme.hex, 0.92), borderColor: theme.light } : undefined}
                      className={`px-2.5 h-7 rounded-[8px] border text-[11px] font-bold uppercase tracking-[0.04em] cursor-pointer whitespace-nowrap transition-colors ${
                        menuTab === tab.id
                          ? 'text-white'
                          : 'bg-white/[0.04] border-white/[0.1] text-[#a6b5cc] hover:text-white'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  <span className="hidden lg:inline text-[10.5px] font-mono text-[#8fa3bf] tabular-nums">
                    {enabledModCount}/{mods.length} ON
                  </span>
                  <button
                    type="button"
                    aria-label="Close deck"
                    onClick={() => goScreen('title')}
                    className="w-7 h-7 rounded-[8px] bg-white/[0.07] hover:bg-[#be3450] border border-white/[0.14] flex items-center justify-center text-white cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-[152px_1fr] min-h-[492px]">
                {/* Sidebar */}
                <div className="p-2.5 bg-[#050912]/60 border-b md:border-b-0 md:border-r border-white/[0.08] flex md:flex-col justify-between gap-2.5">
                  <div className="flex md:flex-col gap-1 overflow-x-auto">
                    <div className="hidden md:block px-2 pt-1 pb-0.5 text-[9.5px] font-mono tracking-[0.08em] text-[#64748b] uppercase">
                      Profiles
                    </div>
                    {profiles.map((p) => {
                      const active = activeProfile === p;
                      return (
                        <button
                          key={p}
                          type="button"
                          onClick={() => {
                            setActiveProfile(p);
                            sfx('click');
                            pushToast('Profile', p, theme.light);
                          }}
                          style={active ? { backgroundColor: hexToRgba(theme.hex, 0.24), borderColor: theme.light } : undefined}
                          className={`px-2.5 h-8 rounded-[8px] border text-[11.5px] font-semibold text-left whitespace-nowrap cursor-pointer ${
                            active ? 'text-white' : 'bg-white/[0.02] border-white/[0.07] text-[#9eb0cc] hover:text-white'
                          }`}
                        >
                          {p}
                        </button>
                      );
                    })}
                    <div className="hidden md:flex gap-1 mt-1">
                      <input
                        type="text"
                        value={newProfileName}
                        onChange={(e) => setNewProfileName(e.target.value)}
                        placeholder="+ New..."
                        className="h-7 min-w-0 flex-1 px-2 rounded-[7px] bg-black/40 border border-white/[0.1] text-[10.5px] text-white outline-none"
                      />
                      <button
                        type="button"
                        onClick={() => {
                          const clean = newProfileName.trim();
                          if (!clean) return;
                          setProfiles((prev) => [...prev, clean]);
                          setActiveProfile(clean);
                          setNewProfileName('');
                          sfx('toggleOn');
                        }}
                        style={{ backgroundColor: theme.hex }}
                        className="w-7 h-7 rounded-[7px] text-white flex items-center justify-center cursor-pointer"
                      >
                        <Plus className="w-3 h-3" />
                      </button>
                    </div>
                  </div>

                  <div className="hidden md:flex flex-col gap-1.5">
                    <button
                      type="button"
                      onClick={() => { sfx('click'); setAccountModalOpen(true); }}
                      className="h-8 px-2 rounded-[8px] bg-white/[0.05] hover:bg-white/[0.1] border border-white/[0.12] flex items-center justify-between gap-1.5 cursor-pointer"
                    >
                      <span className="inline-flex items-center gap-1.5 min-w-0">
                        <PlayerAvatar name={username} size={16} />
                        <span className="text-[11px] font-semibold text-white truncate">{username}</span>
                      </span>
                      <ArrowLeftRight className="w-3 h-3 shrink-0" style={{ color: theme.light }} />
                    </button>
                    <button
                      type="button"
                      onClick={() => goScreen('hud', 'HUD editor active')}
                      style={{ backgroundColor: hexToRgba(theme.hex, 0.9), borderColor: theme.light }}
                      className="h-8 rounded-[8px] border text-[11px] font-bold text-white cursor-pointer hover:brightness-110"
                    >
                      Edit HUD Layout
                    </button>
                  </div>
                </div>

                {/* Deck Body */}
                <div className="p-3.5 flex flex-col gap-3 min-w-0">
                  {/* MODS TAB (106 crisp icon-only cards — ZERO images!) */}
                  {menuTab === 'mods' && !optionsMod && (
                    <>
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex flex-wrap items-center gap-1">
                          {CATEGORY_LIST.map((cat) => (
                            <button
                              key={cat}
                              type="button"
                              onClick={() => { sfx('click'); setActiveCategory(cat); }}
                              style={activeCategory === cat ? { backgroundColor: hexToRgba(theme.hex, 0.9), borderColor: theme.light } : undefined}
                              className={`px-2.5 h-7 rounded-[7px] border text-[10.5px] font-bold cursor-pointer whitespace-nowrap ${
                                activeCategory === cat
                                  ? 'text-white'
                                  : 'bg-white/[0.04] border-white/[0.08] text-[#9eb0cc] hover:text-white'
                              }`}
                            >
                              {cat}
                            </button>
                          ))}
                        </div>

                        <div className="flex items-center gap-1.5">
                          {(['all', 'on', 'fav'] as const).map((fm) => (
                            <button
                              key={fm}
                              type="button"
                              onClick={() => { sfx('click'); setFilterMode(fm); }}
                              className={`px-2 h-7 rounded-[7px] border text-[10.5px] font-bold uppercase cursor-pointer ${
                                filterMode === fm
                                  ? 'bg-[#10b981]/25 border-[#34d399]/60 text-[#6ee7b7]'
                                  : 'bg-white/[0.04] border-white/[0.08] text-[#8fa3bf] hover:text-white'
                              }`}
                            >
                              {fm === 'all' ? 'All' : fm === 'on' ? 'On' : '★'}
                            </button>
                          ))}
                          <div className="relative">
                            <Search className="w-3.5 h-3.5 text-[#7888a0] absolute left-2 top-1/2 -translate-y-1/2 pointer-events-none" />
                            <input
                              type="text"
                              value={search}
                              onChange={(e) => setSearch(e.target.value)}
                              placeholder={`Search ${mods.length} mods...`}
                              className="h-7 w-36 sm:w-44 pl-7 pr-2 rounded-[7px] bg-[#04070d]/90 border border-white/[0.14] text-[11px] text-white outline-none focus:border-white/40"
                            />
                          </div>
                        </div>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2 max-h-[418px] overflow-y-auto pr-1">
                        {filteredMods.length === 0 ? (
                          <div className="col-span-full py-12 text-center text-[13px] text-[#8fa3bf]">
                            No modules match your filter.
                          </div>
                        ) : (
                          filteredMods.map((mod) => {
                            const catCol = CATEGORY_COLORS[mod.category];
                            return (
                              <div
                                key={mod.id}
                                style={mod.enabled ? { borderColor: hexToRgba(theme.light, 0.45), backgroundColor: hexToRgba(theme.hex, 0.08) } : undefined}
                                className="group p-2.5 rounded-[12px] bg-[#0a101d]/82 border border-white/[0.1] hover:border-white/[0.28] transition-all flex flex-col gap-2"
                              >
                                <div className="flex items-start justify-between gap-2">
                                  <button
                                    type="button"
                                    onClick={() => { sfx('click'); setOptionsModId(mod.id); }}
                                    className="flex items-center gap-2.5 min-w-0 flex-1 text-left cursor-pointer"
                                  >
                                    <span
                                      style={{
                                        backgroundColor: mod.enabled ? hexToRgba(catCol, 0.18) : 'rgba(255,255,255,0.04)',
                                        borderColor: mod.enabled ? hexToRgba(catCol, 0.48) : 'rgba(255,255,255,0.09)',
                                      }}
                                      className="w-8 h-8 rounded-[9px] border flex items-center justify-center shrink-0"
                                    >
                                      <CrowIcon name={mod.iconKey} className="w-4 h-4" color={mod.enabled ? catCol : '#7d8fa8'} />
                                    </span>
                                    <div className="min-w-0">
                                      <div className="text-[12.5px] font-bold text-white truncate leading-tight">
                                        {mod.name}
                                      </div>
                                      <div className="flex items-center gap-1.5 mt-0.5">
                                        <span className="text-[9.5px] font-mono uppercase" style={{ color: catCol }}>
                                          {mod.category}
                                        </span>
                                        {mod.badge && (
                                          <span className="text-[9px] font-mono px-1.5 py-[1px] rounded-[4px] bg-white/[0.07] text-[#cbd5e1]">
                                            {mod.badge}
                                          </span>
                                        )}
                                        {mod.keybind && (
                                          <span className="text-[9px] font-mono px-1 py-[1px] rounded-[4px] border border-white/[0.15] text-white/75">
                                            {mod.keybind}
                                          </span>
                                        )}
                                      </div>
                                    </div>
                                  </button>

                                  <button
                                    type="button"
                                    aria-label={`Favorite ${mod.name}`}
                                    onClick={() => toggleFav(mod.id)}
                                    className="p-0.5 cursor-pointer shrink-0"
                                  >
                                    <Star className={`w-3.5 h-3.5 ${mod.favorite ? 'fill-[#fbbf24] text-[#fbbf24]' : 'text-[#475569] hover:text-white'}`} />
                                  </button>
                                </div>

                                <p className="text-[10.5px] text-[#8fa3bf] leading-snug line-clamp-1">{mod.desc}</p>

                                <div className="flex items-center justify-between pt-1.5 border-t border-white/[0.07]">
                                  <button
                                    type="button"
                                    onClick={() => { sfx('click'); setOptionsModId(mod.id); }}
                                    className="text-[10.5px] font-semibold text-[#cbd5e1] hover:text-white inline-flex items-center gap-1 cursor-pointer"
                                  >
                                    <Settings className="w-3 h-3 opacity-75" /> Config
                                  </button>

                                  <button
                                    type="button"
                                    role="switch"
                                    aria-checked={mod.enabled}
                                    onClick={() => toggleMod(mod.id)}
                                    style={mod.enabled ? { backgroundColor: theme.hex } : undefined}
                                    className={`w-9 h-4.5 rounded-full relative transition-colors cursor-pointer ${
                                      mod.enabled ? '' : 'bg-[#232d40]'
                                    }`}
                                  >
                                    <span
                                      className={`absolute top-[2px] left-[2px] w-3.5 h-3.5 rounded-full bg-white transition-transform ${
                                        mod.enabled ? 'translate-x-[18px]' : ''
                                      }`}
                                    />
                                  </button>
                                </div>
                              </div>
                            );
                          })
                        )}
                      </div>
                    </>
                  )}

                  {/* MODULE OPTIONS (PROPER PER-MOD SETTINGS) */}
                  {menuTab === 'mods' && optionsMod && (() => {
                    const schema = getModConfigSchema(optionsMod.id, optionsMod.category);
                    const catCol = CATEGORY_COLORS[optionsMod.category];
                    return (
                      <div className="flex flex-col gap-3 max-h-[455px] overflow-y-auto pr-1">
                        <div className="flex items-center justify-between gap-2">
                          <button
                            type="button"
                            onClick={() => setOptionsModId(null)}
                            className="h-7 px-3 rounded-[8px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.12] text-[11px] font-semibold text-white inline-flex items-center gap-1 cursor-pointer"
                          >
                            <ArrowLeft className="w-3 h-3" /> Back to {mods.length} mods
                          </button>
                          <button
                            type="button"
                            onClick={() => resetModCfg(optionsMod)}
                            className="h-7 px-3 rounded-[8px] bg-white/[0.05] hover:bg-white/[0.11] border border-white/[0.12] text-[11px] font-semibold text-[#cbd5e1] inline-flex items-center gap-1 cursor-pointer"
                          >
                            <RotateCcw className="w-3 h-3" /> Reset Defaults
                          </button>
                        </div>

                        {/* Header */}
                        <div className="p-3.5 rounded-[14px] bg-[#0a101d] border border-white/[0.14] flex items-center justify-between gap-3">
                          <div className="flex items-center gap-3 min-w-0">
                            <span
                              style={{
                                backgroundColor: hexToRgba(catCol, 0.2),
                                borderColor: hexToRgba(catCol, 0.5),
                              }}
                              className="w-11 h-11 rounded-[12px] border flex items-center justify-center shrink-0"
                            >
                              <CrowIcon name={optionsMod.iconKey} className="w-5 h-5" color={catCol} />
                            </span>
                            <div className="min-w-0">
                              <div className="flex items-center gap-2 flex-wrap">
                                <span className="font-display font-bold text-[16px] text-white">{optionsMod.name}</span>
                                <span className="text-[9.5px] font-mono uppercase px-1.5 py-[1px] rounded-[4px] bg-white/[0.07]" style={{ color: catCol }}>
                                  {optionsMod.category}
                                </span>
                                {optionsMod.keybind && (
                                  <span className="text-[9.5px] font-mono px-1.5 py-[1px] rounded-[4px] border border-white/[0.2] text-white/80">
                                    KEY: {optionsMod.keybind}
                                  </span>
                                )}
                              </div>
                              <div className="text-[11.5px] text-[#9eb0cc] truncate">{optionsMod.desc}</div>
                            </div>
                          </div>
                          <button
                            type="button"
                            onClick={() => toggleMod(optionsMod.id)}
                            className={`h-8 px-4 rounded-[9px] text-[11.5px] font-bold text-white cursor-pointer shrink-0 ${
                              optionsMod.enabled ? 'bg-[#10b981]' : 'bg-[#be3450]'
                            }`}
                          >
                            {optionsMod.enabled ? 'ON' : 'OFF'}
                          </button>
                        </div>

                        {/* Live Preview Strip */}
                        <div className="px-3.5 py-2.5 rounded-[12px] bg-[#050811]/90 border border-white/[0.1] flex items-center justify-between gap-3">
                          <span className="text-[10px] font-mono uppercase tracking-[0.08em] text-[#7c8ea8]">Live Preview</span>
                          <div
                            style={{
                              transform: `scale(${Math.min(1.22, optionsMod.scale)})`,
                              backgroundColor: optionsMod.showBg ? 'rgba(10,16,29,0.92)' : 'transparent',
                              borderColor: optionsMod.showBg ? hexToRgba(optionsMod.color, 0.45) : 'transparent',
                              color: optionsMod.color,
                              textShadow: optionsMod.textShadow ? '0 1px 4px rgba(0,0,0,0.95)' : 'none',
                            }}
                            className="px-3 py-1 rounded-[8px] border text-[12px] font-mono font-bold transition-all"
                          >
                            {optionsMod.badge ? `${optionsMod.name.split(' ')[0]} · ${optionsMod.badge}` : optionsMod.name}
                          </div>
                        </div>

                        {/* Mod-Specific Settings */}
                        <div className="flex flex-col gap-1.5">
                          <span className="text-[10px] font-mono uppercase tracking-[0.1em] text-[#7c8ea8]">
                            Module Settings
                          </span>
                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                            {schema.map((field) => {
                              const val = getCfgVal(optionsMod.id, field);
                              if (field.type === 'toggle') {
                                const on = Boolean(val);
                                return (
                                  <button
                                    key={field.key}
                                    type="button"
                                    onClick={() => setCfgVal(optionsMod.id, field.key, !on)}
                                    className="h-10 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] hover:border-white/[0.24] flex items-center justify-between text-[12px] font-semibold text-white cursor-pointer"
                                  >
                                    <span>{field.label}</span>
                                    <span className={`text-[10px] font-mono px-2 py-0.5 rounded-[5px] ${on ? 'bg-[#10b981]/25 text-[#6ee7b7]' : 'bg-white/[0.08] text-[#9eb0cc]'}`}>
                                      {on ? 'ON' : 'OFF'}
                                    </span>
                                  </button>
                                );
                              }
                              if (field.type === 'range') {
                                const num = Number(val);
                                return (
                                  <div key={field.key} className="p-2.5 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex flex-col gap-1.5">
                                    <div className="flex items-center justify-between text-[11.5px] font-semibold text-white">
                                      <span>{field.label}</span>
                                      <span className="font-mono text-[11px]" style={{ color: theme.light }}>
                                        {Number.isInteger(field.step) ? num : num.toFixed(2)}{field.unit || ''}
                                      </span>
                                    </div>
                                    <input
                                      type="range"
                                      min={field.min}
                                      max={field.max}
                                      step={field.step}
                                      value={num}
                                      onChange={(e) => setCfgVal(optionsMod.id, field.key, Number(e.target.value))}
                                      style={{ accentColor: theme.hex }}
                                      className="w-full cursor-pointer"
                                    />
                                  </div>
                                );
                              }
                              return (
                                <div key={field.key} className="p-2.5 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex flex-col gap-1.5 sm:col-span-2">
                                  <span className="text-[11.5px] font-semibold text-white">{field.label}</span>
                                  <div className="flex flex-wrap gap-1.5">
                                    {field.options.map((opt) => {
                                      const active = String(val) === opt;
                                      return (
                                        <button
                                          key={opt}
                                          type="button"
                                          onClick={() => setCfgVal(optionsMod.id, field.key, opt)}
                                          style={active ? { backgroundColor: hexToRgba(theme.hex, 0.85), borderColor: theme.light } : undefined}
                                          className={`h-7 px-3 rounded-[7px] border text-[11px] font-semibold cursor-pointer ${
                                            active ? 'text-white' : 'bg-white/[0.04] border-white/[0.12] text-[#cbd5e1] hover:text-white'
                                          }`}
                                        >
                                          {opt}
                                        </button>
                                      );
                                    })}
                                  </div>
                                </div>
                              );
                            })}
                          </div>
                        </div>

                        {/* Universal Display Controls */}
                        <div className="flex flex-col gap-1.5">
                          <span className="text-[10px] font-mono uppercase tracking-[0.1em] text-[#7c8ea8]">
                            Appearance &amp; Style
                          </span>
                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                            <button
                              type="button"
                              onClick={() => updateMod(optionsMod.id, { showBg: !optionsMod.showBg }, !optionsMod.showBg ? 'Background ON' : 'No Background')}
                              className="h-10 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex items-center justify-between text-[12px] font-semibold text-white cursor-pointer"
                            >
                              <span>Widget Background</span>
                              <span className={`text-[10px] font-mono px-2 py-0.5 rounded-[5px] ${optionsMod.showBg ? 'bg-[#10b981]/25 text-[#6ee7b7]' : 'bg-white/[0.08] text-[#9eb0cc]'}`}>
                                {optionsMod.showBg ? 'ON' : 'OFF'}
                              </span>
                            </button>

                            <button
                              type="button"
                              onClick={() => updateMod(optionsMod.id, { textShadow: !optionsMod.textShadow })}
                              className="h-10 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex items-center justify-between text-[12px] font-semibold text-white cursor-pointer"
                            >
                              <span>Text Shadow</span>
                              <span className={`text-[10px] font-mono px-2 py-0.5 rounded-[5px] ${optionsMod.textShadow ? 'bg-[#10b981]/25 text-[#6ee7b7]' : 'bg-white/[0.08] text-[#9eb0cc]'}`}>
                                {optionsMod.textShadow ? 'ON' : 'OFF'}
                              </span>
                            </button>

                            <div className="h-10 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex items-center justify-between gap-2 text-[12px] font-semibold text-white">
                              <span className="font-mono">Scale {optionsMod.scale.toFixed(2)}×</span>
                              <input
                                type="range"
                                min={0.6}
                                max={1.6}
                                step={0.05}
                                value={optionsMod.scale}
                                onChange={(e) => updateMod(optionsMod.id, { scale: Number(e.target.value) })}
                                style={{ accentColor: theme.hex }}
                                className="w-28 cursor-pointer"
                              />
                            </div>

                            <div className="h-10 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex items-center justify-between gap-2 text-[12px] font-semibold text-white">
                              <span>Color</span>
                              <div className="flex gap-1.5">
                                {SWATCHES.map((c) => (
                                  <button
                                    key={c}
                                    type="button"
                                    onClick={() => updateMod(optionsMod.id, { color: c }, 'Color updated', c)}
                                    style={{ backgroundColor: c }}
                                    className={`w-4 h-4 rounded-full cursor-pointer ${optionsMod.color === c ? 'ring-2 ring-white ring-offset-1 ring-offset-[#0a101d]' : ''}`}
                                  />
                                ))}
                              </div>
                            </div>
                          </div>
                        </div>
                      </div>
                    );
                  })()}

                  {/* WAYPOINTS TAB */}
                  {menuTab === 'waypoints' && (
                    <div className="flex flex-col gap-2.5">
                      <div className="flex items-center justify-between">
                        <h3 className="font-display font-bold text-[15px] text-white">Waypoints</h3>
                        <button
                          type="button"
                          onClick={() => {
                            const name = `Pin ${waypoints.length + 1}`;
                            setWaypoints((prev) => [...prev, { name, coords: '214, 71, -42 · Overworld', color: theme.light, on: true }]);
                            sfx('toggleOn');
                            voice('Waypoint saved');
                            pushToast('Waypoint', name, theme.light);
                          }}
                          style={{ backgroundColor: theme.hex }}
                          className="h-7 px-3 rounded-[8px] text-[11px] font-bold text-white cursor-pointer"
                        >
                          + Pin Here
                        </button>
                      </div>
                      {waypoints.map((wp, idx) => (
                        <div key={`${wp.name}-${idx}`} className="h-11 px-3 rounded-[11px] bg-[#0a101d] border border-white/[0.1] flex items-center justify-between gap-2 text-[12px]">
                          <div className="flex items-center gap-2 min-w-0">
                            <span className="w-2.5 h-2.5 rounded-full shrink-0" style={{ backgroundColor: wp.color }} />
                            <span className="font-bold text-white truncate">{wp.name}</span>
                            <span className="text-[11px] font-mono text-[#7f93b0] truncate">{wp.coords}</span>
                          </div>
                          <button
                            type="button"
                            onClick={() => {
                              sfx('click');
                              setWaypoints((prev) => prev.map((it, i) => (i === idx ? { ...it, on: !it.on } : it)));
                            }}
                            className={`px-2.5 h-6 rounded-[6px] text-[10px] font-bold cursor-pointer ${
                              wp.on ? 'bg-[#10b981]/25 text-[#6ee7b7]' : 'bg-white/[0.08] text-[#9eb0cc]'
                            }`}
                          >
                            {wp.on ? 'VISIBLE' : 'HIDDEN'}
                          </button>
                        </div>
                      ))}
                    </div>
                  )}

                  {/* SETTINGS TAB */}
                  {menuTab === 'settings' && (
                    <div className="flex flex-col gap-3">
                      <h3 className="font-display font-bold text-[15px] text-white">Deck Appearance &amp; Audio</h3>

                      <div className="p-3 rounded-[12px] bg-[#0a101d] border border-white/[0.12] grid grid-cols-1 sm:grid-cols-3 gap-3">
                        <label className="flex flex-col gap-1.5 text-[11px] font-semibold text-white">
                          <span className="flex justify-between">Blur <span className="font-mono" style={{ color: theme.light }}>{blurStrength}px</span></span>
                          <input type="range" min={6} max={28} value={blurStrength} onChange={(e) => setBlurStrength(Number(e.target.value))} style={{ accentColor: theme.hex }} />
                        </label>
                        <label className="flex flex-col gap-1.5 text-[11px] font-semibold text-white">
                          <span className="flex justify-between">Opacity <span className="font-mono" style={{ color: theme.light }}>{glassOpacity}%</span></span>
                          <input type="range" min={25} max={85} value={glassOpacity} onChange={(e) => setGlassOpacity(Number(e.target.value))} style={{ accentColor: theme.hex }} />
                        </label>
                        <label className="flex flex-col gap-1.5 text-[11px] font-semibold text-white">
                          <span className="flex justify-between">Roundness <span className="font-mono" style={{ color: theme.light }}>{cornerRadius}px</span></span>
                          <input type="range" min={6} max={24} value={cornerRadius} onChange={(e) => setCornerRadius(Number(e.target.value))} style={{ accentColor: theme.hex }} />
                        </label>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                        {[
                          { label: 'Voice Announcer (TTS)', val: voiceEnabled, fn: () => { const n = !voiceEnabled; setVoiceEnabled(n); if (n) speakCrowVoice('Voice announcer active', true); else stopCrowVoice(); } },
                          { label: 'Cyber UI Chimes', val: sfxEnabled, fn: () => { const n = !sfxEnabled; setSfxEnabled(n); if (n) playCrowSfx('toggleOn', true); } },
                          { label: 'Smart HUD Contexts', val: smartHud, fn: () => { setSmartHud((v) => !v); sfx('click'); } },
                          { label: 'Auto Reconnect Timer', val: autoReconnect, fn: () => { setAutoReconnect((v) => !v); sfx('click'); } },
                          { label: 'Discord Rich Presence', val: discordRpc, fn: () => { const n = !discordRpc; setDiscordRpc(n); sfx(n ? 'toggleOn' : 'toggleOff'); pushToast('Discord Presence', n ? 'Playing status ON' : 'Hidden', '#5865F2'); } },
                        ].map((row) => (
                          <button
                            key={row.label}
                            type="button"
                            onClick={row.fn}
                            className="h-10 px-3.5 rounded-[11px] bg-[#0a101d] border border-white/[0.12] flex items-center justify-between text-[12px] font-semibold text-white cursor-pointer"
                          >
                            <span>{row.label}</span>
                            <span className={`px-2 py-0.5 rounded-[5px] text-[10px] font-mono ${row.val ? 'bg-[#10b981]/25 text-[#6ee7b7]' : 'bg-white/[0.08] text-[#9eb0cc]'}`}>
                              {row.val ? 'ON' : 'OFF'}
                            </span>
                          </button>
                        ))}
                      </div>
                      <button
                        type="button"
                        onClick={() => { sfx('chime'); speakCrowVoice('Welcome to Crow Client. All systems online.', true); }}
                        style={{ backgroundColor: hexToRgba(theme.hex, 0.22), borderColor: hexToRgba(theme.light, 0.5) }}
                        className="h-10 rounded-[11px] border text-[12px] font-bold text-white inline-flex items-center justify-center gap-2 cursor-pointer"
                      >
                        <Volume2 className="w-4 h-4" style={{ color: theme.light }} /> Test Futuristic Voice &amp; Chime
                      </button>
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* ==================== 8. HUD LAYOUT EDITOR ==================== */}
          {screen === 'hud' && (
            <div
              ref={hudBoxRef}
              onPointerMove={onHudMove}
              onPointerUp={onHudUp}
              onPointerLeave={onHudUp}
              className="relative z-10 w-full min-h-[548px] sm:min-h-[590px] select-none overflow-hidden"
            >
              {getMod('custom_vignette').enabled && (
                <div
                  aria-hidden="true"
                  style={{ boxShadow: `inset 0 0 115px 28px rgba(2,4,10,0.75)` }}
                  className="pointer-events-none absolute inset-0 z-[1]"
                />
              )}
              {getMod('motion_blur').enabled && (
                <div
                  aria-hidden="true"
                  style={{ background: `linear-gradient(90deg, ${hexToRgba(theme.hex, 0.16)} 0%, transparent 9%, transparent 91%, ${hexToRgba(theme.hex, 0.16)} 100%)` }}
                  className="pointer-events-none absolute inset-0 z-[1]"
                />
              )}
              {getMod('block_overlay').enabled && (
                <div className="pointer-events-none absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-[1] opacity-80">
                  <svg width="78" height="78" viewBox="0 0 74 74" fill="none">
                    <polygon
                      points="37,8 64,23 64,51 37,66 10,51 10,23"
                      fill={hexToRgba(getMod('block_overlay').color !== '#ffffff' ? getMod('block_overlay').color : theme.hex, 0.1)}
                      stroke={getMod('block_overlay').color !== '#ffffff' ? getMod('block_overlay').color : theme.hex}
                      strokeWidth="1.8"
                      strokeLinejoin="round"
                    />
                    <path
                      d="M10 23l27 15 27-15M37 38v28"
                      stroke={getMod('block_overlay').color !== '#ffffff' ? getMod('block_overlay').color : theme.hex}
                      strokeWidth="1.4"
                    />
                  </svg>
                </div>
              )}

              {draggingId && (
                <>
                  <div style={{ backgroundColor: snapCenter.x ? theme.light : 'rgba(255,255,255,0.2)' }} className="pointer-events-none absolute inset-y-0 left-1/2 w-px" />
                  <div style={{ backgroundColor: snapCenter.y ? theme.light : 'rgba(255,255,255,0.2)' }} className="pointer-events-none absolute inset-x-0 top-1/2 h-px" />
                </>
              )}

              {/* Context Switcher */}
              <div className="absolute top-3 left-1/2 -translate-x-1/2 z-20 flex items-center gap-1 p-1 rounded-[11px] bg-[#070b14]/86 border border-white/[0.16] backdrop-blur-xl">
                {(['idle', 'combat', 'bow', 'build'] as const).map((ctx) => (
                  <button
                    key={ctx}
                    type="button"
                    onClick={() => { sfx('click'); setHudContext(ctx); }}
                    style={hudContext === ctx ? { backgroundColor: theme.hex } : undefined}
                    className={`px-2.5 h-6 rounded-[7px] text-[10.5px] font-bold uppercase cursor-pointer ${
                      hudContext === ctx ? 'text-white' : 'text-[#9eb0cc] hover:text-white'
                    }`}
                  >
                    {ctx}
                  </button>
                ))}
              </div>

              {/* FPS */}
              <div
                onPointerDown={(e) => onHudDown(e, 'fps', 'left')}
                style={{ left: positions.fps.x, top: positions.fps.y }}
                className="absolute z-10 h-7 px-2.5 rounded-[8px] bg-[#070b14]/82 border border-white/[0.18] flex items-center gap-1.5 text-[11.5px] font-mono font-bold text-[#7cf0ba] cursor-grab active:cursor-grabbing backdrop-blur-md"
              >
                <span className="w-[2px] h-3 rounded-full" style={{ backgroundColor: fpsMod.color !== '#ffffff' ? fpsMod.color : '#34d399' }} />
                248 FPS
              </div>

              {/* Ping */}
              <div
                onPointerDown={(e) => onHudDown(e, 'ping', 'left')}
                style={{ left: positions.ping.x, top: positions.ping.y }}
                className="absolute z-10 h-7 px-2.5 rounded-[8px] bg-[#070b14]/82 border border-white/[0.18] flex items-center cursor-grab active:cursor-grabbing backdrop-blur-md"
              >
                <SignalBars pingMs={pingMod.enabled ? activeServer.pingMs : 24} />
              </div>

              {/* Coords */}
              <div
                onPointerDown={(e) => onHudDown(e, 'coordinates', 'left')}
                style={{ left: positions.coordinates.x, top: positions.coordinates.y }}
                className="absolute z-10 h-7 px-2.5 rounded-[8px] bg-[#070b14]/82 border border-white/[0.18] flex items-center gap-2 text-[11px] font-mono font-bold text-white cursor-grab active:cursor-grabbing backdrop-blur-md"
              >
                <span><span style={{ color: coordsMod.color !== '#ffffff' ? coordsMod.color : theme.light }}>X</span> 142</span>
                <span><span style={{ color: theme.light }}>Y</span> 64</span>
                <span><span style={{ color: theme.light }}>Z</span> -88</span>
              </div>

              {/* RAM */}
              <div
                onPointerDown={(e) => onHudDown(e, 'memory', 'left')}
                style={{ left: positions.memory.x, top: positions.memory.y }}
                className="absolute z-10 w-[138px] px-2.5 py-1.5 rounded-[9px] bg-[#070b14]/82 border border-white/[0.18] cursor-grab active:cursor-grabbing backdrop-blur-md"
              >
                <div className="flex justify-between text-[10px] font-mono font-bold text-white mb-1">
                  <span>RAM 42%</span>
                  <span className="text-[#9eb0cc]">1.7GB</span>
                </div>
                <div className="h-1.5 rounded-full bg-white/[0.14] overflow-hidden">
                  <div className="h-full rounded-full" style={{ width: '42%', backgroundColor: theme.light }} />
                </div>
              </div>

              {/* Sprint */}
              <div
                onPointerDown={(e) => onHudDown(e, 'toggle_sprint', 'left')}
                style={{ left: positions.toggle_sprint.x, top: positions.toggle_sprint.y }}
                className="absolute z-10 h-7 px-2.5 rounded-[8px] bg-[#070b14]/82 border border-white/[0.18] flex items-center gap-1.5 text-[11px] font-bold text-white cursor-grab active:cursor-grabbing backdrop-blur-md"
              >
                <span className="w-1.5 h-1.5 rounded-full" style={{ backgroundColor: sprintMod.enabled ? '#34d399' : '#64748b' }} />
                [Sprinting]
              </div>

              {/* Armor */}
              <div
                onPointerDown={(e) => onHudDown(e, 'armor_status', 'left')}
                style={{ left: positions.armor_status.x, top: positions.armor_status.y }}
                className="absolute z-10 flex flex-col gap-1 cursor-grab active:cursor-grabbing"
              >
                {[98, 86, 48, 91].map((pct, i) => (
                  <div key={i} className="h-5 px-2 rounded-[6px] bg-[#070b14]/82 border border-white/[0.14] flex items-center gap-2 text-[10px] font-mono font-bold backdrop-blur-md">
                    <Shield className="w-3 h-3" style={{ color: armorMod.color !== '#ffffff' ? armorMod.color : theme.light }} />
                    <span style={{ color: pct > 60 ? '#34d399' : '#fbbf24' }}>{pct}%</span>
                  </div>
                ))}
              </div>

              {/* Target Info */}
              {(!smartHud || hudContext === 'combat') && (
                <div
                  onPointerDown={(e) => onHudDown(e, 'target', 'right')}
                  style={{ right: rightPositions.target.rx, top: rightPositions.target.y, borderColor: hexToRgba(theme.light, 0.5) }}
                  className="absolute z-10 w-[184px] p-2.5 rounded-[11px] bg-[#070b14]/84 border cursor-grab active:cursor-grabbing backdrop-blur-md"
                >
                  <div className="flex justify-between text-[11.5px] font-bold text-white mb-1">
                    <span>Target Player</span>
                    <span className="font-mono text-[#7cf0ba]">16.5 HP</span>
                  </div>
                  <div className="h-1.5 rounded-full bg-white/[0.15] overflow-hidden mb-1">
                    <div className="h-full bg-[#34d399]" style={{ width: '82%' }} />
                  </div>
                  <div className="flex justify-between text-[9.5px] font-mono text-[#9eb0cc]">
                    <span style={{ color: theme.light }}>3 Combo</span>
                    <span>Reach 2.84m</span>
                  </div>
                </div>
              )}

              {/* Potion */}
              <div
                onPointerDown={(e) => onHudDown(e, 'potion_status', 'right')}
                style={{ right: rightPositions.potion_status.rx, top: rightPositions.potion_status.y }}
                className="absolute z-10 flex flex-col items-end gap-1 cursor-grab active:cursor-grabbing"
              >
                {['Speed II  1:42', 'Fire Res  5:10'].map((p) => (
                  <div key={p} className="h-6 px-2.5 rounded-[7px] bg-[#070b14]/82 border border-white/[0.14] text-[10.5px] font-mono font-semibold text-white flex items-center backdrop-blur-md">
                    <span style={{ color: potMod.color }}>{p}</span>
                  </div>
                ))}
              </div>

              {/* Keystrokes */}
              <div
                onPointerDown={(e) => onHudDown(e, 'keystrokes', 'right')}
                style={{ right: rightPositions.keystrokes.rx, top: rightPositions.keystrokes.y }}
                className="absolute z-10 flex flex-col gap-1 items-center cursor-grab active:cursor-grabbing"
              >
                <div style={{ backgroundColor: ksMod.showBg ? hexToRgba(theme.hex, 0.85) : 'transparent' }} className="w-8 h-7 rounded-[6px] border border-white/25 flex items-center justify-center text-[11px] font-bold text-white">W</div>
                <div className="flex gap-1">
                  {['A', 'S', 'D'].map((k) => (
                    <div key={k} className="w-8 h-7 rounded-[6px] bg-[#070b14]/82 border border-white/20 flex items-center justify-center text-[11px] font-bold text-white">{k}</div>
                  ))}
                </div>
                <div className="flex gap-1">
                  {['LMB 11', 'RMB 8'].map((lbl) => (
                    <div key={lbl} className="w-[50px] h-7 rounded-[6px] bg-[#070b14]/82 border border-white/20 flex items-center justify-center text-[9px] font-mono font-bold text-white">{lbl}</div>
                  ))}
                </div>
              </div>

              {/* Now Playing */}
              <div className="hidden sm:flex items-center gap-2.5 absolute left-[18px] bottom-[56px] z-20 p-2 rounded-[11px] bg-[#070b14]/86 border border-white/[0.16] backdrop-blur-xl">
                <div className="flex items-end gap-[2px] h-6 px-1">
                  {[6, 12, 8, 15].map((h, i) => (
                    <span key={i} style={{ height: mediaPlaying ? `${Math.max(4, (h + Math.round(mediaProgress)) % 18)}px` : 4, backgroundColor: currentTrack.color }} className="w-[2.5px] rounded-full transition-all" />
                  ))}
                </div>
                <div className="min-w-[110px]">
                  <div className="text-[11px] font-bold text-white truncate">{currentTrack.title}</div>
                  <div className="text-[9.5px] font-mono" style={{ color: currentTrack.color }}>{currentTrack.source}</div>
                </div>
                <div className="flex items-center gap-0.5">
                  <button type="button" onClick={() => setMediaTrackIdx((i) => (i - 1 + MEDIA_TRACKS.length) % MEDIA_TRACKS.length)} className="w-6 h-6 rounded-[6px] hover:bg-white/[0.1] flex items-center justify-center text-white cursor-pointer"><SkipBack className="w-3 h-3" /></button>
                  <button type="button" onClick={() => setMediaPlaying((v) => !v)} style={{ backgroundColor: currentTrack.color }} className="w-6 h-6 rounded-[6px] flex items-center justify-center text-white cursor-pointer">{mediaPlaying ? <Pause className="w-3 h-3" /> : <Play className="w-3 h-3" />}</button>
                  <button type="button" onClick={() => setMediaTrackIdx((i) => (i + 1) % MEDIA_TRACKS.length)} className="w-6 h-6 rounded-[6px] hover:bg-white/[0.1] flex items-center justify-center text-white cursor-pointer"><SkipForward className="w-3 h-3" /></button>
                </div>
              </div>

              {/* Bottom Bar */}
              <div className="absolute bottom-3.5 left-1/2 -translate-x-1/2 z-20 flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => { setPositions(DEFAULT_LEFT_POS); setRightPositions(DEFAULT_RIGHT_POS); sfx('click'); }}
                  className="h-8 px-3.5 rounded-[9px] bg-[#070b14]/86 border border-white/[0.2] text-[11.5px] font-bold text-white inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <RotateCcw className="w-3 h-3" /> Reset
                </button>
                <button
                  type="button"
                  onClick={() => goScreen('menu')}
                  style={{ backgroundColor: theme.hex, borderColor: theme.light }}
                  className="h-8 px-5 rounded-[9px] border text-[11.5px] font-bold text-white cursor-pointer"
                >
                  Done
                </button>
              </div>
            </div>
          )}

          {/* ==================== 9. ALWAYS-ON RECONNECT SCREEN ==================== */}
          {screen === 'reconnect' && (() => {
            const totalMs = Math.max(1000, reconnectDelaySec * 1000);
            const leftSec = Math.max(0, Math.ceil(reconnectLeftMs / 1000));
            const frac = Math.max(0, Math.min(100, ((totalMs - reconnectLeftMs) / totalMs) * 100));
            const reason = DISCONNECT_REASONS[disconnectReasonIdx];
            return (
              <div className="relative z-10 w-full max-w-[440px] m-4 p-5 rounded-[20px] bg-[#070c16]/94 border border-white/[0.2] shadow-[0_30px_90px_rgba(0,0,0,0.72)] flex flex-col gap-3.5 crow-view-enter">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <div className="text-[10.5px] font-mono font-bold uppercase tracking-[0.12em] text-[#fbbf24]">
                      Connection Lost
                    </div>
                    <div className="font-display font-bold text-[16px] text-white mt-0.5">
                      {activeServer.name} · {activeServer.address}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => { setDisconnectReasonIdx((i) => (i + 1) % DISCONNECT_REASONS.length); sfx('click'); }}
                    className="h-6 px-2 rounded-[6px] bg-white/[0.06] border border-white/[0.12] text-[10px] font-mono text-[#cbd5e1] cursor-pointer"
                  >
                    Cycle
                  </button>
                </div>

                <div className="p-3 rounded-[10px] bg-[#04070e]/90 border border-white/[0.1] text-[11.5px] font-mono text-[#c2cfdf]">
                  {reason}
                </div>

                <div>
                  <div className="flex justify-between text-[11.5px] font-semibold mb-1.5">
                    <span className="text-white tabular-nums">
                      {!autoReconnect ? 'Auto countdown OFF · Manual rejoin ready' : reconnectPaused ? `Paused · ${leftSec}s left` : `Reconnecting in ${leftSec}s...`}
                    </span>
                    <span className="font-mono text-[#8fa3bf] text-[10.5px]">Attempt {reconnectAttempt}/5</span>
                  </div>
                  <div className="h-1.5 w-full rounded-full bg-white/[0.12] overflow-hidden">
                    <div style={{ width: autoReconnect ? `${frac}%` : '0%', backgroundColor: theme.hex }} className="h-full rounded-full transition-[width] duration-100" />
                  </div>
                </div>

                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1">
                    {[3, 5, 10, 15].map((sec) => (
                      <button
                        key={sec}
                        type="button"
                        onClick={() => { setReconnectDelaySec(sec); setReconnectLeftMs(sec * 1000); sfx('click'); }}
                        style={reconnectDelaySec === sec ? { backgroundColor: theme.hex, borderColor: theme.light } : undefined}
                        className={`h-7 px-2.5 rounded-[7px] border text-[11px] font-mono font-bold cursor-pointer ${
                          reconnectDelaySec === sec ? 'text-white' : 'bg-white/[0.05] border-white/[0.12] text-[#cbd5e1]'
                        }`}
                      >
                        {sec}s
                      </button>
                    ))}
                  </div>
                  <button
                    type="button"
                    onClick={() => { setAutoReconnect((v) => !v); setReconnectLeftMs(reconnectDelaySec * 1000); sfx('click'); }}
                    className={`h-7 px-2.5 rounded-[7px] border text-[11px] font-mono font-bold cursor-pointer ${
                      autoReconnect ? 'bg-[#10b981]/25 border-[#34d399]/60 text-[#6ee7b7]' : 'bg-white/[0.06] border-white/[0.14] text-[#cbd5e1]'
                    }`}
                  >
                    Auto: {autoReconnect ? 'ON' : 'OFF'}
                  </button>
                </div>

                <div className="grid grid-cols-[1.6fr_1fr] gap-2">
                  <button
                    type="button"
                    onClick={() => joinServer(activeServer)}
                    style={{ backgroundColor: theme.hex, borderColor: theme.light, boxShadow: `0 10px 26px ${hexToRgba(theme.hex, 0.42)}` }}
                    className="h-10 rounded-[10px] border text-[12.5px] font-bold text-white cursor-pointer hover:brightness-110"
                  >
                    Reconnect Now
                  </button>
                  <button
                    type="button"
                    onClick={() => { setReconnectPaused((p) => !p); sfx('click'); }}
                    className="h-10 rounded-[10px] bg-white/[0.08] hover:bg-white/[0.14] border border-white/[0.16] text-[12px] font-semibold text-white cursor-pointer"
                  >
                    {reconnectPaused ? 'Resume' : 'Pause'}
                  </button>
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => { sfx('click'); setAccountModalOpen(true); }}
                    className="h-8 rounded-[8px] bg-white/[0.05] border border-white/[0.12] text-[11.5px] font-semibold text-[#e2e8f0] inline-flex items-center justify-center gap-1.5 cursor-pointer"
                  >
                    <PlayerAvatar name={username} size={14} /> Switch Account
                  </button>
                  <button
                    type="button"
                    onClick={() => goScreen('multiplayer')}
                    className="h-8 rounded-[8px] bg-white/[0.05] border border-white/[0.12] text-[11.5px] font-semibold text-[#e2e8f0] cursor-pointer"
                  >
                    Back to Servers
                  </button>
                </div>
              </div>
            );
          })()}

          {/* Account Switcher Modal */}
          {accountModalOpen && (
            <div onClick={() => setAccountModalOpen(false)} className="absolute inset-0 z-40 flex items-center justify-center p-4 bg-black/60 backdrop-blur-md">
              <div onClick={(e) => e.stopPropagation()} className="w-full max-w-[380px] rounded-[16px] bg-[#070c16]/96 border border-white/[0.2] overflow-hidden shadow-[0_28px_80px_rgba(0,0,0,0.8)]">
                <div className="px-4 py-3 border-b border-white/[0.12] flex items-center justify-between">
                  <span className="font-display font-bold text-[13.5px] text-white">Switch Account</span>
                  <button type="button" onClick={() => setAccountModalOpen(false)} className="text-[#9eb0cc] hover:text-white cursor-pointer"><X className="w-4 h-4" /></button>
                </div>
                <div className="p-3.5 flex flex-col gap-2.5">
                  <div className="flex gap-1.5">
                    <input
                      type="text"
                      value={newAccountName}
                      onChange={(e) => { setNewAccountName(e.target.value); setAccountError(''); }}
                      placeholder="New username (3–16 chars)"
                      className="h-9 min-w-0 flex-1 px-3 rounded-[9px] bg-black/40 border border-white/[0.14] text-[12px] text-white outline-none"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        const clean = newAccountName.trim();
                        if (!/^[A-Za-z0-9_]{3,16}$/.test(clean)) { setAccountError('Use 3–16 letters, numbers, or _'); sfx('error'); return; }
                        setAccounts((p) => (p.includes(clean) ? p : [...p, clean]));
                        setUsername(clean);
                        setNewAccountName('');
                        sfx('toggleOn');
                      }}
                      style={{ backgroundColor: theme.hex }}
                      className="h-9 px-3 rounded-[9px] text-[11.5px] font-bold text-white cursor-pointer"
                    >
                      Add
                    </button>
                  </div>
                  {accountError && <span className="text-[10.5px] text-[#f87171]">{accountError}</span>}
                  {accounts.map((acc) => (
                    <button
                      key={acc}
                      type="button"
                      onClick={() => { setUsername(acc); sfx('click'); setAccountModalOpen(false); pushToast('Account', acc, theme.light); }}
                      style={username === acc ? { backgroundColor: hexToRgba(theme.hex, 0.2), borderColor: theme.light } : undefined}
                      className="h-10 px-3 rounded-[10px] border border-white/[0.1] bg-white/[0.03] flex items-center justify-between text-[12px] font-semibold text-white cursor-pointer"
                    >
                      <span className="inline-flex items-center gap-2"><PlayerAvatar name={acc} size={20} />{acc}</span>
                      {username === acc && <span className="text-[10px] font-mono" style={{ color: theme.light }}>ACTIVE</span>}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          )}

          {/* Toasts */}
          {toasts.length > 0 && (
            <div className="pointer-events-none absolute bottom-3.5 right-3.5 z-50 flex flex-col gap-1.5">
              {toasts.map((t) => (
                <div key={t.id} className="min-w-[168px] px-3 py-2 pl-3.5 rounded-[10px] bg-[#070c16]/94 border border-white/[0.18] backdrop-blur-xl relative shadow-[0_12px_32px_rgba(0,0,0,0.65)]">
                  <span style={{ backgroundColor: t.color }} className="absolute left-1.5 top-2 bottom-2 w-[2.5px] rounded-full" />
                  <div className="text-[11px] font-bold text-white leading-tight">{t.title}</div>
                  <div className="text-[10px] font-mono text-[#a6b5cc] mt-0.5 leading-tight">{t.subtitle}</div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
