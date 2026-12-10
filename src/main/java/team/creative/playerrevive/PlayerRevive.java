package team.creative.playerrevive;

import java.util.Collection;
import java.util.function.Supplier;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.options.EntitySelectorOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import team.creative.creativecore.common.config.holder.CreativeConfigRegistry;
import team.creative.creativecore.common.network.CreativeNetwork;
import team.creative.playerrevive.cap.Bleeding;
import team.creative.playerrevive.client.PlayerReviveClient;
import team.creative.playerrevive.packet.GiveUpPacket;
import team.creative.playerrevive.packet.HelperPacket;
import team.creative.playerrevive.packet.ReviveUpdatePacket;
import team.creative.playerrevive.packet.StartSelfRevivePacket;
import team.creative.playerrevive.server.PlayerReviveServer;
import team.creative.playerrevive.server.ReviveEventServer;

@Mod(PlayerRevive.MODID)
public class PlayerRevive {
    
    public static final Logger LOGGER = LogManager.getLogger(PlayerRevive.MODID);
    public static final String MODID = "playerrevive";
    public static PlayerReviveConfig CONFIG;
    public static final CreativeNetwork NETWORK = new CreativeNetwork(1, LOGGER, Identifier.tryBuild(PlayerRevive.MODID, "main"));
    
    public static final Identifier BLEEDING_NAME = Identifier.tryBuild(MODID, "bleeding");
    public static final ResourceKey<DamageType> BLED_TO_DEATH = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.tryBuild(MODID, "bled_to_death"));
    
    public static final SoundEvent DEATH_SOUND = SoundEvent.createVariableRangeEvent(Identifier.tryBuild(MODID, "death"));
    public static final SoundEvent REVIVED_SOUND = SoundEvent.createVariableRangeEvent(Identifier.tryBuild(MODID, "revived"));
    
    public static ReviveEventServer EVENT_SERVER;
    
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);
    
    public static final Supplier<AttachmentType<Bleeding>> BLEEDING = ATTACHMENT_TYPES.register(BLEEDING_NAME.getPath(), () -> AttachmentType.serializable(() -> new Bleeding())
            .build());
    
    public void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, x -> {
            x.register(Identifier.tryBuild(MODID, "death"), DEATH_SOUND);
            x.register(Identifier.tryBuild(MODID, "revived"), REVIVED_SOUND);
        });
    }
    
    public PlayerRevive(IEventBus bus) {
        if (FMLLoader.getCurrent().getDist() == Dist.CLIENT)
            bus.addListener(PlayerReviveClient::init);
        bus.addListener(this::init);
        bus.addListener(this::register);
        NeoForge.EVENT_BUS.addListener(this::serverStarting);
        ATTACHMENT_TYPES.register(bus);
    }
    
    private void init(final FMLCommonSetupEvent event) {
        NETWORK.registerType(ReviveUpdatePacket.class, ReviveUpdatePacket::new);
        NETWORK.registerType(HelperPacket.class, HelperPacket::new);
        NETWORK.registerType(GiveUpPacket.class, GiveUpPacket::new);
        NETWORK.registerType(StartSelfRevivePacket.class, StartSelfRevivePacket::new);
        
        CreativeConfigRegistry.ROOT.registerValue(MODID, CONFIG = new PlayerReviveConfig());
        NeoForge.EVENT_BUS.register(EVENT_SERVER = new ReviveEventServer());
        
        EntitySelectorOptions.register("bleeding", x -> {
            boolean value = x.getReader().readBoolean();
            x.addPredicate(entity -> {
                var entityValue = false;
                if (entity instanceof Player p) {
                    var bleeding = PlayerReviveServer.getBleeding(p);
                    entityValue = bleeding.isBleeding();
                }
                return entityValue == value;
            });
        }, x -> true, Component.translatable("argument.entity.options.bleeding.description"));
    }
    
    private void serverStarting(final RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("revive").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.argument("players",
            EntityArgument.players()).executes(x -> {
                Collection<ServerPlayer> players = EntityArgument.getPlayers(x, "players");
                for (ServerPlayer player : players)
                    if (PlayerReviveServer.getBleeding(player).isBleeding())
                        PlayerReviveServer.revive(player);
                return 0;
            })));
    }
    
}
