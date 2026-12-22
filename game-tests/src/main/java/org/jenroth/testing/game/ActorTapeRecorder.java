package org.jenroth.testing.game;

import static org.jenroth.engine.objects.Actor.pActors;

import java.util.function.Function;
import java.util.function.Predicate;

import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorBuff;

/**
 * Makes tapes of the state of the actors on the current map.
 */
public final class ActorTapeRecorder {
    private final TestController _controller;

    public ActorTapeRecorder(TestController controller) {
        assert controller != null;
        _controller = controller;
    }

    public <T> TestTape<T> custom(int actorIndex, Function<Actor, ? extends T> callback) {
        return _controller.recordTape(() -> callback.apply(pActors.get(actorIndex)));
    }

    public <T> TestTape<AccessibleVector<T>> custom(int[] actorIndices, Function<Actor, ? extends T> callback) {
        return _controller.recordTape(() -> {
            AccessibleVector<T> result = new AccessibleVector<>();
            for (int actorIndex : actorIndices)
                result.add(callback.apply(pActors.get(actorIndex)));
            return result;
        });
    }

    public TestTape<Integer> totalHp() {
        return _controller.recordTape(() -> {
            int result = 0;
            for (Actor actor : pActors)
                result += Math.max(0, actor.hp);
            return result;
        });
    }

    public TestTape<Integer> totalCount() { // Includes dead bodies, those are actors too!
        return count(actor -> actor.aiState != AIState.Removed);
    }

    public TestTape<Integer> countByState(AIState state) {
        return count(actor -> actor.aiState == state);
    }

    public TestTape<Integer> countByBuff(ActorBuff buff) {
        return count(actor -> actor.buffs.get(buff).Active());
    }

    public TestTape<AccessibleVector<Integer>> indicesByState(AIState state) {
        return _controller.recordTape(() -> {
            AccessibleVector<Integer> result = new AccessibleVector<>();
            for (int i = 0; i < pActors.size(); i++)
                if (pActors.get(i).aiState == state)
                    result.add(i);
            return result;
        });
    }

    public TestTape<Integer> hp(int actorIndex) {
        return custom(actorIndex, actor -> (int) actor.hp);
    }

    public TestTape<AccessibleVector<Integer>> hps(int... actorIndices) {
        return custom(actorIndices, actor -> (int) actor.hp);
    }

    public TestTape<AIState> aiState(int actorIndex) {
        return custom(actorIndex, actor -> actor.aiState);
    }

    public TestTape<AccessibleVector<AIState>> aiStates(int... actorIndices) {
        return custom(actorIndices, actor -> actor.aiState);
    }

    public TestTape<Boolean> hasBuff(int actorIndex, ActorBuff buff) {
        return custom(actorIndex, actor -> actor.buffs.get(buff).Active());
    }

    public TestTape<AccessibleVector<Boolean>> haveBuffs(int[] actorIndices, ActorBuff buff) {
        return custom(actorIndices, actor -> actor.buffs.get(buff).Active());
    }

    private TestTape<Integer> count(Predicate<Actor> predicate) {
        return _controller.recordTape(() -> (int) pActors.stream().filter(predicate).count());
    }
}
