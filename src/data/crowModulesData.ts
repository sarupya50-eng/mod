export type CrowModCategory =
  | 'All'
  | 'HUD'
  | 'PvP'
  | 'Visual'
  | 'Server'
  | 'Motion'
  | 'Audio'
  | 'Utility';

export interface CrowPreviewMod {
  id: string;
  name: string;
  category: Exclude<CrowModCategory, 'All'>;
  desc: string;
  enabled: boolean;
  isHud: boolean;
  showBg: boolean;
  textShadow: boolean;
  scale: number;
  color: string;
  badge?: string;
  keybind?: string;
  favorite?: boolean;
  iconKey: string;
}

export interface CrowWorldItem {
  id: string;
  name: string;
  mode: 'Survival' | 'Creative' | 'Hardcore' | 'Spectator';
  difficulty: 'Peaceful' | 'Easy' | 'Normal' | 'Hard';
  seed: string;
  played: string;
  version: string;
  size: string;
  icon: 'compass' | 'sword' | 'crown' | 'layers';
}

export interface CrowServerItem {
  id: string;
  name: string;
  address: string;
  motd: string;
  players: string;
  pingMs: number;
  version: string;
  region: string;
  favorite: boolean;
  online: boolean;
}

export const CATEGORY_LIST: CrowModCategory[] = [
  'All',
  'HUD',
  'PvP',
  'Visual',
  'Server',
  'Motion',
  'Audio',
  'Utility',
];

export const CATEGORY_COLORS: Record<Exclude<CrowModCategory, 'All'>, string> = {
  HUD: '#38bdf8',
  PvP: '#ff5e7e',
  Visual: '#a86bff',
  Server: '#22c98a',
  Motion: '#ffb636',
  Audio: '#f472b6',
  Utility: '#2ad4e8',
};

const M = (
  id: string,
  name: string,
  category: Exclude<CrowModCategory, 'All'>,
  desc: string,
  iconKey: string,
  opts: Partial<CrowPreviewMod> = {},
): CrowPreviewMod => ({
  id,
  name,
  category,
  desc,
  iconKey,
  enabled: opts.enabled ?? false,
  isHud: opts.isHud ?? category === 'HUD',
  showBg: opts.showBg ?? true,
  textShadow: opts.textShadow ?? true,
  scale: opts.scale ?? 1.0,
  color: opts.color ?? '#ffffff',
  badge: opts.badge,
  keybind: opts.keybind,
  favorite: opts.favorite ?? false,
});

