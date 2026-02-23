package mods.Hileb.amongthepublic;

import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Reference.MOD_ID, name = Reference.MOD_NAME, version = Reference.VERSION)
public class AmongThePublic {

    public static final Logger LOGGER = LogManager.getLogger(Reference.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CapabilityManager.INSTANCE.register(CapabilityAttackerRecord.IAttackRecordHolder.class, new CapabilityAttackerRecord.Storage(), CapabilityAttackerRecord.IAttackRecordHolder.Implementation::new);
    }

    public static long getMaxAvailableTime(){
        return 0;
    }

    @Config(modid = Reference.MOD_ID)
    public static class ATPConfig{
        public static long maxAvailableTime = 600;
    }
}
