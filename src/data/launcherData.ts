export type ExploreCategory = 'mod' | 'resourcepack' | 'shader';
export type LauncherView = 'play' | 'prof' | 'exp' | 'srv' | 'look' | 'set';

export interface InstalledItem {
  id: string;
  title: string;
  type: ExploreCategory;
  color: string;
  isDefault?: boolean;
}

export interface LauncherProfile {
  id: string;
  name: string;
  mc: string;
  iconIndex: number;
  ram: number | null;
  installed: Record<string, InstalledItem>;
}

export interface ModrinthItem {
  id: string;
  slug: string;
  title: string;
  author: string;
  downloads: number;
  follows: number;
  description: string;
  type: ExploreCategory;
  loaders: string[];
  color: string;
  category: string;
  updatedRank: number;
  isDefault?: boolean;
}

export interface ServerEntry {
  id: string;
  name: string;
  ip: string;
  desc: string;
  ver: string;
  tag: string;
  color: string;
  playersHint: string;
}

export interface SkinPreset {
  id: string;
  name: string;
  subtitle: string;
  colors: {
    skin: string;
    skinShade: string;
    hair: string;
    hairShade: string;
    eyes: string;
    shirt: string;
    shirtShade: string;
    accent: string;
    pants: string;
    pantsShade: string;
    shoes: string;
    jacket?: string;
  };
}

export interface CapePreset {
  id: string;
  name: string;
  primary: string;
  secondary: string;
  emblem: string;
}

export const MC_VERSIONS = ['26.4.1', '1.21.11', '1.21.4', '1.21.1', '1.20.4', '1.20.1', '1.19.4', '1.18.2'];

// Mirrors the 10-icon profile palette from index.html
export const PROFILE_ICONS: Array<{ color: string; label: string; paths: string }> = [
  { color: '#ef4444', label: 'Bolt', paths: 'M13 2L4 14h7l-1 8 9-12h-7z' },
  { color: '#ec4899', label: 'Heart', paths: 'M12 20s-7-4.5-7-10a4 4 0 017-2.5A4 4 0 0119 10c0 5.5-7 10-7 10z' },
  { color: '#f59e0b', label: 'Star', paths: 'M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z' },
  { color: '#3b82f6', label: 'Shield', paths: 'M12 3l8 3v6c0 4.5-3.2 8-8 9-4.8-1-8-4.5-8-9V6z' },
  { color: '#f97316', label: 'Flame', paths: 'M12 3c1 4 5 5.5 5 10a5 5 0 01-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3-1-6 1-9z' },
  { color: '#10b981', label: 'Leaf', paths: 'M5 19c0-8 5-14 15-14 0 10-6 15-14 15M5 19l8-8' },
  { color: '#06b6d4', label: 'Cube', paths: 'M12 3l8 4.5v9L12 21l-8-4.5v-9zM12 12l8-4.5M12 12v9M12 12L4 7.5' },
  { color: '#eab308', label: 'Crown', paths: 'M4 18h16M4 18L3 7l5 4 4-6 4 6 5-4-1 11z' },
  { color: '#8b5cf6', label: 'Moon', paths: 'M20 14A8 8 0 1110 4a6.5 6.5 0 0010 10z' },
  { color: '#14b8a6', label: 'Gem', paths: 'M6 4h12l3 5-9 11L3 9zM3 9h18M9 4l3 5 3-5M12 9v11' },
];