// 106 clean, icon-first futuristic Crow Client modules (zero raster images!)
export const CROW_MOD_CATALOG: CrowPreviewMod[] = [
  // HUD (28)
  M('fps', 'FPS Monitor', 'HUD', 'Crisp live frame rate & 1% low counter.', 'gauge', { enabled: true, badge: '248 FPS', favorite: true }),
  M('ping', 'Ping (ms)', 'HUD', '4-bar signal meter with live server latency.', 'signal', { enabled: true, badge: '24 ms', favorite: true }),
  M('cps', 'CPS Counter', 'HUD', 'Live left and right clicks per second.', 'mouse', { enabled: true, badge: '11 | 8', favorite: true }),
  M('keystrokes', 'Keystrokes', 'HUD', 'WASD + Space + LMB/RMB reactive keycaps.', 'keyboard', { enabled: true, badge: 'WASD', favorite: true }),
  M('coordinates', 'Coordinates', 'HUD', 'Axis-colored X, Y, Z & chunk position.', 'compass', { enabled: true, badge: '142 / 64', favorite: true }),
  M('direction', 'Compass HUD', 'HUD', 'Smooth top-edge heading ribbon with N/E/S/W.', 'compass', { enabled: true, badge: 'N · 12°' }),
  M('biome', 'Biome Display', 'HUD', 'Shows current biome with clean pill formatting.', 'globe', { enabled: false, badge: 'Plains' }),
  M('clock', 'Real-Time Clock', 'HUD', 'Local 12/24h system time readout.', 'clock', { enabled: true, badge: 'LIVE' }),
  M('armor_status', 'Armor Status', 'HUD', 'Equipped armor durability percentages & bars.', 'shield', { enabled: true, badge: '98%' }),
  M('potion_status', 'Potion Effects', 'HUD', 'Active potion icons & crisp countdown timers.', 'flask', { enabled: true, badge: '1:42' }),
  M('speedometer', 'Speedometer', 'HUD', 'Live horizontal speed in blocks per second.', 'wind', { enabled: true, badge: '5.6 m/s' }),
  M('memory_usage', 'RAM Monitor', 'HUD', 'Heap usage bar with live MB readout.', 'cpu', { enabled: true, badge: '42%' }),
  M('server_ip', 'Server Tag', 'HUD', 'Compact active server hostname badge.', 'server', { enabled: false, badge: 'HOST' }),
  M('day_counter', 'Day Counter', 'HUD', 'Tracks elapsed survival days in-world.', 'sun', { enabled: false, badge: 'DAY 47' }),
  M('health_numeric', 'Numeric HP', 'HUD', 'Exact HP + absorption numeric indicator.', 'heart', { enabled: false, badge: '20.0 HP' }),
  M('saturation_bar', 'Saturation HUD', 'HUD', 'Shows hidden food saturation reserve cleanly.', 'zap', { enabled: false, badge: 'SAT' }),
  M('tool_durability', 'Tool Durability', 'HUD', 'Remaining uses on main-hand tool or weapon.', 'wrench', { enabled: true, badge: '1,420' }),
  M('elytra_durability', 'Elytra Status', 'HUD', 'Mid-flight warning chip for wing durability.', 'wind', { enabled: false, badge: '84%' }),
  M('totem_counter', 'Totem Counter', 'HUD', 'Counts Totems of Undying in inventory.', 'shield', { enabled: false, badge: '×3' }),
  M('gapple_counter', 'Gapple Counter', 'HUD', 'Tracks Golden & Enchanted Golden Apples.', 'heart', { enabled: false, badge: '×12' }),
  M('arrow_counter', 'Arrow Counter', 'HUD', 'Live total arrows when holding a bow.', 'crosshair', { enabled: true, badge: '×64' }),
  M('block_counter', 'Block Counter', 'HUD', 'Shows total stackable blocks in inventory.', 'box', { enabled: false, badge: '256' }),
  M('pack_display', 'Pack Display', 'HUD', 'Displays active resource pack name & badge.', 'layers', { enabled: false, badge: 'PACK' }),
  M('now_playing', 'Now Playing', 'HUD', 'Spotify, YouTube & SoundCloud live equalizer.', 'music', { enabled: true, badge: 'PLAYING', favorite: true }),
  M('tps_display', 'Server TPS', 'HUD', 'Estimates live server tick rate smoothly.', 'activity', { enabled: false, badge: '20.0 TPS' }),
  M('packet_loss', 'Packet Meter', 'HUD', 'Tracks incoming/outgoing packet health.', 'wifi', { enabled: false, badge: '0.0%' }),
  M('entity_count', 'Entity Counter', 'HUD', 'Compact rendered entities vs culled count.', 'eye', { enabled: false, badge: '42 E' }),
  M('bossbar_clean', 'Bossbar Style', 'HUD', 'Replaces blocky bossbar with slim glass bar.', 'sliders', { enabled: true, badge: 'SLIM' }),

  // PvP (18)
  M('combo_counter', 'Combo Counter', 'PvP', 'Live hit-streak counter with reset timer.', 'flame', { enabled: true, isHud: true, badge: '3 HIT', favorite: true }),
  M('reach_display', 'Reach Display', 'PvP', 'Shows exact distance of your last melee hit.', 'crosshair', { enabled: true, isHud: true, badge: '2.84m' }),
  M('target_info', 'Target Info', 'PvP', 'Compact glass card for the player you hit.', 'user', { enabled: true, isHud: true, badge: '16.5 HP', favorite: true }),
  M('hit_color', 'Hit Color', 'PvP', 'Custom damage flash tint on entities.', 'palette', { enabled: true, isHud: false, color: '#ff5e7e', badge: 'TINT' }),
  M('low_fire', 'Low Fire', 'PvP', 'Lowers burning overlay for crystal clear PvP.', 'flame', { enabled: true, isHud: false, badge: '-0.35Y' }),
  M('crosshair', 'Custom Crosshair', 'PvP', 'Crisp outlined plus, dot, or dynamic reticle.', 'crosshair', { enabled: true, isHud: false, badge: 'PLUS', favorite: true }),
  M('no_hurt_cam', 'No Hurt Cam', 'PvP', 'Removes camera shake when taking damage.', 'shield', { enabled: true, isHud: false, badge: 'OFF' }),
  M('damage_tilt_off', 'Damage Tilt Off', 'PvP', 'Keeps directional knockback tilt flat.', 'sliders', { enabled: false, isHud: false, badge: 'FLAT' }),
  M('bow_charge', 'Bow Charge', 'PvP', 'Smooth draw percentage bar while aiming.', 'target', { enabled: true, isHud: true, badge: '85%' }),
  M('pearl_cooldown', 'Pearl Timer', 'PvP', 'Live ender pearl cooldown ring & readout.', 'clock', { enabled: true, isHud: true, badge: '0.0s' }),
  M('crystal_counter', 'Crystal Counter', 'PvP', 'Counts End Crystals across your inventory.', 'diamond', { enabled: false, isHud: true, badge: '×64' }),
  M('chorus_timer', 'Chorus Cooldown', 'PvP', 'Clean timer bar for chorus fruit use.', 'clock', { enabled: false, isHud: true, badge: '1.0s' }),
  M('shield_status', 'Shield Indicator', 'PvP', 'Highlights shield disable / cooldown ticks.', 'shield', { enabled: false, isHud: true, badge: 'READY' }),
  M('attack_indicator', 'Swing Meter', 'PvP', 'Sleek minimal weapon recharge indicator.', 'sword', { enabled: false, isHud: true, badge: '100%' }),
  M('crit_spark', 'Crit Particles', 'PvP', 'Clean visual multiplier for critical sparks.', 'target', { enabled: false, isHud: false, badge: '1.2×' }),
  M('hitbox_colors', 'Hitbox Style', 'PvP', 'Re-tints F3+B visual lines with accent color.', 'box', { enabled: false, isHud: false, badge: 'LINE' }),
  M('w_tap_indicator', 'W-Tap Coach', 'PvP', 'Shows sprint-reset timing pulse visually.', 'zap', { enabled: false, isHud: true, badge: 'RESET' }),
  M('cps_cap_alert', 'CPS Meter Alert', 'PvP', 'Subtle visual warning near server CPS limits.', 'activity', { enabled: false, isHud: true, badge: 'SAFE' }),

  // Visual (22)
  M('motion_blur', 'Motion Blur', 'Visual', 'Smooth velocity-reactive camera turn blur.', 'wind', { enabled: true, isHud: false, badge: '0.45×', favorite: true }),
  M('block_overlay', 'Block Overlay', 'Visual', 'Custom colored outline on targeted blocks.', 'box', { enabled: true, isHud: false, color: '#2e86ff', badge: 'OUTLINE', favorite: true }),
  M('static_fov', 'Static FOV', 'Visual', 'Locks sprint/speed FOV warp cleanly.', 'eye', { enabled: true, isHud: false, badge: '90° LOCK', favorite: true }),
  M('custom_vignette', 'Custom Vignette', 'Visual', 'Tinted cinema edge darkening for atmosphere.', 'moon', { enabled: true, isHud: false, color: '#050811', badge: '0.35' }),
  M('zoom', 'Smooth Zoom', 'Visual', 'Single-curve scroll zoom with scaled mouse.', 'zoom', { enabled: true, isHud: false, keybind: 'C', badge: '0.28×' }),
  M('fullbright', 'Fullbright', 'Visual', 'Zero darkness in caves & nights safely.', 'sun', { enabled: true, isHud: false, badge: 'γ MAX' }),
  M('freelook', 'FreeLook 360°', 'Visual', 'Orbit camera freely without turning player.', 'eye', { enabled: true, isHud: false, keybind: 'V', badge: '360°' }),
  M('time_changer', 'Time Changer', 'Visual', 'Override client-side sky time of day.', 'sun', { enabled: false, isHud: false, badge: 'NOON' }),
  M('weather_changer', 'Weather Control', 'Visual', 'Force clear skies, rain, or storm visually.', 'cloud', { enabled: false, isHud: false, badge: 'CLEAR' }),
  M('no_fog', 'Fog Remover', 'Visual', 'Clears thick horizon & Nether atmosphere fog.', 'cloud', { enabled: true, isHud: false, badge: 'CLEAR' }),
  M('clear_water', 'Clear Water', 'Visual', 'High-clarity underwater visibility.', 'droplet', { enabled: true, isHud: false, badge: 'HD' }),
  M('clear_lava', 'Clear Lava', 'Visual', 'Reduces dense blinding fog inside lava.', 'flame', { enabled: false, isHud: false, badge: 'CLEAR' }),
  M('minimal_bob', 'Minimal Bob', 'Visual', 'Removes distracting walk view bobbing.', 'sliders', { enabled: true, isHud: false, badge: 'OFF' }),
  M('transparent_inv', 'Clean Inventory', 'Visual', 'Removes dark tint behind inventory screens.', 'layers', { enabled: true, isHud: false, badge: 'GLASS' }),
  M('scoreboard_clean', 'Clean Scoreboard', 'Visual', 'Hides noisy red numbers on sidebars.', 'layout', { enabled: true, isHud: false, badge: 'CLEAN' }),
  M('chat_opacity', 'Chat Glass', 'Visual', 'Adjusts chat background glass opacity.', 'message', { enabled: true, isHud: false, badge: '35%' }),
  M('nametag_bg', 'Nametag Style', 'Visual', 'Adjusts opacity behind player nametags.', 'user', { enabled: false, isHud: false, badge: 'CLEAR' }),
  M('own_nametag', 'Own Nametag', 'Visual', 'Show your own nametag in F5 third-person.', 'user', { enabled: true, isHud: false, badge: 'F5' }),
  M('entity_shadow', 'Hide Shadows', 'Visual', 'Removes ground shadows for cleaner FPS.', 'moon', { enabled: false, isHud: false, badge: '+FPS' }),
  M('particles_mult', 'Particle Limit', 'Visual', 'Throttles heavy particle bursts cleanly.', 'aperture', { enabled: true, isHud: false, badge: '40%' }),
  M('no_pumpkin', 'No Pumpkin Blur', 'Visual', 'Removes pumpkin overlay when wearing one.', 'eye', { enabled: true, isHud: false, badge: 'OFF' }),
  M('enchant_glint', 'Glint Hue', 'Visual', 'Re-tints armor & sword enchantment glint.', 'hexagon', { enabled: false, isHud: false, badge: 'ACCENT' }),

  // Motion & Movement HUD (12)
  M('toggle_sprint', 'Toggle Sprint', 'Motion', 'Keep sprinting cleanly without holding Ctrl.', 'zap', { enabled: true, isHud: true, keybind: 'CTRL', badge: 'ON', favorite: true }),
  M('toggle_sneak', 'Toggle Sneak', 'Motion', 'One-tap crouch lock with HUD badge.', 'shield', { enabled: false, isHud: true, keybind: 'SHIFT', badge: 'TAP' }),
  M('snaplook', 'Snap Look', 'Motion', 'Instant rear-view peek while holding key.', 'eye', { enabled: false, isHud: false, keybind: 'B', badge: 'PEEK' }),
  M('auto_walk', 'Cruise Walk', 'Motion', 'Hands-free forward glide for long travel.', 'wind', { enabled: false, isHud: true, keybind: 'K', badge: 'IDLE' }),
  M('elytra_pitch', 'Elytra Pitch HUD', 'Motion', 'Optimal glide angle marker while flying.', 'compass', { enabled: false, isHud: true, badge: '-40°' }),
  M('jump_meter', 'Jump Arc Stats', 'Motion', 'Displays velocity delta on bunny hops.', 'activity', { enabled: false, isHud: true, badge: '1.25×' }),
  M('momentum_bar', 'Momentum Bar', 'Motion', 'Smooth horizontal acceleration bar.', 'gauge', { enabled: false, isHud: true, badge: 'MAX' }),
  M('boat_hud', 'Boat Speed HUD', 'Motion', 'Live ice-boat speed in km/h.', 'wind', { enabled: false, isHud: true, badge: '72 km/h' }),
  M('smooth_scroll', 'Smooth Scroll', 'Motion', 'Fluid easing across menus & chat history.', 'sliders', { enabled: true, isHud: false, badge: 'FLUID' }),
  M('perspective_lock', 'F5 Lock', 'Motion', 'Remembers preferred camera perspective.', 'eye', { enabled: false, isHud: false, badge: '1ST' }),
  M('zoom_scroll', 'Zoom Scroll', 'Motion', 'Scroll wheel adjusts zoom magnification.', 'zoom', { enabled: true, isHud: false, badge: 'SCROLL' }),
  M('no_portal_warp', 'No Portal Warp', 'Motion', 'Disables dizzy nausea portal screen wobble.', 'shield', { enabled: true, isHud: false, badge: 'STEADY' }),

  // Server & Multiplayer (12)
  M('auto_reconnect', 'Auto Reconnect', 'Server', 'Rejoins after timeouts with always-on button.', 'wifi', { enabled: true, isHud: false, badge: '5s', favorite: true }),
  M('waypoints', 'Waypoints', 'Server', 'Dimension-aware base markers & HUD pins.', 'pin', { enabled: true, isHud: false, keybind: 'G', badge: '3 PINS', favorite: true }),
  M('streamer_mode', 'Streamer Mode', 'Server', 'Hides server IPs & sensitive names on HUD.', 'shield', { enabled: false, isHud: false, badge: 'SAFE' }),
  M('tab_ping', 'Numeric Tab Ping', 'Server', 'Shows exact ms latency next to Tab players.', 'signal', { enabled: true, isHud: false, badge: 'MS' }),
  M('auto_gg', 'Auto GG', 'Server', 'Sends clean GG message after minigame win.', 'message', { enabled: false, isHud: false, badge: 'CHAT' }),
  M('server_switcher', 'Quick Switch', 'Server', 'Hot-swap favorite servers from pause menu.', 'server', { enabled: true, isHud: false, badge: 'FAST' }),
  M('nick_hider', 'Nick Hider', 'Server', 'Masks your username client-side for clips.', 'user', { enabled: false, isHud: false, badge: 'ANON' }),
  M('chat_timestamps', 'Chat Timestamps', 'Server', 'Adds subtle [HH:MM] prefix to chat lines.', 'clock', { enabled: true, isHud: false, badge: 'HH:MM' }),
  M('chat_antispam', 'Chat Antispam', 'Server', 'Stacks duplicate messages with (×N) counter.', 'message', { enabled: true, isHud: false, badge: 'STACK' }),
  M('chat_copy', 'Chat Copy', 'Server', 'Click any message line to copy it cleanly.', 'copy', { enabled: true, isHud: false, badge: 'CLICK' }),
  M('replay_marker', 'Replay Marker', 'Server', 'Drops timestamp bookmark with one key.', 'pin', { enabled: false, isHud: false, keybind: 'M', badge: 'MARK' }),
  M('height_limit', 'Build Limit Line', 'Server', 'Subtle indicator near max build height.', 'layers', { enabled: false, isHud: false, badge: 'Y 320' }),

  // Audio & Voice FX (8)
  M('voice_announcer', 'Voice Announcer', 'Audio', 'Futuristic spoken cues for boot, join & toggle.', 'volume', { enabled: true, isHud: false, badge: 'VOICE', favorite: true }),
  M('cyber_ui_sfx', 'Cyber UI Chimes', 'Audio', 'Synthesized harmonic clicks & toggle tones.', 'music', { enabled: true, isHud: false, badge: 'SYNTH', favorite: true }),
  M('combat_chime', 'Alert Chimes', 'Audio', 'Crisp soft chime on disconnect & alerts.', 'bell', { enabled: true, isHud: false, badge: 'PING' }),
  M('hit_sound_pack', 'Custom Hit Tone', 'Audio', 'Optional subtle soft click on confirmed hit.', 'volume', { enabled: false, isHud: false, badge: 'SOFT' }),
  M('music_ducking', 'Smart Ducking', 'Audio', 'Softens ambient audio during voice cues.', 'sliders', { enabled: true, isHud: false, badge: '-6 dB' }),
  M('sound_mixer', 'Volume Presets', 'Audio', 'Quick profiles for PvP, Chill & Recording.', 'sliders', { enabled: false, isHud: false, badge: 'MIX' }),
  M('portal_mute', 'Quiet Portals', 'Audio', 'Lowers harsh Nether portal hum cleanly.', 'volume', { enabled: true, isHud: false, badge: 'QUIET' }),
  M('rain_mute', 'Quiet Rain', 'Audio', 'Softens loud rain loop while keeping visuals.', 'cloud', { enabled: false, isHud: false, badge: '25%' }),

  // Utility (6)
  M('hud_snap', 'Smart HUD Snap', 'Utility', 'Magnetic center & 4px grid alignment guides.', 'grid', { enabled: true, isHud: false, badge: '4 PX' }),
  M('screenshot_copy', 'Screenshot Copy', 'Utility', 'Copies new screenshots to clipboard instantly.', 'copy', { enabled: true, isHud: false, keybind: 'F2', badge: 'CLIP' }),
  M('borderless', 'Borderless Win', 'Utility', 'Instant Alt-Tab fullscreen window mode.', 'layout', { enabled: false, isHud: false, keybind: 'F11', badge: 'FULL' }),
  M('crash_safe', 'Crash Guard', 'Utility', 'Auto-saves HUD & profile configs before exit.', 'shield', { enabled: true, isHud: false, badge: 'AUTO' }),
  M('pack_reload', 'Fast Reload', 'Utility', 'Triggers clean resource reload on demand.', 'refresh', { enabled: false, isHud: false, keybind: 'F3+T', badge: 'RELOAD' }),
  M('profile_auto', 'Auto Profiles', 'Utility', 'Swaps HUD profile when joining PvP servers.', 'layers', { enabled: true, isHud: false, badge: 'SYNC' }),
];

