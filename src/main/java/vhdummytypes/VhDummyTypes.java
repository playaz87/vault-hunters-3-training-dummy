package vhdummytypes;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(VhDummyTypes.MOD_ID)
public class VhDummyTypes {
    public static final String MOD_ID = "vhdummytypes";

    public VhDummyTypes() {
        Network.register();
        MinecraftForge.EVENT_BUS.register(DummyEvents.class);
    }
}
