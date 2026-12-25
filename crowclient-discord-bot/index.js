require('dotenv').config();
const {
  AttachmentBuilder,
  ChannelType,
  Client,
  EmbedBuilder,
  GatewayIntentBits,
  PermissionsBitField,
} = require('discord.js');
const config = require('./config.json');

let buildWelcomeCard = null;
try {
  ({ buildWelcomeCard } = require('./welcomeCard'));
} catch {
  console.warn('[WARN] @napi-rs/canvas not loaded — welcome messages will use rich embeds only.');
}

const client = new Client({
  intents: [
    GatewayIntentBits.Guilds,
    GatewayIntentBits.GuildMembers,
    GatewayIntentBits.GuildMessages,
    GatewayIntentBits.MessageContent,
  ],
});

const ACCENT = parseInt(config.accentColor.replace('#', ''), 16);

async function sendWelcome(member, targetChannel) {
  const guild = member.guild;
  const ch =
    targetChannel ||
    guild.channels.cache.find((c) => c.type === ChannelType.GuildText && c.name === config.welcomeChannelName) ||
    guild.systemChannel;
  if (!ch) return;

  const rulesCh = guild.channels.cache.find((c) => c.name === config.rulesChannelName);
  const dlCh = guild.channels.cache.find((c) => c.name === config.downloadsChannelName);
  const genCh = guild.channels.cache.find((c) => c.name === config.generalChannelName);

  const embed = new EmbedBuilder()
    .setColor(ACCENT)
    .setTitle(`Welcome to ${config.brandName}, ${member.user.username}!`)
    .setDescription(
      [
        `Glad to have you here — you are member **#${guild.memberCount}**.`,
        '',
        rulesCh ? `• Read the rules in ${rulesCh}` : '• Check out the server rules',
        dlCh ? `• Grab builds & mods in ${dlCh}` : '• Check out the downloads channel',
        genCh ? `• Say hi in ${genCh}` : '• Hop into general chat',
      ].join('\n'),
    )
    .setThumbnail(member.user.displayAvatarURL({ size: 256 }))
    .setFooter({ text: `${config.brandName} · ${guild.name}` })
    .setTimestamp();

  const payload = { content: `Welcome <@${member.id}>!`, embeds: [embed] };

  if (buildWelcomeCard) {
    try {
      const buf = await buildWelcomeCard(member, config.brandName);
      const attachment = new AttachmentBuilder(buf, { name: 'welcome.png' });
      embed.setImage('attachment://welcome.png');
      payload.files = [attachment];
    } catch (err) {
      console.warn('[WARN] Could not generate welcome banner:', err.message);
    }
  }

  await ch.send(payload);
}

client.once('ready', () => {
  console.log(`Logged in as ${client.user.tag} — managing ${config.brandName}!`);
  client.user.setActivity(`${config.brandName} · /setup-server`);
});

// Auto welcome message + optional auto-role
client.on('guildMemberAdd', async (member) => {
  try {
    const roleName = (process.env.AUTO_ROLE_NAME || '').trim();
    if (roleName) {
      const role = member.guild.roles.cache.find((r) => r.name.toLowerCase() === roleName.toLowerCase());
      if (role && member.guild.members.me.permissions.has(PermissionsBitField.Flags.ManageRoles)) {
        await member.roles.add(role).catch(() => {});
      }
    }
    await sendWelcome(member);
  } catch (err) {
    console.error('[Welcome error]', err);
  }
});

// Simple anti-invite spam filter for non-staff
client.on('messageCreate', async (msg) => {
  if (!config.blockInviteLinks || msg.author.bot || !msg.guild) return;
  if (msg.member?.permissions.has(PermissionsBitField.Flags.ManageMessages)) return;
  if (/(discord\.gg|discord\.com\/invite)\/[a-z0-9-]+/i.test(msg.content)) {
    await msg.delete().catch(() => {});
    const warn = await msg.channel.send({
      embeds: [
        new EmbedBuilder()
          .setColor(0xbe3450)
          .setDescription(`<@${msg.author.id}>, Discord invite links are not allowed here.`),
      ],
    });
    setTimeout(() => warn.delete().catch(() => {}), 5000);
  }
});

