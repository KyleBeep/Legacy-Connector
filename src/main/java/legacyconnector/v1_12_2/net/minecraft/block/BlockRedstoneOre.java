package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 redstone ore: glows and sparkles when touched, and goes dark again at a random tick. */
public class BlockRedstoneOre extends Block {
    private final boolean isOn;

    public BlockRedstoneOre(boolean isOn) {
        super(Material.ROCK);
        if (isOn) setTickRandomly(true);
        this.isOn = isOn;
    }

    @Override
    public int tickRate(World world) {
        return 30;
    }

    @Override
    public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
        activate(world, pos);
        super.onBlockClicked(world, pos, player);
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        activate(world, pos);
        super.onEntityWalk(world, pos, entity);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY,
            float hitZ) {
        activate(world, pos);
        return super.onBlockActivated(world, pos, state, player, hand, facing, hitX, hitY, hitZ);
    }

    private void activate(World world, BlockPos pos) {
        spawnParticles(world, pos);
        if (this == Blocks.REDSTONE_ORE) world.setBlockState(pos, Blocks.LIT_REDSTONE_ORE.getDefaultState());
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (this == Blocks.LIT_REDSTONE_ORE) world.setBlockState(pos, Blocks.REDSTONE_ORE.getDefaultState());
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.REDSTONE;
    }

    @Override
    public int quantityDroppedWithBonus(int fortune, Random random) {
        return quantityDropped(random) + random.nextInt(fortune + 1);
    }

    @Override
    public int quantityDropped(Random random) {
        return 4 + random.nextInt(2);
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return getItemDropped(state, RANDOM, fortune) != Item.getItemFromBlock(this) ? 1 + RANDOM.nextInt(5) : 0;
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (isOn) spawnParticles(world, pos);
    }

    /** A spark on each side no full block covers. */
    private void spawnParticles(World world, BlockPos pos) {
        Random random = world.rand;
        for (int side = 0; side < 6; side++) {
            double x = pos.getX() + random.nextFloat();
            double y = pos.getY() + random.nextFloat();
            double z = pos.getZ() + random.nextFloat();
            if (side == 0 && !world.getBlockState(pos.up()).isOpaqueCube()) y = pos.getY() + 0.0625D + 1.0D;
            if (side == 1 && !world.getBlockState(pos.down()).isOpaqueCube()) y = pos.getY() - 0.0625D;
            if (side == 2 && !world.getBlockState(pos.south()).isOpaqueCube()) z = pos.getZ() + 0.0625D + 1.0D;
            if (side == 3 && !world.getBlockState(pos.north()).isOpaqueCube()) z = pos.getZ() - 0.0625D;
            if (side == 4 && !world.getBlockState(pos.east()).isOpaqueCube()) x = pos.getX() + 0.0625D + 1.0D;
            if (side == 5 && !world.getBlockState(pos.west()).isOpaqueCube()) x = pos.getX() - 0.0625D;
            if (x < pos.getX() || x > pos.getX() + 1 || y < 0.0D || y > pos.getY() + 1 || z < pos.getZ() || z > pos.getZ() + 1) {
                world.spawnParticle(EnumParticleTypes.REDSTONE, x, y, z, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return new ItemStack(Blocks.REDSTONE_ORE);
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(Item.getItemFromBlock(Blocks.REDSTONE_ORE), 1, damageDropped(state));
    }
}
