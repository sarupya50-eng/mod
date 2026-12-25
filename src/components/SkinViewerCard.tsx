import { useEffect, useRef } from 'react';

interface SkinViewerCardProps {
  username: string;
  accentHex: string;
  accentLight: string;
  profileName: string;
  onSwitchAccount: () => void;
  skinStyle: 'crow' | 'knight' | 'stealth' | 'cyber';
  onCycleSkin: () => void;
}

const SKIN_PALETTES = {
  crow: {
    skin: '#f0c8a8',
    skinShade: '#d8ab88',
    hair: '#192030',
    hoodie: '#101828',
    hoodieShade: '#090e18',
    pants: '#1e293b',
    shoes: '#0f172a',
    label: 'Crow Hoodie',
  },
  knight: {
    skin: '#e8bf9c',
    skinShade: '#cc9f7c',
    hair: '#2a2220',
    hoodie: '#475569',
    hoodieShade: '#334155',
    pants: '#1e293b',
    shoes: '#0f172a',
    label: 'Nether Armor',
  },
  stealth: {
    skin: '#dfb390',
    skinShade: '#c49674',
    hair: '#0f141e',
    hoodie: '#161b26',
    hoodieShade: '#0b0e14',
    pants: '#0f131b',
    shoes: '#06080d',
    label: 'Shadow Ops',
  },
  cyber: {
    skin: '#f2ccae',
    skinShade: '#d9ae8c',
    hair: '#222e46',
    hoodie: '#172542',
    hoodieShade: '#0e172c',
    pants: '#111827',
    shoes: '#1e293b',
    label: 'Vector Jacket',
  },
} as const;

export function SkinViewerCard({
  username,
  accentHex,
  accentLight,
  profileName,
  onSwitchAccount,
  skinStyle,
  onCycleSkin,
}: SkinViewerCardProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const pal = SKIN_PALETTES[skinStyle];

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);
    ctx.imageSmoothingEnabled = false;

    const s = 4.6;
    const ox = Math.round(w / 2);
    const oy = 18;

    const rect = (x: number, y: number, rw: number, rh: number, color: string) => {
      ctx.fillStyle = color;
      ctx.fillRect(Math.round(ox + x * s), Math.round(oy + y * s), Math.round(rw * s), Math.round(rh * s));
    };

    // Subtle ground contact shadow
    ctx.fillStyle = 'rgba(0,0,0,0.38)';
    ctx.beginPath();
    ctx.ellipse(ox, oy + 32.8 * s, 9.5 * s, 2.2 * s, 0, 0, Math.PI * 2);
    ctx.fill();

    // Cape peek behind body
    rect(-5.5, 8.2, 11, 16, accentHex);
    rect(-4.2, 11.0, 8.4, 1.4, accentLight);

    // Legs
    rect(-4, 20, 4, 10, pal.pants);
    rect(0, 20, 4, 10, '#162030');
    rect(-4, 27, 4, 3, pal.shoes);
    rect(0, 27, 4, 3, pal.shoes);
    rect(-4, 29, 4, 1, accentHex);
    rect(0, 29, 4, 1, accentLight);

    // Torso (front + subtle side bevel)
    rect(-4, 8, 8, 12, pal.hoodie);
    rect(-4, 8, 1.2, 12, pal.hoodieShade);
    rect(2.8, 8, 1.2, 12, pal.hoodieShade);
    // Accent zipper + crow stripe
    rect(-0.5, 8, 1, 12, accentLight);
    rect(-2.5, 11.5, 5, 1.3, accentHex);
    rect(-3.0, 17.5, 6, 1.4, pal.hoodieShade);

    // Arms
    rect(-8, 8, 4, 9, pal.hoodie);
    rect(-8, 8, 1, 9, pal.hoodieShade);
    rect(-8, 17, 4, 3, pal.skin);
    rect(-8, 16, 4, 1, accentHex);

    rect(4, 8, 4, 9, pal.hoodieShade);
    rect(4, 17, 4, 3, pal.skinShade);
    rect(4, 16, 4, 1, accentLight);

    // Head + hair + expressive eyes
    rect(-4, 0, 8, 8, pal.skin);
    rect(-4, 0, 1, 8, pal.skinShade);
    // Hair fringe
    rect(-4, 0, 8, 2.5, pal.hair);
    rect(-4, 2, 1.4, 2, pal.hair);
    rect(2.6, 2, 1.4, 2, pal.hair);
    // Headset / visor band accent
    rect(-4.3, 1.8, 8.6, 0.8, accentHex);
    // Eyes
    rect(-2.7, 3.8, 1.7, 1.4, '#f8fafc');
    rect(-1.8, 3.8, 0.8, 1.4, accentLight);
    rect(1.0, 3.8, 1.7, 1.4, '#f8fafc');
    rect(1.0, 3.8, 0.8, 1.4, accentLight);
    // Subtle smile
    rect(-1.2, 6.2, 2.4, 0.7, '#9c6c52');
  }, [accentHex, accentLight, pal]);

  return (
    <div className="w-full sm:w-[192px] rounded-[16px] bg-[#070b14]/82 border border-white/[0.16] p-3 flex flex-col items-center gap-2 shadow-[0_18px_46px_rgba(0,0,0,0.52)]">
      {/* Player name prominently ON TOP */}
      <div className="w-full flex flex-col items-center gap-0.5 pb-1.5 border-b border-white/[0.08]">
        <div className="flex items-center gap-1.5 max-w-full">
          <span className="w-2 h-2 rounded-full bg-[#34d399] shrink-0" />
          <span className="font-display font-bold text-[13.5px] text-white truncate">
            {username}
          </span>
        </div>
        <span className="text-[10px] font-mono text-[#8fa3bf] uppercase tracking-[0.06em]">
          {profileName} · {pal.label}
        </span>
      </div>

      {/* Rendered character skin canvas */}
      <button
        type="button"
        onClick={onCycleSkin}
        title="Click to preview next skin outfit"
        className="relative w-full h-[176px] rounded-[12px] flex items-center justify-center cursor-pointer group overflow-hidden"
        style={{
          background: `radial-gradient(circle at 50% 62%, ${accentHex}2a 0%, rgba(5,8,16,0.6) 72%)`,
        }}
      >
        <canvas
          ref={canvasRef}
          width={140}
          height={186}
          className="w-[126px] h-[168px] crow-float transition-transform duration-200 group-hover:scale-[1.04]"
        />
        <span className="absolute bottom-1.5 right-2 text-[9px] font-mono text-white/55 opacity-0 group-hover:opacity-100 transition-opacity">
          CLICK OUTFIT
        </span>
      </button>

      {/* Compact skin actions */}
      <div className="w-full grid grid-cols-2 gap-1.5">
        <button
          type="button"
          onClick={onCycleSkin}
          className="h-7 rounded-[8px] bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.12] text-[10.5px] font-semibold text-[#e2e8f0] cursor-pointer"
        >
          Outfit
        </button>
        <button
          type="button"
          onClick={onSwitchAccount}
          style={{ backgroundColor: `${accentHex}33`, borderColor: `${accentLight}66` }}
          className="h-7 rounded-[8px] border text-[10.5px] font-semibold text-white cursor-pointer"
        >
          Switch
        </button>
      </div>
    </div>
  );
}