// Mirrors the exact 8 default mods preinstalled by Crow Client's main.js
export const DEFAULT_PERFORMANCE_MODS: ModrinthItem[] = [
  {
    id: 'P7dR8mSH',
    slug: 'fabric-api',
    title: 'Fabric API',
    author: 'modmuss50',
    downloads: 138400000,
    follows: 94200,
    description: 'Lightweight and modular API providing common hooks and intercompatibility measures for Fabric mods.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#d4b483',
    category: 'Library',
    updatedRank: 1,
    isDefault: true,
  },
  {
    id: 'AANobbMI',
    slug: 'sodium',
    title: 'Sodium',
    author: 'jellysquid3',
    downloads: 94600000,
    follows: 112500,
    description: 'The fastest rendering engine replacement for Minecraft, dramatically improving frame rates and micro-stutter.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#22c55e',
    category: 'Optimization',
    updatedRank: 2,
    isDefault: true,
  },
  {
    id: 'gvQqBUqZ',
    slug: 'lithium',
    title: 'Lithium',
    author: 'jellysquid3',
    downloads: 72100000,
    follows: 68400,
    description: 'General-purpose game logic optimization mod for physics, mob AI, and block ticking without changing vanilla behavior.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#f59e0b',
    category: 'Optimization',
    updatedRank: 3,
    isDefault: true,
  },
  {
    id: 'uXXizFIs',
    slug: 'ferrite-core',
    title: 'FerriteCore',
    author: 'malte0811',
    downloads: 64800000,
    follows: 42100,
    description: 'Reduces memory usage significantly by optimizing blockstate and model data structures.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#ef4444',
    category: 'Optimization',
    updatedRank: 5,
    isDefault: true,
  },
  {
    id: 'NNAgCjsB',
    slug: 'entityculling',
    title: 'EntityCulling',
    author: 'tr7zw',
    downloads: 58200000,
    follows: 51300,
    description: 'Skips rendering hidden entities and block entities using async path-tracing.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#8b5cf6',
    category: 'Optimization',
    updatedRank: 4,
    isDefault: true,
  },
  {
    id: '5ZwdcRci',
    slug: 'immediatelyfast',
    title: 'ImmediatelyFast',
    author: 'RK_01',
    downloads: 44300000,
    follows: 39200,
    description: 'Speeds up immediate mode rendering for entities, text, HUD elements, and maps.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#06b6d4',
    category: 'Optimization',
    updatedRank: 6,
    isDefault: true,
  },
  {
    id: 'mOgUt4GM',
    slug: 'modmenu',
    title: 'Mod Menu',
    author: 'Prospector',
    downloads: 86500000,
    follows: 74800,
    description: 'Adds a clean in-game menu for viewing and configuring every installed Fabric mod.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#3b82f6',
    category: 'Utility',
    updatedRank: 7,
    isDefault: true,
  },
  {
    id: 'p2rxzX0q',
    slug: 'axolotlclient',
    title: 'AxolotlClient',
    author: 'moehreag',
    downloads: 4100000,
    follows: 12900,
    description: 'In-game HUD widgets, keystrokes, zoom, Freelook, and settings menu for Fabric.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#ec4899',
    category: 'HUD',
    updatedRank: 8,
    isDefault: true,
  },
];

