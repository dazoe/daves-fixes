package net.dakers.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Supplier;

@Mixin(PlayerSpawnFinder.class)
abstract class PlayerSpawnFinderMixin {
	@Final
	@Shadow
	private final ServerLevel level;
	@Final
	@Shadow
	private final BlockPos spawnSuggestion;
	@Final
	@Shadow
	private final int radius;
	@Final
	@Shadow
	private final int candidateCount;
	@Final
	@Shadow
	private final int coprime;
	@Final
	@Shadow
	private final int offset;
	@Shadow
	private int nextCandidateIndex;

	private PlayerSpawnFinderMixin(ServerLevel level, BlockPos spawnSuggestion, int radius, int candidateCount, int coprime, int offset) {
		this.level = level;
		this.spawnSuggestion = spawnSuggestion;
		this.radius = radius;
		this.candidateCount = candidateCount;
		this.coprime = coprime;
		this.offset = offset;
	}

	@Unique
	private int areai;
	@Unique
	private int area2i;
	@Unique
	private int myOffset;

	@Inject(at=@At("TAIL"), method = "<init>")
	private void onCreate(ServerLevel serverLevel, BlockPos blockPos, int i, CallbackInfo ci) {
		long area = ((long)this.radius * 2 + 1);
		this.areai = (int)area;
		long area2 = area * area;
		this.area2i = area2 > 2147483647L ? Integer.MAX_VALUE : (int)area2;
		this.myOffset = RandomSource.create().nextInt(this.area2i);
	}

	/**
	 * @author Dave Akers
	 * @reason Fix for the spawn radius bug. MC-302446
	 */
	@Overwrite
	private void scheduleNext() {
		int i = this.nextCandidateIndex++;
		if (i < this.candidateCount) {
			int j = (this.myOffset + this.coprime * i) % this.area2i;
			int k = j % this.areai;
			int l = j / this.areai;
			int m = this.spawnSuggestion.getX() + k - this.radius;
			int n = this.spawnSuggestion.getZ() + l - this.radius;
			this.scheduleCandidate(m, n, i, () -> {
				BlockPos blockPos = getOverworldRespawnPos(this.level, m, n);
				return blockPos != null && noCollisionNoLiquid(this.level, blockPos) ? Optional.of(Vec3.atBottomCenterOf(blockPos)) : Optional.empty();
			});
		} else {
			this.scheduleCandidate(this.spawnSuggestion.getX(), this.spawnSuggestion.getZ(), i, () -> Optional.of(fixupSpawnHeight(this.level, this.spawnSuggestion)));
		}
	}

	@Shadow
	private static Vec3 fixupSpawnHeight(CollisionGetter collisionGetter, BlockPos blockPos) {
		return null;
	}

	@Shadow
	private void scheduleCandidate(int i, int j, int k, Supplier<Optional<Vec3>> supplier) {}

	@Shadow
	private static boolean noCollisionNoLiquid(CollisionGetter collisionGetter, BlockPos blockPos) {
		return false;
	}

	@Shadow
	protected static BlockPos getOverworldRespawnPos(ServerLevel serverLevel, int i, int j) {
		return null;
	}
}
