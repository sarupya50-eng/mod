import type { CrowModCategory } from './crowModulesData';

export type ModConfigField =
  | {
      key: string;
      label: string;
      type: 'toggle';
      defaultValue: boolean;
    }
  | {
      key: string;
      label: string;
      type: 'range';
      min: number;
      max: number;
      step: number;
      unit?: string;
      defaultValue: number;
    }
  | {
      key: string;
      label: string;
      type: 'select';
      options: string[];
      defaultValue: string;
    };

export const MOD_CONFIG_SCHEMAS: Record<string, ModConfigField[]> = {
  fps: [
    { key: 'showLow', label: 'Show 1% Low FPS', type: 'toggle', defaultValue: true },
    { key: 'brackets', label: 'Label Format', type: 'select', options: ['248 FPS', '[248 FPS]', 'FPS: 248'], defaultValue: '248 FPS' },
    { key: 'interval', label: 'Update Rate', type: 'range', min: 100, max: 1000, step: 50, unit: 'ms', defaultValue: 250 },
    { key: 'colorCode', label: 'Color by Frame Rate', type: 'toggle', defaultValue: true },
  ],
  ping: [
    { key: 'showBars', label: 'Signal Bars', type: 'toggle', defaultValue: true },
    { key: 'showMs', label: 'Numeric ms Readout', type: 'toggle', defaultValue: true },
    { key: 'colorCode', label: 'Color by Latency', type: 'toggle', defaultValue: true },
    { key: 'interval', label: 'Refresh Interval', type: 'range', min: 1, max: 10, step: 1, unit: 's', defaultValue: 2 },
  ],
  cps: [
    { key: 'showRight', label: 'Show Right Click CPS', type: 'toggle', defaultValue: true },
    { key: 'separator', label: 'Separator Style', type: 'select', options: ['|', '/', '·'], defaultValue: '|' },
    { key: 'peak', label: 'Show Peak Hold', type: 'toggle', defaultValue: false },
    { key: 'decimals', label: 'Smoothing Window', type: 'range', min: 250, max: 1000, step: 50, unit: 'ms', defaultValue: 1000 },
  ],
  keystrokes: [
    { key: 'showMouse', label: 'Show LMB / RMB', type: 'toggle', defaultValue: true },
    { key: 'showSpace', label: 'Show Spacebar', type: 'toggle', defaultValue: true },
    { key: 'showCps', label: 'CPS Inside Buttons', type: 'toggle', defaultValue: true },
    { key: 'fadeMs', label: 'Key Press Fade', type: 'range', min: 40, max: 250, step: 10, unit: 'ms', defaultValue: 90 },
  ],
  coordinates: [
    { key: 'axisColors', label: 'Axis Colors (X/Y/Z)', type: 'toggle', defaultValue: true },
    { key: 'showBiome', label: 'Show Biome', type: 'toggle', defaultValue: true },
    { key: 'showFacing', label: 'Show Facing (N/E/S/W)', type: 'toggle', defaultValue: true },
    { key: 'layout', label: 'Layout Mode', type: 'select', options: ['Vertical', 'Compact Line', 'Chunk View'], defaultValue: 'Vertical' },
  ],
  motion_blur: [
    { key: 'strength', label: 'Blur Strength', type: 'range', min: 0.1, max: 1.0, step: 0.05, unit: '×', defaultValue: 0.45 },
    { key: 'mode', label: 'Blur Method', type: 'select', options: ['Velocity', 'Smooth Accum', 'Turn Only'], defaultValue: 'Velocity' },
    { key: 'inMenus', label: 'Disable in Menus', type: 'toggle', defaultValue: true },
    { key: 'shaderSafe', label: 'Sodium & Iris Safe', type: 'toggle', defaultValue: true },
  ],
  block_overlay: [
    { key: 'thickness', label: 'Outline Thickness', type: 'range', min: 1.0, max: 4.5, step: 0.25, unit: 'px', defaultValue: 2.0 },
    { key: 'fillAlpha', label: 'Face Fill Opacity', type: 'range', min: 0, max: 60, step: 5, unit: '%', defaultValue: 18 },
    { key: 'style', label: 'Overlay Mode', type: 'select', options: ['Outline + Fill', 'Outline Only', 'Pulse Tint'], defaultValue: 'Outline + Fill' },
    { key: 'chroma', label: 'Accent Sync', type: 'toggle', defaultValue: true },
  ],
  static_fov: [
    { key: 'baseFov', label: 'Locked FOV Angle', type: 'range', min: 60, max: 110, step: 1, unit: '°', defaultValue: 90 },
    { key: 'ignoreSprint', label: 'Ignore Sprint Warp', type: 'toggle', defaultValue: true },
    { key: 'ignoreSpeed', label: 'Ignore Speed Potions', type: 'toggle', defaultValue: true },
    { key: 'ignoreBow', label: 'Keep Bow Draw Zoom', type: 'toggle', defaultValue: true },
  ],
  custom_vignette: [
    { key: 'intensity', label: 'Edge Darkness', type: 'range', min: 10, max: 90, step: 5, unit: '%', defaultValue: 40 },
    { key: 'softness', label: 'Feather Radius', type: 'range', min: 20, max: 100, step: 5, unit: '%', defaultValue: 70 },
    { key: 'damagePulse', label: 'Low-HP Red Pulse', type: 'toggle', defaultValue: true },
    { key: 'tintMode', label: 'Tint Style', type: 'select', options: ['Obsidian', 'Accent Tint', 'Deep Blue'], defaultValue: 'Obsidian' },
  ],
  zoom: [
    { key: 'factor', label: 'Zoom FOV Factor', type: 'range', min: 0.1, max: 0.65, step: 0.02, unit: '×', defaultValue: 0.28 },
    { key: 'smooth', label: 'Smooth Easing', type: 'toggle', defaultValue: true },
    { key: 'sensScale', label: 'Scale Mouse Sensitivity', type: 'toggle', defaultValue: true },
    { key: 'scrollStep', label: 'Scroll Wheel Step', type: 'range', min: 0.02, max: 0.12, step: 0.01, unit: '×', defaultValue: 0.05 },
  ],
  crosshair: [
    { key: 'style', label: 'Reticle Style', type: 'select', options: ['Plus', 'Dot', 'T-Shape', 'Circle'], defaultValue: 'Plus' },
    { key: 'size', label: 'Line Length', type: 'range', min: 2, max: 10, step: 1, unit: 'px', defaultValue: 5 },
    { key: 'gap', label: 'Center Gap', type: 'range', min: 0, max: 6, step: 1, unit: 'px', defaultValue: 2 },
    { key: 'outline', label: 'Crisp Dark Outline', type: 'toggle', defaultValue: true },
  ],
  hit_color: [
    { key: 'alpha', label: 'Flash Opacity', type: 'range', min: 15, max: 90, step: 5, unit: '%', defaultValue: 45 },
    { key: 'armorTint', label: 'Tint Armor Pieces', type: 'toggle', defaultValue: true },
    { key: 'preset', label: 'Color Preset', type: 'select', options: ['Rose', 'Crimson', 'Electric Blue', 'Gold'], defaultValue: 'Rose' },
  ],
  low_fire: [
    { key: 'offsetY', label: 'Fire Height Offset', type: 'range', min: -0.6, max: 0.0, step: 0.05, unit: 'Y', defaultValue: -0.35 },
    { key: 'opacity', label: 'Flame Opacity', type: 'range', min: 20, max: 100, step: 5, unit: '%', defaultValue: 75 },
    { key: 'hideOnRes', label: 'Hide with Fire Res', type: 'toggle', defaultValue: true },
  ],
  time_changer: [
    { key: 'preset', label: 'Sky Preset', type: 'select', options: ['Morning', 'Noon', 'Sunset', 'Midnight'], defaultValue: 'Noon' },
    { key: 'ticks', label: 'Custom World Time', type: 'range', min: 0, max: 24000, step: 500, defaultValue: 6000 },
    { key: 'lock', label: 'Freeze Sky Cycle', type: 'toggle', defaultValue: true },
  ],
  weather_changer: [
    { key: 'mode', label: 'Weather Override', type: 'select', options: ['Clear', 'Rain', 'Thunder', 'Snow'], defaultValue: 'Clear' },
    { key: 'density', label: 'Particle Density', type: 'range', min: 10, max: 100, step: 5, unit: '%', defaultValue: 60 },
  ],
  particles_mult: [
    { key: 'ratio', label: 'Particle Budget', type: 'range', min: 10, max: 100, step: 5, unit: '%', defaultValue: 40 },
    { key: 'keepCrits', label: 'Keep Critical Hits', type: 'toggle', defaultValue: true },
    { key: 'capSmoke', label: 'Trim Explosion Smoke', type: 'toggle', defaultValue: true },
  ],
  auto_reconnect: [
    { key: 'delay', label: 'Reconnect Delay', type: 'range', min: 2, max: 20, step: 1, unit: 's', defaultValue: 5 },
    { key: 'attempts', label: 'Max Auto Attempts', type: 'range', min: 1, max: 10, step: 1, defaultValue: 5 },
    { key: 'alwaysBtn', label: 'Always Show Button', type: 'toggle', defaultValue: true },
    { key: 'notify', label: 'Chime on Disconnect', type: 'toggle', defaultValue: true },
  ],
  chat_opacity: [
    { key: 'bgAlpha', label: 'Chat Glass Opacity', type: 'range', min: 0, max: 100, step: 5, unit: '%', defaultValue: 35 },
    { key: 'textShadow', label: 'Crisp Text Shadow', type: 'toggle', defaultValue: true },
    { key: 'compact', label: 'Compact Line Spacing', type: 'toggle', defaultValue: false },
  ],
  now_playing: [
    { key: 'source', label: 'Default Source', type: 'select', options: ['Auto Detect', 'Spotify', 'YouTube', 'SoundCloud'], defaultValue: 'Auto Detect' },
    { key: 'eq', label: 'Animated Equalizer', type: 'toggle', defaultValue: true },
    { key: 'controls', label: 'Show Skip / Pause', type: 'toggle', defaultValue: true },
    { key: 'progress', label: 'Track Progress Bar', type: 'toggle', defaultValue: true },
  ],
  voice_announcer: [
    { key: 'pitch', label: 'Voice Pitch', type: 'range', min: 0.7, max: 1.3, step: 0.05, defaultValue: 0.92 },
    { key: 'rate', label: 'Speech Speed', type: 'range', min: 0.85, max: 1.25, step: 0.05, defaultValue: 1.04 },
    { key: 'onJoin', label: 'Announce Server Join', type: 'toggle', defaultValue: true },
    { key: 'onToggle', label: 'Announce Mod Toggles', type: 'toggle', defaultValue: true },
  ],
  cyber_ui_sfx: [
    { key: 'pitch', label: 'Chime Pitch', type: 'range', min: 0.7, max: 1.8, step: 0.05, defaultValue: 1.15 },
    { key: 'volume', label: 'Volume', type: 'range', min: 10, max: 100, step: 5, unit: '%', defaultValue: 70 },
    { key: 'profile', label: 'Tone Profile', type: 'select', options: ['Cyber', 'Soft Glass', 'Minimal'], defaultValue: 'Cyber' },
  ],
};