export const MODRINTH_CATALOG: ModrinthItem[] = [
  ...DEFAULT_PERFORMANCE_MODS,
  {
    id: 'YL57xq9U',
    slug: 'iris',
    title: 'Iris Shaders',
    author: 'coderbot',
    downloads: 61400000,
    follows: 81600,
    description: 'Modern shaders mod designed to work seamlessly alongside Sodium.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#6366f1',
    category: 'Utility',
    updatedRank: 9,
  },
  {
    id: '9s6osm5g',
    slug: 'cloth-config',
    title: 'Cloth Config API',
    author: 'shedaniel',
    downloads: 82900000,
    follows: 48200,
    description: 'Configuration screen library required by many popular Fabric mods.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#14b8a6',
    category: 'Library',
    updatedRank: 10,
  },
  {
    id: '1eAoo2KR',
    slug: 'yet-another-config-lib',
    title: 'Zoomify',
    author: 'isXander',
    downloads: 29400000,
    follows: 33100,
    description: 'Smooth spyglass-style zoom with scroll wheel sensitivity controls.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#0ea5e9',
    category: 'Utility',
    updatedRank: 11,
  },
  {
    id: 'yBW8D80W',
    slug: 'lambdynamiclights',
    title: 'LambDynamicLights',
    author: 'LambdAurora',
    downloads: 37800000,
    follows: 44700,
    description: 'Dynamic lighting for torches, lanterns, and glowing entities in real time.',
    type: 'mod',
    loaders: ['Fabric'],
    color: '#f97316',
    category: 'Visual',
    updatedRank: 12,
  },
  {
    id: 'rp-faithful',
    slug: 'faithful-32x',
    title: 'Faithful 32x',
    author: 'Faithful Team',
    downloads: 18900000,
    follows: 29800,
    description: 'Double-resolution vanilla textures preserving the classic Minecraft aesthetic.',
    type: 'resourcepack',
    loaders: ['1.21.4'],
    color: '#10b981',
    category: '32x',
    updatedRank: 1,
  },
  {
    id: 'rp-fresh',
    slug: 'fresh-animations',
    title: 'Fresh Animations',
    author: 'FreshLX',
    downloads: 31200000,
    follows: 62100,
    description: 'Dynamic entity animation overhaul making mobs feel expressive and alive.',
    type: 'resourcepack',
    loaders: ['1.21.4'],
    color: '#f59e0b',
    category: 'Animation',
    updatedRank: 2,
  },
  {
    id: 'rp-icons',
    slug: 'mandala-gui',
    title: 'Mandala GUI Dark',
    author: 'Cesars',
    downloads: 5400000,
    follows: 11400,
    description: 'Clean dark-mode inventory and menu UI inspired by matte minimalism.',
    type: 'resourcepack',
    loaders: ['1.21.x'],
    color: '#64748b',
    category: 'GUI',
    updatedRank: 3,
  },
  {
    id: 'rp-lowfire',
    slug: 'clean-pvp-pack',
    title: 'Low Fire & Clean HUD',
    author: 'CrowPack',
    downloads: 3900000,
    follows: 8700,
    description: 'Lower fire overlay, crisp crosshairs, and uncluttered PvP visuals.',
    type: 'resourcepack',
    loaders: ['1.21.x'],
    color: '#ef4444',
    category: 'PvP',
    updatedRank: 4,
  },
  {
    id: 'sh-comp',
    slug: 'complementary-reimagined',
    title: 'Complementary Reimagined',
    author: 'EminGT',
    downloads: 41600000,
    follows: 79200,
    description: 'Balanced shader pack blending crisp volumetric light with faithful vanilla style.',
    type: 'shader',
    loaders: ['Iris'],
    color: '#3b82f6',
    category: 'Atmospheric',
    updatedRank: 1,
  },
  {
    id: 'sh-bsl',
    slug: 'bsl-shaders',
    title: 'BSL Shaders',
    author: 'capttatsu',
    downloads: 28700000,
    follows: 48600,
    description: 'Warm, cinematic lighting with soft shadows, depth of field, and smooth water.',
    type: 'shader',
    loaders: ['Iris'],
    color: '#f59e0b',
    category: 'Realistic',
    updatedRank: 2,
  },
  {
    id: 'sh-makeup',
    slug: 'makeup-ultra-fast',
    title: 'MakeUp - Ultra Fast',
    author: 'XavierFST',
    downloads: 17400000,
    follows: 26400,
    description: 'Customizable shader designed to keep high frame rates on modest GPUs.',
    type: 'shader',
    loaders: ['Iris'],
    color: '#06b6d4',
    category: 'Performance',
    updatedRank: 3,
  },
  {
    id: 'sh-solas',
    slug: 'solas-shader',
    title: 'Solas Shader',
    author: 'Septonious',
    downloads: 9100000,
    follows: 19300,
    description: 'Crisp starfields, aurora skies, and subtle colored block lighting.',
    type: 'shader',
    loaders: ['Iris'],
    color: '#8b5cf6',
    category: 'Fantasy',
    updatedRank: 4,
  },
];

// Mirrors the customizable server blocks in servers.js
export const DEFAULT_SERVERS: ServerEntry[] = [
  {
    id: 'srv-1',
    name: 'Your Server Name',
    ip: 'play.yourserver.net',
    desc: 'Replace this entry inside servers.js with your community server and a short summary.',
    ver: '1.21.x',
    tag: 'Featured',
    color: '#2f7bff',
    playersHint: 'Configured via servers.js',
  },
  {
    id: 'srv-2',
    name: 'Second Server',
    ip: 'mc.example.net',
    desc: 'Survival, minigames, or practice PvP — one click joins directly with quickPlayMultiplayer.',
    ver: '1.20.x',
    tag: 'Sponsored',
    color: '#8b5cf6',
    playersHint: 'Configured via servers.js',
  },
  {
    id: 'srv-3',
    name: 'Third Server',
    ip: 'play.example.org',
    desc: 'Add as many servers as you want. Crow Client checks live status automatically on desktop.',
    ver: '1.21.x',
    tag: 'New',
    color: '#10b981',
    playersHint: 'Configured via servers.js',
  },
];

