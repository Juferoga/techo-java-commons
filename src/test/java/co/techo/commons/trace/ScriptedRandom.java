package co.techo.commons.trace;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.random.RandomGenerator;

final class ScriptedRandom implements RandomGenerator {

    private final Deque<Integer> fillers = new ArrayDeque<>();

    ScriptedRandom(Integer... fillerBytes) {
        fillers.addAll(Arrays.asList(fillerBytes));
    }

    @Override
    public void nextBytes(byte[] bytes) {
        Arrays.fill(bytes, fillers.remove().byteValue());
    }

    @Override
    public long nextLong() {
        throw new UnsupportedOperationException();
    }

    boolean isExhausted() {
        return fillers.isEmpty();
    }
}
