package ekobadd.deadnaught;

import java.util.Objects;
import java.util.UUID;

/**
 * A generic, immutable identifier for an entity of type {@code T}.
 *
 * @param <T> the type of the entity being identified
 */
public final class Id<T> {
	private final UUID value;

	/** Creates a new random identifier. */
	public Id() {
		this.value = UUID.randomUUID();
	}

	/** Creates an identifier from an existing UUID (e.g. when loading from storage). */
	public Id(UUID value) {
		this.value = Objects.requireNonNull(value, "value");
	}

	/** Returns the underlying UUID. */
	public UUID getValue() {
		return value;
	}

	/** Equality is based solely on the UUID value. */
	@Override
	public boolean equals(Id that) {
		return this.value.equals(that.value);
	}
}