export const INITIAL_WORLDS: CrowWorldItem[] = [
  { id: 'survival', name: 'Crow Survival S2', mode: 'Survival', difficulty: 'Hard', seed: '-4829104721', played: '2 mins ago', version: '1.21.4', size: '184 MB', icon: 'compass' },
  { id: 'crystal', name: 'Crystal PvP Arena', mode: 'Creative', difficulty: 'Peaceful', seed: '991820441', played: '1 hr ago', version: '1.21.4', size: '64 MB', icon: 'sword' },
  { id: 'citadel', name: 'Obsidian Citadel', mode: 'Hardcore', difficulty: 'Hard', seed: '7741289053', played: 'Yesterday', version: '1.21.4', size: '312 MB', icon: 'crown' },
  { id: 'redstone', name: 'Redstone Lab', mode: 'Creative', difficulty: 'Easy', seed: '100249182', played: '3 days ago', version: '1.21.4', size: '92 MB', icon: 'layers' },
];

export const INITIAL_SERVERS: CrowServerItem[] = [
  { id: 'crowsmp', name: 'Crow SMP', address: 'play.crowsmp.net', motd: 'Season 4 · Smooth 20 TPS · Crystal & Lifesteal', players: '1,428 / 2,000', pingMs: 18, version: '1.21.4', region: 'EU', favorite: true, online: true },
  { id: 'hypixel', name: 'Hypixel Network', address: 'play.hypixel.net', motd: 'BedWars · SkyBlock · Duels · Low Latency', players: '38,912 / 100,000', pingMs: 36, version: '1.8–1.21.4', region: 'NA', favorite: true, online: true },
  { id: 'mcpvp', name: 'MCPvP Club', address: 'mcpvp.club', motd: 'Ranked Crystal, Sword & Netherite Pot Duels', players: '2,810 / 4,000', pingMs: 24, version: '1.21.4', region: 'AS', favorite: true, online: true },
  { id: 'minemen', name: 'Minemen Club', address: 'na.minemen.club', motd: 'Competitive Practice · Zero KB Lag', players: '1,904 / 3,500', pingMs: 49, version: '1.21.4', region: 'NA', favorite: false, online: true },
  { id: 'donut', name: 'DonutSMP', address: 'donutsmp.net', motd: 'Hardcore Survival · Economy · Live Events', players: '8,240 / 12,000', pingMs: 31, version: '1.21.4', region: 'NA', favorite: false, online: true },
];
