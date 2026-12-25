const { createCanvas, loadImage } = require('@napi-rs/canvas');

/**
 * Generates a sleek 1100x400 matte-obsidian + cobalt welcome banner PNG
 * with the joining member's avatar, username, and server member count.
 */
async function buildWelcomeCard(member, brandName = 'CROW CLIENT') {
  const width = 1100;
  const height = 400;
  const canvas = createCanvas(width, height);
  const ctx = canvas.getContext('2d');

  // Dark obsidian gradient background
  const bg = ctx.createLinearGradient(0, 0, width, height);
  bg.addColorStop(0, '#040508');
  bg.addColorStop(0.5, '#091120');
  bg.addColorStop(1, '#04060B');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, width, height);

  // Subtle cobalt radial glow
  const glow = ctx.createRadialGradient(width * 0.22, height * 0.5, 20, width * 0.22, height * 0.5, 360);
  glow.addColorStop(0, 'rgba(37, 116, 217, 0.42)');
  glow.addColorStop(1, 'rgba(37, 116, 217, 0)');
  ctx.fillStyle = glow;
  ctx.fillRect(0, 0, width, height);

  // Subtle grid lines
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.035)';
  ctx.lineWidth = 1;
  for (let x = 0; x < width; x += 50) {
    ctx.beginPath();
    ctx.moveTo(x, 0);
    ctx.lineTo(x, height);
    ctx.stroke();
  }
  for (let y = 0; y < height; y += 50) {
    ctx.beginPath();
    ctx.moveTo(0, y);
    ctx.lineTo(width, y);
    ctx.stroke();
  }

  // Rounded inner card frame
  ctx.strokeStyle = 'rgba(109, 180, 255, 0.35)';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.roundRect(24, 24, width - 48, height - 48, 26);
  ctx.stroke();

  // Member avatar circle
  const avatarX = 185;
  const avatarY = height / 2;
  const avatarR = 96;

  try {
    const avatarUrl = member.user.displayAvatarURL({ extension: 'png', size: 256 });
    const avatar = await loadImage(avatarUrl);
    ctx.save();
    ctx.beginPath();
    ctx.arc(avatarX, avatarY, avatarR, 0, Math.PI * 2);
    ctx.closePath();
    ctx.clip();
    ctx.drawImage(avatar, avatarX - avatarR, avatarY - avatarR, avatarR * 2, avatarR * 2);
    ctx.restore();
  } catch {
    ctx.fillStyle = '#182438';
    ctx.beginPath();
    ctx.arc(avatarX, avatarY, avatarR, 0, Math.PI * 2);
    ctx.fill();
  }

  // Avatar cobalt ring
  ctx.strokeStyle = '#6DB4FF';
  ctx.lineWidth = 6;
  ctx.beginPath();
  ctx.arc(avatarX, avatarY, avatarR + 4, 0, Math.PI * 2);
  ctx.stroke();

  // Typography
  ctx.fillStyle = '#6DB4FF';
  ctx.font = '700 22px sans-serif';
  ctx.fillText(`WELCOME TO ${brandName.toUpperCase()}`, 330, 148);

  const displayName = member.user.username.length > 20
    ? `${member.user.username.slice(0, 19)}…`
    : member.user.username;
  ctx.fillStyle = '#FFFFFF';
  ctx.font = '800 58px sans-serif';
  ctx.fillText(displayName, 330, 218);

  ctx.fillStyle = '#A3ACB9';
  ctx.font = '500 24px sans-serif';
  ctx.fillText(`Member #${member.guild.memberCount}  ·  Read the rules & enjoy!`, 330, 266);

  return canvas.toBuffer('image/png');
}

module.exports = { buildWelcomeCard };