export const SKIN_PRESETS: SkinPreset[] = [
  {
    id: 'crow-cobalt',
    name: 'Crow Cobalt',
    subtitle: 'Signature dark hoodie',
    colors: {
      skin: '#e0b89a',
      skinShade: '#c49678',
      hair: '#14171f',
      hairShade: '#0d0f15',
      eyes: '#4da3ff',
      shirt: '#141a26',
      shirtShade: '#0d121b',
      accent: '#398cff',
      pants: '#1c202a',
      pantsShade: '#13161d',
      shoes: '#2b3140',
      jacket: '#1b2435',
    },
  },
  {
    id: 'steve',
    name: 'Steve',
    subtitle: 'Classic default skin',
    colors: {
      skin: '#c69373',
      skinShade: '#a87657',
      hair: '#4a3020',
      hairShade: '#362115',
      eyes: '#3b4fb8',
      shirt: '#009da8',
      shirtShade: '#007d87',
      accent: '#00b4c0',
      pants: '#3b4191',
      pantsShade: '#2d3273',
      shoes: '#525252',
    },
  },
  {
    id: 'alex',
    name: 'Alex',
    subtitle: 'Classic slim preset',
    colors: {
      skin: '#ebc5a9',
      skinShade: '#cfab8e',
      hair: '#d27c32',
      hairShade: '#b26120',
      eyes: '#3f7c33',
      shirt: '#5a8f3d',
      shirtShade: '#44702d',
      accent: '#76ab56',
      pants: '#5d4732',
      pantsShade: '#463423',
      shoes: '#6e6e6e',
    },
  },
  {
    id: 'obsidian',
    name: 'Obsidian PvP',
    subtitle: 'High-contrast matte',
    colors: {
      skin: '#d9b59a',
      skinShade: '#b89277',
      hair: '#222630',
      hairShade: '#14171d',
      eyes: '#e2e8f0',
      shirt: '#17191f',
      shirtShade: '#0e1014',
      accent: '#64748b',
      pants: '#0f1116',
      pantsShade: '#090a0d',
      shoes: '#38bdf8',
      jacket: '#232732',
    },
  },
];

export const CAPE_PRESETS: CapePreset[] = [
  { id: 'cape-crow', name: 'Crow Blue', primary: '#132744', secondary: '#398cff', emblem: 'C' },
  { id: 'cape-obsidian', name: 'Obsidian', primary: '#0f1116', secondary: '#64748b', emblem: '✦' },
  { id: 'cape-emerald', name: 'Fabric Teal', primary: '#0f2d2a', secondary: '#14b8a6', emblem: '◈' },
];

export const JAVA_MATRIX = [
  { mc: '26.x', java: 'Java 25', note: 'Temurin 25 recommended for upcoming 26.x snapshots & releases' },
  { mc: '1.20.5 – 1.21.x', java: 'Java 21', note: 'Required for modern Fabric profiles and performance mods' },
  { mc: '1.18 – 1.20.4', java: 'Java 17', note: 'Standard LTS runtime for 1.18 through early 1.20' },
  { mc: '1.17', java: 'Java 16', note: 'Supported via manual Java path selection in Settings' },
  { mc: '1.16.5 and older', java: 'Java 8', note: 'Legacy Java runtime for older PvP & survival builds' },
];

export function formatDownloads(n: number): string {
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
  if (n >= 1_000) return `${(n / 1_000).toFixed(1)}K`;
  return String(n);
}

export function buildDefaultInstalledMap(): Record<string, InstalledItem> {
  const map: Record<string, InstalledItem> = {};
  for (const mod of DEFAULT_PERFORMANCE_MODS) {
    map[mod.id] = {
      id: mod.id,
      title: mod.title,
      type: mod.type,
      color: mod.color,
      isDefault: true,
    };
  }
  return map;
}

export function getGreeting(): string {
  const h = new Date().getHours();
  if (h < 5) return 'Late night';
  if (h < 12) return 'Good morning';
  if (h < 17) return 'Good afternoon';
  return 'Good evening';
}

export function getJavaNeeded(mc: string): number {
  const parts = mc.split('.').map(Number);
  const mj = parts[0] || 1;
  const mi = parts[1] || 0;
  const pa = parts[2] || 0;
  if (mj >= 26) return 25;
  if (mi >= 21 || (mi === 20 && pa >= 5)) return 21;
  if (mi >= 18) return 17;
  if (mi === 17) return 16;
  return 8;
}
