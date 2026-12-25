// Futuristic Web Audio API sound synthesizer + optional SpeechSynthesis voice cues.
// Pure browser-side, zero external audio assets required, safe under autoplay restrictions.

export type CrowSfxKind =
  | 'click'
  | 'hover'
  | 'toggleOn'
  | 'toggleOff'
  | 'tab'
  | 'boot'
  | 'chime'
  | 'connect'
  | 'disconnect'
  | 'worldCreate'
  | 'error'
  | 'ping';

let sharedCtx: AudioContext | null = null;

function getCtx(): AudioContext | null {
  try {
    const AudioCtor =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtor) return null;
    if (!sharedCtx) sharedCtx = new AudioCtor();
    if (sharedCtx.state === 'suspended') {
      void sharedCtx.resume();
    }
    return sharedCtx;
  } catch {
    return null;
  }
}

function playTone(
  ctx: AudioContext,
  freqStart: number,
  freqEnd: number,
  duration: number,
  type: OscillatorType,
  gainPeak: number,
  delay = 0,
) {
  const now = ctx.currentTime + delay;
  const osc = ctx.createOscillator();
  const gain = ctx.createGain();
  osc.type = type;
  osc.frequency.setValueAtTime(freqStart, now);
  osc.frequency.exponentialRampToValueAtTime(Math.max(40, freqEnd), now + duration);
  gain.gain.setValueAtTime(0.0001, now);
  gain.gain.linearRampToValueAtTime(gainPeak, now + 0.008);
  gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);
  osc.connect(gain);
  gain.connect(ctx.destination);
  osc.start(now);
  osc.stop(now + duration + 0.015);
}

export function playCrowSfx(kind: CrowSfxKind, enabled = true, volume = 0.7): void {
  if (!enabled) return;
  const ctx = getCtx();
  if (!ctx) return;
  const v = Math.max(0.05, Math.min(1, volume)) * 0.08;

  switch (kind) {
    case 'hover':
      playTone(ctx, 880, 960, 0.028, 'sine', v * 0.35);
      break;
    case 'click':
      playTone(ctx, 680, 420, 0.048, 'triangle', v * 0.85);
      break;
    case 'tab':
      playTone(ctx, 520, 760, 0.055, 'sine', v * 0.7);
      playTone(ctx, 780, 920, 0.05, 'triangle', v * 0.45, 0.032);
      break;
    case 'toggleOn':
      playTone(ctx, 480, 720, 0.06, 'triangle', v * 0.85);
      playTone(ctx, 720, 1080, 0.085, 'sine', v * 0.75, 0.045);
      break;
    case 'toggleOff':
      playTone(ctx, 640, 420, 0.06, 'triangle', v * 0.75);
      playTone(ctx, 420, 290, 0.08, 'sine', v * 0.55, 0.04);
      break;
    case 'chime':
      playTone(ctx, 440, 880, 0.07, 'sawtooth', v * 0.42);
      playTone(ctx, 660, 1320, 0.1, 'sine', v * 0.65, 0.045);
      playTone(ctx, 990, 1480, 0.09, 'triangle', v * 0.48, 0.09);
      break;
    case 'boot':
      playTone(ctx, 220, 440, 0.18, 'sine', v * 0.65);
      playTone(ctx, 330, 660, 0.22, 'triangle', v * 0.55, 0.09);
      playTone(ctx, 550, 880, 0.26, 'sine', v * 0.6, 0.19);
      break;
    case 'connect':
      playTone(ctx, 523, 659, 0.09, 'sine', v * 0.75);
      playTone(ctx, 659, 784, 0.1, 'sine', v * 0.75, 0.07);
      playTone(ctx, 784, 1046, 0.16, 'triangle', v * 0.65, 0.14);
      break;
    case 'disconnect':
      playTone(ctx, 440, 330, 0.12, 'sawtooth', v * 0.4);
      playTone(ctx, 330, 220, 0.18, 'triangle', v * 0.6, 0.1);
      break;
    case 'worldCreate':
      playTone(ctx, 392, 523, 0.09, 'triangle', v * 0.7);
      playTone(ctx, 523, 659, 0.1, 'sine', v * 0.7, 0.065);
      playTone(ctx, 659, 1046, 0.18, 'sine', v * 0.75, 0.13);
      break;
    case 'ping':
      playTone(ctx, 980, 1180, 0.055, 'sine', v * 0.45);
      break;
    case 'error':
      playTone(ctx, 260, 180, 0.12, 'sawtooth', v * 0.55);
      playTone(ctx, 210, 150, 0.12, 'sawtooth', v * 0.45, 0.085);
      break;
  }
}

export function speakCrowVoice(text: string, enabled = true, pitch = 0.92, rate = 1.04): void {
  if (!enabled || typeof window === 'undefined' || !('speechSynthesis' in window)) return;
  try {
    const synth = window.speechSynthesis;
    synth.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.volume = 0.78;
    utter.pitch = pitch;
    utter.rate = rate;
    const voices = synth.getVoices();
    const preferred =
      voices.find((v) => /en/i.test(v.lang) && /(google|aria|zira|david|daniel|samantha|neural)/i.test(v.name)) ||
      voices.find((v) => /en/i.test(v.lang));
    if (preferred) utter.voice = preferred;
    synth.speak(utter);
  } catch {
    // Ignore restricted speech environments
  }
}

export function stopCrowVoice(): void {
  try {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
  } catch {
    // Ignore
  }
}
