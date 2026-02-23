package mods.Hileb.amongthepublic;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.checkerframework.checker.units.qual.C;

import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.UUID;

@Mod.EventBusSubscriber
public class CapabilityAttackerRecord {

    @CapabilityInject(IAttackRecordHolder.class)
    public static Capability<IAttackRecordHolder> CAPABILITY = null;

    public static class SpecialDamageSource extends EntityDamageSource {
        public SpecialDamageSource(EntityLivingBase player) {
            super("mob", player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityUpdate(LivingHurtEvent event) {
        var hurter = event.getEntityLiving();
        if (!hurter.world.isRemote
                && !(event.getSource() instanceof SpecialDamageSource)
                && event.getSource().getTrueSource() instanceof EntityLivingBase attacker
                && hurter.hasCapability(CAPABILITY,null)) {
            if (attacker instanceof EntityPlayer entityPlayer) {
                IAttackRecordHolder hurterCap = hurter.getCapability(CAPABILITY,null);
                hurterCap.getAttackers().addRecord(hurter.world.getTotalWorldTime(), entityPlayer.getUniqueID());
            }

            if (hurter instanceof EntityPlayer entityPlayer) {
                if (attacker.hasCapability(CAPABILITY,null)) {
                    IAttackRecordHolder attackerCap = attacker.getCapability(CAPABILITY, null);
                    List<IAttackRecordHolder.AttackRecordElement> attackerHurter = attackerCap.getAttackers().getAvailableRecordsAndCleanup(attacker.world.getTotalWorldTime(), AmongThePublic.getMaxAvailableTime());
                    for(IAttackRecordHolder.AttackRecordElement element : attackerHurter) {
                        if (entityPlayer.getUniqueID().equals(element.attacker())) {
                            DamageSource newDamageSource = new SpecialDamageSource(attacker);
                            LinkedList<EntityPlayer> players = new LinkedList<>();
                            for (IAttackRecordHolder.AttackRecordElement element1 : attackerHurter) {
                                EntityPlayer player = hurter.world.getPlayerEntityByUUID(element1.attacker());
                                if (player != null) {
                                    players.add(player);
                                }
                            }
                            float amount = event.getAmount() / players.size();
                            for(EntityPlayer player : players) {
                                player.attackEntityFrom(newDamageSource, amount);
                            }
                            event.setCanceled(true);
                            return;
                        }
                    }
                }
            }
        }
    }

    public static class Storage implements Capability.IStorage<IAttackRecordHolder> {
        @javax.annotation.Nullable
        @Override
        public NBTBase writeNBT(Capability<IAttackRecordHolder> capability, IAttackRecordHolder iAttackRecordHolder, EnumFacing enumFacing) {
            NBTTagList nbtBases = new NBTTagList();
            for(IAttackRecordHolder.AttackRecordElement element : iAttackRecordHolder.getAttackers().getList()) {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setLong("time", element.time());
                nbtTagCompound.setUniqueId("id", element.attacker());
                nbtBases.appendTag(nbtBases);
            }
            return nbtBases;
        }

        @Override
        public void readNBT(Capability<IAttackRecordHolder> capability, IAttackRecordHolder iAttackRecordHolder, EnumFacing enumFacing, NBTBase nbtBase) {
            NBTTagList nbtTagList = (NBTTagList) nbtBase;
            for(NBTBase nbtBase1 : nbtTagList) {
                NBTTagCompound nbtTagCompound = (NBTTagCompound) nbtBase1;
                iAttackRecordHolder.getAttackers().addRecord(nbtTagCompound.getLong("time"), nbtTagCompound.getUniqueId("id"));
            }
        }
    }

    public static class ProviderEntity implements ICapabilitySerializable<NBTTagCompound>
    {
        private final IAttackRecordHolder instance = new IAttackRecordHolder.Implementation();
        private final Capability.IStorage<IAttackRecordHolder> storage = CAPABILITY.getStorage();

        @Override
        public boolean hasCapability(Capability<?> capability, EnumFacing facing)
        {
            return CAPABILITY.equals(capability);
        }

        @Override
        public <T> T getCapability(Capability<T> capability, EnumFacing facing)
        {
            if (CAPABILITY.equals(capability))
            {
                return CAPABILITY.cast(instance);
            }
            return null;
        }

        @Override
        public NBTTagCompound serializeNBT()
        {
            NBTTagCompound compound = new NBTTagCompound();
            compound.setTag("IAttackRecordHolder", storage.writeNBT(CAPABILITY, instance, null));
            return compound;
        }

        @Override
        public void deserializeNBT(NBTTagCompound compound)
        {
            NBTTagCompound compound1 = compound.getCompoundTag("IAttackRecordHolder");
            storage.readNBT(CAPABILITY, instance, null, compound1);
        }
    }

    public interface IAttackRecordHolder {
        AttackRecordList getAttackers();

        class Implementation implements IAttackRecordHolder {
            private final AttackRecordList list = new AttackRecordList();

            @Override
            public AttackRecordList getAttackers() {
                return list;
            }
        }

        record AttackRecordElement(long time, UUID attacker) {

            public EntityPlayer getAttacker(Entity entity) {
                if (entity.world != null && !entity.world.isRemote) {
                    return entity.world.getPlayerEntityByUUID(attacker);
                } else return null;
            }
        }

        class AttackRecordList {
            private LinkedList<AttackRecordElement> list = new LinkedList<>();

            public void addRecord(long time, UUID attacker) {
                list.add(new AttackRecordElement(time, attacker));
            }

            public void cleanRecords(long currentTime, long maxAvailableTime) {
                ListIterator<AttackRecordElement> iterator = list.listIterator();
                while (iterator.hasNext()) {
                    if (currentTime > maxAvailableTime + iterator.next().time()) {
                        iterator.remove();
                    }
                }
            }

            public List<AttackRecordElement> getAvailableRecordsAndCleanup(long currentTime, long maxAvailableTime) {
                ListIterator<AttackRecordElement> iterator = list.listIterator();
                LinkedList<AttackRecordElement> a = new LinkedList<>();
                AttackRecordElement element;
                while (iterator.hasNext()) {
                    element = iterator.next();
                    if (currentTime > maxAvailableTime + element.time()) {
                        iterator.remove();
                    } else a.add(element);
                }
                return a;
            }

            public LinkedList<AttackRecordElement> getList() {
                return list;
            }
        }
    }
}
