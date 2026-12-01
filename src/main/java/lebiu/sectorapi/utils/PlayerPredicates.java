package lebiu.sectorapi.utils;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Predicate;

public final class PlayerPredicates {
    private PlayerPredicates() {}

    public static Predicate<PlayerEntity> hasGameMode(GameMode mode) {
        return player -> {
            if (player instanceof ServerPlayerEntity sp) {
                return sp.interactionManager.getGameMode() == mode;
            }
            return player.isCreative() && mode == GameMode.CREATIVE
                    || player.isSpectator() && mode == GameMode.SPECTATOR;
        };
    }

    public static Predicate<PlayerEntity> isSurvival() {
        return hasGameMode(GameMode.SURVIVAL);
    }

    public static Predicate<PlayerEntity> isCreative() {
        return hasGameMode(GameMode.CREATIVE);
    }

    public static Predicate<PlayerEntity> isAdventure() {
        return hasGameMode(GameMode.ADVENTURE);
    }

    public static Predicate<PlayerEntity> isSpectator() {
        return PlayerEntity::isSpectator;
    }

    public static Predicate<PlayerEntity> isNotSpectator() {
        return player -> !player.isSpectator();
    }

    public static Predicate<PlayerEntity> hasPermissionLevel(int level) {
        return player -> player instanceof ServerPlayerEntity sp && sp.hasPermissionLevel(level);
    }

    public static Predicate<PlayerEntity> isOperator() {
        return hasPermissionLevel(2);
    }

    public static Predicate<PlayerEntity> hasName(String name) {
        return player -> player.getName().getString().equalsIgnoreCase(name);
    }

    public static Predicate<PlayerEntity> nameContains(String part) {
        String lower = part.toLowerCase(Locale.ROOT);
        return player -> player.getName().getString().toLowerCase(Locale.ROOT).contains(lower);
    }

    @SafeVarargs
    public static Predicate<PlayerEntity> and(Predicate<PlayerEntity>... predicates) {
        return player -> Arrays.stream(predicates).allMatch(p -> p.test(player));
    }

    @SafeVarargs
    public static Predicate<PlayerEntity> or(Predicate<PlayerEntity>... predicates) {
        return player -> Arrays.stream(predicates).anyMatch(p -> p.test(player));
    }

    public static Predicate<PlayerEntity> not(Predicate<PlayerEntity> predicate) {
        return predicate.negate();
    }
}