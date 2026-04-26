package com.example.hurricanemod.network;

import com.example.hurricanemod.HurricaneClientManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public class SyncHurricanePacket {
    public boolean active;
    public double x, y, z;
    public int phase;
    public double dx, dz;

    public SyncHurricanePacket(boolean active, double x, double y, double z, int phase, double dx, double dz) {
        this.active = active;
        this.x = x;
        this.y = y;
        this.z = z;
        this.phase = phase;
        this.dx = dx;
        this.dz = dz;
    }

    public SyncHurricanePacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.phase = buf.readInt();
        this.dx = buf.readDouble();
        this.dz = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeInt(phase);
        buf.writeDouble(dx);
        buf.writeDouble(dz);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            HurricaneClientManager.sync(active, new Vec3(x, y, z), phase, dx, dz);
        });
        ctx.get().setPacketHandled(true);
    }
}
