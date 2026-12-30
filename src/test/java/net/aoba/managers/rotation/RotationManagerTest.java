package net.aoba.managers.rotation;

import net.aoba.managers.rotation.goals.EntityGoal;
import org.junit.jupiter.api.Test;

import static net.aoba.managers.rotation.RotationManager.hasServerRotation;
import static org.assertj.core.api.Assertions.assertThat;

class RotationManagerTest {
    @Test
    void ignoresCachedAnglesAfterGoalIsClearedOrDisabled() {
        var disabled = EntityGoal.builder().mode(RotationMode.NONE).fakeRotation(true).build();
        var normal = EntityGoal.builder().mode(RotationMode.SMOOTH).fakeRotation(false).build();

        assertThat(hasServerRotation(null, 90f, 15f)).isFalse();
        assertThat(hasServerRotation(disabled, 90f, 15f)).isFalse();
        assertThat(hasServerRotation(normal, 90f, 15f)).isFalse();
    }

    @Test
    void fakeRotationNeedsBothAnglesBeforeItCanBeUsed() {
        var goal = EntityGoal.builder().mode(RotationMode.INSTANT).fakeRotation(true).build();

        assertThat(hasServerRotation(goal, null, null)).isFalse();
        assertThat(hasServerRotation(goal, null, 15f)).isFalse();
        assertThat(hasServerRotation(goal, 90f, null)).isFalse();
        assertThat(hasServerRotation(goal, 0f, 0f)).isTrue();
    }
}
