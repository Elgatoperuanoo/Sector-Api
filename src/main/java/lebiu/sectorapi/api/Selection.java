package lebiu.sectorapi.api;

import net.minecraft.util.math.BlockPos;

public class Selection {
    private final BlockPos pos1;
    private final BlockPos pos2;

    public Selection(BlockPos pos1, BlockPos pos2) {
        this.pos1 = pos1;
        this.pos2 = pos2;
    }

    public BlockPos getPos1() {
        return pos1;
    }

    public BlockPos getPos2() {
        return pos2;
    }

    public BlockPos getMinimumPoint() {
        return new BlockPos(
                Math.min(pos1.getX(), pos2.getX()),
                Math.min(pos1.getY(), pos2.getY()),
                Math.min(pos1.getZ(), pos2.getZ())
        );
    }

    public BlockPos getMaximumPoint() {
        return new BlockPos(
                Math.max(pos1.getX(), pos2.getX()),
                Math.max(pos1.getY(), pos2.getY()),
                Math.max(pos1.getZ(), pos2.getZ())
        );
    }

    public long getVolume() {
        BlockPos min = getMinimumPoint();
        BlockPos max = getMaximumPoint();
        long dx = (long) max.getX() - min.getX() + 1L;
        long dy = (long) max.getY() - min.getY() + 1L;
        long dz = (long) max.getZ() - min.getZ() + 1L;
        return dx * dy * dz;
    }

    public boolean contains(BlockPos pos) {
        BlockPos min = getMinimumPoint();
        BlockPos max = getMaximumPoint();
        return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }
}