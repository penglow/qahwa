package java.util;

public interface PrimitiveIterator<T, T_CONS> extends Iterator<T> {
    void forEachRemaining(T_CONS action);

    interface OfInt extends PrimitiveIterator<Integer, IntConsumer> {
        int nextInt();

        default Integer next() {
            return Integer.valueOf(nextInt()); //@129
        }

        default void forEachRemaining(IntConsumer action) {
            Objects.requireNonNull(action); //@114
            while (hasNext()) //@115
                action.accept(nextInt()); //@116
        }

        default void forEachRemaining(Consumer<? super Integer> action) {
            if (action instanceof IntConsumer) {
                forEachRemaining((IntConsumer) action);
            } else {
                Objects.requireNonNull(action); //@148
                while (hasNext()) //@150
                    action.accept(Integer.valueOf(nextInt())); //@151
            }
        }
    }

    interface OfLong extends PrimitiveIterator<Long, LongConsumer> {
        long nextLong();

        default Long next() {
            return Long.valueOf(nextLong()); //@197
        }

        default void forEachRemaining(LongConsumer action) {
            Objects.requireNonNull(action); //@182
            while (hasNext()) //@183
                action.accept(nextLong()); //@184
        }

        default void forEachRemaining(Consumer<? super Long> action) {
            if (action instanceof LongConsumer) {
                forEachRemaining((LongConsumer) action);
            } else {
                Objects.requireNonNull(action); //@216
                while (hasNext()) //@218
                    action.accept(Long.valueOf(nextLong())); //@219
            }
        }
    }

    interface OfDouble extends PrimitiveIterator<Double, DoubleConsumer> {
        double nextDouble();

        default Double next() {
            return Double.valueOf(nextDouble()); //@264
        }

        default void forEachRemaining(DoubleConsumer action) {
            Objects.requireNonNull(action); //@249
            while (hasNext()) //@250
                action.accept(nextDouble()); //@251
        }

        default void forEachRemaining(Consumer<? super Double> action) {
            if (action instanceof DoubleConsumer) {
                forEachRemaining((DoubleConsumer) action);
            } else {
                Objects.requireNonNull(action); //@284
                while (hasNext()) //@286
                    action.accept(Double.valueOf(nextDouble())); //@287
            }
        }
    }
}
