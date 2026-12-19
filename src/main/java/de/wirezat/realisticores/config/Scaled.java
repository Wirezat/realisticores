package de.wirezat.realisticores.config;

import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.function.DoubleUnaryOperator;

/** Copies parameter records with chosen values changed by a function. */
public final class Scaled {
    private Scaled() {
    }

    /**
     * Gives the change of a grid cell size for a frequency factor: deposits per area grow with the factor.
     *
     * @param abundance frequency factor, above 0
     * @return change dividing a size by the square root of the factor
     */
    public static DoubleUnaryOperator cells(double abundance) {
        return value -> value / Math.sqrt(abundance);
    }

    /**
     * Gives the change of an area share for a frequency factor.
     *
     * @param abundance frequency factor, above 0
     * @return change multiplying a share by the factor, at most 1
     */
    public static DoubleUnaryOperator shares(double abundance) {
        return value -> Math.min(1.0, value * abundance);
    }

    /**
     * Gives the change by a fixed factor, for lengths and counts.
     *
     * @param factor factor on each value
     * @return change multiplying a value by the factor
     */
    public static DoubleUnaryOperator by(double factor) {
        return value -> value * factor;
    }

    /**
     * Gives the locate search limit for a frequency factor: a rarer deposit is searched farther.
     *
     * @param limit search limit in blocks at the realistic frequency
     * @param abundance frequency factor, above 0
     * @return the limit divided by the square root of the factor, unchanged for factors of 1 and more
     */
    public static int reach(int limit, double abundance) {
        return (int) Math.ceil(limit / Math.sqrt(Math.min(1.0, abundance)));
    }

    /**
     * Copies a record with the values at the given paths changed.
     *
     * @param record the source record
     * @param op change applied to each number; ints are rounded, ranges change at both ends
     * @param paths component names, nested records joined by dots, e.g. {@code cells.cellSize}
     * @param <R> record type
     * @return the copy
     */
    public static <R extends Record> R with(R record, DoubleUnaryOperator op, String... paths) {
        R result = record;
        for (String path : paths) {
            result = set(result, path.split("\\."), 0, op);
        }
        return result;
    }

    /**
     * Rebuilds one record level with the component named by the path changed.
     *
     * @param record record of this level
     * @param path all path parts
     * @param depth index of the part naming a component of this level
     * @param op change applied to the number at the end of the path
     * @param <R> record type
     * @return the rebuilt record
     */
    @SuppressWarnings("unchecked")
    private static <R extends Record> R set(R record, String[] path, int depth, DoubleUnaryOperator op) {
        RecordComponent[] components = record.getClass().getRecordComponents();
        Object[] values = new Object[components.length];
        boolean found = false;
        try {
            for (int i = 0; i < components.length; i++) {
                values[i] = components[i].getAccessor().invoke(record);
                if (components[i].getName().equals(path[depth])) {
                    values[i] = depth + 1 < path.length ? set((Record) values[i], path, depth + 1, op)
                            : apply(values[i], op);
                    found = true;
                }
            }
            if (!found) {
                throw new IllegalArgumentException(record.getClass().getSimpleName() + " has no " + path[depth]);
            }
            Class<?>[] types = Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new);
            return (R) record.getClass().getDeclaredConstructor(types).newInstance(values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Changes a number or a range.
     *
     * @param value an Integer, Double, IntRange or DoubleRange
     * @param op the change
     * @return the changed value of the same type
     */
    private static Object apply(Object value, DoubleUnaryOperator op) {
        return switch (value) {
            case Integer i -> (int) Math.round(op.applyAsDouble(i));
            case Double d -> op.applyAsDouble(d);
            case IntRange r -> new IntRange((int) Math.round(op.applyAsDouble(r.min())),
                    (int) Math.round(op.applyAsDouble(r.max())));
            case DoubleRange r -> new DoubleRange(op.applyAsDouble(r.min()), op.applyAsDouble(r.max()));
            default -> throw new IllegalArgumentException("cannot scale " + value.getClass().getSimpleName());
        };
    }
}