const CATEGORY_FALLBACK: Record<Exclude<CrowModCategory, 'All'>, ModConfigField[]> = {
  HUD: [
    { key: 'padding', label: 'Widget Padding', type: 'range', min: 2, max: 12, step: 1, unit: 'px', defaultValue: 6 },
    { key: 'compact', label: 'Compact Format', type: 'toggle', defaultValue: false },
    { key: 'border', label: 'Show Glass Border', type: 'toggle', defaultValue: true },
  ],
  PvP: [
    { key: 'combatOnly', label: 'Show in Combat Only', type: 'toggle', defaultValue: false },
    { key: 'accentMatch', label: 'Sync Theme Accent', type: 'toggle', defaultValue: true },
    { key: 'priority', label: 'Render Priority', type: 'select', options: ['High', 'Normal', 'Minimal'], defaultValue: 'High' },
  ],
  Visual: [
    { key: 'strength', label: 'Effect Strength', type: 'range', min: 10, max: 100, step: 5, unit: '%', defaultValue: 75 },
    { key: 'smooth', label: 'Smooth Transition', type: 'toggle', defaultValue: true },
    { key: 'shaderSafe', label: 'Shader Compatible', type: 'toggle', defaultValue: true },
  ],
  Motion: [
    { key: 'easing', label: 'Smooth Easing', type: 'range', min: 1, max: 10, step: 1, defaultValue: 6 },
    { key: 'hudBadge', label: 'Show Status Pill', type: 'toggle', defaultValue: true },
  ],
  Server: [
    { key: 'hideInStream', label: 'Mask in Streamer Mode', type: 'toggle', defaultValue: true },
    { key: 'notify', label: 'Toast Notification', type: 'toggle', defaultValue: true },
  ],
  Audio: [
    { key: 'volume', label: 'Gain Level', type: 'range', min: 0, max: 100, step: 5, unit: '%', defaultValue: 65 },
    { key: 'ducking', label: 'Soften on Voice Cue', type: 'toggle', defaultValue: true },
  ],
  Utility: [
    { key: 'autoSave', label: 'Auto-Save Setting', type: 'toggle', defaultValue: true },
    { key: 'toast', label: 'Show Toast Feedback', type: 'toggle', defaultValue: true },
  ],
};

export function getModConfigSchema(id: string, category: Exclude<CrowModCategory, 'All'>): ModConfigField[] {
  return MOD_CONFIG_SCHEMAS[id] || CATEGORY_FALLBACK[category];
}