// Slash command handler
client.on('interactionCreate', async (interaction) => {
  if (!interaction.isChatInputCommand()) return;
  const { commandName, guild } = interaction;

  try {
    if (commandName === 'setup-server') {
      await interaction.deferReply({ ephemeral: true });
      let createdCategories = 0;
      let createdChannels = 0;

      for (const catCfg of config.categories) {
        let category = guild.channels.cache.find(
          (c) => c.type === ChannelType.GuildCategory && c.name === catCfg.name,
        );
        if (!category) {
          category = await guild.channels.create({
            name: catCfg.name,
            type: ChannelType.GuildCategory,
          });
          createdCategories++;
        }

        for (const chCfg of catCfg.channels) {
          const isVoice = chCfg.type === 'voice';
          const targetType = isVoice ? ChannelType.GuildVoice : ChannelType.GuildText;
          const exists = guild.channels.cache.find(
            (c) => c.type === targetType && c.name === chCfg.name && c.parentId === category.id,
          );
          if (exists) continue;

          const permissionOverwrites = chCfg.locked
            ? [
                {
                  id: guild.roles.everyone.id,
                  deny: [PermissionsBitField.Flags.SendMessages, PermissionsBitField.Flags.AddReactions],
                  allow: [PermissionsBitField.Flags.ViewChannel, PermissionsBitField.Flags.ReadMessageHistory],
                },
              ]
            : [];

          await guild.channels.create({
            name: chCfg.name,
            type: targetType,
            parent: category.id,
            topic: !isVoice ? chCfg.topic : undefined,
            userLimit: isVoice ? chCfg.userLimit || 0 : undefined,
            permissionOverwrites,
          });
          createdChannels++;
        }
      }

      const embed = new EmbedBuilder()
        .setColor(ACCENT)
        .setTitle('Server layout ready!')
        .setDescription(
          `Created **${createdCategories}** new categories and **${createdChannels}** styled channels.\nRead-only channels are automatically locked for regular members.`,
        )
        .setTimestamp();
      return interaction.editReply({ embeds: [embed] });
    }

    if (commandName === 'lock' || commandName === 'unlock') {
      const ch = interaction.options.getChannel('channel') || interaction.channel;
      const locking = commandName === 'lock';
      await ch.permissionOverwrites.edit(guild.roles.everyone, {
        SendMessages: locking ? false : null,
      });
      const embed = new EmbedBuilder()
        .setColor(locking ? 0xbe3450 : 0x1ea86c)
        .setDescription(
          locking
            ? `**${ch}** has been locked.`
            : `**${ch}** has been unlocked. Members can chat again.`,
        );
      return interaction.reply({ embeds: [embed] });
    }

    if (commandName === 'slowmode') {
      const secs = interaction.options.getInteger('seconds');
      await interaction.channel.setRateLimitPerUser(secs);
      return interaction.reply({
        embeds: [
          new EmbedBuilder()
            .setColor(ACCENT)
            .setDescription(secs === 0 ? 'Slowmode disabled.' : `Slowmode set to **${secs}s**.`),
        ],
      });
    }

    if (commandName === 'clear') {
      const amount = interaction.options.getInteger('amount');
      const deleted = await interaction.channel.bulkDelete(amount, true);
      return interaction.reply({
        ephemeral: true,
        embeds: [new EmbedBuilder().setColor(ACCENT).setDescription(`Deleted **${deleted.size}** messages.`)],
      });
    }

    if (commandName === 'announce') {
      const title = interaction.options.getString('title');
      const message = interaction.options.getString('message');
      const ch = interaction.options.getChannel('channel') || interaction.channel;
      const embed = new EmbedBuilder()
        .setColor(ACCENT)
        .setTitle(title)
        .setDescription(message)
        .setFooter({ text: `${config.brandName} · Announcement` })
        .setTimestamp();
      await ch.send({ embeds: [embed] });
      return interaction.reply({
        ephemeral: true,
        embeds: [new EmbedBuilder().setColor(0x1ea86c).setDescription(`Announcement posted in ${ch}.`)],
      });
    }

    if (commandName === 'kick') {
      const user = interaction.options.getUser('user');
      const reason = interaction.options.getString('reason') || 'No reason provided';
      const member = await guild.members.fetch(user.id);
      await member.kick(reason);
      return interaction.reply({
        embeds: [new EmbedBuilder().setColor(0xbe3450).setDescription(`Kicked **${user.tag}** · ${reason}`)],
      });
    }

    if (commandName === 'ban') {
      const user = interaction.options.getUser('user');
      const reason = interaction.options.getString('reason') || 'No reason provided';
      await guild.members.ban(user.id, { reason });
      return interaction.reply({
        embeds: [new EmbedBuilder().setColor(0xbe3450).setDescription(`Banned **${user.tag}** · ${reason}`)],
      });
    }

    if (commandName === 'timeout') {
      const user = interaction.options.getUser('user');
      const minutes = interaction.options.getInteger('minutes');
      const reason = interaction.options.getString('reason') || 'No reason provided';
      const member = await guild.members.fetch(user.id);
      await member.timeout(minutes * 60 * 1000, reason);
      return interaction.reply({
        embeds: [
          new EmbedBuilder()
            .setColor(0xf59e0b)
            .setDescription(`Timed out **${user.tag}** for **${minutes}m** · ${reason}`),
        ],
      });
    }

    if (commandName === 'welcome-test') {
      await sendWelcome(interaction.member, interaction.channel);
      return interaction.reply({ ephemeral: true, content: 'Welcome preview sent!' });
    }
  } catch (err) {
    console.error(`[Command error: ${commandName}]`, err);
    const msg = { ephemeral: true, content: `Something went wrong: ${err.message}` };
    if (interaction.deferred || interaction.replied) return interaction.editReply(msg);
    return interaction.reply(msg);
  }
});

if (!process.env.DISCORD_TOKEN || process.env.DISCORD_TOKEN.includes('YOUR_BOT_TOKEN')) {
  console.error('[ERROR] Copy .env.example to .env and paste your DISCORD_TOKEN and CLIENT_ID first.');
  process.exit(1);
}

client.login(process.env.DISCORD_TOKEN);
