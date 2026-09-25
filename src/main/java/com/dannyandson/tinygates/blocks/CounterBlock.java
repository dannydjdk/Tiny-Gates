package com.dannyandson.tinygates.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class CounterBlock extends AbstractGateBlock {

    public CounterBlock(Properties props) {
        super(props);
    }

    @Override
    protected AbstractGateBlockEntity newAbstractGateBlockEntity(BlockPos pos, BlockState state) {
        return new CounterBlockEntity(pos, state);
    }

    @Override
    public boolean canConnectRedstone(Side side) {
        return side!=Side.TOP && side!=Side.BOTTOM;
    }
}
